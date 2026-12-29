package com.aistudio.nescoffee.kasirpos.audio

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.Locale
import java.util.UUID

@Immutable
@JsonClass(generateAdapter = true)
data class CustomVoiceToken(
    val tokenKey: String,
    val label: String,
    val spokenText: String = "",
    val createdAt: Long = 0L
)

@Immutable
@JsonClass(generateAdapter = true)
data class VoiceSequenceBlock(
    val blockId: String,
    val tokenKey: String,
    val enabled: Boolean = true
)

object VoiceSequenceStore {
    const val NOMINAL_ANCHOR = "{NOMINAL}"
    val CUSTOM_KEY_REGEX = Regex("^[a-z0-9_]{2,32}$")

    val DEFAULT_SEQUENCE_KEYS: List<String> = listOf(
        "pembuka",
        "masuk",
        NOMINAL_ANCHOR,
        "rupiah",
        "penutup"
    )

    private val moshi: Moshi = Moshi.Builder().build()
    private val customTokenListType = Types.newParameterizedType(List::class.java, CustomVoiceToken::class.java)
    private val customTokenAdapter = moshi.adapter<List<CustomVoiceToken>>(customTokenListType)
    private val seqListType = Types.newParameterizedType(List::class.java, VoiceSequenceBlock::class.java)
    private val seqAdapter = moshi.adapter<List<VoiceSequenceBlock>>(seqListType)

    fun newBlockId(): String = "blk_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun defaultSequence(): List<VoiceSequenceBlock> =
        DEFAULT_SEQUENCE_KEYS.mapIndexed { idx, key ->
            VoiceSequenceBlock(blockId = "std_${idx}_$key", tokenKey = key, enabled = true)
        }

    fun normalizeSequence(raw: List<VoiceSequenceBlock>): List<VoiceSequenceBlock> {
        if (raw.isEmpty()) return defaultSequence()
        val seenNominal = mutableListOf<VoiceSequenceBlock>()
        var nominalInserted = false
        raw.forEach { block ->
            if (block.tokenKey == NOMINAL_ANCHOR) {
                if (!nominalInserted) {
                    seenNominal.add(block.copy(enabled = true))
                    nominalInserted = true
                }
            } else if (block.tokenKey.isNotBlank()) {
                seenNominal.add(block)
            }
        }
        if (!nominalInserted) {
            val insertAt = seenNominal.size.coerceAtMost(2)
            seenNominal.add(insertAt, VoiceSequenceBlock(blockId = "std_nominal", tokenKey = NOMINAL_ANCHOR, enabled = true))
        }
        return seenNominal
    }

    fun moveBlock(
        blocks: List<VoiceSequenceBlock>,
        fromIndex: Int,
        toIndex: Int
    ): List<VoiceSequenceBlock> {
        if (fromIndex !in blocks.indices || toIndex !in blocks.indices || fromIndex == toIndex) {
            return blocks
        }
        val copy = blocks.toMutableList()
        val moved = copy.removeAt(fromIndex)
        copy.add(toIndex, moved)
        return copy
    }

    fun appendTokenIfMissing(
        blocks: List<VoiceSequenceBlock>,
        tokenKey: String
    ): List<VoiceSequenceBlock> {
        val normalized = normalizeSequence(blocks)
        if (normalized.any { it.tokenKey == tokenKey }) return normalized
        return normalized + VoiceSequenceBlock(blockId = newBlockId(), tokenKey = tokenKey, enabled = true)
    }

    fun slugifyCustomTokenKey(raw: String): String {
        val lowered = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
        return if (lowered.length >= 2) lowered else ""
    }

    fun isValidCustomTokenKey(key: String, standardKeys: Set<String> = VoicePackAssembler.STANDARD_TOKEN_KEYS): Boolean {
        return CUSTOM_KEY_REGEX.matches(key) && key !in standardKeys
    }

    fun customTokensToJson(items: List<CustomVoiceToken>): String =
        runCatching { customTokenAdapter.toJson(items) }.getOrDefault("[]")

    fun customTokensFromJson(json: String?): List<CustomVoiceToken> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { customTokenAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    fun sequenceToJson(items: List<VoiceSequenceBlock>): String =
        runCatching { seqAdapter.toJson(normalizeSequence(items)) }.getOrDefault("[]")

    fun sequenceFromJson(json: String?): List<VoiceSequenceBlock> {
        if (json.isNullOrBlank()) return defaultSequence()
        val parsed = runCatching { seqAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
        return normalizeSequence(parsed)
    }
}
