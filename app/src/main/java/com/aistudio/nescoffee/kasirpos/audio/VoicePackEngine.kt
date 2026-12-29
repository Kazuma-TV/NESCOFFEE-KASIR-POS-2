package com.aistudio.nescoffee.kasirpos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoicePackEntity
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream

/**
 * Tokenisasi nominal Rupiah bahasa Indonesia untuk merangkai klip suara lokal (NOL TextToSpeech!).
 */
object VoicePackAssembler {
    val STANDARD_TOKENS: List<Pair<String, String>> = listOf(
        "pembuka" to "Pembuka (\"QRIS masuk\")",
        "masuk" to "Kata \"Masuk / Diterima\"",
        "rupiah" to "Kata \"Rupiah\"",
        "nol" to "Angka 0",
        "satu" to "Angka 1",
        "dua" to "Angka 2",
        "tiga" to "Angka 3",
        "empat" to "Angka 4",
        "lima" to "Angka 5",
        "enam" to "Angka 6",
        "tujuh" to "Angka 7",
        "delapan" to "Angka 8",
        "sembilan" to "Angka 9",
        "sepuluh" to "Sepuluh",
        "sebelas" to "Sebelas",
        "belas" to "Belas",
        "puluh" to "Puluh",
        "seratus" to "Seratus",
        "ratus" to "Ratus",
        "seribu" to "Seribu",
        "ribu" to "Ribu",
        "juta" to "Juta",
        "penutup" to "Penutup / Ucapan Akhir (opsional)"
    )

    val STANDARD_TOKEN_KEYS: Set<String> = STANDARD_TOKENS.map { it.first }.toSet()

    fun tokenizeWithSequence(
        amount: Long,
        sequence: List<VoiceSequenceBlock>
    ): List<String> {
        val normalized = VoiceSequenceStore.normalizeSequence(sequence)
        val out = mutableListOf<String>()
        normalized.forEach { block ->
            if (!block.enabled && block.tokenKey != VoiceSequenceStore.NOMINAL_ANCHOR) return@forEach
            if (block.tokenKey == VoiceSequenceStore.NOMINAL_ANCHOR) {
                if (amount <= 0L) out.add("nol") else out.addAll(numberToTokens(amount))
            } else if (block.tokenKey.isNotBlank()) {
                out.add(block.tokenKey)
            }
        }
        return out
    }

    fun tokenizeAmount(
        amount: Long,
        prefixToken: String = "pembuka",
        suffixToken: String = "masuk"
    ): List<String> {
        val out = mutableListOf<String>()
        if (prefixToken.isNotBlank()) out.add(prefixToken)
        if (amount <= 0L) {
            out.add("nol")
        } else {
            out.addAll(numberToTokens(amount))
        }
        out.add("rupiah")
        if (suffixToken.isNotBlank()) out.add(suffixToken)
        return out
    }

    fun numberToTokens(n: Long): List<String> {
        if (n <= 0L) return emptyList()
        return when {
            n < 10L -> listOf(digitToken(n.toInt()))
            n == 10L -> listOf("sepuluh")
            n == 11L -> listOf("sebelas")
            n < 20L -> listOf(digitToken((n - 10L).toInt()), "belas")
            n < 100L -> buildList {
                add(digitToken((n / 10L).toInt()))
                add("puluh")
                val rem = n % 10L
                if (rem > 0L) addAll(numberToTokens(rem))
            }
            n == 100L -> listOf("seratus")
            n < 200L -> listOf("seratus") + numberToTokens(n - 100L)
            n < 1_000L -> buildList {
                add(digitToken((n / 100L).toInt()))
                add("ratus")
                val rem = n % 100L
                if (rem > 0L) addAll(numberToTokens(rem))
            }
            n == 1_000L -> listOf("seribu")
            n < 2_000L -> listOf("seribu") + numberToTokens(n - 1_000L)
            n < 1_000_000L -> buildList {
                addAll(numberToTokens(n / 1_000L))
                add("ribu")
                val rem = n % 1_000L
                if (rem > 0L) addAll(numberToTokens(rem))
            }
            else -> buildList {
                addAll(numberToTokens(n / 1_000_000L))
                add("juta")
                val rem = n % 1_000_000L
                if (rem > 0L) addAll(numberToTokens(rem))
            }
        }
    }

    private fun digitToken(d: Int): String = when (d) {
        1 -> "satu"
        2 -> "dua"
        3 -> "tiga"
        4 -> "empat"
        5 -> "lima"
        6 -> "enam"
        7 -> "tujuh"
        8 -> "delapan"
        9 -> "sembilan"
        else -> "nol"
    }

    fun resolvePlayableFiles(
        tokens: List<String>,
        clipsByKey: Map<String, VoiceClipEntity>
    ): List<File> = tokens.mapNotNull { key ->
        val clip = clipsByKey[key] ?: return@mapNotNull null
        File(clip.filePath).takeIf { it.exists() && it.length() > 512L }
    }
}

