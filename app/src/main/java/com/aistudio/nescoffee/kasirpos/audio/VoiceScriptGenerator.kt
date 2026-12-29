package com.aistudio.nescoffee.kasirpos.audio

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import org.json.JSONObject
import java.util.Locale

enum class VoiceScriptStyle(val id: String, val label: String, val toneHint: String) {
    RAMAH("RAMAH", "Ramah", "Hangat, sopan, bersahabat untuk kedai kopi"),
    SANTAI("SANTAI", "Santai", "Akrab, ringan, kekinian seperti barista muda"),
    FORMAL("FORMAL", "Formal", "Profesional, tegas, dan jelas"),
    CERIA("CERIA", "Ceria", "Bersemangat, optimis, dan enerjik"),
    TENANG("TENANG", "Tenang", "Lembut, pelan, dan menenangkan")
}

@Immutable
data class VoiceScriptLine(
    val indexNumber: Int,
    val tokenKey: String,
    val fileName: String,
    val label: String,
    val spokenText: String,
    val isLocked: Boolean,
    val isCustom: Boolean
)

@Immutable
@JsonClass(generateAdapter = true)
data class VoiceScriptMeta(
    val styleId: String = VoiceScriptStyle.RAMAH.id,
    val overrides: Map<String, String> = emptyMap(),
    val updatedAt: Long = 0L
)

object VoiceScriptGenerator {
    /**
     * 21 token angka & mata uang inti WAJIB dikunci agar pengucapan nominal Rupiah selalu akurat.
     */
    val LOCKED_CORE_SPOKEN_TEXT: Map<String, String> = linkedMapOf(
        "masuk" to "masuk",
        "rupiah" to "rupiah",
        "nol" to "nol",
        "satu" to "satu",
        "dua" to "dua",
        "tiga" to "tiga",
        "empat" to "empat",
        "lima" to "lima",
        "enam" to "enam",
        "tujuh" to "tujuh",
        "delapan" to "delapan",
        "sembilan" to "sembilan",
        "sepuluh" to "sepuluh",
        "sebelas" to "sebelas",
        "belas" to "belas",
        "puluh" to "puluh",
        "seratus" to "seratus",
        "ratus" to "ratus",
        "seribu" to "seribu",
        "ribu" to "ribu",
        "juta" to "juta"
    )

    val LOCKED_TOKEN_KEYS: Set<String> = LOCKED_CORE_SPOKEN_TEXT.keys

    private val moshi: Moshi = Moshi.Builder().build()
    private val metaAdapter = moshi.adapter(VoiceScriptMeta::class.java)

    fun metaToJson(meta: VoiceScriptMeta): String =
        runCatching { metaAdapter.toJson(meta) }.getOrDefault("{}")

    fun metaFromJson(json: String?): VoiceScriptMeta {
        if (json.isNullOrBlank()) return VoiceScriptMeta()
        return runCatching { metaAdapter.fromJson(json) ?: VoiceScriptMeta() }.getOrDefault(VoiceScriptMeta())
    }

    fun offlineTemplatesFor(style: VoiceScriptStyle, storeName: String): Map<String, String> {
        val safeStore = storeName.trim().ifBlank { "kedai" }
        return when (style) {
            VoiceScriptStyle.RAMAH -> mapOf(
                "pembuka" to "Pembayaran QRIS di $safeStore",
                "penutup" to "Terima kasih, semoga harimu menyenangkan"
            )
            VoiceScriptStyle.SANTAI -> mapOf(
                "pembuka" to "Asyik, QRIS",
                "penutup" to "Makasih ya, ditunggu pesanannya"
            )
            VoiceScriptStyle.FORMAL -> mapOf(
                "pembuka" to "Notifikasi pembayaran QRIS",
                "penutup" to "Transaksi telah diterima. Terima kasih"
            )
            VoiceScriptStyle.CERIA -> mapOf(
                "pembuka" to "Yeay, ada QRIS",
                "penutup" to "Mantap, terima kasih banyak"
            )
            VoiceScriptStyle.TENANG -> mapOf(
                "pembuka" to "QRIS telah diterima",
                "penutup" to "Terima kasih telah berkunjung ke $safeStore"
            )
        }
    }

