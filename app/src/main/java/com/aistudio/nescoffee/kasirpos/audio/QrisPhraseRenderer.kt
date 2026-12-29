package com.aistudio.nescoffee.kasirpos.audio

import androidx.compose.runtime.Immutable
import com.aistudio.nescoffee.kasirpos.util.Formatters
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID
import kotlin.random.Random

@Immutable
@JsonClass(generateAdapter = true)
data class QrisPhrasePreset(
    val id: String,
    val label: String,
    val template: String,
    val isSelectedForRandom: Boolean = false,
    val isBuiltIn: Boolean = false
)

object QrisPhraseStore {
    const val DEFAULT_ID = "preset_formal"

    val BUILT_IN_PRESETS: List<QrisPhrasePreset> = listOf(
        QrisPhrasePreset(
            id = "preset_formal",
            label = "Standar Formal",
            template = "Pembayaran QRIS masuk, {nominal} rupiah",
            isSelectedForRandom = true,
            isBuiltIn = true
        ),
        QrisPhrasePreset(
            id = "preset_santai",
            label = "Santai Kedai",
            template = "Hore, QRIS {nominal} rupiah masuk ke {toko}",
            isSelectedForRandom = true,
            isBuiltIn = true
        ),
        QrisPhrasePreset(
            id = "preset_aplikasi",
            label = "Sebut Aplikasi",
            template = "Dana {nominal} rupiah diterima dari {aplikasi}",
            isSelectedForRandom = false,
            isBuiltIn = true
        ),
        QrisPhrasePreset(
            id = "preset_ringkas",
            label = "Cepat & Ringkas",
            template = "Masuk {nominal} rupiah",
            isSelectedForRandom = false,
            isBuiltIn = true
        )
    )

    private val moshi: Moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, QrisPhrasePreset::class.java)
    private val adapter = moshi.adapter<List<QrisPhrasePreset>>(listType)

    fun newId(): String = "phr_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun toJson(items: List<QrisPhrasePreset>): String =
        runCatching { adapter.toJson(items) }.getOrDefault("[]")

    fun fromJson(json: String?): List<QrisPhrasePreset> {
        if (json.isNullOrBlank()) return BUILT_IN_PRESETS
        val parsed = runCatching { adapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
        return if (parsed.isEmpty()) BUILT_IN_PRESETS else parsed
    }

    fun validateLabel(raw: String, existing: List<QrisPhrasePreset>, excludeId: String? = null): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return "Nama preset wajib diisi."
        if (clean.length > 32) return "Nama preset maksimal 32 karakter."
        if (existing.any { it.id != excludeId && it.label.trim().equals(clean, ignoreCase = true) }) {
            return "Nama preset \"$clean\" sudah digunakan."
        }
        return null
    }

    fun validateTemplate(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return "Kalimat pengumuman wajib diisi."
        if (clean.length > 160) return "Kalimat maksimal 160 karakter."
        if (!clean.contains("{nominal}", ignoreCase = false)) {
            return "Kalimat wajib menyertakan placeholder {nominal}."
        }
        return null
    }
}

object QrisPhraseRenderer {
    fun render(
        template: String,
        amount: Long,
        sourceApp: String = "QRIS",
        storeName: String = "Nescaffee Kasir"
    ): String {
        val safeNominal = Formatters.formatRupiah(amount).replace("Rp ", "").trim()
        val safeApp = sourceApp.trim().ifBlank { "QRIS" }
        val safeStore = storeName.trim().ifBlank { "kedai" }
        val base = template.trim().ifBlank { QrisPhraseStore.BUILT_IN_PRESETS.first().template }
        return base
            .replace("{nominal}", safeNominal)
            .replace("{aplikasi}", safeApp)
            .replace("{toko}", safeStore)
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    fun pickNextTemplate(
        presets: List<QrisPhrasePreset>,
        activeId: String,
        randomEnabled: Boolean,
        lastPickedId: String? = null,
        rng: Random = Random.Default
    ): QrisPhrasePreset {
        val effectiveList = presets.ifEmpty { QrisPhraseStore.BUILT_IN_PRESETS }
        if (randomEnabled) {
            val pool = effectiveList.filter { it.isSelectedForRandom }
            if (pool.size >= 2) {
                val candidates = pool.filterNot { it.id == lastPickedId }.ifEmpty { pool }
                return candidates[rng.nextInt(candidates.size)]
            } else if (pool.size == 1) {
                return pool.first()
            }
        }
        return effectiveList.firstOrNull { it.id == activeId } ?: effectiveList.first()
    }
}
