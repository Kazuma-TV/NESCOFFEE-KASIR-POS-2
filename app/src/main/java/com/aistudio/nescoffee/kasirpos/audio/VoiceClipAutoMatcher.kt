package com.aistudio.nescoffee.kasirpos.audio

import java.util.Locale

enum class BulkMatchStatus(val label: String) {
    MATCHED("Cocok"),
    CONFLICT("Konflik"),
    UNMATCHED("Belum Cocok"),
    REJECTED("Ditolak")
}

data class BulkVoiceCandidate(
    val id: String,
    val displayName: String,
    val tempPath: String,
    val extension: String,
    val sizeBytes: Long,
    val durationMs: Long?,
    val status: BulkMatchStatus,
    val matchedTokenKey: String?,
    val suggestedCustomKey: String,
    val customLabel: String,
    val errorReason: String? = null
)

object VoiceClipAutoMatcher {
    const val MIN_DURATION_MS = 250L
    const val MAX_DURATION_MS = 15_000L
    const val MIN_SIZE_BYTES = 512L
    const val MAX_SIZE_BYTES = 5L * 1024L * 1024L

    fun normalizeStem(fileName: String): String {
        val noExt = fileName.substringBeforeLast('.')
        var cleaned = noExt.trim().lowercase(Locale.ROOT)
        // Hapus prefix nomor atau kata "clip"/"klip"/"audio" di depan nama file
        cleaned = cleaned.replace(Regex("^(clip|klip|audio|track|sound|voice)[\\s._-]*\\d*[\\s._-]*"), "")
        cleaned = cleaned.replace(Regex("^\\d+[\\s._-]+"), "")
        cleaned = cleaned.replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return cleaned
    }

    /**
     * Cocokkan token terpanjang terlebih dahulu dengan batas kata (_ atau awal/akhir)
     * agar "seratus" tidak tertukar dengan "ratus", "seribu" != "ribu", "sebelas" != "belas".
     */
    fun matchToken(fileName: String, candidateKeys: Collection<String>): String? {
        val stem = normalizeStem(fileName)
        if (stem.isBlank()) return null
        val sorted = candidateKeys
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedByDescending { it.length }

        // Prioritas 1: exact match penuh
        sorted.firstOrNull { stem == it }?.let { return it }
        // Prioritas 2: custom_<slug>
        if (stem.startsWith("custom_")) {
            val withoutCustom = stem.removePrefix("custom_")
            sorted.firstOrNull { withoutCustom == it }?.let { return it }
        }
        // Prioritas 3: word boundary match longest-first
        return sorted.firstOrNull { key ->
            Regex("(^|_)${Regex.escape(key)}($|_)").containsMatchIn(stem)
        }
    }

    fun suggestCustomTokenKey(fileName: String): String {
        val normalized = normalizeStem(fileName)
        val slug = VoiceSequenceStore.slugifyCustomTokenKey(normalized)
        return if (slug in VoicePackAssembler.STANDARD_TOKEN_KEYS) {
            "${slug}_custom".take(32)
        } else {
            slug
        }
    }

    fun validateAudioConstraints(sizeBytes: Long, durationMs: Long?): String? = when {
        sizeBytes <= MIN_SIZE_BYTES -> "Ukuran file terlalu kecil (<= 512 B)."
        sizeBytes > MAX_SIZE_BYTES -> "Ukuran file melebihi 5 MB."
        durationMs == null -> "Format audio tidak terbaca perangkat."
        durationMs < MIN_DURATION_MS -> "Durasi terlalu pendek (< 0,25 dtk)."
        durationMs > MAX_DURATION_MS -> "Durasi terlalu panjang (> 15 dtk)."
        else -> null
    }

    fun resolveConflictStatuses(items: List<BulkVoiceCandidate>): List<BulkVoiceCandidate> {
        val counts = items
            .filter { it.status != BulkMatchStatus.REJECTED && !it.matchedTokenKey.isNullOrBlank() }
            .groupingBy { it.matchedTokenKey!! }
            .eachCount()
        return items.map { item ->
            if (item.status == BulkMatchStatus.REJECTED) {
                item
            } else {
                val key = item.matchedTokenKey
                when {
                    key.isNullOrBlank() -> item.copy(status = BulkMatchStatus.UNMATCHED)
                    (counts[key] ?: 0) > 1 -> item.copy(status = BulkMatchStatus.CONFLICT)
                    else -> item.copy(status = BulkMatchStatus.MATCHED)
                }
            }
        }
    }
}
