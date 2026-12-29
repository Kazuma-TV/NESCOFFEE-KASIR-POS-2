package com.aistudio.nescoffee.kasirpos.qris

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.aistudio.nescoffee.kasirpos.NescaffeeApp
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeStore
import com.aistudio.nescoffee.kasirpos.audio.LocalTtsEngine
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseRenderer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseStore
import com.aistudio.nescoffee.kasirpos.audio.VoicePackEngine
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceStore
import com.aistudio.nescoffee.kasirpos.data.settings.QrisVoiceEngineMode
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class QrisNotificationListenerService : NotificationListenerService() {
    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastDedupKey: String = ""

    @Volatile
    private var lastDedupTimeMs: Long = 0L

    @Volatile
    private var lastPhraseId: String? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        QrisListenerBinder.setServiceConnected(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
        QrisListenerBinder.setServiceConnected(false)
        QrisListenerBinder.tryRequestRebind(applicationContext, manual = false)
    }

    override fun onDestroy() {
        isConnected = false
        QrisListenerBinder.setServiceConnected(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName == packageName) return

        val extras = posted.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val fullText = if (bigText.isNotBlank()) bigText else text
        if (title.isBlank() && fullText.isBlank()) return

        serviceScope.launch {
            runCatching {
                val app = applicationContext as? NescaffeeApp ?: return@launch
                val settings = app.container.settingsRepository.getCurrent()
                if (!settings.qrisListenerEnabled) return@launch

                val parsed = QrisNotificationParser.parse(
                    packageName = posted.packageName,
                    title = title,
                    text = fullText,
                    customRegex = settings.qrisCustomRegex
                ) ?: return@launch

                val now = System.currentTimeMillis()
                val dedupKey = "${posted.packageName}:${parsed.amount}"
                if (dedupKey == lastDedupKey && (now - lastDedupTimeMs) < 5_000L) {
                    return@launch
                }
                lastDedupKey = dedupKey
                lastDedupTimeMs = now

                val summary = "${Formatters.formatRupiah(parsed.amount)} • ${parsed.sourceApp} (${Formatters.formatTime(now)})"
                QrisListenerBinder.recordPaymentReceived(summary)

                val customChimes = CustomChimeStore.fromJson(settings.qrisCustomChimesJson)
                val voiceSequence = VoiceSequenceStore.sequenceFromJson(settings.qrisVoiceSequenceJson)

                when (settings.qrisVoiceEngineMode) {
                    QrisVoiceEngineMode.SOUND_PACK -> {
                        VoicePackEngine.playPaymentAlert(
                            context = applicationContext,
                            repository = app.container.posRepository,
                            amount = parsed.amount,
                            packId = settings.qrisActivePackId,
                            chimeVariantId = settings.qrisChimeVariantId,
                            chimeVolume = settings.qrisChimeVolume,
                            voiceVolume = settings.qrisVoiceVolume,
                            boostMinVolume = settings.qrisMinVolumeBoost,
                            minVolumePercent = settings.qrisMinVolumePercent,
                            customChimes = customChimes,
                            sequence = voiceSequence
                        )
                    }
                    QrisVoiceEngineMode.ANDROID_TTS -> {
                        val presets = QrisPhraseStore.fromJson(settings.qrisPhrasePresetsJson)
                        val pickedPreset = QrisPhraseRenderer.pickNextTemplate(
                            presets = presets,
                            activeId = settings.qrisActivePhrasePresetId,
                            randomEnabled = settings.qrisPhraseRandomEnabled,
                            lastPickedId = lastPhraseId
                        )
                        lastPhraseId = pickedPreset.id
                        val spokenText = QrisPhraseRenderer.render(
                            template = pickedPreset.template,
                            amount = parsed.amount,
                            sourceApp = parsed.sourceApp,
                            storeName = settings.storeName
                        )
                        val ttsRes = LocalTtsEngine.speakPaymentAlert(
                            context = applicationContext,
                            amount = parsed.amount,
                            personaId = settings.qrisTtsPersonaId,
                            pitch = settings.qrisTtsPitch,
                            speed = settings.qrisTtsSpeed,
                            chimeVariantId = settings.qrisChimeVariantId,
                            chimeVolume = settings.qrisChimeVolume,
                            voiceVolume = settings.qrisVoiceVolume,
                            boostMinVolume = settings.qrisMinVolumeBoost,
                            minVolumePercent = settings.qrisMinVolumePercent,
                            customChimes = customChimes,
                            spokenTextOverride = spokenText
                        )
                        if (ttsRes.isFailure) {
                            VoicePackEngine.playPaymentAlert(
                                context = applicationContext,
                                repository = app.container.posRepository,
                                amount = parsed.amount,
                                packId = settings.qrisActivePackId,
                                chimeVariantId = settings.qrisChimeVariantId,
                                chimeVolume = settings.qrisChimeVolume,
                                voiceVolume = settings.qrisVoiceVolume,
                                boostMinVolume = settings.qrisMinVolumeBoost,
                                minVolumePercent = settings.qrisMinVolumePercent,
                                customChimes = customChimes,
                                sequence = voiceSequence
                            )
                        }
                    }
                }
            }
        }
    }
}
