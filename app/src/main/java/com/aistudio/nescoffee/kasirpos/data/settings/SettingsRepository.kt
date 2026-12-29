package com.aistudio.nescoffee.kasirpos.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.nescoffeeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "nescoffee_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val STORE_NAME = stringPreferencesKey("store_name")
        val STORE_ADDRESS = stringPreferencesKey("store_address")
        val STORE_PHONE = stringPreferencesKey("store_phone")
        val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
        val DEFAULT_OPENING_CASH = longPreferencesKey("default_opening_cash")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DARK_SCHEDULE_START = intPreferencesKey("dark_schedule_start")
        val DARK_SCHEDULE_END = intPreferencesKey("dark_schedule_end")
        val GLASS_BLUR_INTENSITY = floatPreferencesKey("glass_blur_intensity")
        val CARD_GLASS_BLUR_INTENSITY = floatPreferencesKey("card_glass_blur_intensity")
        val SIDEBAR_GLASS_BLUR_INTENSITY = floatPreferencesKey("sidebar_glass_blur_intensity")
        val SIDEBAR_CARD_BLUR_INTENSITY = floatPreferencesKey("sidebar_card_blur_intensity")
        val RIM_LIGHT_ENABLED = booleanPreferencesKey("rim_light_enabled")
        val GRADIENT_TEMPLATE = stringPreferencesKey("gradient_template")
        val GRADIENT_INTENSITY = floatPreferencesKey("gradient_intensity")
        val GRADIENT_DUAL_ENABLED = booleanPreferencesKey("gradient_dual_enabled")
        val GRADIENT_COLOR_LEFT_HEX = stringPreferencesKey("gradient_color_left_hex")
        val GRADIENT_COLOR_RIGHT_HEX = stringPreferencesKey("gradient_color_right_hex")
        val GRADIENT_BLEND_INTENSITY = floatPreferencesKey("gradient_blend_intensity")
        val CUSTOM_GRADIENT_TEMPLATES_JSON = stringPreferencesKey("custom_gradient_templates_json")
        val ACTIVE_CUSTOM_GRADIENT_ID = stringPreferencesKey("active_custom_gradient_id")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val CUSTOM_BG_BLURRED_PATH = stringPreferencesKey("custom_bg_blurred_path")
        val CUSTOM_BG_SCRIM = floatPreferencesKey("custom_bg_scrim")
        val CUSTOM_BG_BLUR = floatPreferencesKey("custom_bg_blur")
        val CUSTOM_BG_OPACITY = floatPreferencesKey("custom_bg_opacity")
        val CONTRAST_MODE = stringPreferencesKey("contrast_mode")
        val MOTION_LEVEL = stringPreferencesKey("motion_level")
        val EFFECT_LEVEL = stringPreferencesKey("effect_level")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KASIR_LAYOUT_MODE = stringPreferencesKey("kasir_layout_mode")
        val AUTO_DEDUCT_STOCK = booleanPreferencesKey("auto_deduct_stock")
        val ENABLE_QUICK_NOTES = booleanPreferencesKey("enable_quick_notes")
        val QUICK_NOTES_CSV = stringPreferencesKey("quick_notes_csv")
        val QRIS_STATIC_PAYLOAD = stringPreferencesKey("qris_static_payload")
        val QRIS_MERCHANT_LABEL = stringPreferencesKey("qris_merchant_label")
        val QRIS_LISTENER_ENABLED = booleanPreferencesKey("qris_listener_enabled")
        val QRIS_VOICE_ENGINE_MODE = stringPreferencesKey("qris_voice_engine_mode")
        val QRIS_TTS_PERSONA_ID = stringPreferencesKey("qris_tts_persona_id")
        val QRIS_TTS_PITCH = floatPreferencesKey("qris_tts_pitch")
        val QRIS_TTS_SPEED = floatPreferencesKey("qris_tts_speed")
        val QRIS_ACTIVE_PACK_ID = stringPreferencesKey("qris_active_pack_id")
        val QRIS_CHIME_VARIANT_ID = stringPreferencesKey("qris_chime_variant_id")
        val QRIS_CUSTOM_CHIMES_JSON = stringPreferencesKey("qris_custom_chimes_json")
        val QRIS_PHRASE_PRESETS_JSON = stringPreferencesKey("qris_phrase_presets_json")
        val QRIS_ACTIVE_PHRASE_PRESET_ID = stringPreferencesKey("qris_active_phrase_preset_id")
        val QRIS_PHRASE_RANDOM_ENABLED = booleanPreferencesKey("qris_phrase_random_enabled")
        val QRIS_CUSTOM_VOICE_TOKENS_JSON = stringPreferencesKey("qris_custom_voice_tokens_json")
        val QRIS_VOICE_SCRIPT_META_JSON = stringPreferencesKey("qris_voice_script_meta_json")
        val QRIS_VOICE_SEQUENCE_JSON = stringPreferencesKey("qris_voice_sequence_json")
        val QRIS_CHIME_VOLUME = floatPreferencesKey("qris_chime_volume")
        val QRIS_VOICE_VOLUME = floatPreferencesKey("qris_voice_volume")
        val QRIS_MIN_VOLUME_BOOST = booleanPreferencesKey("qris_min_volume_boost")
        val QRIS_MIN_VOLUME_PERCENT = intPreferencesKey("qris_min_volume_percent")
        val QRIS_KEEP_ALIVE_ENABLED = booleanPreferencesKey("qris_keep_alive_enabled")
        val QRIS_CUSTOM_REGEX = stringPreferencesKey("qris_custom_regex")
        val CLOSING_REMINDER_ENABLED = booleanPreferencesKey("closing_reminder_enabled")
        val CLOSING_REMINDER_HOUR = intPreferencesKey("closing_reminder_hour")
        val CLOSING_REMINDER_MINUTE = intPreferencesKey("closing_reminder_minute")
        val LOW_STOCK_REMINDER_ENABLED = booleanPreferencesKey("low_stock_reminder_enabled")
        val BACKUP_REMINDER_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        val PAYROLL_ROUNDING_MODE = stringPreferencesKey("payroll_rounding_mode")
        val PAYROLL_ROUNDING_STEP = longPreferencesKey("payroll_rounding_step")
        val LAST_INTEGRITY_VERSION_CODE = intPreferencesKey("last_integrity_version_code")
        val LAST_INTEGRITY_ISSUE_COUNT = intPreferencesKey("last_integrity_issue_count")
        val LAST_INTEGRITY_CHECKED_AT = longPreferencesKey("last_integrity_checked_at")
        val LAST_SEEN_CHANGELOG_VERSION_CODE = intPreferencesKey("last_seen_changelog_version_code")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val settingsFlow: Flow<AppSettings> = context.nescoffeeSettingsDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toAppSettings() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.nescoffeeSettingsDataStore.edit { prefs ->
            val next = transform(prefs.toAppSettings())
            prefs[Keys.STORE_NAME] = next.storeName
            prefs[Keys.STORE_ADDRESS] = next.storeAddress
            prefs[Keys.STORE_PHONE] = next.storePhone
            prefs[Keys.RECEIPT_FOOTER] = next.receiptFooter
            prefs[Keys.DEFAULT_OPENING_CASH] = next.defaultOpeningCash
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.DARK_SCHEDULE_START] = next.darkScheduleStartHour.coerceIn(0, 23)
            prefs[Keys.DARK_SCHEDULE_END] = next.darkScheduleEndHour.coerceIn(0, 23)
            prefs[Keys.GLASS_BLUR_INTENSITY] = next.glassBlurIntensity.coerceIn(0f, 1f)
            prefs[Keys.CARD_GLASS_BLUR_INTENSITY] = next.cardGlassBlurIntensity.coerceIn(0f, 1f)
            prefs[Keys.SIDEBAR_GLASS_BLUR_INTENSITY] = next.sidebarGlassBlurIntensity.coerceIn(0f, 1f)
            prefs[Keys.SIDEBAR_CARD_BLUR_INTENSITY] = next.sidebarCardBlurIntensity.coerceIn(0f, 1f)
            prefs[Keys.RIM_LIGHT_ENABLED] = next.rimLightEnabled
            prefs[Keys.GRADIENT_TEMPLATE] = next.gradientTemplate.name
            prefs[Keys.GRADIENT_INTENSITY] = next.gradientIntensity.coerceIn(0f, 1f)
            prefs[Keys.GRADIENT_DUAL_ENABLED] = next.gradientDualEnabled
            prefs[Keys.GRADIENT_COLOR_LEFT_HEX] = next.gradientColorLeftHex.trim().ifBlank { "#C4161C" }
            prefs[Keys.GRADIENT_COLOR_RIGHT_HEX] = next.gradientColorRightHex.trim().ifBlank { "#0284C7" }
            prefs[Keys.GRADIENT_BLEND_INTENSITY] = next.gradientBlendIntensity.coerceIn(0f, 1f)
            prefs[Keys.CUSTOM_GRADIENT_TEMPLATES_JSON] = next.customGradientTemplatesJson.ifBlank { "[]" }
            prefs[Keys.ACTIVE_CUSTOM_GRADIENT_ID] = next.activeCustomGradientId
            prefs[Keys.CUSTOM_BG_PATH] = next.customBgPath
            prefs[Keys.CUSTOM_BG_BLURRED_PATH] = next.customBgBlurredPath
            prefs[Keys.CUSTOM_BG_SCRIM] = next.customBgScrim.coerceIn(0f, 0.85f)
            prefs[Keys.CUSTOM_BG_BLUR] = next.customBgBlur.coerceIn(0f, 1f)
            prefs[Keys.CUSTOM_BG_OPACITY] = next.customBgOpacity.coerceIn(0f, 1f)
            prefs[Keys.CONTRAST_MODE] = next.contrastMode.name
            prefs[Keys.MOTION_LEVEL] = next.motionLevel.name
            prefs[Keys.EFFECT_LEVEL] = next.effectLevel.name
            prefs[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
            prefs[Keys.KASIR_LAYOUT_MODE] = next.kasirLayoutMode.name
            prefs[Keys.AUTO_DEDUCT_STOCK] = next.autoDeductStock
            prefs[Keys.ENABLE_QUICK_NOTES] = next.enableQuickNotes
            prefs[Keys.QUICK_NOTES_CSV] = next.quickNotesCsv
            prefs[Keys.QRIS_STATIC_PAYLOAD] = next.qrisStaticPayload
            prefs[Keys.QRIS_MERCHANT_LABEL] = next.qrisMerchantLabel
            prefs[Keys.QRIS_LISTENER_ENABLED] = next.qrisListenerEnabled
            prefs[Keys.QRIS_VOICE_ENGINE_MODE] = next.qrisVoiceEngineMode.name
            prefs[Keys.QRIS_TTS_PERSONA_ID] = next.qrisTtsPersonaId
            prefs[Keys.QRIS_TTS_PITCH] = next.qrisTtsPitch.coerceIn(0.5f, 1.8f)
            prefs[Keys.QRIS_TTS_SPEED] = next.qrisTtsSpeed.coerceIn(0.6f, 1.6f)
            prefs[Keys.QRIS_ACTIVE_PACK_ID] = next.qrisActivePackId
            prefs[Keys.QRIS_CHIME_VARIANT_ID] = next.qrisChimeVariantId
            prefs[Keys.QRIS_CUSTOM_CHIMES_JSON] = next.qrisCustomChimesJson.ifBlank { "[]" }
            prefs[Keys.QRIS_PHRASE_PRESETS_JSON] = next.qrisPhrasePresetsJson.ifBlank { "[]" }
            prefs[Keys.QRIS_ACTIVE_PHRASE_PRESET_ID] = next.qrisActivePhrasePresetId
            prefs[Keys.QRIS_PHRASE_RANDOM_ENABLED] = next.qrisPhraseRandomEnabled
            prefs[Keys.QRIS_CUSTOM_VOICE_TOKENS_JSON] = next.qrisCustomVoiceTokensJson.ifBlank { "[]" }
            prefs[Keys.QRIS_VOICE_SCRIPT_META_JSON] = next.qrisVoiceScriptMetaJson.ifBlank { "{}" }
            prefs[Keys.QRIS_VOICE_SEQUENCE_JSON] = next.qrisVoiceSequenceJson.ifBlank { "[]" }
            prefs[Keys.QRIS_CHIME_VOLUME] = next.qrisChimeVolume.coerceIn(0f, 1f)
            prefs[Keys.QRIS_VOICE_VOLUME] = next.qrisVoiceVolume.coerceIn(0f, 1f)
            prefs[Keys.QRIS_MIN_VOLUME_BOOST] = next.qrisMinVolumeBoost
            prefs[Keys.QRIS_MIN_VOLUME_PERCENT] = next.qrisMinVolumePercent.coerceIn(20, 100)
            prefs[Keys.QRIS_KEEP_ALIVE_ENABLED] = next.qrisKeepAliveEnabled
            prefs[Keys.QRIS_CUSTOM_REGEX] = next.qrisCustomRegex
            prefs[Keys.CLOSING_REMINDER_ENABLED] = next.closingReminderEnabled
            prefs[Keys.CLOSING_REMINDER_HOUR] = next.closingReminderHour.coerceIn(0, 23)
            prefs[Keys.CLOSING_REMINDER_MINUTE] = next.closingReminderMinute.coerceIn(0, 59)
            prefs[Keys.LOW_STOCK_REMINDER_ENABLED] = next.lowStockReminderEnabled
            prefs[Keys.BACKUP_REMINDER_ENABLED] = next.backupReminderEnabled
            prefs[Keys.PAYROLL_ROUNDING_MODE] = next.payrollRoundingMode.ifBlank { "KE_ATAS" }
            prefs[Keys.PAYROLL_ROUNDING_STEP] = next.payrollRoundingStep.coerceAtLeast(0L)
            prefs[Keys.LAST_INTEGRITY_VERSION_CODE] = next.lastIntegrityVersionCode
            prefs[Keys.LAST_INTEGRITY_ISSUE_COUNT] = next.lastIntegrityIssueCount
            prefs[Keys.LAST_INTEGRITY_CHECKED_AT] = next.lastIntegrityCheckedAt
            prefs[Keys.LAST_SEEN_CHANGELOG_VERSION_CODE] = next.lastSeenChangelogVersionCode
            prefs[Keys.LAST_BACKUP_AT] = next.lastBackupAt
        }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val d = AppSettings()
        val resolvedBlur = GlassBlurMigrationPolicy.resolve(
            rawPillBlur = this[Keys.GLASS_BLUR_INTENSITY],
            rawCardBlur = this[Keys.CARD_GLASS_BLUR_INTENSITY],
            rawSidebarBackdropBlur = this[Keys.SIDEBAR_GLASS_BLUR_INTENSITY],
            rawSidebarCardBlur = this[Keys.SIDEBAR_CARD_BLUR_INTENSITY],
            defaultValue = d.glassBlurIntensity
        )
        return AppSettings(
            storeName = this[Keys.STORE_NAME] ?: d.storeName,
            storeAddress = this[Keys.STORE_ADDRESS] ?: d.storeAddress,
            storePhone = this[Keys.STORE_PHONE] ?: d.storePhone,
            receiptFooter = this[Keys.RECEIPT_FOOTER] ?: d.receiptFooter,
            defaultOpeningCash = this[Keys.DEFAULT_OPENING_CASH] ?: d.defaultOpeningCash,
            themeMode = parseEnum(this[Keys.THEME_MODE], d.themeMode),
            darkScheduleStartHour = this[Keys.DARK_SCHEDULE_START] ?: d.darkScheduleStartHour,
            darkScheduleEndHour = this[Keys.DARK_SCHEDULE_END] ?: d.darkScheduleEndHour,
            glassBlurIntensity = resolvedBlur.pillBlur,
            cardGlassBlurIntensity = resolvedBlur.cardBlur,
            sidebarGlassBlurIntensity = resolvedBlur.sidebarBackdropBlur,
            sidebarCardBlurIntensity = resolvedBlur.sidebarCardBlur,
            rimLightEnabled = this[Keys.RIM_LIGHT_ENABLED] ?: d.rimLightEnabled,
            gradientTemplate = parseEnum(this[Keys.GRADIENT_TEMPLATE], d.gradientTemplate),
            gradientIntensity = (this[Keys.GRADIENT_INTENSITY] ?: d.gradientIntensity).coerceIn(0f, 1f),
            gradientDualEnabled = this[Keys.GRADIENT_DUAL_ENABLED] ?: d.gradientDualEnabled,
            gradientColorLeftHex = this[Keys.GRADIENT_COLOR_LEFT_HEX] ?: d.gradientColorLeftHex,
            gradientColorRightHex = this[Keys.GRADIENT_COLOR_RIGHT_HEX] ?: d.gradientColorRightHex,
            gradientBlendIntensity = (this[Keys.GRADIENT_BLEND_INTENSITY] ?: d.gradientBlendIntensity).coerceIn(0f, 1f),
            customGradientTemplatesJson = this[Keys.CUSTOM_GRADIENT_TEMPLATES_JSON] ?: d.customGradientTemplatesJson,
            activeCustomGradientId = this[Keys.ACTIVE_CUSTOM_GRADIENT_ID] ?: d.activeCustomGradientId,
            customBgPath = this[Keys.CUSTOM_BG_PATH] ?: d.customBgPath,
            customBgBlurredPath = this[Keys.CUSTOM_BG_BLURRED_PATH] ?: d.customBgBlurredPath,
            customBgScrim = (this[Keys.CUSTOM_BG_SCRIM] ?: d.customBgScrim).coerceIn(0f, 0.85f),
            customBgBlur = (this[Keys.CUSTOM_BG_BLUR] ?: d.customBgBlur).coerceIn(0f, 1f),
            customBgOpacity = (this[Keys.CUSTOM_BG_OPACITY] ?: d.customBgOpacity).coerceIn(0f, 1f),
            contrastMode = parseEnum(this[Keys.CONTRAST_MODE], d.contrastMode),
            motionLevel = parseEnum(this[Keys.MOTION_LEVEL], d.motionLevel),
            effectLevel = parseEnum(this[Keys.EFFECT_LEVEL], d.effectLevel),
            hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: d.hapticsEnabled,
            kasirLayoutMode = parseEnum(this[Keys.KASIR_LAYOUT_MODE], d.kasirLayoutMode),
            autoDeductStock = this[Keys.AUTO_DEDUCT_STOCK] ?: d.autoDeductStock,
            enableQuickNotes = this[Keys.ENABLE_QUICK_NOTES] ?: d.enableQuickNotes,
            quickNotesCsv = this[Keys.QUICK_NOTES_CSV] ?: d.quickNotesCsv,
            qrisStaticPayload = this[Keys.QRIS_STATIC_PAYLOAD] ?: d.qrisStaticPayload,
            qrisMerchantLabel = this[Keys.QRIS_MERCHANT_LABEL] ?: d.qrisMerchantLabel,
            qrisListenerEnabled = this[Keys.QRIS_LISTENER_ENABLED] ?: d.qrisListenerEnabled,
            qrisVoiceEngineMode = parseEnum(this[Keys.QRIS_VOICE_ENGINE_MODE], d.qrisVoiceEngineMode),
            qrisTtsPersonaId = this[Keys.QRIS_TTS_PERSONA_ID] ?: d.qrisTtsPersonaId,
            qrisTtsPitch = (this[Keys.QRIS_TTS_PITCH] ?: d.qrisTtsPitch).coerceIn(0.5f, 1.8f),
            qrisTtsSpeed = (this[Keys.QRIS_TTS_SPEED] ?: d.qrisTtsSpeed).coerceIn(0.6f, 1.6f),
            qrisActivePackId = this[Keys.QRIS_ACTIVE_PACK_ID] ?: d.qrisActivePackId,
            qrisChimeVariantId = this[Keys.QRIS_CHIME_VARIANT_ID] ?: d.qrisChimeVariantId,
            qrisCustomChimesJson = this[Keys.QRIS_CUSTOM_CHIMES_JSON] ?: d.qrisCustomChimesJson,
            qrisPhrasePresetsJson = this[Keys.QRIS_PHRASE_PRESETS_JSON] ?: d.qrisPhrasePresetsJson,
            qrisActivePhrasePresetId = this[Keys.QRIS_ACTIVE_PHRASE_PRESET_ID] ?: d.qrisActivePhrasePresetId,
            qrisPhraseRandomEnabled = this[Keys.QRIS_PHRASE_RANDOM_ENABLED] ?: d.qrisPhraseRandomEnabled,
            qrisCustomVoiceTokensJson = this[Keys.QRIS_CUSTOM_VOICE_TOKENS_JSON] ?: d.qrisCustomVoiceTokensJson,
            qrisVoiceScriptMetaJson = this[Keys.QRIS_VOICE_SCRIPT_META_JSON] ?: d.qrisVoiceScriptMetaJson,
            qrisVoiceSequenceJson = this[Keys.QRIS_VOICE_SEQUENCE_JSON] ?: d.qrisVoiceSequenceJson,
            qrisChimeVolume = (this[Keys.QRIS_CHIME_VOLUME] ?: d.qrisChimeVolume).coerceIn(0f, 1f),
            qrisVoiceVolume = (this[Keys.QRIS_VOICE_VOLUME] ?: d.qrisVoiceVolume).coerceIn(0f, 1f),
            qrisMinVolumeBoost = this[Keys.QRIS_MIN_VOLUME_BOOST] ?: d.qrisMinVolumeBoost,
            qrisMinVolumePercent = (this[Keys.QRIS_MIN_VOLUME_PERCENT] ?: d.qrisMinVolumePercent).coerceIn(20, 100),
            qrisKeepAliveEnabled = this[Keys.QRIS_KEEP_ALIVE_ENABLED] ?: d.qrisKeepAliveEnabled,
            qrisCustomRegex = this[Keys.QRIS_CUSTOM_REGEX] ?: d.qrisCustomRegex,
            closingReminderEnabled = this[Keys.CLOSING_REMINDER_ENABLED] ?: d.closingReminderEnabled,
            closingReminderHour = this[Keys.CLOSING_REMINDER_HOUR] ?: d.closingReminderHour,
            closingReminderMinute = this[Keys.CLOSING_REMINDER_MINUTE] ?: d.closingReminderMinute,
            lowStockReminderEnabled = this[Keys.LOW_STOCK_REMINDER_ENABLED] ?: d.lowStockReminderEnabled,
            backupReminderEnabled = this[Keys.BACKUP_REMINDER_ENABLED] ?: d.backupReminderEnabled,
            payrollRoundingMode = this[Keys.PAYROLL_ROUNDING_MODE]?.ifBlank { d.payrollRoundingMode } ?: d.payrollRoundingMode,
            payrollRoundingStep = (this[Keys.PAYROLL_ROUNDING_STEP] ?: d.payrollRoundingStep).coerceAtLeast(0L),
            lastIntegrityVersionCode = this[Keys.LAST_INTEGRITY_VERSION_CODE] ?: d.lastIntegrityVersionCode,
            lastIntegrityIssueCount = this[Keys.LAST_INTEGRITY_ISSUE_COUNT] ?: d.lastIntegrityIssueCount,
            lastIntegrityCheckedAt = this[Keys.LAST_INTEGRITY_CHECKED_AT] ?: d.lastIntegrityCheckedAt,
            lastSeenChangelogVersionCode = this[Keys.LAST_SEEN_CHANGELOG_VERSION_CODE] ?: d.lastSeenChangelogVersionCode,
            lastBackupAt = this[Keys.LAST_BACKUP_AT] ?: d.lastBackupAt
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
