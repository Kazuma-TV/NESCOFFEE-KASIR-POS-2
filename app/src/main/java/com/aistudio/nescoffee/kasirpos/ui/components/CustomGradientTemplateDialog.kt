package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplate
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplateStore
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.colorToHex
import com.aistudio.nescoffee.kasirpos.ui.theme.parseHexColor

private val GRADIENT_QUICK_SWATCHES = listOf(
    "#C4161C", "#DC2626", "#EA580C", "#D97706", "#CA8A04",
    "#16A34A", "#059669", "#0D9488", "#0284C7", "#2563EB",
    "#4F46E5", "#7C3AED", "#9333EA", "#DB2777", "#5C3A21",
    "#1E293B"
)

@Composable
fun CustomGradientTemplateDialog(
    existingTemplates: List<CustomGradientTemplate>,
    editing: CustomGradientTemplate?,
    defaultLeftHex: String,
    defaultRightHex: String,
    defaultDual: Boolean,
    defaultBlend: Float,
    defaultIntensity: Float,
    onDismiss: () -> Unit,
    onSave: (CustomGradientTemplate) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
    var isDual by remember(editing) { mutableStateOf(editing?.isDualColor ?: defaultDual) }
    var leftHex by remember(editing) { mutableStateOf(editing?.colorLeftHex ?: defaultLeftHex) }
    var rightHex by remember(editing) { mutableStateOf(editing?.colorRightHex ?: defaultRightHex) }
    var blend by remember(editing) { mutableFloatStateOf(editing?.blendIntensity ?: defaultBlend) }
    var intensity by remember(editing) { mutableFloatStateOf(editing?.intensity ?: defaultIntensity) }
    var activeSide by remember { mutableStateOf("LEFT") }

    val nameError = remember(name, existingTemplates, editing) {
        CustomGradientTemplateStore.validateName(name, existingTemplates, excludeId = editing?.id)
    }
    val leftColor = parseHexColor(leftHex, BrandColors.CrimsonMain)
    val rightColor = if (isDual) parseHexColor(rightHex, Color(0xFF0284C7)) else leftColor

    AppDialog(
        visible = true,
        onDismiss = onDismiss,
        title = if (editing == null) "Template Gradasi Baru" else "Edit Template Gradasi"
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.baseBackground)
                .background(
                    if (isDual) {
                        Brush.linearGradient(
                            listOf(
                                leftColor.copy(alpha = intensity.coerceIn(0.15f, 1f)),
                                rightColor.copy(alpha = intensity.coerceIn(0.15f, 1f))
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                leftColor.copy(alpha = intensity.coerceIn(0.15f, 1f)),
                                tokens.baseBackground
                            )
                        )
                    }
                )
                .border(1.dp, tokens.dividerColor, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.ifBlank { "Pratinjau Gradasi" },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(28) },
            label = { RequiredLabel("Nama Template") },
            isError = nameError != null && name.isNotEmpty(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (name.isNotEmpty()) {
            FieldErrorText(nameError)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mode 2 Warna", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                Text(if (isDual) "Padukan kiri & kanan atas" else "Gradasi 1 warna elegan", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
            Switch(checked = isDual, onCheckedChange = { isDual = it })
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = leftHex,
                onValueChange = { raw ->
                    leftHex = raw.take(7).uppercase()
                },
                label = { Text(if (isDual) "Kiri" else "Warna") },
                singleLine = true,
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(leftColor)
                            .border(1.dp, tokens.dividerColor, CircleShape)
                            .clickable { activeSide = "LEFT" }
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            if (isDual) {
                OutlinedButton(
                    onClick = {
                        val tmp = leftHex
                        leftHex = rightHex
                        rightHex = tmp
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Tukar warna kiri dan kanan", modifier = Modifier.size(18.dp))
                }
                OutlinedTextField(
                    value = rightHex,
                    onValueChange = { raw ->
                        rightHex = raw.take(7).uppercase()
                    },
                    label = { Text("Kanan") },
                    singleLine = true,
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(rightColor)
                                .border(1.dp, tokens.dividerColor, CircleShape)
                                .clickable { activeSide = "RIGHT" }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isDual) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { activeSide = "LEFT" },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (activeSide == "LEFT") "• Palet Kiri" else "Palet Kiri")
                }
                OutlinedButton(
                    onClick = { activeSide = "RIGHT" },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (activeSide == "RIGHT") "• Palet Kanan" else "Palet Kanan")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GRADIENT_QUICK_SWATCHES, key = { it }) { hex ->
                val sw = parseHexColor(hex)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(sw)
                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        .clickable {
                            if (activeSide == "RIGHT" && isDual) rightHex = colorToHex(sw)
                            else leftHex = colorToHex(sw)
                        }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Intensitas Gradasi", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary)
            }
            Slider(value = intensity, onValueChange = { intensity = it })
        }

        if (isDual) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Blending 2 Warna", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                    Text("${(blend * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary)
                }
                Slider(value = blend, onValueChange = { blend = it })
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Batal") }
            CrimsonPillButton(
                text = "Simpan",
                enabled = nameError == null,
                onClick = {
                    val normLeft = CustomGradientTemplateStore.normalizeHex(leftHex, "#C4161C")
                    val normRight = if (isDual) CustomGradientTemplateStore.normalizeHex(rightHex, "#0284C7") else normLeft
                    onSave(
                        CustomGradientTemplate(
                            id = editing?.id ?: CustomGradientTemplateStore.newId(),
                            name = name.trim(),
                            isDualColor = isDual,
                            colorLeftHex = normLeft,
                            colorRightHex = normRight,
                            blendIntensity = blend.coerceIn(0f, 1f),
                            intensity = intensity.coerceIn(0f, 1f),
                            createdAt = editing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
