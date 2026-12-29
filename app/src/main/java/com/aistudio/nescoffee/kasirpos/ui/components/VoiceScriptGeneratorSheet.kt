package com.aistudio.nescoffee.kasirpos.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.GeminiScriptClient
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptGenerator
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptMeta
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptStyle
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.util.SecureKeyStorage
import kotlinx.coroutines.launch
import java.io.File

private enum class ScriptModeTab(val label: String) {
    OFFLINE("Offline"),
    GEMINI("Gemini AI"),
    MANUAL("Prompt/JSON")
}

private enum class ScriptViewTab(val label: String) {
    CARDS("Per Token"),
    COMBINED("Gabungan")
}

/**
 * Sheet Generator Naskah Paket Suara (ElevenLabs / AI Audio).
 * - 3 mode: Offline templates, Gemini REST (BYO Key via Android Keystore), Copy Prompt + Paste JSON.
 * - 21 token angka/mata uang inti selalu terkunci.
 */
@Composable
fun VoiceScriptGeneratorSheet(
    visible: Boolean,
    packId: String,
    packName: String,
    storeName: String,
    initialMeta: VoiceScriptMeta,
    customTokens: List<CustomVoiceToken>,
    onSaveMeta: (VoiceScriptMeta) -> Unit,
    onDismiss: () -> Unit,
    onRegisterOverlay: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val tokens = LocalLiquidGlassTokens.current
    val scope = rememberCoroutineScope()

    var modeTab by remember { mutableStateOf(ScriptModeTab.OFFLINE) }
    var viewTab by remember { mutableStateOf(ScriptViewTab.CARDS) }
    var selectedStyle by remember(initialMeta.styleId) {
        mutableStateOf(VoiceScriptStyle.entries.firstOrNull { it.id == initialMeta.styleId } ?: VoiceScriptStyle.RAMAH)
    }
    var overrides by remember(visible, initialMeta) { mutableStateOf(initialMeta.overrides) }
    var statusText by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }

    // Mode A: BYO Gemini API Key (tersimpan terenkripsi via Android Keystore, tidak pernah di-backup)
    var savedKeyPresent by remember(visible) { mutableStateOf(SecureKeyStorage.hasGeminiApiKey(context)) }
    var savedKeyMask by remember(visible) { mutableStateOf(SecureKeyStorage.maskedHint(SecureKeyStorage.loadGeminiApiKey(context))) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }

    // Mode B: Copy Prompt + Paste JSON
    var pastedJson by remember { mutableStateOf("") }

    val lines = remember(selectedStyle, storeName, overrides, customTokens) {
        VoiceScriptGenerator.buildScriptLines(selectedStyle, storeName, overrides, customTokens)
    }
    val combinedText = remember(lines, packName) {
        VoiceScriptGenerator.formatCombinedText(lines, packName)
    }

    AppSheet(
        visible = visible,
        onDismiss = onDismiss,
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Generator Naskah Suara (ElevenLabs / AI)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Text(
                text = "21 token angka & mata uang inti (masuk, rupiah, nol–juta) dikunci agar pengucapan nominal selalu akurat.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )

            SlidingPillRow(
                items = ScriptModeTab.entries,
                selectedItem = modeTab,
                labelProvider = { it.label },
                onSelect = { modeTab = it },
                modifier = Modifier.fillMaxWidth()
            )

            SlidingPillRow(
                items = VoiceScriptStyle.entries,
                selectedItem = selectedStyle,
                labelProvider = { it.label },
                onSelect = { selectedStyle = it },
                scrollable = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (modeTab) {
                    ScriptModeTab.OFFLINE -> {
                        OutlinedButton(
                            onClick = {
                                val nextDefaults = VoiceScriptGenerator.offlineTemplatesFor(selectedStyle, storeName)
                                val merged = overrides.toMutableMap().apply {
                                    nextDefaults.forEach { (k, v) -> put(k, v) }
                                }
                                overrides = merged
                                onSaveMeta(VoiceScriptMeta(styleId = selectedStyle.id, overrides = merged, updatedAt = System.currentTimeMillis()))
                                statusIsError = false
                                statusText = "Template offline gaya \"${selectedStyle.label}\" diterapkan."
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Terapkan Template Offline (${selectedStyle.label})")
                        }
                    }

                    ScriptModeTab.GEMINI -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(cornerRadius = 16.dp, elevated = true)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "API Key Gemini Pribadi: ${if (savedKeyPresent) savedKeyMask else "Belum disimpan"}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (savedKeyPresent) BrandColors.SuccessSoft else BrandColors.WarningSoft
                                )
                            }
                            Text(
                                text = "Dienkripsi lokal dengan Android Keystore. Tidak pernah ikut Backup ZIP, Cloud Backup, maupun Firestore.",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it },
                                label = { Text("Tempel Gemini API Key") },
                                singleLine = true,
                                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showApiKey = !showApiKey }) {
                                        Icon(
                                            if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showApiKey) "Sembunyikan kunci" else "Tampilkan kunci"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val res = SecureKeyStorage.saveGeminiApiKey(context, apiKeyDraft)
                                        if (res.isSuccess) {
                                            savedKeyPresent = true
                                            savedKeyMask = SecureKeyStorage.maskedHint(apiKeyDraft)
                                            apiKeyDraft = ""
                                            statusIsError = false
                                            statusText = "API key tersimpan aman di Android Keystore."
                                        } else {
                                            statusIsError = true
                                            statusText = res.exceptionOrNull()?.message ?: "Gagal menyimpan kunci."
                                        }
                                    },
                                    enabled = apiKeyDraft.isNotBlank(),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Simpan Kunci") }
                                if (savedKeyPresent) {
                                    OutlinedButton(
                                        onClick = {
                                            SecureKeyStorage.clearGeminiApiKey(context)
                                            savedKeyPresent = false
                                            savedKeyMask = "Belum diatur"
                                            statusIsError = false
                                            statusText = "API key dihapus dari perangkat."
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus API key", tint = BrandColors.Danger, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hapus")
                                    }
                                }
                            }
                            CrimsonPillButton(
                                text = if (generating) "Membuat Naskah..." else "Generate dengan ${GeminiScriptClient.DEFAULT_MODEL}",
                                icon = Icons.Rounded.AutoAwesome,
                                enabled = savedKeyPresent && !generating,
                                onClick = {
                                    generating = true
                                    statusIsError = false
                                    statusText = "Menghubungi Gemini API..."
                                    scope.launch {
                                        val key = SecureKeyStorage.loadGeminiApiKey(context)
                                        val res = GeminiScriptClient.generateOverrides(
                                            apiKey = key,
                                            style = selectedStyle,
                                            storeName = storeName,
                                            customTokens = customTokens
                                        )
                                        generating = false
                                        res.onSuccess { generated ->
                                            val merged = overrides + generated
                                            overrides = merged
                                            onSaveMeta(VoiceScriptMeta(selectedStyle.id, merged, System.currentTimeMillis()))
                                            statusIsError = false
                                            statusText = "Berhasil! ${generated.size} teks pembuka/penutup/custom diperbarui (21 token inti tetap terkunci)."
                                        }.onFailure { err ->
                                            statusIsError = true
                                            statusText = "${err.message ?: "Gagal menghubungi Gemini."} Anda dapat memakai Mode Offline."
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (generating) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            }
                            if (statusIsError) {
                                OutlinedButton(
                                    onClick = { modeTab = ScriptModeTab.OFFLINE },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Gunakan Template Offline Saja") }
                            }
                        }
                    }

                    ScriptModeTab.MANUAL -> {
                        OutlinedButton(
                            onClick = {
                                val prompt = VoiceScriptGenerator.buildCombinedPrompt(selectedStyle, storeName, customTokens)
                                clipboard.setText(AnnotatedString(prompt))
                                statusIsError = false
                                statusText = "Prompt disalin. Tempel di AI pilihan Anda, lalu tempel hasil JSON di bawah."
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Prompt untuk AI")
                        }
                        OutlinedTextField(
                            value = pastedJson,
                            onValueChange = { pastedJson = it },
                            label = { Text("Tempel JSON Hasil AI (mendukung ```json)") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        CrimsonPillButton(
                            text = "Terapkan JSON",
                            enabled = pastedJson.isNotBlank(),
                            onClick = {
                                val res = VoiceScriptGenerator.parseAndSanitizeOverrides(
                                    rawResponse = pastedJson,
                                    allowedCustomKeys = customTokens.map { it.tokenKey }.toSet()
                                )
                                res.onSuccess { parsed ->
                                    val merged = overrides + parsed
                                    overrides = merged
                                    onSaveMeta(VoiceScriptMeta(selectedStyle.id, merged, System.currentTimeMillis()))
                                    statusIsError = false
                                    statusText = "${parsed.size} teks diterapkan dari JSON (21 token inti tetap terkunci)."
                                }.onFailure { err ->
                                    statusIsError = true
                                    statusText = err.message ?: "JSON tidak valid."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (statusText.isNotBlank()) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (statusIsError) BrandColors.Danger else BrandColors.SuccessSoft
                    )
                }

                HorizontalDivider(color = tokens.dividerColor)

                SlidingPillRow(
                    items = ScriptViewTab.entries,
                    selectedItem = viewTab,
                    labelProvider = { it.label },
                    onSelect = { viewTab = it },
                    modifier = Modifier.fillMaxWidth()
                )

                when (viewTab) {
                    ScriptViewTab.CARDS -> {
                        lines.forEach { line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassSurface(cornerRadius = 14.dp, isActive = line.isCustom)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = line.fileName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.accentPrimary
                                        )
                                        if (line.isLocked) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.dividerColor.copy(alpha = 0.45f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(11.dp), tint = tokens.textSecondary)
                                                    Text("Kunci", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = line.spokenText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textPrimary
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(line.spokenText))
                                    statusIsError = false
                                    statusText = "Teks \"${line.fileName}\" disalin."
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin teks ${line.fileName}", tint = tokens.textSecondary)
                                }
                            }
                        }
                    }

                    ScriptViewTab.COMBINED -> {
                        OutlinedTextField(
                            value = combinedText,
                            onValueChange = {},
                            readOnly = true,
                            minLines = 6,
                            maxLines = 12,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(combinedText))
                                    statusIsError = false
                                    statusText = "Seluruh naskah disalin."
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Semua")
                            }
                            CrimsonPillButton(
                                text = "Bagikan .txt",
                                icon = Icons.Rounded.Share,
                                onClick = {
                                    runCatching {
                                        val safePack = packId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                        val file = File(context.cacheDir, "naskah_suara_$safePack.txt")
                                        file.writeText(combinedText, Charsets.UTF_8)
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "Naskah Suara QRIS - $packName")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Bagikan Naskah Suara (.txt)"))
                                    }.onFailure { err ->
                                        statusIsError = true
                                        statusText = "Gagal membagikan file: ${err.message}"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
