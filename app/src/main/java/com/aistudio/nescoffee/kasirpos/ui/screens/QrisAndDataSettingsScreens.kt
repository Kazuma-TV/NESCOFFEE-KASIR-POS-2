package com.aistudio.nescoffee.kasirpos.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.UploadFile
import com.aistudio.nescoffee.kasirpos.BuildConfig
import com.aistudio.nescoffee.kasirpos.audio.BulkMatchStatus
import com.aistudio.nescoffee.kasirpos.audio.BulkVoiceCandidate
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeItem
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeStore
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeValidator
import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.LocalTtsEngine
import com.aistudio.nescoffee.kasirpos.audio.QrisChimeSynthesizer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseRenderer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseStore
import com.aistudio.nescoffee.kasirpos.audio.TtsVoiceStatus
import com.aistudio.nescoffee.kasirpos.audio.VoiceClipAutoMatcher
import com.aistudio.nescoffee.kasirpos.audio.VoicePackAssembler
import com.aistudio.nescoffee.kasirpos.audio.VoicePackEngine
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptGenerator
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceStore
import com.aistudio.nescoffee.kasirpos.data.backup.CloudBackupStatus
import com.aistudio.nescoffee.kasirpos.data.backup.DataIntegrityChecker
import com.aistudio.nescoffee.kasirpos.data.backup.FirebaseCloudBackupManager
import com.aistudio.nescoffee.kasirpos.data.backup.IntegrityIssue
import com.aistudio.nescoffee.kasirpos.data.backup.LocalBackupManager
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.QrisTtsPersona
import com.aistudio.nescoffee.kasirpos.data.settings.QrisVoiceEngineMode
import com.aistudio.nescoffee.kasirpos.data.settings.SettingsRepository
import com.aistudio.nescoffee.kasirpos.qris.QrisKeepAliveService
import com.aistudio.nescoffee.kasirpos.qris.QrisListenerBinder
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.FieldErrorText
import com.aistudio.nescoffee.kasirpos.ui.components.QrisPhraseSection
import com.aistudio.nescoffee.kasirpos.ui.components.RequiredLabel
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.components.VoiceBulkImportSheet
import com.aistudio.nescoffee.kasirpos.ui.components.VoiceRecorderDialog
import com.aistudio.nescoffee.kasirpos.ui.components.VoiceScriptGeneratorSheet
import com.aistudio.nescoffee.kasirpos.ui.components.VoiceSequenceEditorSheet
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Layar Suara & Notifikasi QRIS:
 * - Sound Pack lokal + chime PCM WAV offline tetap dipertahankan penuh.
 * - Android TextToSpeech offline ditambahkan sebagai mode opsional terpisah.
 * - 3 status terpisah & jujur (refresh tiap ON_RESUME + auto/manual requestRebind aman).
 */