object VoicePackEngine {
    val BUILT_IN_PACKS: List<VoicePackEntity> = listOf(
        VoicePackEntity(
            id = "pack_kasir_ramah",
            name = "Kasir Ramah",
            description = "Suara hangat & jelas untuk jam ramai kedai",
            chimeVariantId = "koin_masuk",
            tokenGapMs = 60,
            phrasePrefix = "pembuka",
            phraseSuffix = "masuk",
            isBuiltIn = true,
            isActive = true
        ),
        VoicePackEntity(
            id = "pack_cepat_ringkas",
            name = "Cepat & Ringkas",
            description = "Jeda pendek langsung menyebutkan nominal",
            chimeVariantId = "kasir_klasik",
            tokenGapMs = 30,
            phrasePrefix = "pembuka",
            phraseSuffix = "",
            isBuiltIn = true
        ),
        VoicePackEntity(
            id = "pack_formal",
            name = "Resmi Kedai",
            description = "Tempo tenang dengan chime bell halus",
            chimeVariantId = "bell_halus",
            tokenGapMs = 90,
            phrasePrefix = "pembuka",
            phraseSuffix = "masuk",
            isBuiltIn = true
        ),
        VoicePackEntity(
            id = "pack_hangat_barista",
            name = "Barista Hangat",
            description = "Lonceng meja kopi & irama santai",
            chimeVariantId = "lonceng_kopi",
            tokenGapMs = 75,
            phrasePrefix = "pembuka",
            phraseSuffix = "masuk",
            isBuiltIn = true
        )
    )

    suspend fun ensureBuiltInPacks(repository: PosRepository) {
        val existing = repository.getAllVoicePacks().map { it.id }.toSet()
        BUILT_IN_PACKS.forEach { pack ->
            if (pack.id !in existing) {
                repository.saveVoicePack(pack)
            }
        }
    }

    fun clipTargetFile(context: Context, packId: String, tokenKey: String, ext: String = "m4a"): File {
        val safePack = packId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeToken = tokenKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeExt = ext.lowercase(java.util.Locale.ROOT).filter { it.isLetterOrDigit() }.ifBlank { "m4a" }
        val dir = File(context.filesDir, "voice_packs/$safePack").apply { mkdirs() }
        return File(dir, "$safeToken.$safeExt")
    }

    suspend fun importClipFromUri(
        context: Context,
        repository: PosRepository,
        packId: String,
        tokenKey: String,
        uri: Uri
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val ext = CustomChimeValidator.resolveExtension(mime, uri.lastPathSegment)
            val target = clipTargetFile(context, packId, tokenKey, ext)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            } ?: error("Tidak dapat membaca file audio.")
            if (tmp.length() <= 512L) {
                tmp.delete()
                error("File audio terlalu kecil atau kosong.")
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            repository.saveVoiceClip(
                VoiceClipEntity(
                    packId = packId,
                    tokenKey = tokenKey,
                    filePath = target.absolutePath,
                    durationMs = CustomChimeStore.measureDurationMs(target) ?: 0L
                )
            )
            target
        }
    }

    /**
     * Memutar alert QRIS 100% offline: chime uang pembuka + rangkaian klip lokal (bila tersedia).
     * Mengembalikan jumlah klip lokal yang diputar (0 berarti chime saja yang dimainkan).
     */
    suspend fun playPaymentAlert(
        context: Context,
        repository: PosRepository,
        amount: Long,
        packId: String,
        chimeVariantId: String,
        chimeVolume: Float,
        voiceVolume: Float,
        boostMinVolume: Boolean,
        minVolumePercent: Int,
        customChimes: List<CustomChimeItem> = emptyList(),
        sequence: List<VoiceSequenceBlock> = emptyList()
    ): Int = withContext(Dispatchers.IO) {
        QrisChimeSynthesizer.playChime(
            context = context,
            variantId = chimeVariantId,
            volume = chimeVolume,
            boostMinVolume = boostMinVolume,
            minVolumePercent = minVolumePercent,
            customChimes = customChimes
        )

        val pack = repository.getAllVoicePacks().firstOrNull { it.id == packId }
            ?: BUILT_IN_PACKS.first()
        val clips = repository.getClipsForPack(pack.id).associateBy { it.tokenKey }
        val tokens = if (sequence.isNotEmpty()) {
            VoicePackAssembler.tokenizeWithSequence(amount, sequence)
        } else {
            VoicePackAssembler.tokenizeAmount(
                amount = amount,
                prefixToken = pack.phrasePrefix,
                suffixToken = pack.phraseSuffix
            )
        }
        val playableFiles = VoicePackAssembler.resolvePlayableFiles(tokens, clips)
        var played = 0
        playableFiles.forEach { file ->
            val ok = playSingleClip(file, voiceVolume)
            if (ok) played++
            if (pack.tokenGapMs > 0) delay(pack.tokenGapMs.toLong())
        }
        played
    }

    suspend fun playClipFile(file: File, volume: Float = 1.0f): Boolean =
        withContext(Dispatchers.IO) { playSingleClip(file, volume) }

    private suspend fun playSingleClip(file: File, volume: Float): Boolean {
        if (!file.exists() || file.length() <= 512L) return false
        return runCatching {
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setDataSource(file.absolutePath)
                val v = volume.coerceIn(0f, 1f)
                mp.setVolume(v, v)
                mp.prepare()
                val done = CompletableDeferred<Unit>()
                mp.setOnCompletionListener { done.complete(Unit) }
                mp.setOnErrorListener { _, _, _ ->
                    done.complete(Unit)
                    true
                }
                mp.start()
                withTimeoutOrNull(4_000L) { done.await() }
            } finally {
                runCatching { if (mp.isPlaying) mp.stop() }
                mp.release()
            }
        }.isSuccess
    }
}
