package com.aistudio.nescoffee.kasirpos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Immutable
data class ChimeVariant(
    val id: String,
    val label: String,
    val description: String,
    val frequenciesHz: List<Double>,
    val noteDurationMs: Int,
    val harmonicWeight: Double = 0.25
)

/**
 * Synthesizer chime uang masuk 100% offline (PCM 16-bit mono 22050Hz WAV).
 * Nol ketergantungan jaringan dan nol Android TextToSpeech.
 */
object QrisChimeSynthesizer {
    const val SAMPLE_RATE = 22050
    const val DEFAULT_CHIME_ID = "koin_masuk"

    val VARIANTS: List<ChimeVariant> = listOf(
        ChimeVariant(
            id = "koin_masuk",
            label = "Koin Masuk (Default)",
            description = "Dentingan koin cerah khas kasir kopi",
            frequenciesHz = listOf(1046.5, 1318.5, 1568.0, 2093.0),
            noteDurationMs = 95,
            harmonicWeight = 0.30
        ),
        ChimeVariant(
            id = "lonceng_kopi",
            label = "Lonceng Kedai",
            description = "Lonceng meja hangat dua nada",
            frequenciesHz = listOf(784.0, 1174.7),
            noteDurationMs = 210,
            harmonicWeight = 0.22
        ),
        ChimeVariant(
            id = "bell_halus",
            label = "Bell Halus",
            description = "Dentang lembut tidak mengganggu pelanggan",
            frequenciesHz = listOf(659.3, 987.8),
            noteDurationMs = 190,
            harmonicWeight = 0.14
        ),
        ChimeVariant(
            id = "kasir_klasik",
            label = "Kasir Klasik",
            description = "Gaya mesin kasir retro cepat",
            frequenciesHz = listOf(1396.9, 1760.0, 2349.3),
            noteDurationMs = 80,
            harmonicWeight = 0.36
        ),
        ChimeVariant(
            id = "nada_hangat",
            label = "Nada Hangat",
            description = "Akor mayor lembut bernuansa kayu",
            frequenciesHz = listOf(523.3, 659.3, 784.0),
            noteDurationMs = 150,
            harmonicWeight = 0.18
        ),
        ChimeVariant(
            id = "chime_kristal",
            label = "Chime Kristal",
            description = "Sparkle nada tinggi jernih",
            frequenciesHz = listOf(1568.0, 2093.0, 2637.0),
            noteDurationMs = 110,
            harmonicWeight = 0.28
        ),
        ChimeVariant(
            id = "ding_dong",
            label = "Ding Dong",
            description = "Dua ketukan jelas mudah terdengar",
            frequenciesHz = listOf(880.0, 698.5),
            noteDurationMs = 220,
            harmonicWeight = 0.20
        ),
        ChimeVariant(
            id = "pesta_kecil",
            label = "Arpeggio Ceria",
            description = "Empat nada naik penuh energi",
            frequenciesHz = listOf(587.3, 740.0, 880.0, 1174.7),
            noteDurationMs = 85,
            harmonicWeight = 0.26
        )
    )

    fun variantById(id: String): ChimeVariant =
        VARIANTS.firstOrNull { it.id == id } ?: VARIANTS.first()

    /**
     * Menghasilkan byte WAV PCM 16-bit mono valid (murni JVM, mudah diuji di unit test).
     */
    fun generateWavBytes(variantId: String): ByteArray {
        val variant = variantById(variantId)
        val samplesPerNote = (SAMPLE_RATE * variant.noteDurationMs) / 1000
        val tailSamples = (SAMPLE_RATE * 260) / 1000
        val totalSamples = samplesPerNote * variant.frequenciesHz.size + tailSamples
        val pcm = ShortArray(totalSamples)

        variant.frequenciesHz.forEachIndexed { idx, freq ->
            val start = idx * samplesPerNote
            val maxLen = totalSamples - start
            for (i in 0 until maxLen) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val attack = (i / (SAMPLE_RATE * 0.006)).coerceIn(0.0, 1.0)
                val decayRate = if (idx == variant.frequenciesHz.lastIndex) 5.2 else 9.0
                val envelope = attack * exp(-decayRate * t)
                val fund = sin(2.0 * PI * freq * t)
                val harm = sin(2.0 * PI * freq * 2.0 * t) * variant.harmonicWeight
                val sparkle = sin(2.0 * PI * freq * 3.0 * t) * (variant.harmonicWeight * 0.28)
                val mixed = ((fund + harm + sparkle) * envelope * 0.58).coerceIn(-1.0, 1.0)
                val combined = (pcm[start + i] + (mixed * Short.MAX_VALUE).toInt())
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[start + i] = combined.toShort()
            }
        }