@Composable
fun SuaraQrisSettingsScreen(
    settings: AppSettings,
    repository: PosRepository,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalLiquidGlassTokens.current
    val scope = rememberCoroutineScope()

    val listenerStatus by QrisListenerBinder.status.collectAsStateWithLifecycle()
    val voicePacks by repository.voicePacks.collectAsStateWithLifecycle(initialValue = VoicePackEngine.BUILT_IN_PACKS)
    val clips by repository.observeClipsForPack(settings.qrisActivePackId).collectAsStateWithLifecycle(initialValue = emptyList())
    val clipsByKey = remember(clips) { clips.associateBy { it.tokenKey } }
    val customChimes = remember(settings.qrisCustomChimesJson) {
        CustomChimeStore.fromJson(settings.qrisCustomChimesJson)
    }

    var chimeVol by remember(settings.qrisChimeVolume) { mutableFloatStateOf(settings.qrisChimeVolume) }
    var voiceVol by remember(settings.qrisVoiceVolume) { mutableFloatStateOf(settings.qrisVoiceVolume) }
    var ttsPitch by remember(settings.qrisTtsPitch) { mutableFloatStateOf(settings.qrisTtsPitch) }
    var ttsSpeed by remember(settings.qrisTtsSpeed) { mutableFloatStateOf(settings.qrisTtsSpeed) }
    var ttsStatus by remember { mutableStateOf<TtsVoiceStatus?>(null) }
    var customRegex by remember(settings.qrisCustomRegex) { mutableStateOf(settings.qrisCustomRegex) }
    var notice by remember { mutableStateOf("") }
    var noticeIsError by remember { mutableStateOf(false) }
    var recordingToken by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingImportToken by remember { mutableStateOf<String?>(null) }

    // State manajemen Chime Kustom
    var showAddChimeChoices by remember { mutableStateOf(false) }
    var pendingCustomRecordId by remember { mutableStateOf<String?>(null) }
    var pendingCustomNameDraft by remember { mutableStateOf<Triple<String, File, Pair<Long, String>>?>(null) }
    var customNameInput by remember { mutableStateOf("") }
    var renamingChime by remember { mutableStateOf<CustomChimeItem?>(null) }
    var deletingChime by remember { mutableStateOf<CustomChimeItem?>(null) }

    val customTokens = remember(settings.qrisCustomVoiceTokensJson) {
        VoiceSequenceStore.customTokensFromJson(settings.qrisCustomVoiceTokensJson)
    }
    val voiceSequence = remember(settings.qrisVoiceSequenceJson) {
        VoiceSequenceStore.sequenceFromJson(settings.qrisVoiceSequenceJson)
    }
    val voiceScriptMeta = remember(settings.qrisVoiceScriptMetaJson) {
        VoiceScriptGenerator.metaFromJson(settings.qrisVoiceScriptMetaJson)
    }

    // State v2.0.6: Puzzle Urutan, Generator Naskah, Bulk Importer & Custom Token
    var showSequenceEditor by remember { mutableStateOf(false) }
    var showScriptGenerator by remember { mutableStateOf(false) }
    var bulkCandidates by remember { mutableStateOf<List<BulkVoiceCandidate>?>(null) }
    var showAddCustomTokenDialog by remember { mutableStateOf(false) }

    val audioImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val tokenKey = pendingImportToken
        pendingImportToken = null
        if (uri != null && tokenKey != null) {
            scope.launch {
                val res = VoicePackEngine.importClipFromUri(context, repository, settings.qrisActivePackId, tokenKey, uri)
                noticeIsError = res.isFailure
                notice = if (res.isSuccess) "Klip '$tokenKey' berhasil diimpor." else "Gagal impor: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    val bulkAudioImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val candidateKeys = VoicePackAssembler.STANDARD_TOKEN_KEYS + customTokens.map { it.tokenKey }
                val tmpDir = File(context.cacheDir, "voice_tmp").apply { mkdirs() }
                val parsed = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        readAndValidateBulkCandidate(context, uri, tmpDir, candidateKeys)
                    }
                }
                bulkCandidates = VoiceClipAutoMatcher.resolveConflictStatuses(parsed)
            }
        }
    }

    val customChimeImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = CustomChimeStore.importFromUri(context, uri)
                res.onSuccess { draft ->
                    customNameInput = draft.suggestedName
                    pendingCustomNameDraft = Triple(
                        draft.id,
                        draft.file,
                        draft.durationMs to CustomChimeValidator.SOURCE_IMPORTED
                    )
                    noticeIsError = false
                    notice = "File audio lolos validasi (${CustomChimeValidator.formatDurationSeconds(draft.durationMs)}). Beri nama chime."
                }.onFailure { err ->
                    noticeIsError = true
                    notice = "Impor chime gagal: ${err.message ?: "format tidak didukung"}"
                }
            }
        }
    }

    LaunchedEffect(settings.qrisListenerEnabled) {
        VoicePackEngine.ensureBuiltInPacks(repository)
        QrisListenerBinder.refresh(context, settings.qrisListenerEnabled, autoRebind = true)
    }

    LaunchedEffect(settings.qrisVoiceEngineMode) {
        if (settings.qrisVoiceEngineMode == QrisVoiceEngineMode.ANDROID_TTS) {
            ttsStatus = LocalTtsEngine.inspectStatus(context)
        }
    }

    DisposableEffect(lifecycleOwner, settings.qrisListenerEnabled, settings.qrisVoiceEngineMode) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                QrisListenerBinder.refresh(context, settings.qrisListenerEnabled, autoRebind = true)
                if (settings.qrisVoiceEngineMode == QrisVoiceEngineMode.ANDROID_TTS) {
                    scope.launch { ttsStatus = LocalTtsEngine.inspectStatus(context) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3 STATUS TERPISAH SECARA JUJUR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Status Pendengar Notifikasi QRIS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            HonestStatusRow("1. Izin Akses Notifikasi", listenerStatus.permissionGranted, if (listenerStatus.permissionGranted) "Diberikan" else "Belum Diberikan")
            HonestStatusRow("2. Layanan Pendengar", listenerStatus.serviceConnected, if (listenerStatus.serviceConnected) "Terhubung" else "Belum Terhubung")
            HonestStatusRow("3. Fitur Pengumuman", listenerStatus.featureEnabled, if (listenerStatus.featureEnabled) "Aktif" else "Dimatikan")
            if (listenerStatus.lastReceivedSummary.isNotBlank()) {
                HorizontalDivider(color = tokens.dividerColor)
                Text("Terakhir masuk: ${listenerStatus.lastReceivedSummary}", style = MaterialTheme.typography.labelSmall, color = BrandColors.SuccessSoft)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { QrisListenerBinder.openNotificationAccessSettings(context) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Buka Izin") }
                OutlinedButton(
                    onClick = {
                        val requested = QrisListenerBinder.tryRequestRebind(context, manual = true)
                        QrisListenerBinder.refresh(context, settings.qrisListenerEnabled, autoRebind = false)
                        noticeIsError = false
                        notice = if (requested) "Permintaan sambung ulang dikirim." else "Status diperbarui."
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sambung Ulang")
                }
            }
        }

        SwitchSettingRow(
            title = "Aktifkan Suara QRIS Otomatis",
            subtitle = "Membaca notifikasi pembayaran dengan mode suara pilihan",
            checked = settings.qrisListenerEnabled
        ) { on ->
            onUpdate { it.copy(qrisListenerEnabled = on) }
            QrisListenerBinder.refresh(context, on, autoRebind = on)
            if (!on) QrisKeepAliveService.stopSafely(context)
        }

        SwitchSettingRow(
            title = "Layanan Siaga (Keep-Alive)",
            subtitle = "Notifikasi halus agar pendengar jarang dimatikan sistem",
            checked = settings.qrisKeepAliveEnabled
        ) { on ->
            onUpdate { it.copy(qrisKeepAliveEnabled = on) }
            if (on && settings.qrisListenerEnabled) {
                QrisKeepAliveService.startSafely(context)
            } else {
                QrisKeepAliveService.stopSafely(context)
            }
        }

        SectionLabel("Mesin Suara Pengumuman")
        SlidingPillRow(
            items = QrisVoiceEngineMode.entries,
            selectedItem = settings.qrisVoiceEngineMode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdate { it.copy(qrisVoiceEngineMode = mode) } },
            modifier = Modifier.fillMaxWidth()
        )

        if (settings.qrisVoiceEngineMode == QrisVoiceEngineMode.ANDROID_TTS) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 20.dp, elevated = true)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = tokens.accentPrimary)
                    Text("TTS Lokal HP (Bahasa Indonesia)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                }
                val st = ttsStatus
                Text(
                    text = st?.message ?: "Memeriksa suara Bahasa Indonesia offline di perangkat...",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (st?.hasOfflineIndonesianVoice == true) BrandColors.SuccessSoft else BrandColors.WarningSoft
                )
                OutlinedButton(
                    onClick = {
                        val opened = LocalTtsEngine.openTtsSettings(context)
                        if (!opened) {
                            noticeIsError = true
                            notice = "Pengaturan TTS HP tidak dapat dibuka otomatis."
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Pengaturan TTS HP")
                }
            }

            SectionLabel("5 Karakter Suara (Persona)")
            QrisTtsPersona.entries.forEach { persona ->
                val selected = persona.id == settings.qrisTtsPersonaId
                Surface(
                    onClick = {
                        ttsPitch = persona.defaultPitch
                        ttsSpeed = persona.defaultSpeed
                        onUpdate {
                            it.copy(
                                qrisTtsPersonaId = persona.id,
                                qrisTtsPitch = persona.defaultPitch,
                                qrisTtsSpeed = persona.defaultSpeed
                            )
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .liquidGlassSurface(cornerRadius = 18.dp, isActive = selected)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(persona.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                            Text(persona.description, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        Text(
                            if (selected) "Aktif" else "Pilih",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) tokens.accentPrimary else tokens.textSecondary
                        )
                    }
                }
            }

            SliderSettingRow(
                label = "Nada Suara (Pitch)",
                value = ttsPitch,
                valueRange = 0.5f..1.8f,
                valueText = String.format(java.util.Locale.US, "%.2fx", ttsPitch),
                onValueChange = { ttsPitch = it }
            ) { onUpdate { it.copy(qrisTtsPitch = ttsPitch) } }

            SliderSettingRow(
                label = "Kecepatan Bicara",
                value = ttsSpeed,
                valueRange = 0.5f..1.6f,
                valueText = String.format(java.util.Locale.US, "%.2fx", ttsSpeed),
                onValueChange = { ttsSpeed = it }
            ) { onUpdate { it.copy(qrisTtsSpeed = ttsSpeed) } }

            CrimsonPillButton(
                text = "Tes Suara TTS (Rp 25.000)",
                icon = Icons.Rounded.PlayArrow,
                onClick = {
                    scope.launch {
                        val presets = QrisPhraseStore.fromJson(settings.qrisPhrasePresetsJson)
                        val picked = QrisPhraseRenderer.pickNextTemplate(
                            presets = presets,
                            activeId = settings.qrisActivePhrasePresetId,
                            randomEnabled = settings.qrisPhraseRandomEnabled
                        )
                        val spoken = QrisPhraseRenderer.render(picked.template, 25_000L, "GoPay", settings.storeName)
                        val res = LocalTtsEngine.speakPaymentAlert(
                            context = context,
                            amount = 25_000L,
                            personaId = settings.qrisTtsPersonaId,
                            pitch = ttsPitch,
                            speed = ttsSpeed,
                            chimeVariantId = settings.qrisChimeVariantId,
                            chimeVolume = chimeVol,
                            voiceVolume = voiceVol,
                            boostMinVolume = settings.qrisMinVolumeBoost,
                            minVolumePercent = settings.qrisMinVolumePercent,
                            customChimes = customChimes,
                            spokenTextOverride = spoken
                        )
                        noticeIsError = res.isFailure
                        notice = if (res.isSuccess) "Tes TTS berhasil: \"$spoken\" (${res.getOrDefault("id-ID")})."
                        else "TTS gagal: ${res.exceptionOrNull()?.message}"
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("btn_test_tts")
            )
        }

        QrisPhraseSection(settings = settings, onUpdate = onUpdate)

        SectionLabel("8 Chime Uang Masuk Offline")
        QrisChimeSynthesizer.VARIANTS.forEach { chime ->
            val selected = chime.id == settings.qrisChimeVariantId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp, isActive = selected)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(chime.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                    Text(chime.description, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
                OutlinedButton(
                    onClick = {
                        onUpdate { it.copy(qrisChimeVariantId = chime.id) }
                        scope.launch {
                            QrisChimeSynthesizer.playChime(context, chime.id, chimeVol, settings.qrisMinVolumeBoost, settings.qrisMinVolumePercent)
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(if (selected) "Uji" else "Pilih") }
            }
        }

        SectionLabel("Chime Kustom (Lokal HP)")
        Text(
            text = "Tambahkan rekaman suara (maks 15 detik) atau impor file audio lokal (maks 5 MB). Tidak ikut diunggah ke Cloud Backup.",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        OutlinedButton(
            onClick = { showAddChimeChoices = true },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_add_custom_chime")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tambah Chime Kustom")
        }

        if (customChimes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Belum ada chime kustom. Gunakan tombol di atas untuk merekam atau mengimpor bunyi uang masuk kedai Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        } else {
            customChimes.forEach { item ->
                val variantId = CustomChimeValidator.toVariantId(item.id)
                val isSelected = settings.qrisChimeVariantId == variantId
                val sourceBadge = if (item.sourceType == CustomChimeValidator.SOURCE_RECORDED) "Rekaman" else "Impor"
                val fileValid = CustomChimeStore.isFileValid(item.filePath)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 18.dp, isActive = isSelected)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "$sourceBadge • ${CustomChimeValidator.formatDurationSeconds(item.durationMs)}" +
                                    if (!fileValid) " • File hilang (fallback Koin Masuk)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!fileValid) BrandColors.WarningSoft else tokens.textSecondary
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.accentPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Aktif",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val played = QrisChimeSynthesizer.playChime(
                                        context = context,
                                        variantId = variantId,
                                        volume = chimeVol,
                                        boostMinVolume = settings.qrisMinVolumeBoost,
                                        minVolumePercent = settings.qrisMinVolumePercent,
                                        customChimes = customChimes
                                    )
                                    noticeIsError = !played
                                    notice = if (played) "Memutar \"${item.name}\"." else "Chime gagal diputar."
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar chime", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Putar")
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdate { it.copy(qrisChimeVariantId = variantId) }
                                noticeIsError = false
                                notice = "Chime aktif diganti ke \"${item.name}\"."
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isSelected) "Dipakai" else "Pakai")
                        }
                        IconButton(onClick = {
                            customNameInput = item.name
                            renamingChime = item
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Ubah nama chime", tint = tokens.textSecondary)
                        }
                        IconButton(onClick = { deletingChime = item }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus chime", tint = BrandColors.Danger)
                        }
                    }
                }
            }
        }

        SliderSettingRow("Volume Chime", chimeVol, onValueChange = { chimeVol = it }) {
            onUpdate { it.copy(qrisChimeVolume = chimeVol) }
        }
        SliderSettingRow("Volume Suara Pengumuman", voiceVol, onValueChange = { voiceVol = it }) {
            onUpdate { it.copy(qrisVoiceVolume = voiceVol) }
        }
        SwitchSettingRow(
            title = "Angkat Volume Minimum",
            subtitle = "Pastikan pembayaran terdengar minimal ${settings.qrisMinVolumePercent}%",
            checked = settings.qrisMinVolumeBoost
        ) { on -> onUpdate { it.copy(qrisMinVolumeBoost = on) } }

        CrimsonPillButton(
            text = "Uji Alert Sound Pack (Rp 25.000)",
            icon = Icons.Rounded.PlayArrow,
            onClick = {
                scope.launch {
                    val played = VoicePackEngine.playPaymentAlert(
                        context = context,
                        repository = repository,
                        amount = 25_000L,
                        packId = settings.qrisActivePackId,
                        chimeVariantId = settings.qrisChimeVariantId,
                        chimeVolume = chimeVol,
                        voiceVolume = voiceVol,
                        boostMinVolume = settings.qrisMinVolumeBoost,
                        minVolumePercent = settings.qrisMinVolumePercent,
                        customChimes = customChimes,
                        sequence = voiceSequence
                    )
                    noticeIsError = false
                    notice = if (played > 0) "Chime + $played klip lokal diputar sesuai Puzzle Urutan." else "Chime diputar. Rekam/impor klip suara di bawah untuk nominal."
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        SectionLabel("Paket Suara Lokal (Tanpa TTS Sistem)")
        val displayPacks = if (voicePacks.isEmpty()) VoicePackEngine.BUILT_IN_PACKS else voicePacks
        SlidingPillRow(
            items = displayPacks,
            selectedItem = displayPacks.firstOrNull { it.id == settings.qrisActivePackId } ?: displayPacks.first(),
            labelProvider = { it.name },
            onSelect = { pack ->
                onUpdate { it.copy(qrisActivePackId = pack.id) }
                scope.launch { repository.setActiveVoicePack(pack.id) }
            },
            scrollable = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Alat canggih v2.0.6: Puzzle Urutan, Generator Naskah AI, Impor Massal
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showSequenceEditor = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_open_voice_puzzle")
            ) {
                Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Puzzle Urutan", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { showScriptGenerator = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_open_script_gen")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Naskah AI", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { bulkAudioImporter.launch(arrayOf("audio/*")) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_bulk_import_audio")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Impor Massal Auto-Match", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { showAddCustomTokenDialog = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah token custom", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Token")
            }
        }

        val filledStandardCount = VoicePackAssembler.STANDARD_TOKENS.count { (k, _) ->
            val c = clipsByKey[k]; c != null && File(c.filePath).exists()
        }
        Text(
            text = "Rekam atau impor klip suara Anda ($filledStandardCount/${VoicePackAssembler.STANDARD_TOKENS.size} token standar terisi, ${customTokens.size} custom):",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        VoicePackAssembler.STANDARD_TOKENS.forEach { (key, label) ->
            val clip = clipsByKey[key]
            val ready = clip != null && File(clip.filePath).exists()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 16.dp, isActive = ready)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.textPrimary)
                    Text(if (ready) "Siap (lokal)" else "Belum direkam", style = MaterialTheme.typography.labelSmall, color = if (ready) BrandColors.SuccessSoft else tokens.textSecondary)
                }
                if (ready) {
                    IconButton(onClick = { scope.launch { VoicePackEngine.playClipFile(File(clip.filePath), voiceVol) } }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar klip", tint = BrandColors.SuccessSoft)
                    }
                }
                IconButton(onClick = {
                    pendingImportToken = key
                    audioImporter.launch(arrayOf("audio/*"))
                }) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = "Impor file audio", tint = tokens.textSecondary)
                }
                IconButton(onClick = { recordingToken = key to label }) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Rekam klip suara", tint = tokens.accentPrimary)
                }
            }
        }
        if (customTokens.isNotEmpty()) {
            SectionLabel("Token Custom (${customTokens.size})")
            customTokens.forEach { ct ->
                val clip = clipsByKey[ct.tokenKey]
                val ready = clip != null && File(clip.filePath).exists()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 16.dp, isActive = ready)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ct.label} (${ct.tokenKey})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.textPrimary)
                        Text(if (ready) "Siap (custom)" else "Belum ada audio", style = MaterialTheme.typography.labelSmall, color = if (ready) BrandColors.SuccessSoft else tokens.textSecondary)
                    }
                    if (ready) {
                        IconButton(onClick = { scope.launch { VoicePackEngine.playClipFile(File(clip.filePath), voiceVol) } }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar klip custom", tint = BrandColors.SuccessSoft)
                        }
                    }
                    IconButton(onClick = {
                        pendingImportToken = ct.tokenKey
                        audioImporter.launch(arrayOf("audio/*"))
                    }) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = "Impor audio custom", tint = tokens.textSecondary)
                    }
                    IconButton(onClick = { recordingToken = ct.tokenKey to ct.label }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Rekam audio custom", tint = tokens.accentPrimary)
                    }
                    IconButton(onClick = {
                        val updatedCustom = customTokens.filterNot { it.tokenKey == ct.tokenKey }
                        val updatedSeq = voiceSequence.filterNot { it.tokenKey == ct.tokenKey }
                        onUpdate {
                            it.copy(
                                qrisCustomVoiceTokensJson = VoiceSequenceStore.customTokensToJson(updatedCustom),
                                qrisVoiceSequenceJson = VoiceSequenceStore.sequenceToJson(updatedSeq)
                            )
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus token custom", tint = BrandColors.Danger)
                    }
                }
            }
        }

        SectionLabel("Regex Nominal Kustom (Opsional)")
        OutlinedTextField(
            value = customRegex,
            onValueChange = { customRegex = it },
            label = { Text("Contoh: Nominal\\s+([0-9.]+)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                val trimmed = customRegex.trim()
                val validRegex = trimmed.isEmpty() || runCatching { Regex(trimmed) }.isSuccess
                if (!validRegex) {
                    noticeIsError = true
                    notice = "Pola regex tidak valid. Periksa tanda kurung atau escape character."
                } else {
                    onUpdate { it.copy(qrisCustomRegex = trimmed) }
                    noticeIsError = false
                    notice = if (trimmed.isEmpty()) "Regex kustom dikosongkan." else "Regex kustom valid & disimpan."
                }
            },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Simpan Regex") }

        if (notice.isNotBlank()) {
            Text(notice, style = MaterialTheme.typography.bodySmall, color = if (noticeIsError) BrandColors.Danger else BrandColors.SuccessSoft)
        }
        Spacer(Modifier.height(12.dp))
    }

    // Sibling AppSheet overlays di luar Column(Modifier.verticalScroll())
    VoiceSequenceEditorSheet(
        visible = showSequenceEditor,
        initialSequence = voiceSequence,
        customTokens = customTokens,
        onTestSequence = { draftSeq ->
            scope.launch {
                val played = VoicePackEngine.playPaymentAlert(
                    context = context,
                    repository = repository,
                    amount = 25_000L,
                    packId = settings.qrisActivePackId,
                    chimeVariantId = settings.qrisChimeVariantId,
                    chimeVolume = chimeVol,
                    voiceVolume = voiceVol,
                    boostMinVolume = settings.qrisMinVolumeBoost,
                    minVolumePercent = settings.qrisMinVolumePercent,
                    customChimes = customChimes,
                    sequence = draftSeq
                )
                noticeIsError = false
                notice = if (played > 0) "Tes susunan memutar $played klip lokal." else "Chime diputar (belum ada klip terekam)."
            }
        },
        onSave = { savedSeq ->
            onUpdate { it.copy(qrisVoiceSequenceJson = VoiceSequenceStore.sequenceToJson(savedSeq)) }
            showSequenceEditor = false
            noticeIsError = false
            notice = "Urutan puzzle suara berhasil disimpan."
        },
        onDismiss = { showSequenceEditor = false },
        onRegisterOverlay = onRegisterOverlay
    )

    val activePackName = (voicePacks.firstOrNull { it.id == settings.qrisActivePackId } ?: VoicePackEngine.BUILT_IN_PACKS.first()).name
    VoiceScriptGeneratorSheet(
        visible = showScriptGenerator,
        packId = settings.qrisActivePackId,
        packName = activePackName,
        storeName = settings.storeName,
        initialMeta = voiceScriptMeta,
        customTokens = customTokens,
        onSaveMeta = { savedMeta ->
            onUpdate { it.copy(qrisVoiceScriptMetaJson = VoiceScriptGenerator.metaToJson(savedMeta)) }
            noticeIsError = false
            notice = "Naskah suara disimpan."
        },
        onDismiss = { showScriptGenerator = false },
        onRegisterOverlay = onRegisterOverlay
    )

    VoiceBulkImportSheet(
        visible = bulkCandidates != null,
        initialCandidates = bulkCandidates.orEmpty(),
        existingCustomTokens = customTokens,
        onCommit = { mappedRows, autoCreateCustom, appendToSeq ->
            scope.launch {
                val summary = commitBulkVoiceImport(
                    context = context,
                    repository = repository,
                    packId = settings.qrisActivePackId,
                    rows = mappedRows,
                    existingCustom = customTokens,
                    existingSeq = voiceSequence,
                    autoCreateCustom = autoCreateCustom,
                    appendToSequence = appendToSeq
                )
                onUpdate {
                    it.copy(
                        qrisCustomVoiceTokensJson = VoiceSequenceStore.customTokensToJson(summary.updatedCustomTokens),
                        qrisVoiceSequenceJson = VoiceSequenceStore.sequenceToJson(summary.updatedSequence)
                    )
                }
                bulkCandidates = null
                noticeIsError = false
                notice = "Impor massal selesai: ${summary.importedCount} klip disimpan, ${summary.createdCustomCount} token custom baru, ${summary.skippedCount} dilewati."
            }
        },
        onDismiss = {
            bulkCandidates?.forEach { runCatching { File(it.tempPath).delete() } }
            bulkCandidates = null
        },
        onRegisterOverlay = onRegisterOverlay
    )
    }

    if (showAddCustomTokenDialog) {
        var ctLabel by remember { mutableStateOf("") }
        var ctKey by remember { mutableStateOf("") }
        var ctSpoken by remember { mutableStateOf("") }
        val keyValid = VoiceSequenceStore.isValidCustomTokenKey(ctKey) &&
            customTokens.none { it.tokenKey == ctKey }
        AppDialog(
            visible = true,
            onDismiss = { showAddCustomTokenDialog = false },
            title = "Tambah Token Custom",
            onRegisterOverlay = onRegisterOverlay
        ) {
            OutlinedTextField(
                value = ctLabel,
                onValueChange = {
                    ctLabel = it.take(32)
                    if (ctKey.isBlank() || ctKey == VoiceSequenceStore.slugifyCustomTokenKey(ctLabel.dropLast(1))) {
                        ctKey = VoiceSequenceStore.slugifyCustomTokenKey(it)
                    }
                },
                label = { RequiredLabel("Nama Token (mis. Ucapan Promo)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ctKey,
                onValueChange = { ctKey = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(32) },
                label = { RequiredLabel("Slug Token (a-z, 0-9, _)") },
                isError = ctKey.isNotEmpty() && !keyValid,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ctSpoken,
                onValueChange = { ctSpoken = it.take(100) },
                label = { Text("Teks Naskah (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showAddCustomTokenDialog = false },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Tambah",
                    enabled = ctLabel.isNotBlank() && keyValid,
                    onClick = {
                        val newToken = CustomVoiceToken(
                            tokenKey = ctKey,
                            label = ctLabel.trim(),
                            spokenText = ctSpoken.trim(),
                            createdAt = System.currentTimeMillis()
                        )
                        val updated = customTokens + newToken
                        onUpdate { it.copy(qrisCustomVoiceTokensJson = VoiceSequenceStore.customTokensToJson(updated)) }
                        showAddCustomTokenDialog = false
                        noticeIsError = false
                        notice = "Token custom \"${newToken.tokenKey}\" ditambahkan."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    recordingToken?.let { (tokenKey, tokenLabel) ->
        VoiceRecorderDialog(
            visible = true,
            tokenLabel = tokenLabel,
            targetFile = VoicePackEngine.clipTargetFile(context, settings.qrisActivePackId, tokenKey),
            onSaved = { file, duration ->
                scope.launch {
                    repository.saveVoiceClip(
                        VoiceClipEntity(
                            packId = settings.qrisActivePackId,
                            tokenKey = tokenKey,
                            filePath = file.absolutePath,
                            durationMs = duration
                        )
                    )
                    noticeIsError = false
                    notice = "Rekaman '$tokenLabel' tersimpan."
                }
            },
            onDismiss = { recordingToken = null },
            onRegisterOverlay = onRegisterOverlay
        )
    }

    // Dialog pilih cara tambah Chime Kustom
    AppDialog(
        visible = showAddChimeChoices,
        onDismiss = { showAddChimeChoices = false },
        title = "Tambah Chime Kustom",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Text(
            text = "Pilih sumber bunyi uang masuk QRIS (durasi 0,5–15 detik, disimpan lokal di perangkat).",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        CrimsonPillButton(
            text = "Rekam Suara (Maks 15 dtk)",
            icon = Icons.Rounded.Mic,
            onClick = {
                showAddChimeChoices = false
                pendingCustomRecordId = CustomChimeStore.buildNewId()
            },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                showAddChimeChoices = false
                customChimeImporter.launch(arrayOf("audio/*"))
            },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Impor File Audio (Maks 5 MB)")
        }
    }

    // Dialog rekam Chime Kustom dengan pratinjau
    pendingCustomRecordId?.let { newId ->
        VoiceRecorderDialog(
            visible = true,
            tokenLabel = "Chime Kustom",
            targetFile = CustomChimeStore.createTargetFile(context, newId, "m4a"),
            titleOverride = "Rekam Chime Kustom",
            subtitleOverride = "Rekam bunyi uang masuk (0,5–15 detik). Anda dapat memutar pratinjau sebelum menyimpan.",
            maxDurationMs = CustomChimeValidator.MAX_DURATION_MS,
            enablePreview = true,
            onSaved = { file, duration ->
                pendingCustomRecordId = null
                customNameInput = ""
                pendingCustomNameDraft = Triple(
                    newId,
                    file,
                    duration to CustomChimeValidator.SOURCE_RECORDED
                )
            },
            onDismiss = { pendingCustomRecordId = null },
            onRegisterOverlay = onRegisterOverlay
        )
    }

    // Dialog beri nama Chime Kustom baru
    pendingCustomNameDraft?.let { (id, file, meta) ->
        val (durationMs, sourceType) = meta
        val nameErr = CustomChimeValidator.validateName(customNameInput, customChimes)
        AppDialog(
            visible = true,
            onDismiss = {
                runCatching { if (file.exists()) file.delete() }
                pendingCustomNameDraft = null
            },
            title = "Beri Nama Chime Kustom",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Text(
                text = "Durasi: ${CustomChimeValidator.formatDurationSeconds(durationMs)} • " +
                    if (sourceType == CustomChimeValidator.SOURCE_RECORDED) "Rekaman" else "Impor",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            OutlinedTextField(
                value = customNameInput,
                onValueChange = { customNameInput = it },
                label = { RequiredLabel("Nama Chime") },
                isError = nameErr != null && customNameInput.isNotEmpty(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (customNameInput.isNotEmpty()) {
                FieldErrorText(nameErr)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching { if (file.exists()) file.delete() }
                        pendingCustomNameDraft = null
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Simpan Chime",
                    enabled = nameErr == null,
                    onClick = {
                        val cleanName = customNameInput.trim()
                        val item = CustomChimeItem(
                            id = id,
                            name = cleanName,
                            filePath = file.absolutePath,
                            durationMs = durationMs,
                            sourceType = sourceType,
                            createdAt = System.currentTimeMillis()
                        )
                        val updated = customChimes + item
                        val variantId = CustomChimeValidator.toVariantId(id)
                        onUpdate {
                            it.copy(
                                qrisCustomChimesJson = CustomChimeStore.toJson(updated),
                                qrisChimeVariantId = variantId
                            )
                        }
                        pendingCustomNameDraft = null
                        noticeIsError = false
                        notice = "Chime \"$cleanName\" disimpan dan langsung diaktifkan."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Dialog ubah nama Chime Kustom
    renamingChime?.let { target ->
        val renameErr = CustomChimeValidator.validateName(customNameInput, customChimes, excludeId = target.id)
        AppDialog(
            visible = true,
            onDismiss = { renamingChime = null },
            title = "Ubah Nama Chime",
            onRegisterOverlay = onRegisterOverlay
        ) {
            OutlinedTextField(
                value = customNameInput,
                onValueChange = { customNameInput = it },
                label = { RequiredLabel("Nama Chime") },
                isError = renameErr != null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(renameErr)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { renamingChime = null },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Simpan",
                    enabled = renameErr == null,
                    onClick = {
                        val cleanName = customNameInput.trim()
                        val updated = customChimes.map {
                            if (it.id == target.id) it.copy(name = cleanName) else it
                        }
                        onUpdate { it.copy(qrisCustomChimesJson = CustomChimeStore.toJson(updated)) }
                        renamingChime = null
                        noticeIsError = false
                        notice = "Nama chime diperbarui menjadi \"$cleanName\"."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Dialog konfirmasi hapus Chime Kustom
    deletingChime?.let { target ->
        AppDialog(
            visible = true,
            onDismiss = { deletingChime = null },
            title = "Hapus Chime Kustom?",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Text(
                text = "File audio \"${target.name}\" akan dihapus permanen dari perangkat. Bila sedang aktif, sistem otomatis kembali ke Koin Masuk.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { deletingChime = null },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Hapus",
                    onClick = {
                        CustomChimeStore.deleteFileSafe(target)
                        val updated = customChimes.filterNot { it.id == target.id }
                        val nextActive = CustomChimeValidator.resolveAfterDelete(settings.qrisChimeVariantId, target.id)
                        onUpdate {
                            it.copy(
                                qrisCustomChimesJson = CustomChimeStore.toJson(updated),
                                qrisChimeVariantId = nextActive
                            )
                        }
                        deletingChime = null
                        noticeIsError = false
                        notice = "Chime \"${target.name}\" dihapus."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HonestStatusRow(label: String, ok: Boolean, valueText: String) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (ok) BrandColors.SuccessSoft else BrandColors.WarningSoft)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
        }
        Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (ok) BrandColors.SuccessSoft else BrandColors.WarningSoft)
    }
}

private data class BulkImportSummary(
    val importedCount: Int,
    val createdCustomCount: Int,
    val skippedCount: Int,
    val updatedCustomTokens: List<CustomVoiceToken>,
    val updatedSequence: List<com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceBlock>
)

private fun readAndValidateBulkCandidate(
    context: android.content.Context,
    uri: Uri,
    tmpDir: File,
    candidateKeys: Set<String>
): BulkVoiceCandidate {
    val resolver = context.contentResolver
    var displayName = "klip_${UUID.randomUUID().toString().take(6)}.m4a"
    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
            }
        }
    }
    val mime = runCatching { resolver.getType(uri) }.getOrNull()
    val ext = CustomChimeValidator.resolveExtension(mime, displayName)
    val id = UUID.randomUUID().toString().replace("-", "").take(10)
    val tmpFile = File(tmpDir, "bulk_$id.$ext")
    val copyErr = runCatching {
        val stream = resolver.openInputStream(uri) ?: error("File tidak bisa dibuka.")
        stream.use { input ->
            FileOutputStream(tmpFile).use { output ->
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > VoiceClipAutoMatcher.MAX_SIZE_BYTES) {
                        error("Ukuran file melebihi 5 MB.")
                    }
                    output.write(buf, 0, read)
                }
            }
        }
    }.exceptionOrNull()

    if (copyErr != null) {
        runCatching { tmpFile.delete() }
        return BulkVoiceCandidate(
            id = id,
            displayName = displayName,
            tempPath = "",
            extension = ext,
            sizeBytes = 0L,
            durationMs = null,
            status = BulkMatchStatus.REJECTED,
            matchedTokenKey = null,
            suggestedCustomKey = "",
            customLabel = "",
            errorReason = copyErr.message ?: "Gagal membaca file."
        )
    }

    val durationMs = CustomChimeStore.measureDurationMs(tmpFile)
    val constraintErr = VoiceClipAutoMatcher.validateAudioConstraints(tmpFile.length(), durationMs)
    if (constraintErr != null) {
        runCatching { tmpFile.delete() }
        return BulkVoiceCandidate(
            id = id,
            displayName = displayName,
            tempPath = "",
            extension = ext,
            sizeBytes = tmpFile.length(),
            durationMs = durationMs,
            status = BulkMatchStatus.REJECTED,
            matchedTokenKey = null,
            suggestedCustomKey = "",
            customLabel = "",
            errorReason = constraintErr
        )
    }

    val matchedKey = VoiceClipAutoMatcher.matchToken(displayName, candidateKeys)
    val suggested = VoiceClipAutoMatcher.suggestCustomTokenKey(displayName)
    return BulkVoiceCandidate(
        id = id,
        displayName = displayName,
        tempPath = tmpFile.absolutePath,
        extension = ext,
        sizeBytes = tmpFile.length(),
        durationMs = durationMs,
        status = if (matchedKey != null) BulkMatchStatus.MATCHED else BulkMatchStatus.UNMATCHED,
        matchedTokenKey = matchedKey,
        suggestedCustomKey = suggested,
        customLabel = suggested.replace('_', ' ').replaceFirstChar { it.uppercase() }
    )
}

private suspend fun commitBulkVoiceImport(
    context: android.content.Context,
    repository: PosRepository,
    packId: String,
    rows: List<BulkVoiceCandidate>,
    existingCustom: List<CustomVoiceToken>,
    existingSeq: List<com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceBlock>,
    autoCreateCustom: Boolean,
    appendToSequence: Boolean
): BulkImportSummary = withContext(Dispatchers.IO) {
    val updatedCustom = existingCustom.toMutableList()
    var updatedSeq = VoiceSequenceStore.normalizeSequence(existingSeq)
    var imported = 0
    var createdCustom = 0
    var skipped = 0

    rows.forEach { row ->
        val tmp = if (row.tempPath.isNotBlank()) File(row.tempPath) else null
        try {
            if (row.status == BulkMatchStatus.REJECTED || tmp == null || !tmp.exists()) {
                skipped++
                return@forEach
            }
            val targetKey = when {
                !row.matchedTokenKey.isNullOrBlank() -> row.matchedTokenKey
                autoCreateCustom && VoiceSequenceStore.isValidCustomTokenKey(row.suggestedCustomKey) -> {
                    val slug = row.suggestedCustomKey
                    if (updatedCustom.none { it.tokenKey == slug }) {
                        updatedCustom.add(
                            CustomVoiceToken(
                                tokenKey = slug,
                                label = row.customLabel.ifBlank { slug.replace('_', ' ') },
                                spokenText = "",
                                createdAt = System.currentTimeMillis()
                            )
                        )
                        createdCustom++
                    }
                    if (appendToSequence) {
                        updatedSeq = VoiceSequenceStore.appendTokenIfMissing(updatedSeq, slug)
                    }
                    slug
                }
                else -> {
                    skipped++
                    return@forEach
                }
            }
            val dest = VoicePackEngine.clipTargetFile(context, packId, targetKey, row.extension)
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
            }
            repository.saveVoiceClip(
                VoiceClipEntity(
                    packId = packId,
                    tokenKey = targetKey,
                    filePath = dest.absolutePath,
                    durationMs = row.durationMs ?: 0L
                )
            )
            imported++
        } finally {
            if (tmp != null && tmp.exists()) runCatching { tmp.delete() }
        }
    }

    BulkImportSummary(
        importedCount = imported,
        createdCustomCount = createdCustom,
        skippedCount = skipped,
        updatedCustomTokens = updatedCustom,
        updatedSequence = updatedSeq
    )
}

@Composable
fun BackupSettingsScreen(
    settings: AppSettings,
    repository: PosRepository,
    settingsRepo: SettingsRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalLiquidGlassTokens.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf("") }
    var noticeIsError by remember { mutableStateOf(false) }
    var snapshots by remember { mutableStateOf(LocalBackupManager.listSnapshots(context)) }
    var cloudStatus by remember {
        mutableStateOf(
            run {
                val report = FirebaseCloudBackupManager.inspectConfig(context)
                CloudBackupStatus(
                    configured = report.configured,
                    signedInEmail = if (report.configured) FirebaseCloudBackupManager.currentUserEmail(context) else null,
                    lastCloudBackupAt = 0L,
                    message = FirebaseCloudBackupManager.statusMessage(context),
                    missingFields = report.missingFields,
                    playServicesAvailable = report.playServicesAvailable,
                    initError = report.initError,
                    projectId = report.projectId,
                    databaseId = report.databaseId
                )
            }
        )
    }

    LaunchedEffect(Unit) {
        cloudStatus = FirebaseCloudBackupManager.inspectStatus(context)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                val res = LocalBackupManager.exportToUri(context, uri, repository, settingsRepo)
                noticeIsError = res.isFailure
                notice = if (res.isSuccess) "Backup ZIP berhasil diekspor." else "Gagal ekspor: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = LocalBackupManager.restoreFromUri(context, uri, repository, settingsRepo)
                noticeIsError = res.isFailure
                notice = if (res.isSuccess) "Data berhasil dipulihkan (${res.getOrDefault(0)} catatan)." else "Gagal pulihkan: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cloud Backup Firebase (jujur terhadap ketersediaan google-services.json)
        Column(
            modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 20.dp, elevated = true).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = if (cloudStatus.configured) BrandColors.SuccessSoft else BrandColors.WarningSoft)
                Text("Cloud Backup Firebase", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            }
            Text(
                cloudStatus.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (cloudStatus.configured) tokens.textSecondary else BrandColors.WarningSoft
            )
            if (cloudStatus.lastCloudBackupAt > 0L) {
                Text(
                    "Cadangan cloud terakhir: ${Formatters.formatDateTime(cloudStatus.lastCloudBackupAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandColors.SuccessSoft
                )
            }
            Text(
                text = buildString {
                    append("v${BuildConfig.VERSION_NAME} • Google Play Services: ")
                    append(if (cloudStatus.playServicesAvailable) "Tersedia" else "Tidak tersedia")
                    if (cloudStatus.projectId.isNotBlank()) {
                        append(" • Proyek: ${cloudStatus.projectId}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (cloudStatus.playServicesAvailable) tokens.textSecondary else BrandColors.WarningSoft
            )
            if (cloudStatus.signedInEmail == null) {
                if (!cloudStatus.configured && cloudStatus.missingFields.isNotEmpty()) {
                    Text(
                        text = "Detail diagnostik: ${cloudStatus.missingFields.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandColors.Danger
                    )
                }
                CrimsonPillButton(
                    text = "Masuk dengan Google",
                    onClick = {
                        scope.launch {
                            val res = FirebaseCloudBackupManager.signInWithGoogle(context)
                            noticeIsError = res.isFailure
                            notice = if (res.isSuccess) "Berhasil masuk: ${res.getOrNull()}" else "Gagal login: ${res.exceptionOrNull()?.message}"
                            cloudStatus = FirebaseCloudBackupManager.inspectStatus(context)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("btn_google_sign_in")
                )
                if (!cloudStatus.configured || !cloudStatus.playServicesAvailable) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                cloudStatus = FirebaseCloudBackupManager.inspectStatus(context)
                                noticeIsError = !cloudStatus.configured
                                notice = cloudStatus.message
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_recheck_firebase_status")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Periksa Ulang Konfigurasi Firebase")
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = FirebaseCloudBackupManager.uploadBackup(context, repository, settingsRepo)
                                noticeIsError = res.isFailure
                                notice = if (res.isSuccess) "Backup cloud berhasil diunggah." else "Gagal unggah: ${res.exceptionOrNull()?.message}"
                                cloudStatus = FirebaseCloudBackupManager.inspectStatus(context)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backup")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = FirebaseCloudBackupManager.restoreBackup(context, repository, settingsRepo)
                                noticeIsError = res.isFailure
                                notice = if (res.isSuccess) "Pulih dari cloud (${res.getOrDefault(0)} catatan)." else "Gagal pulihkan: ${res.exceptionOrNull()?.message}"
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pulihkan")
                    }
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            FirebaseCloudBackupManager.signOut(context)
                            cloudStatus = FirebaseCloudBackupManager.inspectStatus(context)
                            noticeIsError = false
                            notice = "Berhasil keluar dari akun Google."
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Keluar Akun Google")
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 20.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Status Backup Lokal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Text(
                text = if (settings.lastBackupAt > 0L) "Terakhir: ${Formatters.formatDateTime(settings.lastBackupAt)}" else "Belum pernah membuat cadangan.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Text("Mencakup seluruh 22 tabel database (menu, varian, resep, grup promo, buka/tutup kasir, transaksi split, stok, kas, gaji, voice pack) serta metadata v2.0.8 (template gradasi kustom, preset kalimat QRIS, token custom suara, puzzle urutan & 4 kontrol blur). API key Gemini dan file audio lokal dikecualikan demi keamanan & ukuran backup.", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }

        CrimsonPillButton(
            text = "Buat Snapshot Lokal Sekarang",
            icon = Icons.Rounded.Backup,
            onClick = {
                scope.launch {
                    val res = LocalBackupManager.createSnapshot(context, repository, settingsRepo)
                    snapshots = LocalBackupManager.listSnapshots(context)
                    noticeIsError = res.isFailure
                    notice = if (res.isSuccess) "Snapshot disimpan (maks 3 terbaru)." else "Gagal snapshot: ${res.exceptionOrNull()?.message}"
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { exportLauncher.launch("nescoffee_backup_${Formatters.dayKey()}.zip") },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Ekspor ZIP") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/zip", "application/json", "*/*")) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Pulihkan File") }
        }

        if (snapshots.isNotEmpty()) {
            SectionLabel("Snapshot Otomatis Tersimpan (${snapshots.size}/3)")
            snapshots.forEach { snap ->
                Row(
                    modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 18.dp).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snap.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                        Text("${Formatters.formatDateTime(snap.modifiedAt)} • ${snap.sizeBytes / 1024} KB", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = LocalBackupManager.restoreFromFile(File(snap.path), repository, settingsRepo)
                                noticeIsError = res.isFailure
                                notice = if (res.isSuccess) "Snapshot dipulihkan (${res.getOrDefault(0)} catatan)." else "Gagal pulihkan: ${res.exceptionOrNull()?.message}"
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Pulihkan")
                    }
                }
            }
        }
        if (notice.isNotBlank()) {
            Text(notice, style = MaterialTheme.typography.bodySmall, color = if (noticeIsError) BrandColors.Danger else BrandColors.SuccessSoft)
        }
    }
}

