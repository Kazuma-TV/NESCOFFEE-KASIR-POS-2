package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.aistudio.nescoffee.kasirpos.audio.BulkMatchStatus
import com.aistudio.nescoffee.kasirpos.audio.BulkVoiceCandidate
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeValidator
import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.VoiceClipAutoMatcher
import com.aistudio.nescoffee.kasirpos.audio.VoicePackAssembler
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceStore
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface

/**
 * Preview pemetaan impor audio massal (Cocok / Konflik / Belum Cocok / Ditolak)
 * lengkap dengan opsi auto-create token custom & tambah otomatis ke Puzzle Urutan.
 */
@Composable
fun VoiceBulkImportSheet(
    visible: Boolean,
    initialCandidates: List<BulkVoiceCandidate>,
    existingCustomTokens: List<CustomVoiceToken>,
    onCommit: (
        mappedItems: List<BulkVoiceCandidate>,
        autoCreateCustom: Boolean,
        appendCustomToSequence: Boolean
    ) -> Unit,
    onDismiss: () -> Unit,
    onRegisterOverlay: ((Boolean) -> Unit)? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    var rows by remember(visible, initialCandidates) {
        mutableStateOf(VoiceClipAutoMatcher.resolveConflictStatuses(initialCandidates))
    }
    var autoCreateCustom by remember(visible) { mutableStateOf(true) }
    var appendToSequence by remember(visible) { mutableStateOf(false) }
    var openMenuForId by remember { mutableStateOf<String?>(null) }

    val availableTargets = remember(existingCustomTokens) {
        buildList {
            VoicePackAssembler.STANDARD_TOKENS.forEach { (k, v) -> add(k to v) }
            existingCustomTokens.forEach { add(it.tokenKey to "${it.label} (Custom)") }
        }
    }

    val matchedCount = rows.count { it.status == BulkMatchStatus.MATCHED }
    val conflictCount = rows.count { it.status == BulkMatchStatus.CONFLICT }
    val unmatchedValidCount = rows.count { it.status == BulkMatchStatus.UNMATCHED && it.suggestedCustomKey.isNotBlank() }
    val rejectedCount = rows.count { it.status == BulkMatchStatus.REJECTED }
    val canCommit = conflictCount == 0 && (matchedCount > 0 || (autoCreateCustom && unmatchedValidCount > 0))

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
                text = "Pratinjau Impor Massal (${rows.size} file)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Text(
                text = "Cocok: $matchedCount • Konflik: $conflictCount • Belum Cocok: $unmatchedValidCount • Ditolak: $rejectedCount",
                style = MaterialTheme.typography.labelSmall,
                color = if (conflictCount > 0) BrandColors.WarningSoft else tokens.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 14.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Buat token custom otomatis", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                    Text("Untuk file \"Belum Cocok\" dengan slug valid", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
                Switch(checked = autoCreateCustom, onCheckedChange = { autoCreateCustom = it })
            }

            if (autoCreateCustom) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = appendToSequence, onCheckedChange = { appendToSequence = it })
                    Text("Tambahkan token custom baru ke Puzzle Urutan", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { row ->
                    val badgeColor = when (row.status) {
                        BulkMatchStatus.MATCHED -> BrandColors.SuccessSoft
                        BulkMatchStatus.CONFLICT -> BrandColors.WarningSoft
                        BulkMatchStatus.UNMATCHED -> tokens.accentPrimary
                        BulkMatchStatus.REJECTED -> BrandColors.Danger
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp, isActive = row.status == BulkMatchStatus.MATCHED)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.displayName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                val durText = row.durationMs?.let { CustomChimeValidator.formatDurationSeconds(it) } ?: "—"
                                Text("$durText • ${(row.sizeBytes / 1024).coerceAtLeast(1)} KB", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = row.status.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (row.status == BulkMatchStatus.REJECTED) {
                            Text(row.errorReason ?: "File tidak memenuhi syarat.", style = MaterialTheme.typography.labelSmall, color = BrandColors.Danger)
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { openMenuForId = row.id },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (!row.matchedTokenKey.isNullOrBlank()) "Target: ${row.matchedTokenKey}" else "Pilih Target Manual / Lewati",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                DropdownMenu(
                                    expanded = openMenuForId == row.id,
                                    onDismissRequest = { openMenuForId = null }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("— Kosongkan / Buat Custom / Lewati —", style = MaterialTheme.typography.bodySmall) },
                                        onClick = {
                                            rows = VoiceClipAutoMatcher.resolveConflictStatuses(
                                                rows.map { if (it.id == row.id) it.copy(matchedTokenKey = null) else it }
                                            )
                                            openMenuForId = null
                                        }
                                    )
                                    availableTargets.forEach { (key, label) ->
                                        DropdownMenuItem(
                                            text = { Text("$key — $label", style = MaterialTheme.typography.bodySmall) },
                                            onClick = {
                                                rows = VoiceClipAutoMatcher.resolveConflictStatuses(
                                                    rows.map { if (it.id == row.id) it.copy(matchedTokenKey = key) else it }
                                                )
                                                openMenuForId = null
                                            }
                                        )
                                    }
                                }
                            }
                            if (row.status == BulkMatchStatus.UNMATCHED && autoCreateCustom) {
                                val keyValid = VoiceSequenceStore.isValidCustomTokenKey(row.suggestedCustomKey)
                                OutlinedTextField(
                                    value = row.suggestedCustomKey,
                                    onValueChange = { raw ->
                                        val clean = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(32)
                                        rows = rows.map { if (it.id == row.id) it.copy(suggestedCustomKey = clean, customLabel = clean.replace('_', ' ')) else it }
                                    },
                                    label = { Text("Slug Token Custom (a-z, 0-9, _)") },
                                    isError = !keyValid,
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = if (conflictCount > 0) "Selesaikan Konflik" else "Impor Sekarang",
                    enabled = canCommit,
                    onClick = { onCommit(rows, autoCreateCustom, appendToSequence) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.width(1.dp))
        }
    }
}
