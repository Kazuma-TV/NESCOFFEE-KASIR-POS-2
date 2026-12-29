package com.aistudio.nescoffee.kasirpos.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.aistudio.nescoffee.kasirpos.data.settings.QrisTtsPersona
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID

data class TtsVoiceStatus(
    val engineReady: Boolean,
    val hasOfflineIndonesianVoice: Boolean,
    val selectedVoiceName: String,
    val message: String
)

/**
 * Mesin TTS offline opsional (terpisah dari Sound Pack lokal).
 * Memprioritaskan voice id-ID offline (!isNetworkConnectionRequired) tanpa ketergantungan internet.
 */
object LocalTtsEngine {
    private val mutex = Mutex()

    @Volatile
    private var ttsInstance: TextToSpeech? = null

    @Volatile
    private var isInitialized: Boolean = false

    private suspend fun ensureReady(context: Context): TextToSpeech? = mutex.withLock {
        ttsInstance?.let { existing ->
            if (isInitialized) return existing
        }
        val appCtx = context.applicationContext
        val ready = CompletableDeferred<Boolean>()
        val created = withContext(Dispatchers.Main) {
            runCatching {
                TextToSpeech(appCtx) { status ->
                    ready.complete(status == TextToSpeech.SUCCESS)
                }
            }.getOrNull()
        } ?: return null

        val ok = withTimeoutOrNull(4_500L) { ready.await() } == true
        if (!ok) {
            withContext(Dispatchers.Main) { runCatching { created.shutdown() } }
            return null
        }

        created.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        ttsInstance = created
        isInitialized = true
        created
    }

    private fun pickBestIndonesianVoice(tts: TextToSpeech, persona: QrisTtsPersona): Voice? {
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        val idVoices = voices.filter { v ->
            val lang = v.locale?.language.orEmpty()
            lang.equals("id", ignoreCase = true) || lang.equals("in", ignoreCase = true)
        }
        val offlineId = idVoices.filter { !it.isNetworkConnectionRequired }
        val pool = offlineId.ifEmpty { idVoices }
        if (pool.isEmpty()) return null

        // Coba cocokkan petunjuk nama suara bila engine lokal menyediakan varian
        val preferFemale = persona == QrisTtsPersona.CEWE_DEWASA ||
            persona == QrisTtsPersona.NENEK ||
            persona == QrisTtsPersona.ANAK
        val matched = pool.firstOrNull { v ->
            val n = v.name.lowercase(Locale.ROOT)
            if (preferFemale) n.contains("female") || n.contains("idc") || n.contains("idd")
            else n.contains("male") || n.contains("ida") || n.contains("idb")
        }
        return matched ?: pool.first()
    }

    suspend fun inspectStatus(context: Context): TtsVoiceStatus = withContext(Dispatchers.IO) {
        val tts = ensureReady(context) ?: return@withContext TtsVoiceStatus(
            engineReady = false,
            hasOfflineIndonesianVoice = false,
            selectedVoiceName = "",
            message = "Mesin TTS perangkat belum tersedia."
        )
        val idLocale = Locale.forLanguageTag("id-ID")
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        val offlineId = voices.filter { v ->
            val lang = v.locale?.language.orEmpty()
            (lang.equals("id", ignoreCase = true) || lang.equals("in", ignoreCase = true)) &&
                !v.isNetworkConnectionRequired
        }
        val langAvail = runCatching { tts.isLanguageAvailable(idLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val hasOffline = offlineId.isNotEmpty() || langAvail >= TextToSpeech.LANG_AVAILABLE
        val picked = offlineId.firstOrNull()
        TtsVoiceStatus(
            engineReady = true,
            hasOfflineIndonesianVoice = hasOffline,
            selectedVoiceName = picked?.name.orEmpty(),
            message = when {
                offlineId.isNotEmpty() -> "Suara offline Bahasa Indonesia siap (${offlineId.size} varian)."
                langAvail >= TextToSpeech.LANG_AVAILABLE -> "Bahasa Indonesia tersedia di TTS perangkat."
                else -> "Suara Bahasa Indonesia offline belum terpasang. Buka Pengaturan TTS HP untuk mengunduh."
            }
        )
    }

    suspend fun speakPaymentAlert(
        context: Context,
        amount: Long,
        personaId: String,
        pitch: Float,
        speed: Float,
        chimeVariantId: String,
        chimeVolume: Float,
        voiceVolume: Float,
        boostMinVolume: Boolean,
        minVolumePercent: Int,
        playChimeFirst: Boolean = true,
        customChimes: List<CustomChimeItem> = emptyList(),
        spokenTextOverride: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            var prevVolume: Int? = null
            if (boostMinVolume && am != null) {
                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                val targetVol = ((maxVol * minVolumePercent.coerceIn(10, 100)) / 100).coerceIn(1, maxVol)
                if (curVol < targetVol) {
                    prevVolume = curVol
                    runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
                }
            }
            try {
                if (playChimeFirst) {
                    QrisChimeSynthesizer.playChime(
                        context = appCtx,
                        variantId = chimeVariantId,
                        volume = chimeVolume,
                        boostMinVolume = false,
                        minVolumePercent = minVolumePercent,
                        customChimes = customChimes
                    )
                }
                val tts = ensureReady(appCtx) ?: error("Mesin TTS lokal tidak dapat dijalankan di perangkat ini.")
                val persona = QrisTtsPersona.fromId(personaId)
                val chosenVoice = pickBestIndonesianVoice(tts, persona)
                if (chosenVoice != null) {
                    tts.voice = chosenVoice
                } else {
                    val res = tts.setLanguage(Locale.forLanguageTag("id-ID"))
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        error("Data suara Bahasa Indonesia belum tersedia di TTS perangkat.")
                    }
                }
                tts.setPitch(pitch.coerceIn(0.5f, 2.0f))
                tts.setSpeechRate(speed.coerceIn(0.5f, 2.0f))

                val utteranceId = "qris_${UUID.randomUUID()}"
                val spokenText = spokenTextOverride?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Pembayaran QRIS masuk, ${Formatters.formatRupiah(amount).replace("Rp ", "")} rupiah"
                val done = CompletableDeferred<Boolean>()
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) {
                        if (id == utteranceId) done.complete(true)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId) done.complete(false)
                    }
                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId) done.complete(false)
                    }
                })

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume.coerceIn(0f, 1f))
                }
                val queued = tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (queued != TextToSpeech.SUCCESS) error("Gagal memutar suara TTS.")
                val completed = withTimeoutOrNull(10_000L) { done.await() } ?: false
                if (!completed) error("Pemutaran TTS melewati batas waktu atau terhenti.")
                chosenVoice?.name ?: "id-ID"
            } finally {
                if (prevVolume != null && am != null) {
                    runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, prevVolume, 0) }
                }
            }
        }
    }

    fun openTtsSettings(context: Context): Boolean = runCatching {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun release() {
        val instance = ttsInstance
        ttsInstance = null
        isInitialized = false
        runCatching {
            instance?.stop()
            instance?.shutdown()
        }
    }
}