@Composable
fun DataSettingsScreen(
    settings: AppSettings,
    repository: PosRepository,
    settingsRepo: SettingsRepository,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val scope = rememberCoroutineScope()
    var issues by remember { mutableStateOf<List<IntegrityIssue>>(emptyList()) }
    var checked by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CrimsonPillButton(
            text = "Periksa Integritas Data",
            icon = Icons.Rounded.Security,
            onClick = {
                scope.launch {
                    issues = DataIntegrityChecker.runAndPersistOnceIfNeeded(repository, settingsRepo, force = true)
                    checked = true
                    notice = if (issues.isEmpty()) "Semua data dalam kondisi sehat." else "Ditemukan ${issues.size} isu."
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (checked && issues.isNotEmpty()) {
            issues.forEach { issue ->
                Column(
                    modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 18.dp, isActive = true).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(issue.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = BrandColors.WarningSoft)
                    Text(issue.detail, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
        }
        HorizontalDivider(color = tokens.dividerColor)
        OutlinedButton(
            onClick = { showResetDialog = true },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = BrandColors.Danger)
            Spacer(Modifier.width(6.dp))
            Text("Kosongkan Semua Data Transaksi & Katalog", color = BrandColors.Danger)
        }
        if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall, color = BrandColors.SuccessSoft)
        if (settings.lastIntegrityCheckedAt > 0L) {
            Text("Pengecekan terakhir: ${Formatters.formatDateTime(settings.lastIntegrityCheckedAt)}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
    }

    AppDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        title = "Konfirmasi Kosongkan Data",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Text("Semua menu, bahan, transaksi, kas, promo, dan karyawan akan dihapus permanen. Pastikan Anda sudah membuat backup ZIP.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showResetDialog = false },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Batal") }
            CrimsonPillButton(
                text = "Hapus Semua",
                onClick = {
                    showResetDialog = false
                    scope.launch {
                        repository.resetAllData()
                        notice = "Database berhasil dikosongkan."
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
