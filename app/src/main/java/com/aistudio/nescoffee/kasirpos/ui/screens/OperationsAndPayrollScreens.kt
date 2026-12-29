package com.aistudio.nescoffee.kasirpos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollScheme
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoType
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.domain.CashBalanceCalculator
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.BukaKasirDialog
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.EmptyStateCard
import com.aistudio.nescoffee.kasirpos.ui.components.FieldErrorText
import com.aistudio.nescoffee.kasirpos.ui.components.ManagePromoGroupsSheet
import com.aistudio.nescoffee.kasirpos.ui.components.OptionalLabel
import com.aistudio.nescoffee.kasirpos.ui.components.RequiredLabel
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.motion.sharedContainerBounds
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.PayrollDetailState
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ReportPeriod
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow

private enum class KasFilter(val label: String) {
    SEMUA("Semua"),
    KAS("Uang Kas"),
    QRIS("Uang QRIS")
}

@Composable
fun KasScreen(
    viewModel: ManageViewModel,
    onRegisterOverlay: (Boolean) -> Unit,
    onOpenTutupKasir: () -> Unit = {},
    onOpenEmployee: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val ledger by viewModel.cashLedger.collectAsStateWithLifecycle()
    val sessions by viewModel.cashierSessions.collectAsStateWithLifecycle()
    val todayKey = remember { Formatters.dayKey() }
    val todaySession = remember(sessions, todayKey) { sessions.firstOrNull { it.dayKey == todayKey } }

    var showAdd by remember { mutableStateOf(false) }
    var showBukaKasir by remember { mutableStateOf(false) }
    var correctionSource by remember { mutableStateOf<String?>(null) }
    var editingEntry by remember { mutableStateOf<CashLedgerEntity?>(null) }
    var filter by remember { mutableStateOf(KasFilter.SEMUA) }

    val kasBalance = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.KAS) }
    val qrisBalance = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.QRIS) }
    val shownLedger = remember(ledger, filter) {
        when (filter) {
            KasFilter.SEMUA -> ledger
            KasFilter.KAS -> ledger.filter { FundSource.normalize(it.source) == FundSource.KAS }
            KasFilter.QRIS -> ledger.filter { FundSource.normalize(it.source) == FundSource.QRIS }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_kas"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassSurface(cornerRadius = 20.dp, elevated = true)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Uang Kas", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                AppMoneyText(
                    amount = kasBalance,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                OutlinedButton(
                    onClick = { correctionSource = FundSource.KAS },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Koreksi Saldo", style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassSurface(cornerRadius = 20.dp, elevated = true)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Uang QRIS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                AppMoneyText(
                    amount = qrisBalance,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accentPrimary
                )
                OutlinedButton(
                    onClick = { correctionSource = FundSource.QRIS },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Koreksi Saldo", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Info non-saldo: Uang Laci Hari Ini (terpisah dari saldo Uang Kas toko)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 18.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Uang Laci Hari Ini • Di luar saldo Uang Kas", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                AppMoneyText(
                    amount = todaySession?.openingCash ?: 0L,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (todaySession != null) tokens.textPrimary else BrandColors.WarningSoft
                )
            }
            OutlinedButton(
                onClick = { showBukaKasir = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (todaySession == null) "Buka Kasir" else "Edit")
            }
        }

        CrimsonPillButton(
            text = "+ Catat Mutasi Kas",
            icon = Icons.Rounded.Add,
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().sharedContainerBounds(key = "fab_add_kas")
        )

        SlidingPillRow(
            items = KasFilter.entries,
            selectedItem = filter,
            labelProvider = { it.label },
            onSelect = { filter = it },
            modifier = Modifier.fillMaxWidth()
        )

        if (shownLedger.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.AccountBalanceWallet,
                message = "Belum ada mutasi pada filter ini.",
                ctaLabel = "+ Catat Mutasi Pertama",
                onCtaClick = { showAdd = true }
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(shownLedger, key = { it.id }, contentType = { "cash_row" }) { entry ->
                    val signedAmount = CashBalanceCalculator.signedAmount(entry)
                    val isLocked = CashBalanceCalculator.isLockedAutoEntry(entry)
                    Surface(
                        onClick = { if (!isLocked) editingEntry = entry },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 18.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.note.ifBlank { CashBalanceCalculator.typeLabel(entry.type) },
                                        color = tokens.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${FundSource.label(entry.source)} • ${CashBalanceCalculator.typeLabel(entry.type)} • ${Formatters.formatDateTime(entry.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                AppMoneyText(
                                    amount = signedAmount,
                                    color = if (signedAmount < 0L) BrandColors.Danger else BrandColors.SuccessSoft
                                )
                            }
                            if (isLocked) {
                                val isPayroll = CashBalanceCalculator.isPayrollEntry(entry)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Lock, contentDescription = "Entri otomatis terkunci", tint = tokens.textSecondary)
                                        Text(
                                            if (isPayroll) "Gaji Karyawan • Terkunci" else "Otomatis • Terkunci",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    when {
                                        isPayroll && entry.relatedPayrollId != null -> {
                                            TextButton(onClick = {
                                                viewModel.findEmployeeIdForPayroll(entry.relatedPayrollId) { empId ->
                                                    if (empId != null) onOpenEmployee(empId)
                                                }
                                            }) {
                                                Text("Buka Karyawan", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        entry.type == CashLedgerType.TUTUP_KASIR_KAS || entry.type == CashLedgerType.TUTUP_KASIR_QRIS -> {
                                            TextButton(onClick = onOpenTutupKasir) {
                                                Text("Buka Tutup Kasir", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingEntry = entry }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null)
                                        Text(" Edit / Hapus", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    var type by remember { mutableStateOf(CashLedgerType.MODAL) }
    var source by remember { mutableStateOf(FundSource.KAS) }
    var amountRaw by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var amountErr by remember { mutableStateOf<String?>(null) }
    AppSheet(
        visible = showAdd,
        onDismiss = { showAdd = false; amountErr = null },
        title = "Catat Mutasi Kas",
        onRegisterOverlay = onRegisterOverlay,
        sharedBoundsKey = "fab_add_kas"
    ) {
        Column(modifier = Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SlidingPillRow(
                items = listOf(CashLedgerType.MODAL, CashLedgerType.MASUK, CashLedgerType.KELUAR),
                selectedItem = type,
                labelProvider = { it.lowercase().replaceFirstChar(Char::uppercase) },
                onSelect = { type = it },
                modifier = Modifier.fillMaxWidth()
            )
            SlidingPillRow(
                items = listOf(FundSource.KAS, FundSource.QRIS),
                selectedItem = source,
                labelProvider = { FundSource.label(it) },
                onSelect = { source = it },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountRaw,
                onValueChange = { amountRaw = it.filter { c -> c.isDigit() }; amountErr = null },
                label = { RequiredLabel("Nominal (Rp)") },
                isError = amountErr != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(amountErr)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { OptionalLabel("Keterangan") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            CrimsonPillButton(
                text = "Simpan",
                onClick = {
                    val amount = Formatters.parseRupiahInput(amountRaw)
                    if (amount <= 0L) {
                        amountErr = "Nominal harus lebih dari Rp 0."
                        return@CrimsonPillButton
                    }
                    viewModel.saveCashLedger(type, source, amount, note)
                    amountRaw = ""; note = ""; showAdd = false
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    BukaKasirDialog(
        visible = showBukaKasir,
        dayKey = todayKey,
        initialOpeningCash = todaySession?.openingCash ?: 0L,
        initialNote = todaySession?.note.orEmpty(),
        onDismiss = { showBukaKasir = false },
        onSave = { openingCash, sNote ->
            viewModel.saveCashierSession(todayKey, openingCash, sNote)
        }
    )

    // Dialog Koreksi Saldo Aktual (Uang Kas / Uang QRIS)
    correctionSource?.let { src ->
        val currentSys = if (src == FundSource.QRIS) qrisBalance else kasBalance
        var actualRaw by remember(src) { mutableStateOf(currentSys.coerceAtLeast(0L).toString()) }
        var corrNote by remember(src) { mutableStateOf("") }
        var corrErr by remember(src) { mutableStateOf<String?>(null) }
        val actualVal = Formatters.parseRupiahInput(actualRaw)
        val delta = actualVal - currentSys
        AppDialog(
            visible = true,
            onDismiss = { correctionSource = null },
            title = "Koreksi Saldo ${FundSource.label(src)}"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo sistem saat ini: ${Formatters.formatRupiah(currentSys)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                OutlinedTextField(
                    value = actualRaw,
                    onValueChange = { actualRaw = it.filter { c -> c.isDigit() }; corrErr = null },
                    label = { RequiredLabel("Saldo aktual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Selisih dicatat: ${if (delta > 0L) "+" else ""}${Formatters.formatRupiah(delta)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        delta > 0L -> BrandColors.SuccessSoft
                        delta < 0L -> BrandColors.Danger
                        else -> tokens.textSecondary
                    }
                )
                OutlinedTextField(
                    value = corrNote,
                    onValueChange = { corrNote = it },
                    label = { OptionalLabel("Alasan koreksi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(corrErr)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { correctionSource = null }, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Batal")
                    }
                    CrimsonPillButton(
                        text = "Simpan Koreksi",
                        onClick = {
                            if (delta == 0L) {
                                corrErr = "Saldo aktual sama dengan sistem."
                                return@CrimsonPillButton
                            }
                            viewModel.saveBalanceCorrection(src, actualVal, corrNote) {
                                correctionSource = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Sheet Edit / Hapus Mutasi Manual
    editingEntry?.let { entry ->
        var eType by remember(entry.id) { mutableStateOf(entry.type) }
        var eSource by remember(entry.id) { mutableStateOf(FundSource.normalize(entry.source)) }
        var eAmountRaw by remember(entry.id) { mutableStateOf(kotlin.math.abs(entry.amount).toString()) }
        var eNegative by remember(entry.id) { mutableStateOf(entry.amount < 0L) }
        var eNote by remember(entry.id) { mutableStateOf(entry.note) }
        var eErr by remember(entry.id) { mutableStateOf<String?>(null) }
        AppSheet(
            visible = true,
            onDismiss = { editingEntry = null },
            title = "Edit Mutasi Kas",
            subtitle = CashBalanceCalculator.typeLabel(entry.type),
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(modifier = Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (entry.type != CashLedgerType.KOREKSI_SALDO) {
                    SlidingPillRow(
                        items = listOf(CashLedgerType.MODAL, CashLedgerType.MASUK, CashLedgerType.KELUAR),
                        selectedItem = eType,
                        labelProvider = { CashBalanceCalculator.typeLabel(it) },
                        onSelect = { eType = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    SlidingPillRow(
                        items = listOf(false, true),
                        selectedItem = eNegative,
                        labelProvider = { if (it) "Kurang (−)" else "Tambah (+)" },
                        onSelect = { eNegative = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                SlidingPillRow(
                    items = listOf(FundSource.KAS, FundSource.QRIS),
                    selectedItem = eSource,
                    labelProvider = { FundSource.label(it) },
                    onSelect = { eSource = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eAmountRaw,
                    onValueChange = { eAmountRaw = it.filter { c -> c.isDigit() }; eErr = null },
                    label = { RequiredLabel("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(eErr)
                OutlinedTextField(
                    value = eNote,
                    onValueChange = { eNote = it },
                    label = { OptionalLabel("Keterangan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteManualCashLedger(entry.id) { editingEntry = null }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BrandColors.Danger)
                        Text(" Hapus", color = BrandColors.Danger)
                    }
                    CrimsonPillButton(
                        text = "Simpan",
                        onClick = {
                            val absAmt = Formatters.parseRupiahInput(eAmountRaw)
                            if (absAmt <= 0L) {
                                eErr = "Nominal harus > Rp 0."
                                return@CrimsonPillButton
                            }
                            val signed = if (entry.type == CashLedgerType.KOREKSI_SALDO && eNegative) -absAmt else absAmt
                            viewModel.updateManualCashLedger(entry.id, eType, eSource, signed, eNote) {
                                editingEntry = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun PengeluaranScreen(
    viewModel: ManageViewModel,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    val total = remember(expenses) { expenses.sumOf { it.amount } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_pengeluaran")
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(18.dp)
        ) {
            Text("Total Pengeluaran Tercatat", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            AppMoneyText(amount = total, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = BrandColors.Danger)
            Text("Pengeluaran mengurangi saldo toko (bukan uang laci harian).", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        CrimsonPillButton(
            text = "+ Catat Pengeluaran",
            icon = Icons.Rounded.Add,
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().sharedContainerBounds(key = "fab_add_pengeluaran")
        )

        if (expenses.isEmpty()) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                message = "Belum ada pengeluaran operasional yang dicatat.",
                ctaLabel = "+ Catat Pengeluaran",
                onCtaClick = { showAdd = true }
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(expenses, key = { it.id }, contentType = { "expense_row" }) { exp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 18.dp)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${exp.category} • ${FundSource.label(exp.source)} • ${Formatters.formatDateTime(exp.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        AppMoneyText(amount = exp.amount, color = BrandColors.Danger)
                        IconButton(onClick = { viewModel.deleteExpense(exp.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus pengeluaran", tint = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Operasional") }
    var source by remember { mutableStateOf(FundSource.KAS) }
    var amountRaw by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var titleErr by remember { mutableStateOf<String?>(null) }
    var amtErr by remember { mutableStateOf<String?>(null) }
    AppSheet(
        visible = showAdd,
        onDismiss = { showAdd = false; titleErr = null; amtErr = null },
        title = "Catat Pengeluaran",
        onRegisterOverlay = onRegisterOverlay,
        sharedBoundsKey = "fab_add_pengeluaran"
    ) {
        Column(modifier = Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleErr = null },
                label = { RequiredLabel("Nama pengeluaran") },
                isError = titleErr != null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(titleErr)
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            SlidingPillRow(
                items = listOf(FundSource.KAS, FundSource.QRIS),
                selectedItem = source,
                labelProvider = { FundSource.label(it) },
                onSelect = { source = it },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountRaw,
                onValueChange = { amountRaw = it.filter { c -> c.isDigit() }; amtErr = null },
                label = { RequiredLabel("Nominal (Rp)") },
                isError = amtErr != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(amtErr)
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { OptionalLabel("Catatan") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            CrimsonPillButton(
                text = "Simpan",
                onClick = {
                    val amount = Formatters.parseRupiahInput(amountRaw)
                    var hasErr = false
                    if (title.isBlank()) { titleErr = "Nama pengeluaran wajib diisi."; hasErr = true }
                    if (amount <= 0L) { amtErr = "Nominal harus lebih dari Rp 0."; hasErr = true }
                    if (hasErr) return@CrimsonPillButton
                    viewModel.saveExpense(category, title, amount, source, note)
                    title = ""; amountRaw = ""; note = ""; showAdd = false
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PromoScreen(
    viewModel: ManageViewModel,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val promos by viewModel.promos.collectAsStateWithLifecycle()
    val promoGroups by viewModel.promoGroups.collectAsStateWithLifecycle()
    val menuPromoGroups by viewModel.menuPromoGroups.collectAsStateWithLifecycle()
    val groupMap = remember(promoGroups) { promoGroups.associateBy { it.id } }

    var showAdd by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showManageGroups by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_promo"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showManageGroups = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Kelola Grup (${promoGroups.size})")
            }
            CrimsonPillButton(
                text = "+ Buat Promo",
                icon = Icons.Rounded.Add,
                onClick = { showAdd = true },
                modifier = Modifier.weight(1f).sharedContainerBounds(key = "fab_add_promo")
            )
        }

        if (promos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.LocalOffer,
                message = "Belum ada promo aktif untuk pelanggan.",
                ctaLabel = "+ Buat Promo Pertama",
                onCtaClick = { showAdd = true }
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(promos, key = { it.id }, contentType = { "promo_row" }) { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 18.dp, isActive = p.isActive)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                            val desc = when (p.type) {
                                PromoType.PERSEN -> "Diskon ${p.value}%"
                                PromoType.NOMINAL -> "Potongan ${Formatters.formatRupiah(p.value)}"
                                else -> {
                                    val gA = p.buyPromoGroupId?.let { groupMap[it]?.name }
                                    val gB = p.freePromoGroupId?.let { groupMap[it]?.name }
                                    if (gA != null && gB != null) "Beli ${p.buyQty} $gA Gratis ${p.freeQty} $gB"
                                    else "Beli ${p.buyQty} Gratis ${p.freeQty}"
                                }
                            }
                            Text("$desc • Min ${Formatters.formatRupiah(p.minSpend)}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        Switch(checked = p.isActive, onCheckedChange = { viewModel.togglePromo(p) })
                        IconButton(onClick = { viewModel.deletePromo(p.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus promo", tint = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }

    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PromoType.PERSEN) }
    var valueRaw by remember { mutableStateOf("") }
    var buyRaw by remember { mutableStateOf("2") }
    var freeRaw by remember { mutableStateOf("1") }
    var minSpendRaw by remember { mutableStateOf("") }
    var buyGroupId by remember { mutableStateOf<Long?>(null) }
    var freeGroupId by remember { mutableStateOf<Long?>(null) }
    var formErr by remember { mutableStateOf<String?>(null) }

    AppSheet(
        visible = showAdd,
        onDismiss = { showAdd = false; formErr = null },
        title = "Buat Promo Baru",
        onRegisterOverlay = onRegisterOverlay,
        sharedBoundsKey = "fab_add_promo"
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
                label = { RequiredLabel("Nama promo") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            SlidingPillRow(
                items = listOf(PromoType.PERSEN, PromoType.NOMINAL, PromoType.BUY_X_GET_Y),
                selectedItem = type,
                labelProvider = {
                    when (it) {
                        PromoType.PERSEN -> "Persen"
                        PromoType.NOMINAL -> "Nominal"
                        else -> "Beli X Gratis Y"
                    }
                },
                onSelect = { type = it; formErr = null },
                modifier = Modifier.fillMaxWidth()
            )
            if (type == PromoType.BUY_X_GET_Y) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = buyRaw, onValueChange = { buyRaw = it.filter { c -> c.isDigit() } }, label = { RequiredLabel("Beli (X)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = freeRaw, onValueChange = { freeRaw = it.filter { c -> c.isDigit() } }, label = { RequiredLabel("Gratis (Y)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                }
                if (promoGroups.isEmpty()) {
                    Text(
                        "Buat Grup Promo terlebih dahulu (mis. Kopi Susu, Snack) agar bisa memilih Grup A → Grup B.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandColors.WarningSoft
                    )
                    OutlinedButton(
                        onClick = { showCreateGroup = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("+ Buat Grup Promo Sekarang") }
                } else {
                    Text("Grup Beli (A)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    SlidingPillRow(
                        items = promoGroups,
                        selectedItem = promoGroups.firstOrNull { it.id == buyGroupId } ?: promoGroups.first(),
                        labelProvider = { it.name },
                        onSelect = { buyGroupId = it.id },
                        scrollable = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Grup Gratis (B)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    SlidingPillRow(
                        items = promoGroups,
                        selectedItem = promoGroups.firstOrNull { it.id == freeGroupId } ?: promoGroups.first(),
                        labelProvider = { it.name },
                        onSelect = { freeGroupId = it.id },
                        scrollable = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                OutlinedTextField(
                    value = valueRaw,
                    onValueChange = { valueRaw = it.filter { c -> c.isDigit() }; formErr = null },
                    label = { RequiredLabel(if (type == PromoType.PERSEN) "Diskon (%)" else "Potongan (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = minSpendRaw,
                onValueChange = { minSpendRaw = it.filter { c -> c.isDigit() } },
                label = { OptionalLabel("Minimal belanja (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(formErr)
            CrimsonPillButton(
                text = "Simpan Promo",
                onClick = {
                    if (name.isBlank()) {
                        formErr = "Nama promo wajib diisi."
                        return@CrimsonPillButton
                    }
                    if (type == PromoType.BUY_X_GET_Y) {
                        val b = buyRaw.toIntOrNull() ?: 0
                        val f = freeRaw.toIntOrNull() ?: 0
                        if (b < 1 || f < 1) {
                            formErr = "Jumlah Beli dan Gratis minimal 1."
                            return@CrimsonPillButton
                        }
                        val resolvedA = if (promoGroups.isNotEmpty()) (buyGroupId ?: promoGroups.first().id) else null
                        val resolvedB = if (promoGroups.isNotEmpty()) (freeGroupId ?: promoGroups.first().id) else null
                        viewModel.savePromo(
                            PromoEntity(
                                name = name.trim(),
                                type = type,
                                value = 0L,
                                buyQty = b,
                                freeQty = f,
                                buyPromoGroupId = resolvedA,
                                freePromoGroupId = resolvedB,
                                minSpend = Formatters.parseRupiahInput(minSpendRaw)
                            )
                        )
                    } else {
                        val v = Formatters.parseRupiahInput(valueRaw)
                        if (v <= 0L || (type == PromoType.PERSEN && v > 100L)) {
                            formErr = if (type == PromoType.PERSEN) "Diskon persen harus 1–100%." else "Nominal potongan harus > Rp 0."
                            return@CrimsonPillButton
                        }
                        viewModel.savePromo(
                            PromoEntity(
                                name = name.trim(),
                                type = type,
                                value = v,
                                minSpend = Formatters.parseRupiahInput(minSpendRaw)
                            )
                        )
                    }
                    name = ""; valueRaw = ""; minSpendRaw = ""; formErr = null; showAdd = false
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    var newGroupName by remember { mutableStateOf("") }
    var grpErr by remember { mutableStateOf<String?>(null) }
    AppDialog(
        visible = showCreateGroup,
        onDismiss = { showCreateGroup = false; grpErr = null },
        title = "Buat Grup Promo"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newGroupName,
                onValueChange = { newGroupName = it; grpErr = null },
                label = { RequiredLabel("Nama grup promo") },
                isError = grpErr != null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FieldErrorText(grpErr)
            CrimsonPillButton(
                text = "Simpan Grup",
                onClick = {
                    viewModel.savePromoGroup(
                        name = newGroupName,
                        onSaved = {
                            newGroupName = ""
                            grpErr = null
                            showCreateGroup = false
                        },
                        onError = { err -> grpErr = err }
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    ManagePromoGroupsSheet(
        visible = showManageGroups,
        promoGroups = promoGroups,
        menuPromoGroups = menuPromoGroups,
        promos = promos,
        viewModel = viewModel,
        onDismiss = { showManageGroups = false },
        onRegisterOverlay = onRegisterOverlay
    )
}

private enum class EmployeeFilter(val label: String) {
    AKTIF("Aktif"),
    ARSIP("Arsip")
}

@Composable
fun KaryawanScreen(
    viewModel: ManageViewModel,
    onOpenEmployeeDetail: (Long) -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val allPayrolls by viewModel.allPayrollRecords.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(EmployeeFilter.AKTIF) }

    val (monthStart, monthEnd) = remember { Formatters.currentMonthRange() }
    val paidThisMonth = remember(allPayrolls, monthStart, monthEnd) {
        allPayrolls.filter {
            PayrollStatus.isPaid(it.status) && (it.paidAt ?: it.createdAt) in monthStart..monthEnd
        }.sumOf { it.totalPay }
    }
    val paidAllTime = remember(allPayrolls) {
        allPayrolls.filter { PayrollStatus.isPaid(it.status) }.sumOf { it.totalPay }
    }
    val heldCount = remember(allPayrolls) {
        allPayrolls.count { PayrollStatus.normalize(it.status) == PayrollStatus.DITAHAN }
    }
    val activeCount = remember(employees) { employees.count { it.isActive } }
    val shownEmployees = remember(employees, filter) {
        when (filter) {
            EmployeeFilter.AKTIF -> employees.filter { it.isActive }
            EmployeeFilter.ARSIP -> employees.filter { !it.isActive }
        }
    }
    val lastPaidByEmp = remember(allPayrolls) {
        allPayrolls
            .filter { PayrollStatus.isPaid(it.status) }
            .groupBy { it.employeeId }
            .mapValues { (_, list) -> list.maxByOrNull { it.paidAt ?: it.createdAt } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_karyawan")
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dibayar Bulan Ini", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    AppMoneyText(
                        amount = paidThisMonth,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Sepanjang Waktu", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    AppMoneyText(
                        amount = paidAllTime,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                }
            }
            HorizontalDivider(color = tokens.dividerColor)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$activeCount karyawan aktif", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text(
                    if (heldCount > 0) "$heldCount gaji ditahan" else "Tidak ada gaji ditahan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (heldCount > 0) BrandColors.WarningSoft else BrandColors.SuccessSoft
                )
            }
        }

        CrimsonPillButton(
            text = "+ Tambah Karyawan",
            icon = Icons.Rounded.Add,
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().sharedContainerBounds(key = "fab_add_karyawan")
        )

        SlidingPillRow(
            items = EmployeeFilter.entries,
            selectedItem = filter,
            labelProvider = { it.label },
            onSelect = { filter = it },
            modifier = Modifier.fillMaxWidth()
        )

        if (shownEmployees.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Badge,
                message = if (filter == EmployeeFilter.AKTIF) {
                    "Belum ada karyawan aktif."
                } else {
                    "Belum ada karyawan yang diarsipkan."
                },
                ctaLabel = if (filter == EmployeeFilter.AKTIF) "+ Tambah Karyawan Pertama" else null,
                onCtaClick = if (filter == EmployeeFilter.AKTIF) ({ showAdd = true }) else null
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(shownEmployees, key = { it.id }, contentType = { "emp_row" }) { emp ->
                    val lastPaid = lastPaidByEmp[emp.id]
                    Surface(
                        onClick = { onOpenEmployeeDetail(emp.id) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sharedContainerBounds(key = "employee_card_${emp.id}")
                            .liquidGlassSurface(cornerRadius = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(emp.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                    Text("${emp.role} • ${PayrollScheme.label(emp.scheme)}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                Text("Detail →", style = MaterialTheme.typography.labelMedium, color = tokens.accentPrimary)
                            }
                            val meta = buildList {
                                if (emp.phone.isNotBlank()) add("WA: ${emp.phone}")
                                if (!emp.startWorkDate.isNullOrBlank()) add("Mulai: ${emp.startWorkDate}")
                                if (lastPaid != null) add("Terakhir: ${Formatters.formatRupiah(lastPaid.totalPay)}")
                            }.joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    EmployeeFormSheet(
        visible = showAdd,
        initial = null,
        onDismiss = { showAdd = false },
        onSave = { emp -> viewModel.saveEmployee(emp) },
        onRegisterOverlay = onRegisterOverlay,
        sharedBoundsKey = "fab_add_karyawan"
    )
}

@Composable
fun EmployeeDetailScreen(
    employeeId: Long,
    viewModel: ManageViewModel,
    settings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    onRegisterOverlay: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val periodFlow = remember(employeeId) { MutableStateFlow(ReportPeriod.BULAN_INI) }
    val stateFlow = remember(employeeId) { viewModel.observePayrollDetail(employeeId, periodFlow) }
    val state by stateFlow.collectAsStateWithLifecycle(initialValue = PayrollDetailState(isLoading = true))
    val ledger by viewModel.cashLedger.collectAsStateWithLifecycle()

    val kasBalance = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.KAS) }
    val qrisBalance = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.QRIS) }
    val (monthStart, monthEnd) = remember { Formatters.currentMonthRange() }

    var showCalculateSheet by remember { mutableStateOf(false) }
    var editingPayroll by remember { mutableStateOf<PayrollRecordEntity?>(null) }
    var selectedRecord by remember { mutableStateOf<PayrollRecordEntity?>(null) }
    var showEditEmployee by remember { mutableStateOf(false) }

    val activeEmp = if (!state.isLoading) state.employee else null
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BrandColors.CrimsonMain)
            }
        } else {
            val emp = state.employee
            val comp = state.computation
            if (emp == null || comp == null) {
                Text("Data karyawan tidak ditemukan.", color = tokens.textSecondary)
            } else {
                val paidThisMonth = remember(state.history, monthStart, monthEnd) {
                    state.history.filter {
                        PayrollStatus.isPaid(it.status) && (it.paidAt ?: it.createdAt) in monthStart..monthEnd
                    }.sumOf { it.totalPay }
                }
                val paidAllTime = remember(state.history) {
                    state.history.filter { PayrollStatus.isPaid(it.status) }.sumOf { it.totalPay }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(key = "employee_card_${employeeId}")
                        .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                            Text(
                                "${emp.role} • ${PayrollScheme.label(emp.scheme)}" + if (!emp.isActive) " • ARSIP" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!emp.isActive) BrandColors.WarningSoft else tokens.textSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = tokens.dividerColor)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Dibayar Bulan Ini", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            AppMoneyText(amount = paidThisMonth, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Sepanjang Waktu", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            AppMoneyText(amount = paidAllTime, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Est. Periode ${state.periodLabel}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        AppMoneyText(amount = comp.totalPay, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = BrandColors.SuccessSoft)
                    }
                }

                CrimsonPillButton(
                    text = "Hitung Gaji",
                    onClick = { editingPayroll = null; showCalculateSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showEditEmployee = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Text(" Edit Data")
                    }
                    OutlinedButton(
                        onClick = { viewModel.setEmployeeActive(emp.id, !emp.isActive) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(if (emp.isActive) "Arsipkan" else "Aktifkan")
                    }
                }

                // Info ringkas karyawan
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 18.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Informasi Karyawan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    Text("No. WhatsApp: ${emp.phone.ifBlank { "Belum diisi" }}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Text("Mulai Kerja: ${emp.startWorkDate ?: "Belum diatur"}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Text(
                        "Skema: Gaji pokok ${Formatters.formatRupiah(emp.baseSalary)} • Komisi ${emp.percentRate}% laba kotor",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    if (emp.bonusTargetRevenue > 0L) {
                        Text(
                            "Bonus Target: ${Formatters.formatRupiah(emp.bonusAmount)} jika omzet ≥ ${Formatters.formatRupiah(emp.bonusTargetRevenue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    if (emp.note.isNotBlank()) {
                        Text("Catatan: ${emp.note}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                }

                Text("Riwayat Pembayaran Gaji", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                if (state.history.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Badge,
                        message = "Belum ada riwayat gaji untuk ${emp.name}.",
                        ctaLabel = "Hitung Gaji Pertama",
                        onCtaClick = { editingPayroll = null; showCalculateSheet = true }
                    )
                } else {
                    state.history.forEach { rec ->
                        val status = PayrollStatus.normalize(rec.status)
                        val statusColor = when (status) {
                            PayrollStatus.DIBAYAR -> BrandColors.SuccessSoft
                            PayrollStatus.DITAHAN -> BrandColors.WarningSoft
                            else -> BrandColors.Danger
                        }
                        Surface(
                            onClick = { selectedRecord = rec },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(cornerRadius = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(rec.periodLabel, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${PayrollStatus.label(status)} • ${FundSource.label(rec.fundSource)} • ${Formatters.formatDateTime(rec.paidAt ?: rec.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor
                                    )
                                }
                                AppMoneyText(amount = rec.totalPay, color = statusColor)
                            }
                        }
                    }
                }

            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

        if (activeEmp != null) {
            EmployeeFormSheet(
                visible = showEditEmployee,
                initial = activeEmp,
                onDismiss = { showEditEmployee = false },
                onSave = { updated -> viewModel.updateEmployee(updated) },
                onRegisterOverlay = onRegisterOverlay
            )

            PayrollCalculateSheet(
                visible = showCalculateSheet || editingPayroll != null,
                employee = activeEmp,
                kasBalance = kasBalance,
                qrisBalance = qrisBalance,
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                viewModel = viewModel,
                editingRecord = editingPayroll,
                onDismiss = {
                    showCalculateSheet = false
                    editingPayroll = null
                },
                onRegisterOverlay = onRegisterOverlay,
                onSaved = { }
            )

            selectedRecord?.let { rec ->
                PayrollRecordDetailSheet(
                    record = rec,
                    employee = activeEmp,
                    storeName = settings.storeName,
                    kasBalance = kasBalance,
                    qrisBalance = qrisBalance,
                    viewModel = viewModel,
                    onDismiss = { selectedRecord = null },
                    onRequestEdit = { toEdit ->
                        selectedRecord = null
                        editingPayroll = toEdit
                    },
                    onRegisterOverlay = onRegisterOverlay
                )
            }
        }
    }
}
