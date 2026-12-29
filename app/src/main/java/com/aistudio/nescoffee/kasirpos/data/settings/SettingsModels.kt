package com.aistudio.nescoffee.kasirpos.data.settings

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID

enum class ThemeMode(val label: String) {
    TERANG("Terang"), GELAP("Gelap"), IKUTI_SISTEM("Ikuti Sistem"), JADWAL("Jadwal")
}
enum class BackgroundGradientTemplate(val label: String) {
    POLOS("Polos"),
    CRIMSON("Crimson"),
    ESPRESSO("Espresso"),
    OCEAN("Ocean"),
    MATCHA("Matcha"),
    AURORA("Aurora"),
    AMBER("Amber"),
    VIOLET("Violet"),
    TERRACOTTA("Terracotta"),
    ROSE("Rose"),
    TEAL("Teal"),
    MIDNIGHT("Midnight")
}
enum class ContrastMode(val label: String) {
    MATI("Normal"), HIDUP("Mode Terik"), OTOMATIS("Otomatis")
}
enum class MotionLevel(val label: String) {
    PENUH("Penuh"), HEMAT("Hemat"), MATI("Mati"), IKUTI_SISTEM("Ikuti Sistem")
}
enum class EffectLevel(val label: String) {
    PENUH("Penuh"), HEMAT("Hemat")
}
enum class KasirLayoutMode(val label: String) {
    GRID_2("Kisi 2 Kolom"), GRID_3("Kisi 3 Kolom"), LIST("Daftar")
}
enum class QrisVoiceEngineMode(val label: String) {
    SOUND_PACK("Sound Pack Lokal"),
    ANDROID_TTS("TTS Lokal HP")
}
enum class QrisTtsPersona(
    val id: String,
    val label: String,
    val description: String,
    val defaultPitch: Float,
    val defaultSpeed: Float
) {
    COWO_DEWASA("COWO_DEWASA", "Pria Dewasa", "Tegas & tenang", 0.78f, 0.95f),
    CEWE_DEWASA("CEWE_DEWASA", "Wanita Dewasa", "Ramah & jelas", 1.08f, 1.00f),
    ANAK("ANAK", "Ceria / Muda", "Nada tinggi & lincah", 1.45f, 1.08f),
    KAKEK("KAKEK", "Kakek", "Berat & santai", 0.62f, 0.80f),
    NENEK("NENEK", "Nenek", "Hangat & pelan", 0.88f, 0.78f);

    companion object {
        fun fromId(id: String?): QrisTtsPersona =
            entries.firstOrNull { it.id == id } ?: CEWE_DEWASA
    }
}

@Immutable
data class AppSettings(
    val storeName: String = "Nescaffee Kasir",
    val storeAddress: String = "",
    val storePhone: String = "",
    val receiptFooter: String = "Terima kasih telah memesan di Nescaffee Kasir.",
    val defaultOpeningCash: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.GELAP,
    val darkScheduleStartHour: Int = 18,
    val darkScheduleEndHour: Int = 6,
    val glassBlurIntensity: Float = 0.65f,
    val cardGlassBlurIntensity: Float = 0.65f,
    val sidebarGlassBlurIntensity: Float = 0.65f,
    val sidebarCardBlurIntensity: Float = 0.65f,
    val rimLightEnabled: Boolean = true,
    val gradientTemplate: BackgroundGradientTemplate = BackgroundGradientTemplate.CRIMSON,
    val gradientIntensity: Float = 0.72f,
    val gradientDualEnabled: Boolean = false,
    val gradientColorLeftHex: String = "#C4161C",
    val gradientColorRightHex: String = "#0284C7",
    val gradientBlendIntensity: Float = 0.50f,
    val customGradientTemplatesJson: String = "[]",
    val activeCustomGradientId: String = "",
    val customBgPath: String = "",
    val customBgBlurredPath: String = "",
    val customBgScrim: Float = 0.42f,
    val customBgBlur: Float = 0.35f,
    val customBgOpacity: Float = 1f,
    val contrastMode: ContrastMode = ContrastMode.MATI,
    val motionLevel: MotionLevel = MotionLevel.PENUH,
    val effectLevel: EffectLevel = EffectLevel.PENUH,
    val hapticsEnabled: Boolean = true,
    val kasirLayoutMode: KasirLayoutMode = KasirLayoutMode.GRID_2,
    val autoDeductStock: Boolean = true,
    val enableQuickNotes: Boolean = true,
    val quickNotesCsv: String = "Es sedikit,Manis normal,Less sugar,Gula aren ekstra,Panas",
    val qrisStaticPayload: String = "",
    val qrisMerchantLabel: String = "",
    val qrisListenerEnabled: Boolean = false,
    val qrisVoiceEngineMode: QrisVoiceEngineMode = QrisVoiceEngineMode.SOUND_PACK,
    val qrisTtsPersonaId: String = QrisTtsPersona.CEWE_DEWASA.id,
    val qrisTtsPitch: Float = QrisTtsPersona.CEWE_DEWASA.defaultPitch,
    val qrisTtsSpeed: Float = QrisTtsPersona.CEWE_DEWASA.defaultSpeed,
    val qrisActivePackId: String = "pack_kasir_ramah",
    val qrisChimeVariantId: String = "koin_masuk",
    val qrisCustomChimesJson: String = "[]",
    val qrisPhrasePresetsJson: String = "[]",
    val qrisActivePhrasePresetId: String = "",
    val qrisPhraseRandomEnabled: Boolean = false,
    val qrisCustomVoiceTokensJson: String = "[]",
    val qrisVoiceScriptMetaJson: String = "{}",
    val qrisVoiceSequenceJson: String = "[]",
    val qrisChimeVolume: Float = 0.90f,
    val qrisVoiceVolume: Float = 1.00f,
    val qrisMinVolumeBoost: Boolean = false,
    val qrisMinVolumePercent: Int = 80,
    val qrisKeepAliveEnabled: Boolean = false,
    val qrisCustomRegex: String = "",
    val closingReminderEnabled: Boolean = false,
    val closingReminderHour: Int = 22,
    val closingReminderMinute: Int = 0,
    val lowStockReminderEnabled: Boolean = true,
    val backupReminderEnabled: Boolean = false,
    val payrollRoundingMode: String = "KE_ATAS",
    val payrollRoundingStep: Long = 1000L,
    val lastIntegrityVersionCode: Int = 0,
    val lastIntegrityIssueCount: Int = 0,
    val lastIntegrityCheckedAt: Long = 0L,
    val lastSeenChangelogVersionCode: Int = 0,
    val lastBackupAt: Long = 0L
)

