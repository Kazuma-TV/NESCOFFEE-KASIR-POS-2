package com.aistudio.nescoffee.kasirpos.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollScheme
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.data.repository.InsufficientBalanceException
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.domain.DailyProfitEntry
import com.aistudio.nescoffee.kasirpos.domain.PayrollCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollRoundingMode
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.FieldErrorText
import com.aistudio.nescoffee.kasirpos.ui.components.OptionalLabel
import com.aistudio.nescoffee.kasirpos.ui.components.RequiredLabel
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ReportPeriod
import com.aistudio.nescoffee.kasirpos.util.Formatters
import com.aistudio.nescoffee.kasirpos.util.PayrollSlipExporter
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

@Composable
internal fun EmployeeFormSheet(
    visible: Boolean,
    initial: EmployeeEntity?,
    onDismiss: () -> Unit,
    onSave: (EmployeeEntity) -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    sharedBoundsKey: String? = null
) {
    val context = LocalContext.current
    var name by remember(visible, initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var role by remember(visible, initial?.id) { mutableStateOf(initial?.role ?: "Barista") }
    var phone by remember(visible, initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var startWorkDate by remember(visible, initial?.id) { mutableStateOf(initial?.startWorkDate.orEmpty()) }
    var scheme by remember(visible, initial?.id) { mutableStateOf(PayrollScheme.normalize(initial?.scheme)) }
    var baseRaw by remember(visible, initial?.id) { mutableStateOf(if ((initial?.baseSalary ?: 0L) > 0L) initial!!.baseSalary.toString() else "") }
    var pctRaw by remember(visible, initial?.id) { mutableStateOf(if ((initial?.percentRate ?: 0.0) > 0.0) initial!!.percentRate.toString() else "") }
    var bonusTargetRaw by remember(visible, initial?.id) { mutableStateOf(if ((initial?.bonusTargetRevenue ?: 0L) > 0L) initial!!.bonusTargetRevenue.toString() else "") }
    var bonusAmtRaw by remember(visible, initial?.id) { mutableStateOf(if ((initial?.bonusAmount ?: 0L) > 0L) initial!!.bonusAmount.toString() else "") }
    var note by remember(visible, initial?.id) { mutableStateOf(initial?.note.orEmpty()) }
    var formErr by remember(visible, initial?.id) { mutableStateOf<String?>(null) }

    AppSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = if (initial == null) "Tambah Karyawan" else "Edit Data Karyawan",
        onRegisterOverlay = onRegisterOverlay,
        sharedBoundsKey = sharedBoundsKey
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; formErr = null },
                label = { RequiredLabel("Nama karyawan") },
                isError = formErr != null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(formErr)
            OutlinedTextField(
                value = role,
                onValueChange = { role = it },
                label = { Text("Posisi") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { OptionalLabel("No. WhatsApp (mis. 0812...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = startWorkDate,
                    onValueChange = { startWorkDate = it.take(10) },
                    label = { OptionalLabel("Mulai Kerja (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance()
                        if (PayrollCalculator.isValidDayKey(startWorkDate)) {
                            val parts = startWorkDate.split("-")
                            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                        }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                startWorkDate = "%04d-%02d-%02d".format(y, m + 1, d)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pilih tanggal mulai kerja", modifier = Modifier.size(18.dp))
                }
            }
            SlidingPillRow(
                items = PayrollScheme.ACTIVE_SCHEMES,
                selectedItem = scheme,
                labelProvider = { PayrollScheme.label(it) },
                onSelect = { scheme = it },
                modifier = Modifier.fillMaxWidth()
            )
            if (scheme != PayrollScheme.PERSEN_LABA) {
                OutlinedTextField(
                    value = baseRaw,
                    onValueChange = { baseRaw = it.filter(Char::isDigit) },
                    label = { Text("Gaji tetap per periode (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (scheme != PayrollScheme.TETAP) {
                OutlinedTextField(
                    value = pctRaw,
                    onValueChange = { pctRaw = it },
                    label = { Text("Persen dari Laba Kotor (Omzet − HPP) %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = bonusTargetRaw,
                onValueChange = { bonusTargetRaw = it.filter(Char::isDigit) },
                label = { OptionalLabel("Target Omzet untuk Bonus (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bonusAmtRaw,
                onValueChange = { bonusAmtRaw = it.filter(Char::isDigit) },
                label = { OptionalLabel("Nominal Bonus Target (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { OptionalLabel("Catatan") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            CrimsonPillButton(
                text = if (initial == null) "Simpan Karyawan" else "Simpan Perubahan",
                onClick = {
                    if (name.isBlank()) {
                        formErr = "Nama karyawan wajib diisi."
                        return@CrimsonPillButton
                    }
                    val cleanDate = startWorkDate.trim().takeIf { PayrollCalculator.isValidDayKey(it) }
                    onSave(
                        (initial ?: EmployeeEntity(name = "", role = "Barista")).copy(
                            name = name.trim(),
                            role = role.trim().ifBlank { "Barista" },
                            phone = phone.trim(),
                            startWorkDate = cleanDate,
                            scheme = scheme,
                            baseSalary = Formatters.parseRupiahInput(baseRaw),
                            percentRate = pctRaw.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0,
                            bonusTargetRevenue = Formatters.parseRupiahInput(bonusTargetRaw),
                            bonusAmount = Formatters.parseRupiahInput(bonusAmtRaw),
                            note = note.trim()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun AccountChoiceRow(
    selectedSource: String,
    kasBalance: Long,
    qrisBalance: Long,
    onSelect: (String) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(FundSource.KAS to kasBalance, FundSource.QRIS to qrisBalance).forEach { (src, bal) ->
            val selected = FundSource.normalize(selectedSource) == src
            Surface(
                onClick = { onSelect(src) },
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .liquidGlassSurface(cornerRadius = 16.dp, isActive = selected, elevated = selected)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        FundSource.label(src),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) tokens.accentPrimary else tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AppMoneyText(
                        amount = bal,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (bal < 0L) BrandColors.Danger else tokens.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PayrollCalculateSheet(
    visible: Boolean,
    employee: EmployeeEntity,
    kasBalance: Long,
    qrisBalance: Long,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    viewModel: ManageViewModel,
    editingRecord: PayrollRecordEntity? = null,
    onDismiss: () -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    onSaved: (Long) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    var selectedPeriod by remember(visible, editingRecord?.id) { mutableStateOf(ReportPeriod.BULAN_INI) }
    val range = remember(visible, selectedPeriod, editingRecord?.id) {
        if (editingRecord != null) editingRecord.startMillis to editingRecord.endMillis
        else selectedPeriod.range()
    }
    var dailyEntries by remember(range.first, range.second) { mutableStateOf<List<DailyProfitEntry>>(emptyList()) }
    var isLoadingDays by remember(range.first, range.second) { mutableStateOf(true) }
    var checkedDayKeys by remember(visible, editingRecord?.id) { mutableStateOf<Set<String>>(emptySet()) }
    var initializedForKey by remember(visible, editingRecord?.id) { mutableStateOf("") }

    val periodFlow = remember(range.first, range.second) {
        viewModel.observeDailyProfitsInRange(range.first, range.second)
    }
    val collectedDays by periodFlow.collectAsStateWithLifecycle(initialValue = null)

    LaunchedEffect(collectedDays, employee.startWorkDate, editingRecord?.id, range.first, range.second) {
        val list = collectedDays
        if (list == null) {
            isLoadingDays = true
        } else {
            dailyEntries = list
            isLoadingDays = false
            val key = "${editingRecord?.id ?: 0L}_${range.first}_${range.second}"
            if (initializedForKey != key) {
                initializedForKey = key
                checkedDayKeys = if (editingRecord != null && editingRecord.checkedDayKeysCsv.isNotBlank()) {
                    editingRecord.checkedDayKeysCsv.split(",").filter { it.isNotBlank() }.toSet()
                } else {
                    PayrollCalculator.defaultCheckedDayKeys(
                        allDayKeys = list.map { it.dayKey },
                        startWorkDate = employee.startWorkDate
                    )
                }
            }
        }
    }

    var showBonusDeduction by remember(visible, editingRecord?.id) {
        mutableStateOf(
            editingRecord != null && (editingRecord.manualBonusAmount > 0L || editingRecord.kasbonDeduction > 0L)
        )
    }
    var manualBonusRaw by remember(visible, editingRecord?.id) {
        mutableStateOf(if ((editingRecord?.manualBonusAmount ?: 0L) > 0L) editingRecord!!.manualBonusAmount.toString() else "")
    }
    var bonusNote by remember(visible, editingRecord?.id) { mutableStateOf(editingRecord?.bonusNote.orEmpty()) }
    var deductionRaw by remember(visible, editingRecord?.id) {
        mutableStateOf(if ((editingRecord?.kasbonDeduction ?: 0L) > 0L) editingRecord!!.kasbonDeduction.toString() else "")
    }
    var deductionNote by remember(visible, editingRecord?.id) { mutableStateOf(editingRecord?.deductionNote.orEmpty()) }
    var note by remember(visible, editingRecord?.id) { mutableStateOf(editingRecord?.note.orEmpty()) }
    var fundSource by remember(visible, editingRecord?.id) {
        mutableStateOf(FundSource.normalize(editingRecord?.fundSource ?: FundSource.KAS))
    }
    var roundingMode by remember(visible, editingRecord?.id) {
        mutableStateOf(
            PayrollRoundingMode.fromId(editingRecord?.roundingMode ?: settings.payrollRoundingMode)
        )
    }
    var roundingStep by remember(visible, editingRecord?.id) {
        mutableLongStateOf(
            (editingRecord?.roundingStep?.takeIf { it > 0L } ?: settings.payrollRoundingStep.takeIf { it > 0L } ?: 1_000L)
        )
    }
    var insufficientError by remember { mutableStateOf<InsufficientBalanceException?>(null) }
    var pendingStatus by remember { mutableStateOf(PayrollStatus.DIBAYAR) }

    val manualBonus = Formatters.parseRupiahInput(manualBonusRaw)
    val deduction = Formatters.parseRupiahInput(deductionRaw)
    val comp = remember(employee, dailyEntries, checkedDayKeys, manualBonus, deduction, roundingMode, roundingStep) {
        PayrollCalculator.calculateDetailed(
            employee = employee,
            dailyEntries = dailyEntries,
            checkedDayKeys = checkedDayKeys,
            manualBonusAmount = manualBonus,
            kasbonDeduction = deduction,
            roundingMode = roundingMode,
            roundingStep = roundingStep
        )
    }

    fun buildRecord(status: String): PayrollRecordEntity {
        val label = editingRecord?.periodLabel ?: selectedPeriod.label
        val now = System.currentTimeMillis()
        return (editingRecord ?: PayrollRecordEntity(
            employeeId = employee.id,
            employeeName = employee.name,
            periodLabel = label,
            startMillis = range.first,
            endMillis = range.second
        )).copy(
            employeeId = employee.id,
            employeeName = employee.name,
            periodLabel = label,
            startMillis = range.first,
            endMillis = range.second,
            revenueBase = comp.revenueBase,
            profitBase = comp.profitBase,
            basePay = comp.basePay,
            commissionPay = comp.commissionPay,
            bonusPay = comp.bonusPay,
            manualBonusAmount = comp.manualBonusPay,
            bonusNote = bonusNote.trim(),
            kasbonDeduction = comp.kasbonDeduction,
            deductionNote = deductionNote.trim(),
            totalPay = comp.totalPay,
            fundSource = FundSource.normalize(fundSource),
            status = status,
            checkedDayKeysCsv = checkedDayKeys.sorted().joinToString(","),
            totalDaysInPeriod = comp.totalDaysInPeriod,
            checkedDaysCount = comp.checkedDaysCount,
            roundingMode = comp.roundingMode,
            roundingStep = comp.roundingStep,
            roundingDelta = comp.roundingDelta,
            note = note.trim(),
            updatedAt = now
        )
    }

    fun submit(status: String, allowNegative: Boolean) {
        pendingStatus = status
        val rec = buildRecord(status)
        if (editingRecord == null) {
            viewModel.savePayrollWithLedger(
                record = rec,
                allowNegativeBalance = allowNegative,
                onSuccess = { savedId ->
                    onSaved(savedId)
                    onDismiss()
                },
                onInsufficientBalance = { insufficientError = it }
            )
        } else {
            viewModel.updatePayrollWithLedger(
                record = rec,
                allowNegativeBalance = allowNegative,
                onSuccess = {
                    onSaved(editingRecord.id)
                    onDismiss()
                },
                onInsufficientBalance = { insufficientError = it }
            )
        }
    }

    AppSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = if (editingRecord == null) "Hitung Gaji • ${employee.name}" else "Edit Riwayat Gaji",
        subtitle = "${employee.role} • ${PayrollScheme.label(employee.scheme)}",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (editingRecord == null) {
                SlidingPillRow(
                    items = ReportPeriod.entries,
                    selectedItem = selectedPeriod,
                    labelProvider = { it.label },
                    onSelect = { selectedPeriod = it },
                    scrollable = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    "Periode: ${editingRecord.periodLabel}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary
                )
            }

            if (isLoadingDays) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandColors.CrimsonMain)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 16.dp)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Hari masuk kerja (${comp.checkedDaysCount}/${comp.totalDaysInPeriod})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Row {
                            TextButton(onClick = { checkedDayKeys = dailyEntries.map { it.dayKey }.toSet() }) {
                                Text("Semua", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { checkedDayKeys = emptySet() }) {
                                Text("Kosong", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    // Gunakan Column ringan (hindari LazyColumn bersarang) di dalam Sheet scrollable
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        dailyEntries.forEach { day ->
                            val isChecked = day.dayKey in checkedDayKeys
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            checkedDayKeys = if (checked) checkedDayKeys + day.dayKey else checkedDayKeys - day.dayKey
                                        }
                                    )
                                    Text(day.dayKey, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                                }
                                Text(
                                    "Laba ${Formatters.formatNumberCompact(day.grossProfit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (day.grossProfit > 0L) BrandColors.SuccessSoft else tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showBonusDeduction = !showBonusDeduction },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (showBonusDeduction) "Sembunyikan Bonus / Potongan" else "+ Tambah Bonus / Potongan")
            }

            if (showBonusDeduction) {
                OutlinedTextField(
                    value = manualBonusRaw,
                    onValueChange = { manualBonusRaw = it.filter(Char::isDigit) },
                    label = { OptionalLabel("Bonus Tambahan (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bonusNote,
                    onValueChange = { bonusNote = it },
                    label = { OptionalLabel("Keterangan bonus") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deductionRaw,
                    onValueChange = { deductionRaw = it.filter(Char::isDigit) },
                    label = { OptionalLabel("Potongan / Kasbon (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deductionNote,
                    onValueChange = { deductionNote = it },
                    label = { OptionalLabel("Keterangan potongan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text("Pembulatan Gaji", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            SlidingPillRow(
                items = PayrollRoundingMode.entries,
                selectedItem = roundingMode,
                labelProvider = { it.label },
                onSelect = { m ->
                    roundingMode = m
                    onUpdateSettings { it.copy(payrollRoundingMode = m.id) }
                },
                scrollable = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (roundingMode != PayrollRoundingMode.TANPA) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PayrollRoundingMode.STEPS.forEach { step ->
                        FilterChip(
                            selected = roundingStep == step,
                            onClick = {
                                roundingStep = step
                                onUpdateSettings { it.copy(payrollRoundingStep = step) }
                            },
                            label = { Text(Formatters.formatRupiah(step), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Rincian perhitungan
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp, elevated = true)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PayrollRow("Omzet (Hari Tercentang)", comp.revenueBase)
                PayrollRow("Laba Kotor (Omzet − HPP)", comp.profitBase)
                HorizontalDivider(color = tokens.dividerColor)
                PayrollRow("Gaji Pokok Prorata", comp.basePay)
                PayrollRow("Komisi (${employee.percentRate}% Laba)", comp.commissionPay)
                if (comp.bonusPay > 0L) PayrollRow("Bonus Target Omzet", comp.bonusPay, BrandColors.SuccessSoft)
                if (comp.manualBonusPay > 0L) PayrollRow("Bonus Tambahan", comp.manualBonusPay, BrandColors.SuccessSoft)
                if (comp.kasbonDeduction > 0L) PayrollRow("Potongan / Kasbon", -comp.kasbonDeduction, BrandColors.Danger)
                if (comp.roundingDelta != 0L) PayrollRow("Pembulatan (${roundingMode.label})", comp.roundingDelta, tokens.accentPrimary)
                HorizontalDivider(color = tokens.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Total Diterima", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    AppMoneyText(
                        amount = comp.totalPay,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary
                    )
                }
            }

            Text("Bayar dari akun", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            AccountChoiceRow(
                selectedSource = fundSource,
                kasBalance = kasBalance,
                qrisBalance = qrisBalance,
                onSelect = { fundSource = it }
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { OptionalLabel("Catatan slip gaji") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { submit(PayrollStatus.DITAHAN, allowNegative = true) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Tahan Dulu")
                }
                CrimsonPillButton(
                    text = "Bayar Sekarang",
                    onClick = { submit(PayrollStatus.DIBAYAR, allowNegative = false) },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }

    insufficientError?.let { err ->
        AppDialog(
            visible = true,
            onDismiss = { insufficientError = null },
            title = "Saldo ${FundSource.label(err.source)} Kurang",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saldo saat ini ${Formatters.formatRupiah(err.currentBalance)}, sedangkan gaji yang akan dibayar ${Formatters.formatRupiah(err.requiredAmount)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            insufficientError = null
                            submit(PayrollStatus.DITAHAN, allowNegative = true)
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Tahan Dulu") }
                    CrimsonPillButton(
                        text = "Lanjut (Saldo Minus)",
                        onClick = {
                            insufficientError = null
                            submit(pendingStatus, allowNegative = true)
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun PayrollRecordDetailSheet(
    record: PayrollRecordEntity,
    employee: EmployeeEntity?,
    storeName: String,
    kasBalance: Long,
    qrisBalance: Long,
    viewModel: ManageViewModel,
    onDismiss: () -> Unit,
    onRequestEdit: (PayrollRecordEntity) -> Unit,
    onRegisterOverlay: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasLinkedLedger by remember(record.id) { mutableStateOf(false) }
    var shareMessage by remember { mutableStateOf("") }
    var paySource by remember(record.id) { mutableStateOf(FundSource.normalize(record.fundSource)) }
    var showPayHeldDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeleteFinalConfirm by remember { mutableStateOf(false) }
    var insufficientError by remember { mutableStateOf<InsufficientBalanceException?>(null) }

    LaunchedEffect(record.id) {
        viewModel.checkHasLinkedLedger(record.id) { hasLinkedLedger = it }
    }

    val status = PayrollStatus.normalize(record.status)

    AppSheet(
        visible = true,
        onDismiss = onDismiss,
        title = "Detail Slip Gaji",
        subtitle = "${record.periodLabel} • ${PayrollStatus.label(status)}",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp, elevated = true)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(record.employeeName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                Text(
                    "${PayrollStatus.label(status)} • ${FundSource.label(record.fundSource)} • ${Formatters.formatDateTime(record.paidAt ?: record.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                if (record.totalDaysInPeriod > 0) {
                    Text(
                        "Kehadiran: ${record.checkedDaysCount}/${record.totalDaysInPeriod} hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                HorizontalDivider(color = tokens.dividerColor)
                if (record.basePay > 0L) PayrollRow("Gaji Pokok", record.basePay)
                if (record.commissionPay > 0L) PayrollRow("Komisi Laba", record.commissionPay)
                if (record.bonusPay > 0L) PayrollRow("Bonus Target", record.bonusPay, BrandColors.SuccessSoft)
                if (record.manualBonusAmount > 0L) {
                    PayrollRow(
                        if (record.bonusNote.isNotBlank()) "Bonus (${record.bonusNote})" else "Bonus Tambahan",
                        record.manualBonusAmount,
                        BrandColors.SuccessSoft
                    )
                }
                if (record.kasbonDeduction > 0L) {
                    PayrollRow(
                        if (record.deductionNote.isNotBlank()) "Potongan (${record.deductionNote})" else "Potongan / Kasbon",
                        -record.kasbonDeduction,
                        BrandColors.Danger
                    )
                }
                if (record.roundingDelta != 0L) {
                    PayrollRow("Pembulatan", record.roundingDelta, tokens.accentPrimary)
                }
                HorizontalDivider(color = tokens.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    AppMoneyText(
                        amount = record.totalPay,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary
                    )
                }
                if (!hasLinkedLedger && status == PayrollStatus.DIBAYAR) {
                    Text(
                        "Catatan legacy: riwayat ini dibuat sebelum v2.0.5 tanpa entri kas tertaut. Membatalkan atau menghapus tidak mengubah saldo kas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandColors.WarningSoft
                    )
                }
            }

            // 3 Tombol Bagikan Slip (WA Teks, PNG, PDF)
            Text("Bagikan Slip Gaji", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val txt = PayrollSlipExporter.formatSlipText(storeName, record, employee)
                        val res = PayrollSlipExporter.shareTextToWhatsapp(context, employee?.phone, txt)
                        shareMessage = if (res.isSuccess) "Membuka WhatsApp..." else "Gagal berbagi: ${res.exceptionOrNull()?.message}"
                    },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kirim WA", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            shareMessage = "Membuat slip PNG..."
                            val pngRes = PayrollSlipExporter.exportSlipPng(context, storeName, record, employee)
                            pngRes.onSuccess { file ->
                                val sRes = PayrollSlipExporter.shareSlipFile(context, file, "image/png", employee?.phone, "Bagikan Slip PNG")
                                shareMessage = if (sRes.isSuccess) "Slip PNG siap dibagikan." else "Gagal bagikan PNG: ${sRes.exceptionOrNull()?.message}"
                            }.onFailure { err ->
                                shareMessage = "Gagal membuat PNG: ${err.message}"
                            }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Slip PNG", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            shareMessage = "Membuat slip PDF..."
                            val pdfRes = PayrollSlipExporter.exportSlipPdf(context, storeName, record, employee)
                            pdfRes.onSuccess { file ->
                                val sRes = PayrollSlipExporter.shareSlipFile(context, file, "application/pdf", employee?.phone, "Bagikan Slip PDF")
                                shareMessage = if (sRes.isSuccess) "Slip PDF siap dibagikan." else "Gagal bagikan PDF: ${sRes.exceptionOrNull()?.message}"
                            }.onFailure { err ->
                                shareMessage = "Gagal membuat PDF: ${err.message}"
                            }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Slip PDF", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            if (shareMessage.isNotBlank()) {
                Text(shareMessage, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }

            if (status == PayrollStatus.DITAHAN) {
                CrimsonPillButton(
                    text = "Bayar Sekarang",
                    onClick = { showPayHeldDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRequestEdit(record)
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Riwayat")
                }
                if (status != PayrollStatus.DIBATALKAN) {
                    OutlinedButton(
                        onClick = { showCancelConfirm = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Batalkan", color = BrandColors.WarningSoft)
                    }
                }
            }

            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = BrandColors.Danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hapus Permanen", color = BrandColors.Danger)
            }
        }
    }

    if (showPayHeldDialog) {
        AppDialog(
            visible = true,
            onDismiss = { showPayHeldDialog = false },
            title = "Bayar Gaji Ditahan",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Total yang akan dibayar: ${Formatters.formatRupiah(record.totalPay)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                AccountChoiceRow(
                    selectedSource = paySource,
                    kasBalance = kasBalance,
                    qrisBalance = qrisBalance,
                    onSelect = { paySource = it }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showPayHeldDialog = false },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Batal") }
                    CrimsonPillButton(
                        text = "Bayar",
                        onClick = {
                            viewModel.payHeldPayroll(
                                recordId = record.id,
                                fundSource = paySource,
                                allowNegativeBalance = false,
                                onSuccess = {
                                    showPayHeldDialog = false
                                    onDismiss()
                                },
                                onInsufficientBalance = { err ->
                                    showPayHeldDialog = false
                                    insufficientError = err
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    insufficientError?.let { err ->
        AppDialog(
            visible = true,
            onDismiss = { insufficientError = null },
            title = "Saldo ${FundSource.label(err.source)} Kurang",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saldo saat ini ${Formatters.formatRupiah(err.currentBalance)}, butuh ${Formatters.formatRupiah(err.requiredAmount)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { insufficientError = null },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Tutup") }
                    CrimsonPillButton(
                        text = "Lanjut (Saldo Minus)",
                        onClick = {
                            insufficientError = null
                            viewModel.payHeldPayroll(record.id, err.source, allowNegativeBalance = true, onSuccess = onDismiss)
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }

    if (showCancelConfirm) {
        AppDialog(
            visible = true,
            onDismiss = { showCancelConfirm = false },
            title = "Batalkan Pembayaran Gaji?",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (hasLinkedLedger) {
                        "Entri pengeluaran kas tertaut sebesar ${Formatters.formatRupiah(record.totalPay)} akan dihapus sehingga saldo ${FundSource.label(record.fundSource)} kembali."
                    } else {
                        "Riwayat ini tidak memiliki entri kas tertaut (data lama/ditahan), sehingga membatalkan tidak mengubah saldo kas."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showCancelConfirm = false },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Tutup") }
                    CrimsonPillButton(
                        text = "Batalkan Gaji",
                        onClick = {
                            showCancelConfirm = false
                            viewModel.cancelPayrollRecord(record.id) { onDismiss() }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AppDialog(
            visible = true,
            onDismiss = { showDeleteConfirm = false },
            title = "Hapus Permanen Riwayat?",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (hasLinkedLedger) {
                        "Riwayat gaji dan entri kas tertaut (${Formatters.formatRupiah(record.totalPay)}) akan dihapus."
                    } else {
                        "Riwayat gaji akan dihapus permanen. Saldo kas tidak berubah karena tidak ada entri kas tertaut."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = false },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Batal") }
                    CrimsonPillButton(
                        text = "Lanjutkan",
                        onClick = {
                            showDeleteConfirm = false
                            showDeleteFinalConfirm = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showDeleteFinalConfirm) {
        AppDialog(
            visible = true,
            onDismiss = { showDeleteFinalConfirm = false },
            title = "Konfirmasi Akhir Hapus",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Tindakan ini tidak dapat dibatalkan. Hapus slip gaji ${record.employeeName} (${record.periodLabel})?",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandColors.Danger
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDeleteFinalConfirm = false },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Batal") }
                    CrimsonPillButton(
                        text = "Ya, Hapus",
                        onClick = {
                            showDeleteFinalConfirm = false
                            viewModel.deletePayrollRecordSafely(record.id) { onDismiss() }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PayrollRow(
    label: String,
    amount: Long,
    valueColor: Color? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, modifier = Modifier.weight(1f))
        AppMoneyText(
            amount = abs(amount),
            prefix = if (amount < 0L) "-Rp " else "Rp ",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor ?: tokens.textPrimary
        )
    }
}
