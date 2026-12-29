package com.aistudio.nescoffee.kasirpos.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeValidator
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private fun formatClockMmSs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

/**
 * Dialog perekam klip suara lokal (API 24–37 aman).
 * Menulis ke .tmp.m4a -> validasi durasi >= 500ms & ukuran > 512 byte -> optional pratinjau -> atomic rename.
 */
@Composable
fun VoiceRecorderDialog(
    visible: Boolean,
    tokenLabel: String,
    targetFile: File,
    onSaved: (File, Long) -> Unit,
    onDismiss: () -> Unit,
    onRegisterOverlay: ((Boolean) -> Unit)? = null,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    maxDurationMs: Long = 0L,
    enablePreview: Boolean = false
) {
    val context = LocalContext.current
    val tokens = LocalLiquidGlassTokens.current

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var hasRecordedDraft by remember(targetFile) { mutableStateOf(false) }
    var recordedDurationMs by remember(targetFile) { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var amplitudeNorm by remember { mutableFloatStateOf(0f) }
    var startTimeMs by remember { mutableLongStateOf(0L) }
    var statusMessage by remember(targetFile, subtitleOverride) {
        mutableStateOf(subtitleOverride ?: "Tekan Mulai Rekam lalu ucapkan \"$tokenLabel\".")
    }
    var statusIsError by remember { mutableStateOf(false) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val tmpFile = remember(targetFile) { File(targetFile.parentFile, "${targetFile.name}.tmp.m4a") }

    fun releasePreviewPlayer() {
        previewPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        previewPlayer = null
        isPreviewPlaying = false
    }

    fun releaseRecorder() {
        recorder?.let { r ->
            runCatching { r.stop() }
            runCatching { r.reset() }
            runCatching { r.release() }
        }
        recorder = null
        isRecording = false
        amplitudeNorm = 0f
    }

    fun commitDraftAndClose() {
        releasePreviewPlayer()
        releaseRecorder()
        if (!tmpFile.exists() || tmpFile.length() <= CustomChimeValidator.MIN_SIZE_BYTES) {
            statusIsError = true
            statusMessage = "File rekaman tidak ditemukan atau terlalu kecil."
            hasRecordedDraft = false
            return
        }
        if (targetFile.exists()) targetFile.delete()
        val moved = tmpFile.renameTo(targetFile)
        if (!moved) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
        hasRecordedDraft = false
        onSaved(targetFile, recordedDurationMs)
        onDismiss()
    }

    fun stopRecordingNow() {
        val duration = (System.currentTimeMillis() - startTimeMs).let { raw ->
            if (maxDurationMs > 0L) raw.coerceAtMost(maxDurationMs) else raw
        }
        val stoppedOk = runCatching {
            recorder?.stop()
            recorder?.reset()
            recorder?.release()
            recorder = null
            isRecording = false
            amplitudeNorm = 0f
        }.isSuccess
        if (!stoppedOk || duration < CustomChimeValidator.MIN_DURATION_MS || !tmpFile.exists() || tmpFile.length() <= CustomChimeValidator.MIN_SIZE_BYTES) {
            releaseRecorder()
            if (tmpFile.exists()) tmpFile.delete()
            hasRecordedDraft = false
            statusIsError = true
            statusMessage = "Rekaman terlalu pendek (minimal 0,5 detik). Coba lagi."
            return
        }
        recordedDurationMs = duration
        elapsedMs = duration
        statusIsError = false
        if (enablePreview) {
            hasRecordedDraft = true
            statusMessage = "Rekaman siap (${CustomChimeValidator.formatDurationSeconds(duration)}). Putar pratinjau sebelum menyimpan."
        } else {
            commitDraftAndClose()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        statusIsError = !granted
        statusMessage = if (granted) {
            "Izin mikrofon aktif. Tekan Mulai Rekam."
        } else {
            "Izin mikrofon ditolak. Anda tetap bisa mengimpor file audio."
        }
    }

    LaunchedEffect(isRecording, maxDurationMs) {
        while (isRecording) {
            val cur = System.currentTimeMillis() - startTimeMs
            elapsedMs = if (maxDurationMs > 0L) cur.coerceAtMost(maxDurationMs) else cur
            val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            amplitudeNorm = (amp / 18_000f).coerceIn(0f, 1f)
            if (maxDurationMs > 0L && cur >= maxDurationMs) {
                stopRecordingNow()
                break
            }
            delay(80L)
        }
    }

    DisposableEffect(visible, targetFile) {
        onDispose {
            releasePreviewPlayer()
            releaseRecorder()
            if (tmpFile.exists()) tmpFile.delete()
        }
    }

    AppDialog(
        visible = visible,
        onDismiss = {
            releasePreviewPlayer()
            releaseRecorder()
            if (tmpFile.exists()) tmpFile.delete()
            onDismiss()
        },
        title = titleOverride ?: "Rekam Klip • $tokenLabel",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = if (statusIsError) BrandColors.Danger else tokens.textSecondary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.dividerColor)
        ) {
            val progressFill = when {
                isRecording -> amplitudeNorm.coerceAtLeast(0.08f)
                hasRecordedDraft && maxDurationMs > 0L -> (recordedDurationMs.toFloat() / maxDurationMs.toFloat()).coerceIn(0.08f, 1f)
                hasRecordedDraft -> 1f
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFill)
                    .height(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        when {
                            isRecording -> BrandColors.CrimsonMain
                            hasRecordedDraft -> BrandColors.SuccessSoft
                            else -> tokens.textSecondary.copy(alpha = 0.25f)
                        }
                    )
            )
        }
        if (isRecording || hasRecordedDraft || maxDurationMs > 0L) {
            val shownMs = if (isRecording) elapsedMs else recordedDurationMs
            val durText = if (maxDurationMs > 0L) {
                "${formatClockMmSs(shownMs)} / ${formatClockMmSs(maxDurationMs)}"
            } else {
                "Durasi: ${CustomChimeValidator.formatDurationSeconds(shownMs)}"
            }
            Text(
                text = durText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isRecording) BrandColors.CrimsonMain else tokens.textSecondary
            )
        }

        if (enablePreview && hasRecordedDraft && !isRecording) {
            OutlinedButton(
                onClick = {
                    if (isPreviewPlaying) {
                        releasePreviewPlayer()
                        statusIsError = false
                        statusMessage = "Pratinjau dihentikan."
                    } else {
                        val started = runCatching {
                            releasePreviewPlayer()
                            val mp = MediaPlayer().apply {
                                setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                        .build()
                                )
                                setDataSource(tmpFile.absolutePath)
                                setOnCompletionListener {
                                    releasePreviewPlayer()
                                    statusMessage = "Pratinjau selesai. Simpan jika sudah cocok."
                                }
                                setOnErrorListener { _, _, _ ->
                                    releasePreviewPlayer()
                                    statusIsError = true
                                    statusMessage = "Gagal memutar pratinjau audio."
                                    true
                                }
                                prepare()
                                start()
                            }
                            previewPlayer = mp
                            isPreviewPlaying = true
                            statusIsError = false
                            statusMessage = "Memutar pratinjau rekaman..."
                        }
                        if (started.isFailure) {
                            releasePreviewPlayer()
                            statusIsError = true
                            statusMessage = "Pratinjau gagal: ${started.exceptionOrNull()?.message ?: "file tidak valid"}"
                        }
                    }
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isPreviewPlaying) "Hentikan Pratinjau" else "Putar Pratinjau")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        releasePreviewPlayer()
                        if (tmpFile.exists()) tmpFile.delete()
                        hasRecordedDraft = false
                        recordedDurationMs = 0L
                        elapsedMs = 0L
                        statusIsError = false
                        statusMessage = subtitleOverride ?: "Tekan Mulai Rekam untuk merekam ulang."
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rekam Ulang")
                }
                CrimsonPillButton(
                    text = "Simpan",
                    icon = Icons.Rounded.Check,
                    onClick = { commitDraftAndClose() },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        releasePreviewPlayer()
                        releaseRecorder()
                        if (tmpFile.exists()) tmpFile.delete()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Tutup")
                }
                CrimsonPillButton(
                    text = when {
                        isRecording && enablePreview -> "Hentikan"
                        isRecording -> "Hentikan & Simpan"
                        else -> "Mulai Rekam"
                    },
                    icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    onClick = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@CrimsonPillButton
                        }
                        if (!isRecording) {
                            releasePreviewPlayer()
                            val started = runCatching {
                                targetFile.parentFile?.mkdirs()
                                if (tmpFile.exists()) tmpFile.delete()
                                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    MediaRecorder(context)
                                } else {
                                    @Suppress("DEPRECATION")
                                    MediaRecorder()
                                }
                                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                mr.setAudioEncodingBitRate(64_000)
                                mr.setAudioSamplingRate(22_050)
                                mr.setOutputFile(tmpFile.absolutePath)
                                mr.prepare()
                                mr.start()
                                recorder = mr
                                startTimeMs = System.currentTimeMillis()
                                elapsedMs = 0L
                                recordedDurationMs = 0L
                                isRecording = true
                                statusIsError = false
                                statusMessage = if (maxDurationMs > 0L) {
                                    "Merekam chime lokal (maks ${maxDurationMs / 1000L} detik)..."
                                } else {
                                    "Merekam suara lokal..."
                                }
                            }
                            if (started.isFailure) {
                                releaseRecorder()
                                statusIsError = true
                                statusMessage = "Gagal mulai merekam: ${started.exceptionOrNull()?.message ?: "periksa mikrofon"}"
                            }
                        } else {
                            stopRecordingNow()
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}
