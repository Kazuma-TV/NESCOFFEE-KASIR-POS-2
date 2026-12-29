package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.audio.QrisPhrasePreset
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseRenderer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseStore
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface

/**
 * Blok pengaturan kalimat pengumuman QRIS (preset kustom & pool acak anti-repeat).
 */
@Composable
fun QrisPhraseSection(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val presets = remember(settings.qrisPhrasePresetsJson) {
        QrisPhraseStore.fromJson(settings.qrisPhrasePresetsJson)
    }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<QrisPhrasePreset?>(null) }
    var deletingPreset by remember { mutableStateOf<QrisPhrasePreset?>(null) }

    val activeId = settings.qrisActivePhrasePresetId.ifBlank { presets.first().id }
    val selectedRandomCount = presets.count { it.isSelectedForRandom }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 20.dp, elevated = true)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Kalimat Pengumuman QRIS",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary
        )
        Text(
            text = "Dipakai langsung oleh mode TTS Lokal HP (mendukung {nominal}, {aplikasi}, {toko}). Untuk mode Sound Pack lokal, susun klip lewat Puzzle Urutan Slot di bawah.",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Putar Acak dari Pool", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                Text(
                    if (selectedRandomCount >= 2) "Aktif anti-pengulangan ($selectedRandomCount preset dicentang)"
                    else "Centang minimal 2 preset untuk variasi acak",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
            Switch(
                checked = settings.qrisPhraseRandomEnabled,
                onCheckedChange = { on -> onUpdate { it.copy(qrisPhraseRandomEnabled = on) } }
            )
        }

        presets.forEach { preset ->
            val isActive = preset.id == activeId
            val preview = remember(preset.template, settings.storeName) {
                QrisPhraseRenderer.render(preset.template, 25_000L, "GoPay", settings.storeName)
            }
            Surface(
                onClick = { onUpdate { it.copy(qrisActivePhrasePresetId = preset.id) } },
                shape = RoundedCornerShape(16.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 16.dp, isActive = isActive)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.qrisPhraseRandomEnabled) {
                        Checkbox(
                            checked = preset.isSelectedForRandom,
                            onCheckedChange = { checked ->
                                val updated = presets.map {
                                    if (it.id == preset.id) it.copy(isSelectedForRandom = checked) else it
                                }
                                onUpdate { it.copy(qrisPhrasePresetsJson = QrisPhraseStore.toJson(updated)) }
                            }
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(
                            text = preset.label + if (isActive && !settings.qrisPhraseRandomEnabled) " (Aktif)" else "",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isActive) tokens.accentPrimary else tokens.textPrimary
                        )
                        Text(
                            text = "\"$preview\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                    IconButton(onClick = {
                        editingPreset = preset
                        showEditDialog = true
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit preset ${preset.label}", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    if (!preset.isBuiltIn) {
                        IconButton(onClick = { deletingPreset = preset }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus preset ${preset.label}", tint = BrandColors.Danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                editingPreset = null
                showEditDialog = true
            },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tambah Preset Kalimat")
        }
    }

    if (showEditDialog) {
        var labelText by remember(editingPreset) { mutableStateOf(editingPreset?.label.orEmpty()) }
        var templateText by remember(editingPreset) { mutableStateOf(editingPreset?.template ?: "QRIS masuk {nominal} rupiah di {toko}") }
        val labelErr = QrisPhraseStore.validateLabel(labelText, presets, excludeId = editingPreset?.id)
        val templateErr = QrisPhraseStore.validateTemplate(templateText)

        AppDialog(
            visible = true,
            onDismiss = {
                showEditDialog = false
                editingPreset = null
            },
            title = if (editingPreset == null) "Preset Kalimat Baru" else "Edit Preset Kalimat"
        ) {
            OutlinedTextField(
                value = labelText,
                onValueChange = { labelText = it.take(32) },
                label = { RequiredLabel("Nama Preset") },
                isError = labelErr != null && labelText.isNotEmpty(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (labelText.isNotEmpty()) FieldErrorText(labelErr)

            OutlinedTextField(
                value = templateText,
                onValueChange = { templateText = it.take(160) },
                label = { RequiredLabel("Template ({nominal}, {aplikasi}, {toko})") },
                isError = templateErr != null && templateText.isNotEmpty(),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (templateText.isNotEmpty()) FieldErrorText(templateErr)

            if (templateErr == null) {
                Text(
                    text = "Pratinjau: \"${QrisPhraseRenderer.render(templateText, 25_000L, "GoPay", settings.storeName)}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandColors.SuccessSoft
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        showEditDialog = false
                        editingPreset = null
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Simpan",
                    enabled = labelErr == null && templateErr == null,
                    onClick = {
                        val saved = QrisPhrasePreset(
                            id = editingPreset?.id ?: QrisPhraseStore.newId(),
                            label = labelText.trim(),
                            template = templateText.trim(),
                            isSelectedForRandom = editingPreset?.isSelectedForRandom ?: false,
                            isBuiltIn = editingPreset?.isBuiltIn ?: false
                        )
                        val updated = if (presets.any { it.id == saved.id }) {
                            presets.map { if (it.id == saved.id) saved else it }
                        } else {
                            presets + saved
                        }
                        onUpdate {
                            it.copy(
                                qrisPhrasePresetsJson = QrisPhraseStore.toJson(updated),
                                qrisActivePhrasePresetId = saved.id
                            )
                        }
                        showEditDialog = false
                        editingPreset = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    deletingPreset?.let { target ->
        AppDialog(
            visible = true,
            onDismiss = { deletingPreset = null },
            title = "Hapus Preset Kalimat?"
        ) {
            Text("Preset \"${target.label}\" akan dihapus.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { deletingPreset = null },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Hapus",
                    onClick = {
                        val updated = presets.filterNot { it.id == target.id }
                        onUpdate {
                            it.copy(
                                qrisPhrasePresetsJson = QrisPhraseStore.toJson(updated),
                                qrisActivePhrasePresetId = if (it.qrisActivePhrasePresetId == target.id) {
                                    updated.firstOrNull()?.id.orEmpty()
                                } else it.qrisActivePhrasePresetId
                            )
                        }
                        deletingPreset = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
