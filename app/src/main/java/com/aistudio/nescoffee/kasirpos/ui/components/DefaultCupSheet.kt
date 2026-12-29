package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.util.Formatters

@Composable
fun DefaultCupSheet(
    visible: Boolean,
    ingredients: List<IngredientEntity>,
    defaultItems: List<DefaultRecipeItemEntity>,
    onDismiss: () -> Unit,
    onSaveItem: (ingredientId: Long, qty: Double) -> Unit,
    onToggleItem: (item: DefaultRecipeItemEntity, active: Boolean) -> Unit,
    onDeleteItem: (id: Long) -> Unit,
    onRegisterOverlay: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val ingredientsById = remember(ingredients) { ingredients.associateBy { it.id } }
    val activeIngs = remember(ingredients) { ingredients.filter { it.isActive }.ifEmpty { ingredients } }

    var selectedIngId by remember(visible, activeIngs) { mutableStateOf(activeIngs.firstOrNull()?.id) }
    var qtyRaw by remember(visible) { mutableStateOf("") }
    var err by remember(visible) { mutableStateOf<String?>(null) }

    val totalPackagingCost = remember(defaultItems, ingredientsById) {
        defaultItems.filter { it.isActive }.sumOf { def ->
            val ing = ingredientsById[def.ingredientId]
            val perUnit = if (ing == null) 0.0 else if (ing.avgCostPerUnit > 0.0) ing.avgCostPerUnit else ing.unitCost.toDouble()
            (perUnit * def.quantity).toLong().coerceAtLeast(0L)
        }
    }

    AppSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = "Resep Default Cup",
        subtitle = "Berlaku otomatis untuk semua menu (bisa dikecualikan per menu)",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 16.dp, elevated = true)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Estimasi Biaya Kemasan/Cup", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                AppMoneyText(amount = totalPackagingCost, color = tokens.accentPrimary)
            }

            if (defaultItems.isEmpty()) {
                Text(
                    "Belum ada bahan Default Cup. Tambahkan cup, tutup, sedotan, atau es batu agar otomatis terhitung di setiap menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            } else {
                defaultItems.forEach { item ->
                    val ing = ingredientsById[item.ingredientId]
                    val perUnit = if (ing == null) 0.0 else if (ing.avgCostPerUnit > 0.0) ing.avgCostPerUnit else ing.unitCost.toDouble()
                    val itemCost = (perUnit * item.quantity).toLong().coerceAtLeast(0L)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                ing?.name ?: "Bahan #${item.ingredientId}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (item.isActive) tokens.textPrimary else tokens.textSecondary
                            )
                            Text(
                                "${Formatters.formatQty(item.quantity)} ${ing?.unit ?: ""} • ${Formatters.formatRupiah(itemCost)}/cup",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = item.isActive,
                            onCheckedChange = { onToggleItem(item, it) }
                        )
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus bahan default", tint = BrandColors.Danger)
                        }
                    }
                }
            }

            HorizontalDivider(color = tokens.dividerColor)
            Text("Tambah / Perbarui Bahan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)

            if (activeIngs.isEmpty()) {
                Text("Belum ada bahan baku. Tambahkan dulu di layar Stok.", style = MaterialTheme.typography.bodySmall, color = BrandColors.WarningSoft)
            } else {
                val chosen = activeIngs.firstOrNull { it.id == selectedIngId } ?: activeIngs.first()
                SlidingPillRow(
                    items = activeIngs,
                    selectedItem = chosen,
                    labelProvider = { it.name },
                    onSelect = { selectedIngId = it.id; err = null },
                    scrollable = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = qtyRaw,
                        onValueChange = { qtyRaw = it; err = null },
                        label = { Text("Takaran (${chosen.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val qty = qtyRaw.replace(',', '.').toDoubleOrNull() ?: 0.0
                            if (qty <= 0.0) {
                                err = "Takaran harus lebih dari 0."
                                return@OutlinedButton
                            }
                            onSaveItem(chosen.id, qty)
                            qtyRaw = ""
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("+ Simpan")
                    }
                }
                FieldErrorText(err)
            }
        }
    }
}
