package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.domain.UnitPriceCalcResult
import com.aistudio.nescoffee.kasirpos.domain.UnitPriceCalculator
import com.aistudio.nescoffee.kasirpos.domain.UnitPriceMode
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.util.Formatters

@Composable
fun RequiredLabel(text: String) {
    Text(
        buildAnnotatedString {
            append(text)
            append(" ")
            withStyle(SpanStyle(color = BrandColors.Danger, fontWeight = FontWeight.Bold)) {
                append("*")
            }
        }
    )
}

@Composable
fun OptionalLabel(text: String) {
    val tokens = LocalLiquidGlassTokens.current
    Text(
        buildAnnotatedString {
            append(text)
            append(" ")
            withStyle(SpanStyle(color = tokens.textSecondary)) {
                append("(Opsional)")
            }
        }
    )
}

@Composable
fun FieldErrorText(message: String?, modifier: Modifier = Modifier) {
    if (!message.isNullOrBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = BrandColors.Danger,
            modifier = modifier.padding(start = 6.dp, top = 2.dp)
        )
    }
}

@Composable
fun BukaKasirDialog(
    visible: Boolean,
    dayKey: String,
    initialOpeningCash: Long,
    initialNote: String = "",
    onDismiss: () -> Unit,
    onSave: (openingCash: Long, note: String) -> Unit
) {
    var cashRaw by remember(visible, initialOpeningCash) {
        mutableStateOf(if (initialOpeningCash > 0L) initialOpeningCash.toString() else "")
    }
    var note by remember(visible, initialNote) { mutableStateOf(initialNote) }
    var errorMsg by remember(visible) { mutableStateOf<String?>(null) }
    val tokens = LocalLiquidGlassTokens.current

    AppDialog(
        visible = visible,
        onDismiss = onDismiss,
        title = "Buka Kasir • Modal Laci ($dayKey)"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Uang modal laci dihitung terpisah dan berada di luar saldo Uang Kas toko. Dipakai untuk menghitung setoran bersih saat Tutup Kasir.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            OutlinedTextField(
                value = cashRaw,
                onValueChange = {
                    cashRaw = it.filter { c -> c.isDigit() }
                    errorMsg = null
                },
                label = { RequiredLabel("Modal Uang Laci (Rp)") },
                isError = errorMsg != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(errorMsg)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { OptionalLabel("Catatan shift") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
                CrimsonPillButton(
                    text = "Simpan Modal",
                    onClick = {
                        if (cashRaw.isBlank()) {
                            errorMsg = "Masukkan nominal modal laci (isi 0 jika kosong)."
                            return@CrimsonPillButton
                        }
                        val amount = Formatters.parseRupiahInput(cashRaw)
                        if (amount < 0L) {
                            errorMsg = "Nominal modal tidak boleh negatif."
                            return@CrimsonPillButton
                        }
                        onSave(amount, note.trim())
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitPriceCalculatorSection(
    stockUnit: String,
    onApply: (totalBaseQty: Double, totalPrice: Long, costPerUnit: Long, purchaseUnit: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    var expanded by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(UnitPriceMode.PACKAGE_TOTAL) }
    var purchaseUnit by remember(stockUnit) { mutableStateOf(stockUnit.ifBlank { "Bungkus" }) }
    var qtyRaw by remember { mutableStateOf("1") }
    var contentRaw by remember { mutableStateOf("1") }
    var priceRaw by remember { mutableStateOf("") }

    val qty = qtyRaw.replace(',', '.').toDoubleOrNull() ?: 0.0
    val content = contentRaw.replace(',', '.').toDoubleOrNull() ?: 1.0
    val price = Formatters.parseRupiahInput(priceRaw)

    val result: UnitPriceCalcResult = remember(mode, qty, content, price, purchaseUnit, stockUnit) {
        UnitPriceCalculator.calculate(
            mode = mode,
            packageCount = qty,
            contentPerPackage = content,
            enteredPrice = price,
            purchaseUnit = purchaseUnit,
            stockUnit = stockUnit.ifBlank { purchaseUnit }
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { expanded = !expanded },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Calculate, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (expanded) "Sembunyikan Kalkulator Harga Satuan" else "Kalkulator Harga Satuan")
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SlidingPillRow(
                    items = UnitPriceMode.entries,
                    selectedItem = mode,
                    labelProvider = {
                        if (it == UnitPriceMode.PACKAGE_TOTAL) "Total Paket" else "Per Satuan"
                    },
                    onSelect = { mode = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Satuan Beli", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    UnitPriceCalculator.quickUnits.forEach { u ->
                        FilterChip(
                            selected = purchaseUnit.equals(u, ignoreCase = true),
                            onClick = { purchaseUnit = u },
                            label = { Text(u, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyRaw,
                        onValueChange = { qtyRaw = it },
                        label = { Text("Jumlah ($purchaseUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = contentRaw,
                        onValueChange = { contentRaw = it },
                        label = { Text("Isi per $purchaseUnit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = priceRaw,
                    onValueChange = { priceRaw = it.filter { c -> c.isDigit() } },
                    label = {
                        Text(if (mode == UnitPriceMode.PACKAGE_TOTAL) "Total Harga Beli (Rp)" else "Harga per $purchaseUnit (Rp)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val conv = UnitPriceCalculator.resolveConversion(purchaseUnit, stockUnit)
                if (conv.note.isNotBlank()) {
                    Text(
                        text = "Konversi otomatis: ${conv.note}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandColors.SuccessSoft
                    )
                }

                if (result.isValid && priceRaw.isNotBlank()) {
                    Text(
                        text = result.formulaPreview,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    CrimsonPillButton(
                        text = "Pakai Hasil Perhitungan",
                        onClick = {
                            onApply(
                                result.totalQtyInBaseUnit,
                                result.totalPrice,
                                result.costPerBaseUnit.toLong(),
                                purchaseUnit
                            )
                            expanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (!result.isValid && priceRaw.isNotBlank()) {
                    FieldErrorText(result.errorMessage)
                }
            }
        }
    }
}