    fun buildScriptLines(
        style: VoiceScriptStyle,
        storeName: String,
        overrides: Map<String, String>,
        customTokens: List<CustomVoiceToken>
    ): List<VoiceScriptLine> {
        val offlineDefaults = offlineTemplatesFor(style, storeName)
        val out = mutableListOf<VoiceScriptLine>()
        VoicePackAssembler.STANDARD_TOKENS.forEachIndexed { idx, (key, label) ->
            val lockedText = LOCKED_CORE_SPOKEN_TEXT[key]
            val num = String.format(Locale.US, "%02d", idx + 1)
            val spoken = when {
                lockedText != null -> lockedText
                else -> overrides[key]?.trim()?.takeIf { it.isNotEmpty() }
                    ?: offlineDefaults[key]
                    ?: label
            }
            out.add(
                VoiceScriptLine(
                    indexNumber = idx + 1,
                    tokenKey = key,
                    fileName = "${num}_$key",
                    label = label,
                    spokenText = spoken,
                    isLocked = lockedText != null,
                    isCustom = false
                )
            )
        }
        customTokens.forEachIndexed { idx, custom ->
            val num = VoicePackAssembler.STANDARD_TOKENS.size + idx + 1
            val spoken = overrides[custom.tokenKey]?.trim()?.takeIf { it.isNotEmpty() }
                ?: custom.spokenText.trim().ifBlank { custom.label }
            out.add(
                VoiceScriptLine(
                    indexNumber = num,
                    tokenKey = custom.tokenKey,
                    fileName = "custom_${custom.tokenKey}",
                    label = custom.label,
                    spokenText = spoken,
                    isLocked = false,
                    isCustom = true
                )
            )
        }
        return out
    }

    fun buildCombinedPrompt(
        style: VoiceScriptStyle,
        storeName: String,
        customTokens: List<CustomVoiceToken>
    ): String {
        val safeStore = storeName.trim().ifBlank { "Nescaffee Kasir" }
        val editableKeys = buildList {
            add("pembuka (kalimat pembuka sebelum nominal, singkat maks 6 kata)")
            add("penutup (kalimat terima kasih opsional setelah nominal, singkat maks 8 kata)")
            customTokens.forEach { add("${it.tokenKey} (${it.label}, singkat maks 6 kata)") }
        }
        return buildString {
            appendLine("Buatkan naskah singkat Bahasa Indonesia untuk suara notifikasi QRIS kedai kopi \"$safeStore\".")
            appendLine("Gaya bahasa: ${style.label} — ${style.toneHint}.")
            appendLine("Kembalikan HANYA JSON objek datar (tanpa markdown/penjelasan) berisi key berikut:")
            editableKeys.forEach { appendLine("- $it") }
            appendLine("PENTING: Jangan mengubah atau menyertakan 21 kata angka/mata uang inti (masuk, rupiah, nol..juta).")
            appendLine("Contoh output JSON:")
            val sampleObj = JSONObject().apply {
                put("pembuka", "Pembayaran QRIS di $safeStore")
                put("penutup", "Terima kasih atas pesanan Anda")
                customTokens.forEach { put(it.tokenKey, it.spokenText.ifBlank { it.label }) }
            }
            append(sampleObj.toString(2))
        }
    }

    /**
     * Strip markdown code fences, parse JSON flat map, dan selalu kunci 21 token inti agar tidak bisa dimutasi.
     */
    fun parseAndSanitizeOverrides(
        rawResponse: String,
        allowedCustomKeys: Set<String> = emptySet()
    ): Result<Map<String, String>> = runCatching {
        val stripped = stripMarkdownCodeFences(rawResponse)
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        require(firstBrace >= 0 && lastBrace > firstBrace) {
            "Format JSON tidak ditemukan. Pastikan output berupa objek {\"pembuka\": \"...\", \"penutup\": \"...\"}."
        }
        val jsonBody = stripped.substring(firstBrace, lastBrace + 1)
        val obj = JSONObject(jsonBody)
        val allowed = buildSet {
            add("pembuka")
            add("penutup")
            addAll(allowedCustomKeys)
        }
        val merged = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next().trim().lowercase(Locale.ROOT)
            if (k in LOCKED_TOKEN_KEYS) continue
            if (k !in allowed) continue
            val value = obj.optString(k, "").trim().take(120)
            if (value.isNotEmpty()) {
                merged[k] = value
            }
        }
        require(merged.isNotEmpty()) {
            "Tidak ada teks pembuka/penutup/custom valid yang ditemukan di JSON."
        }
        merged
    }

    fun stripMarkdownCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val lines = trimmed.lines()
        val body = lines
            .dropWhile { it.trim().startsWith("```") }
            .dropLastWhile { it.trim().startsWith("```") }
        return body.joinToString("\n").trim()
    }

    fun formatCombinedText(lines: List<VoiceScriptLine>, packName: String): String = buildString {
        appendLine("=== NASKAH PAKET SUARA QRIS • $packName ===")
        appendLine("Simpan tiap klip dengan nama file di sebelah kiri (MP3/WAV/M4A/OGG, 0.25–15 dtk).")
        appendLine()
        lines.forEach { line ->
            val lockMark = if (line.isLocked) " [KUNCI]" else ""
            appendLine("${line.fileName}$lockMark : ${line.spokenText}")
        }
    }
}
