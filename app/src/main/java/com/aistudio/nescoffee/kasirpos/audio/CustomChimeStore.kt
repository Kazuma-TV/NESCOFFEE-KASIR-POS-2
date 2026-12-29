package com.aistudio.nescoffee.kasirpos.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

@Immutable
@JsonClass(generateAdapter = true)
data class CustomChimeItem(
    val id: String,
    val name: String,
    val filePath: String,
    val durationMs: Long,
    val sourceType: String, // "RECORDED" atau "IMPORTED"
    val createdAt: Long
)

object CustomChimeValidator {
    const val SOURCE_RECORDED = "RECORDED"
    const val SOURCE_IMPORTED = "IMPORTED"
    const val CUSTOM_PREFIX = "custom:"
    const val DEFAULT_CHIME_ID = "koin_masuk"

    const val MIN_DURATION_MS = 500L
    const val MAX_DURATION_MS = 15_000L
    const val MIN_SIZE_BYTES = 512L
    const val MAX_SIZE_BYTES = 5L * 1024L * 1024L

    fun isCustomId(chimeVariantId: String): Boolean =
        chimeVariantId.startsWith(CUSTOM_PREFIX)

    fun customIdFromVariant(chimeVariantId: String): String? =
        if (isCustomId(chimeVariantId)) {
            chimeVariantId.removePrefix(CUSTOM_PREFIX).takeIf { it.isNotBlank() }
        } else {
            null
        }

    fun toVariantId(id: String): String = "$CUSTOM_PREFIX$id"

    fun validateName(
        rawName: String,
        existing: List<CustomChimeItem>,
        excludeId: String? = null
    ): String? {
        val clean = rawName.trim()
        if (clean.isEmpty()) return "Nama chime wajib diisi."
        if (clean.length > 40) return "Nama chime maksimal 40 karakter."
        val duplicate = existing.any {
            it.id != excludeId && it.name.trim().equals(clean, ignoreCase = true)
        }
        if (duplicate) return "Nama chime \"$clean\" sudah digunakan."
        return null
    }

    fun validateSize(sizeBytes: Long): String? = when {
        sizeBytes <= MIN_SIZE_BYTES -> "File audio terlalu kecil atau kosong (minimal > 512 byte)."
        sizeBytes > MAX_SIZE_BYTES -> "Ukuran file audio maksimal 5 MB."
        else -> null
    }

    fun validateDuration(durationMs: Long): String? = when {
        durationMs < MIN_DURATION_MS -> "Durasi audio terlalu pendek (minimal 0,5 detik)."
        durationMs > MAX_DURATION_MS -> "Durasi audio terlalu panjang (maksimal 15 detik)."
        else -> null
    }

    fun resolveExtension(mimeType: String?, displayName: String?): String {
        val nameExt = displayName
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.ROOT)
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it in setOf("m4a", "mp3", "wav", "ogg", "aac", "3gp", "flac") }
        if (nameExt != null) return nameExt

        return when (mimeType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim()) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/aac" -> "aac"
            "audio/flac", "audio/x-flac" -> "flac"
            "audio/3gpp" -> "3gp"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
            else -> "m4a"
        }
    }

    fun resolveAfterDelete(activeChimeVariantId: String, deletedId: String): String {
        return if (customIdFromVariant(activeChimeVariantId) == deletedId) {
            DEFAULT_CHIME_ID
        } else {
            activeChimeVariantId
        }
    }

    /**
     * Mengembalikan path file chime kustom yang valid, atau null bila bukan custom / tidak tersedia
     * (caller wajib fallback ke koin_masuk).
     */
    fun resolveEffectiveChimePath(
        chimeVariantId: String,
        items: List<CustomChimeItem>,
        fileExistsAndValid: (String) -> Boolean
    ): String? {
        val targetId = customIdFromVariant(chimeVariantId) ?: return null
        val matched = items.firstOrNull { it.id == targetId } ?: return null
        return matched.filePath.takeIf { it.isNotBlank() && fileExistsAndValid(it) }
    }

    fun formatDurationSeconds(durationMs: Long): String {
        val secs = (durationMs.coerceAtLeast(0L)) / 1000.0
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f dtk", secs)
    }
}

object CustomChimeStore {
    private val moshi: Moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, CustomChimeItem::class.java)
    private val adapter = moshi.adapter<List<CustomChimeItem>>(listType)

    fun toJson(items: List<CustomChimeItem>): String =
        runCatching { adapter.toJson(items) }.getOrDefault("[]")

    fun fromJson(json: String?): List<CustomChimeItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { adapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    fun buildNewId(): String =
        "ch_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun chimesDir(context: Context): File =
        File(context.filesDir, "custom_chimes").apply { mkdirs() }

    fun createTargetFile(context: Context, id: String, ext: String = "m4a"): File {
        val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeExt = ext.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.ifBlank { "m4a" }
        return File(chimesDir(context), "$safeId.$safeExt")
    }

    fun isFileValid(path: String): Boolean {
        if (path.isBlank()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > CustomChimeValidator.MIN_SIZE_BYTES
    }

    fun deleteFileSafe(item: CustomChimeItem): Boolean = runCatching {
        val f = File(item.filePath)
        if (f.exists()) f.delete() else true
    }.getOrDefault(false)

    data class ImportedChimeDraft(
        val id: String,
        val file: File,
        val durationMs: Long,
        val suggestedName: String
    )

    suspend fun importFromUri(
        context: Context,
        uri: Uri
    ): Result<ImportedChimeDraft> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = runCatching { resolver.getType(uri) }.getOrNull()
        var displayName: String? = null
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx)
                }
            }
        }
        val ext = CustomChimeValidator.resolveExtension(mime, displayName)
        val id = buildNewId()
        val dir = chimesDir(context)
        val tmp = File(dir, "$id.tmp.$ext")
        val target = File(dir, "$id.$ext")

        try {
            val stream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("File audio tidak dapat dibuka."))
            stream.use { input ->
                FileOutputStream(tmp).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        if (total > CustomChimeValidator.MAX_SIZE_BYTES) {
                            error("Ukuran file audio melebihi batas maksimal 5 MB.")
                        }
                        output.write(buf, 0, read)
                    }
                }
            }

            CustomChimeValidator.validateSize(tmp.length())?.let { msg ->
                error(msg)
            }

            val durationMs = measureDurationMs(tmp)
                ?: error("File audio rusak atau formatnya tidak didukung perangkat.")

            CustomChimeValidator.validateDuration(durationMs)?.let { msg ->
                error(msg)
            }

            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }

            val cleanSuggested = displayName
                ?.substringBeforeLast('.')
                ?.replace('_', ' ')
                ?.replace('-', ' ')
                ?.trim()
                ?.take(32)
                ?.ifBlank { "Chime Impor" }
                ?: "Chime Impor"

            Result.success(
                ImportedChimeDraft(
                    id = id,
                    file = target,
                    durationMs = durationMs,
                    suggestedName = cleanSuggested
                )
            )
        } catch (err: Throwable) {
            if (tmp.exists()) tmp.delete()
            if (target.exists()) target.delete()
            Result.failure(err)
        }
    }

    fun measureDurationMs(file: File): Long? {
        if (!file.exists() || file.length() <= CustomChimeValidator.MIN_SIZE_BYTES) return null
        val mmr = MediaMetadataRetriever()
        val fromRetriever = try {
            mmr.setDataSource(file.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
        if (fromRetriever != null && fromRetriever > 0L) return fromRetriever

        val mp = MediaPlayer()
        return try {
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            mp.duration.toLong().takeIf { it > 0L }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }
}