        val dataSize = pcm.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())
        val sampleBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { sampleBuf.putShort(it) }
        out.write(sampleBuf.array())
        return out.toByteArray()
    }

    fun getOrCreateChimeFile(context: Context, variantId: String): File {
        val v = variantById(variantId)
        val dir = File(context.filesDir, "chimes").apply { mkdirs() }
        val file = File(dir, "chime_${v.id}_v1.wav")
        if (!file.exists() || file.length() <= 44L) {
            val bytes = generateWavBytes(v.id)
            val tmp = File(dir, "${file.name}.tmp")
            FileOutputStream(tmp).use { it.write(bytes) }
            if (!tmp.renameTo(file)) {
                FileOutputStream(file).use { it.write(bytes) }
                tmp.delete()
            }
        }
        return file
    }

    suspend fun playChime(
        context: Context,
        variantId: String,
        volume: Float = 0.9f,
        boostMinVolume: Boolean = false,
        minVolumePercent: Int = 80,
        customChimes: List<CustomChimeItem> = emptyList()
    ): Boolean = withContext(Dispatchers.IO) {
        maybeBoostMediaVolume(context, boostMinVolume, minVolumePercent)
        if (CustomChimeValidator.isCustomId(variantId)) {
            val customPath = CustomChimeValidator.resolveEffectiveChimePath(
                chimeVariantId = variantId,
                items = customChimes,
                fileExistsAndValid = CustomChimeStore::isFileValid
            )
            if (customPath != null) {
                val ok = playChimeFile(File(customPath), volume, timeoutMs = 15_500L)
                if (ok) return@withContext true
                android.util.Log.w("QrisChimeSynthesizer", "Custom chime gagal diputar ($variantId), fallback ke $DEFAULT_CHIME_ID.")
            } else {
                android.util.Log.w("QrisChimeSynthesizer", "Custom chime tidak ditemukan atau tidak valid ($variantId), fallback ke $DEFAULT_CHIME_ID.")
            }
            val fallbackFile = runCatching { getOrCreateChimeFile(context, DEFAULT_CHIME_ID) }.getOrNull()
                ?: return@withContext false
            return@withContext playChimeFile(fallbackFile, volume, timeoutMs = 4_000L)
        }

        val builtInFile = runCatching { getOrCreateChimeFile(context, variantId) }.getOrNull()
            ?: return@withContext false
        playChimeFile(builtInFile, volume, timeoutMs = 4_000L)
    }

    suspend fun playChimeFile(
        file: File,
        volume: Float = 0.9f,
        timeoutMs: Long = 15_500L
    ): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 44L) return@withContext false
        val result = runCatching {
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.setDataSource(file.absolutePath)
                val v = volume.coerceIn(0f, 1f)
                mp.setVolume(v, v)
                mp.prepare()
                val done = kotlinx.coroutines.CompletableDeferred<Boolean>()
                mp.setOnCompletionListener { done.complete(true) }
                mp.setOnErrorListener { _, _, _ ->
                    done.complete(false)
                    true
                }
                mp.start()
                val completed = kotlinx.coroutines.withTimeoutOrNull(timeoutMs) { done.await() }
                completed ?: true
            } finally {
                runCatching { if (mp.isPlaying) mp.stop() }
                mp.release()
            }
        }
        if (result.isFailure) {
            android.util.Log.w("QrisChimeSynthesizer", "Gagal memutar file chime ${file.name}: ${result.exceptionOrNull()?.message}")
            false
        } else {
            result.getOrDefault(false)
        }
    }

    fun maybeBoostMediaVolume(context: Context, enabled: Boolean, minPercent: Int) {
        if (!enabled) return
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((max * minPercent.coerceIn(20, 100)) / 100f).toInt().coerceIn(1, max)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (current < target) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }
        }
    }
}
