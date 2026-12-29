package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.VoicePackAssembler
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceBlock
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceStore
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface

/**
 * Sheet editor puzzle urutan klip suara Sound Pack.
 * Wajib dipasang di luar Column(Modifier.verticalScroll()), misal di root Box.
 */
@Composable
fun VoiceSequenceEditorSheet(
    visible: Boolean,
    initialSequence: List<VoiceSequenceBlock>,
    customTokens: List<CustomVoiceToken>,
    onTestSequence: (List<VoiceSequenceBlock>) -> Unit,
    onSave: (List<VoiceSequenceBlock>) -> Unit,
    onDismiss: () -> Unit,
    onRegisterOverlay: ((Boolean) -> Unit)? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    var draft by remember(visible, initialSequence) {
        mutableStateOf(VoiceSequenceStore.normalizeSequence(initialSequence))
    }
    var showAddMenu by remember { mutableStateOf(false) }
    var draggingBlockId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val labelMap = remember(customTokens) {
        buildMap {
            put(VoiceSequenceStore.NOMINAL_ANCHOR, "Nominal Rupiah (Wajib)")
            VoicePackAssembler.STANDARD_TOKENS.forEach { (k, v) -> put(k, v) }
            customTokens.forEach { put(it.tokenKey, "${it.label} (Custom)") }
        }
    }

    val previewTokens = remember(draft) {
        VoicePackAssembler.tokenizeWithSequence(25_000L, draft)
            .joinToString(" → ") { tok ->
                if (tok == "dua" || tok == "puluh" || tok == "lima" || tok == "ribu") "[$tok]" else tok
            }
    }

    val addableOptions = remember(customTokens) {
        buildList {
            VoicePackAssembler.STANDARD_TOKENS.forEach { (k, v) -> add(k to v) }
            customTokens.forEach { add(it.tokenKey to "${it.label} (Custom)") }
        }
    }

    AppSheet(
        visible = visible,
        onDismiss = onDismiss,
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Puzzle Urutan Slot Suara",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Text(
                text = "Atur urutan klip Sound Pack saat membaca nominal. Klip opsional yang belum direkam akan dilewati dengan aman.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )

            // Pratinjau live
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 16.dp, elevated = true)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Pratinjau (Rp 25.000):", style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary)
                Text(previewTokens, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.textPrimary)
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                draft.forEachIndexed { idx, block ->
                    val isNominal = block.tokenKey == VoiceSequenceStore.NOMINAL_ANCHOR
                    val isDragging = draggingBlockId == block.blockId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .liquidGlassSurface(cornerRadius = 16.dp, isActive = isNominal || isDragging)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .pointerInput(block.blockId, draft.size) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingBlockId = block.blockId
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            val curIndex = draft.indexOfFirst { it.blockId == block.blockId }
                                            if (curIndex >= 0) {
                                                val stepPx = 150f
                                                if (dragOffsetY > stepPx && curIndex < draft.lastIndex) {
                                                    draft = VoiceSequenceStore.moveBlock(draft, curIndex, curIndex + 1)
                                                    dragOffsetY -= stepPx
                                                } else if (dragOffsetY < -stepPx && curIndex > 0) {
                                                    draft = VoiceSequenceStore.moveBlock(draft, curIndex, curIndex - 1)
                                                    dragOffsetY += stepPx
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggingBlockId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggingBlockId = null
                                            dragOffsetY = 0f
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DragHandle, contentDescription = "Tahan untuk geser blok", tint = tokens.textSecondary)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${block.tokenKey}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = labelMap[block.tokenKey] ?: "Token custom",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNominal) tokens.accentPrimary else tokens.textSecondary
                            )
                        }

                        IconButton(
                            onClick = { draft = VoiceSequenceStore.moveBlock(draft, idx, idx - 1) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan urutan", tint = if (idx > 0) tokens.textPrimary else tokens.dividerColor)
                        }
                        IconButton(
                            onClick = { draft = VoiceSequenceStore.moveBlock(draft, idx, idx + 1) },
                            enabled = idx < draft.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan urutan", tint = if (idx < draft.lastIndex) tokens.textPrimary else tokens.dividerColor)
                        }

                        if (isNominal) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.accentPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "Wajib",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Switch(
                                checked = block.enabled,
                                onCheckedChange = { checked ->
                                    draft = draft.map { if (it.blockId == block.blockId) it.copy(enabled = checked) else it }
                                }
                            )
                            IconButton(onClick = { draft = draft.filterNot { it.blockId == block.blockId } }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus blok", tint = BrandColors.Danger)
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showAddMenu = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Blok")
                    }
                    DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                        addableOptions.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text("$key — $label", style = MaterialTheme.typography.bodySmall) },
                                onClick = {
                                    draft = draft + VoiceSequenceBlock(
                                        blockId = VoiceSequenceStore.newBlockId(),
                                        tokenKey = key,
                                        enabled = true
                                    )
                                    showAddMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { draft = VoiceSequenceStore.defaultSequence() },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset urutan standar", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onTestSequence(VoiceSequenceStore.normalizeSequence(draft)) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tes Susunan")
                }
                CrimsonPillButton(
                    text = "Simpan Urutan",
                    onClick = { onSave(VoiceSequenceStore.normalizeSequence(draft)) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