@Immutable
@JsonClass(generateAdapter = true)
data class CustomGradientTemplate(
    val id: String,
    val name: String,
    val isDualColor: Boolean,
    val colorLeftHex: String,
    val colorRightHex: String,
    val blendIntensity: Float = 0.50f,
    val intensity: Float = 0.72f,
    val createdAt: Long = 0L
)

object CustomGradientTemplateStore {
    private val moshi: Moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, CustomGradientTemplate::class.java)
    private val adapter = moshi.adapter<List<CustomGradientTemplate>>(listType)

    fun newId(): String = "grad_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun normalizeHex(raw: String, fallback: String = "#C4161C"): String {
        val clean = raw.trim().removePrefix("#").uppercase()
        return if (clean.matches(Regex("^[0-9A-F]{6}$"))) "#$clean" else fallback
    }

    fun toJson(items: List<CustomGradientTemplate>): String =
        runCatching { adapter.toJson(items) }.getOrDefault("[]")

    fun fromJson(json: String?): List<CustomGradientTemplate> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { adapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    fun validateName(
        rawName: String,
        existing: List<CustomGradientTemplate>,
        excludeId: String? = null
    ): String? {
        val clean = rawName.trim()
        if (clean.isEmpty()) return "Nama template wajib diisi."
        if (clean.length > 28) return "Nama template maksimal 28 karakter."
        val duplicate = existing.any {
            it.id != excludeId && it.name.trim().equals(clean, ignoreCase = true)
        }
        if (duplicate) return "Nama template \"$clean\" sudah ada."
        return null
    }
}

/**
 * Resolusi migrasi aman 4 slider blur independen (DataStore 66 -> 68 key):
 * - card_glass_blur_intensity fallback ke glass_blur_intensity saat belum tersimpan.
 * - sidebar_card_blur_intensity fallback ke sidebar_glass_blur_intensity saat belum tersimpan.
 */
object GlassBlurMigrationPolicy {
    data class FourBlurValues(
        val pillBlur: Float,
        val cardBlur: Float,
        val sidebarBackdropBlur: Float,
        val sidebarCardBlur: Float
    )

    fun resolve(
        rawPillBlur: Float?,
        rawCardBlur: Float?,
        rawSidebarBackdropBlur: Float?,
        rawSidebarCardBlur: Float?,
        defaultValue: Float = 0.65f
    ): FourBlurValues {
        val pill = (rawPillBlur ?: defaultValue).coerceIn(0f, 1f)
        val card = (rawCardBlur ?: pill).coerceIn(0f, 1f)
        val sidebarBackdrop = (rawSidebarBackdropBlur ?: defaultValue).coerceIn(0f, 1f)
        val sidebarCard = (rawSidebarCardBlur ?: sidebarBackdrop).coerceIn(0f, 1f)
        return FourBlurValues(
            pillBlur = pill,
            cardBlur = card,
            sidebarBackdropBlur = sidebarBackdrop,
            sidebarCardBlur = sidebarCard
        )
    }
}
