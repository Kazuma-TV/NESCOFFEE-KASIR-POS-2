package com.aistudio.nescoffee.kasirpos.ui.screens

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.domain.CashBalanceCalculator
import com.aistudio.nescoffee.kasirpos.domain.WhatsAppRecapFormatter
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.BukaKasirDialog
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.DetailedReportChartCard
import com.aistudio.nescoffee.kasirpos.ui.components.EmptyStateCard
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.motion.sharedContainerBounds
import com.aistudio.nescoffee.kasirpos.ui.navigation.AppRoute
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ReportPeriod
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ReportSummaryUi
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.io.FileOutputStream

@Composable
fun NewLaporanScreen(
    viewModel: ManageViewModel,
    onOpenRoute: (AppRoute) -> Unit,
    onGoKasir: () -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val periodFlow = remember { MutableStateFlow(ReportPeriod.HARI_INI) }
    val selectedPeriod by periodFlow.collectAsStateWithLifecycle()
    val reportFlow = remember { viewModel.observeReport(periodFlow) }
    val summary by reportFlow.collectAsStateWithLifecycle(initialValue = ReportSummaryUi(isLoading = true))
    var showFilterSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "filter_header", contentType = "filter") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Periode: ${selectedPeriod.label}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textSecondary
                    )
                    OutlinedButton(
                        onClick = { showFilterSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_laporan_filter")
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Filter Periode")
                    }
                }
            }

            item(key = "hero_omzet", contentType = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandColors.CrimsonBrush, RoundedCornerShape(26.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Total Omzet (${selectedPeriod.label})", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.86f))
                    if (summary.isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                    } else {
                        AppMoneyText(
                            amount = summary.totalRevenue,
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            rolling = true
                        )
                        Text(
                            text = "${summary.totalOrders} transaksi • ${summary.totalCups} cup terjual",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            item(key = "kpi_grid", contentType = "kpi") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMiniCard("Laba Bersih", summary.netProfit, modifier = Modifier.weight(1f), valueColor = if (summary.netProfit >= 0) BrandColors.SuccessSoft else BrandColors.Danger)
                        KpiMiniCard("Total HPP", summary.totalHpp, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMiniCard("Tunai", summary.cashRevenue, modifier = Modifier.weight(1f))
                        KpiMiniCard("QRIS", summary.qrisRevenue, modifier = Modifier.weight(1f))
                    }
                    KpiMiniCard("Pengeluaran Periode", summary.totalExpenses, modifier = Modifier.fillMaxWidth(), valueColor = BrandColors.Danger)
                }
            }

            if (!summary.isLoading && summary.chartData.points.isNotEmpty()) {
                item(key = "detailed_chart", contentType = "chart") {
                    DetailedReportChartCard(data = summary.chartData)
                }
            } else if (!summary.isLoading && summary.totalOrders == 0) {
                item(key = "laporan_empty", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.PointOfSale,
                        message = "Belum ada transaksi pada periode ${selectedPeriod.label.lowercase()}.",
                        ctaLabel = "Mulai Transaksi",
                        onCtaClick = onGoKasir
                    )
                }
            }

            item(key = "laporan_actions", contentType = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportNavCard(
                        "Ringkasan Mingguan",
                        "Tren omzet Senin–Minggu",
                        Icons.Rounded.Timeline,
                        sharedBoundsKey = "kelola_card_ringkasan_mingguan"
                    ) {
                        onOpenRoute(AppRoute.RingkasanMingguan)
                    }
                    ReportNavCard(
                        "Laporan Bulanan",
                        "Ringkasan bulan ini + ekspor PDF",
                        Icons.Rounded.CalendarMonth,
                        sharedBoundsKey = "kelola_card_laporan_bulanan"
                    ) {
                        onOpenRoute(AppRoute.LaporanBulanan)
                    }
                    ReportNavCard(
                        "Tutup Kasir",
                        "Rekonsiliasi laci & kirim rekap WA",
                        Icons.Rounded.NightlightRound,
                        sharedBoundsKey = "kelola_card_tutup_kasir"
                    ) {
                        onOpenRoute(AppRoute.TutupKasir)
                    }
                }
            }

            item(key = "bottom_space", contentType = "space") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Semua filter LAPORAN wajib memakai AppSheet (bukan drawer kedua)
        AppSheet(
            visible = showFilterSheet,
            onDismiss = { showFilterSheet = false },
            title = "Filter Periode Laporan",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SlidingPillRow(
                    items = ReportPeriod.entries,
                    selectedItem = selectedPeriod,
                    labelProvider = { it.label },
                    onSelect = {
                        periodFlow.value = it
                        showFilterSheet = false
                    },
                    scrollable = true,
                    modifier = Modifier.fillMaxWidth(),
                    tagPrefix = "laporan_period"
                )
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(
        modifier = modifier
            .liquidGlassSurface(cornerRadius = 20.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        AppMoneyText(
            amount = amount,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor ?: tokens.textPrimary
        )
    }
}

@Composable
private fun SimpleRevenueBarChart(
    series: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val maxVal = remember(series) { (series.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L) }
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val count = series.size.coerceAtLeast(1)
            val gap = 12f
            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(12f)
            val brush = Brush.verticalGradient(listOf(BrandColors.CrimsonLight, BrandColors.CrimsonDeep))
            series.forEachIndexed { idx, (_, value) ->
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                val h = size.height * ratio
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(idx * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            series.take(7).forEach { (label, _) ->
                Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }
    }
}

@Composable
private fun ReportNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    sharedBoundsKey: String? = null,
    onClick: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .let { base -> if (sharedBoundsKey != null) base.sharedContainerBounds(sharedBoundsKey) else base }
            .liquidGlassSurface(cornerRadius = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.textSecondary)
        }
    }
}

@Composable
fun KelolaHubScreen(
    viewModel: ManageViewModel,
    onOpenRoute: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val menus by viewModel.menuItems.collectAsStateWithLifecycle()
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val promos by viewModel.promos.collectAsStateWithLifecycle()
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val ledger by viewModel.cashLedger.collectAsStateWithLifecycle()
    val sessions by viewModel.cashierSessions.collectAsStateWithLifecycle()
    val todayKey = remember { Formatters.dayKey() }
    val todaySession = remember(sessions, todayKey) { sessions.firstOrNull { it.dayKey == todayKey } }
    var showBukaKasir by remember { mutableStateOf(false) }

    val lowStock = remember(ingredients) { ingredients.count { it.isActive && it.currentStock <= it.minStock } }
    val kasBal = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.KAS) }
    val qrisBal = remember(ledger) { CashBalanceCalculator.balanceForSource(ledger, FundSource.QRIS) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "kelola_buka_kasir", contentType = "hub") {
            ReportNavCard(
                if (todaySession == null) "Buka Kasir Hari Ini" else "Edit Uang Laci Hari Ini",
                if (todaySession == null) "Modal laci belum diisi • Ketuk untuk mulai shift" else "Modal laci ${Formatters.formatRupiah(todaySession.openingCash)} (di luar Uang Kas)",
                Icons.Rounded.PointOfSale
            ) { showBukaKasir = true }
        }
        item(key = "kelola_menu", contentType = "hub") {
            ReportNavCard(
                "Menu & Resep",
                "${menus.size} menu terdaftar",
                Icons.Rounded.RestaurantMenu,
                sharedBoundsKey = "kelola_card_menu_resep"
            ) { onOpenRoute(AppRoute.MenuResep) }
        }
        item(key = "kelola_stok", contentType = "hub") {
            ReportNavCard(
                "Stok Bahan",
                if (lowStock > 0) "${ingredients.size} bahan • $lowStock menipis" else "${ingredients.size} bahan baku",
                Icons.Rounded.Inventory2,
                sharedBoundsKey = "kelola_card_stok"
            ) { onOpenRoute(AppRoute.Stok) }
        }
        item(key = "kelola_kas", contentType = "hub") {
            ReportNavCard(
                "Kas & QRIS",
                "Kas ${Formatters.formatRupiah(kasBal)} • QRIS ${Formatters.formatRupiah(qrisBal)}",
                Icons.Rounded.AccountBalanceWallet,
                sharedBoundsKey = "kelola_card_kas"
            ) { onOpenRoute(AppRoute.Kas) }
        }
        item(key = "kelola_exp", contentType = "hub") {
            ReportNavCard(
                "Pengeluaran",
                "${expenses.size} catatan pengeluaran",
                Icons.AutoMirrored.Rounded.ReceiptLong,
                sharedBoundsKey = "kelola_card_pengeluaran"
            ) { onOpenRoute(AppRoute.Pengeluaran) }
        }
        item(key = "kelola_promo", contentType = "hub") {
            ReportNavCard(
                "Promo",
                "${promos.count { it.isActive }} promo aktif",
                Icons.Rounded.LocalOffer,
                sharedBoundsKey = "kelola_card_promo"
            ) { onOpenRoute(AppRoute.Promo) }
        }
        item(key = "kelola_emp", contentType = "hub") {
            ReportNavCard(
                "Karyawan",
                "${employees.size} karyawan terdaftar",
                Icons.Rounded.Badge,
                sharedBoundsKey = "kelola_card_karyawan"
            ) { onOpenRoute(AppRoute.Karyawan) }
        }
    }

    BukaKasirDialog(
        visible = showBukaKasir,
        dayKey = todayKey,
        initialOpeningCash = todaySession?.openingCash ?: 0L,
        initialNote = todaySession?.note.orEmpty(),
        onDismiss = { showBukaKasir = false },
        onSave = { openingCash, note ->
            viewModel.saveCashierSession(todayKey, openingCash, note)
        }
    )
}

@Composable
fun RingkasanMingguanScreen(
    viewModel: ManageViewModel,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val (start, end) = remember { Formatters.weekRangeMondayToSunday() }
    val weeklyOrders = remember(orders, start, end) {
        orders.filter { it.status != OrderStatus.DIBATALKAN && it.createdAt in start..end }
    }
    val totalRev = remember(weeklyOrders) { weeklyOrders.sumOf { it.total } }
    val totalCups = remember(weeklyOrders) { weeklyOrders.sumOf { it.cupCount } }
    val byDay = remember(weeklyOrders) {
        weeklyOrders.groupBy { it.dayKey.takeLast(5) }.entries.sortedBy { it.key }.map { it.key to it.value.sumOf { o -> o.total } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_ringkasan_mingguan")
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Minggu Ini (Senin – Minggu)", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            AppMoneyText(amount = totalRev, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
            Text("${weeklyOrders.size} transaksi • $totalCups cup", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        if (byDay.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 22.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Distribusi Harian", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                SimpleRevenueBarChart(series = byDay, modifier = Modifier.fillMaxWidth().height(150.dp))
            }
        } else {
            Text("Belum ada penjualan pada minggu ini.", color = tokens.textSecondary)
        }
    }
}

@Composable
fun LaporanBulananScreen(
    viewModel: ManageViewModel,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val periodFlow = remember { MutableStateFlow(ReportPeriod.BULAN_INI) }
    val selectedPeriod by periodFlow.collectAsStateWithLifecycle()
    val reportFlow = remember { viewModel.observeReport(periodFlow) }
    val summary by reportFlow.collectAsStateWithLifecycle(initialValue = ReportSummaryUi(isLoading = true))
    var exportNotice by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SlidingPillRow(
            items = listOf(ReportPeriod.BULAN_INI, ReportPeriod.BULAN_LALU),
            selectedItem = selectedPeriod,
            labelProvider = { it.label },
            onSelect = { periodFlow.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_laporan_bulanan")
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Ringkasan ${selectedPeriod.label}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            HorizontalDivider(color = tokens.dividerColor)
            SummaryRow("Total Omzet", summary.totalRevenue, tokens.accentPrimary)
            SummaryRow("Tunai", summary.cashRevenue, tokens.textPrimary)
            SummaryRow("QRIS", summary.qrisRevenue, tokens.textPrimary)
            SummaryRow("HPP Estimasi", summary.totalHpp, tokens.textSecondary)
            SummaryRow("Pengeluaran", summary.totalExpenses, BrandColors.Danger)
            HorizontalDivider(color = tokens.dividerColor)
            SummaryRow("Laba Bersih", summary.netProfit, if (summary.netProfit >= 0) BrandColors.SuccessSoft else BrandColors.Danger)
        }
        CrimsonPillButton(
            text = "Ekspor & Bagikan PDF",
            icon = Icons.Rounded.PictureAsPdf,
            onClick = {
                val res = runCatching {
                    val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                    val file = File(dir, "laporan_${selectedPeriod.name.lowercase()}_${System.currentTimeMillis()}.pdf")
                    val doc = PdfDocument()
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                    val canvas = page.canvas
                    val paint = Paint().apply { textSize = 18f; isFakeBoldText = true }
                    canvas.drawText(settings.storeName.ifBlank { "Nescaffee Kasir" }, 40f, 60f, paint)
                    paint.textSize = 13f; paint.isFakeBoldText = false
                    var y = 100f
                    listOf(
                        "Laporan ${selectedPeriod.label}",
                        "Total Omzet : ${Formatters.formatRupiah(summary.totalRevenue)}",
                        "Tunai       : ${Formatters.formatRupiah(summary.cashRevenue)}",
                        "QRIS        : ${Formatters.formatRupiah(summary.qrisRevenue)}",
                        "HPP         : ${Formatters.formatRupiah(summary.totalHpp)}",
                        "Pengeluaran : ${Formatters.formatRupiah(summary.totalExpenses)}",
                        "Laba Bersih : ${Formatters.formatRupiah(summary.netProfit)}",
                        "Transaksi   : ${summary.totalOrders} (${summary.totalCups} cup)"
                    ).forEach { line ->
                        canvas.drawText(line, 40f, y, paint)
                        y += 24f
                    }
                    doc.finishPage(page)
                    FileOutputStream(file).use { doc.writeTo(it) }
                    doc.close()

                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Bagikan Laporan PDF"))
                }
                exportNotice = if (res.isSuccess) "PDF siap dibagikan." else "Gagal membuat PDF: ${res.exceptionOrNull()?.message}"
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (exportNotice.isNotBlank()) {
            Text(exportNotice, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
    }
}

@Composable
private fun SummaryRow(label: String, amount: Long, color: Color) {
    val tokens = LocalLiquidGlassTokens.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = tokens.textSecondary)
        AppMoneyText(amount = amount, color = color, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
fun TutupKasirScreen(
    viewModel: ManageViewModel,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val sessions by viewModel.cashierSessions.collectAsStateWithLifecycle()
    val closes by viewModel.dailyCloses.collectAsStateWithLifecycle()
    val todayKey = remember { Formatters.dayKey() }

    val todaySession = remember(sessions, todayKey) { sessions.firstOrNull { it.dayKey == todayKey } }
    val existingClose = remember(closes, todayKey) { closes.firstOrNull { it.dayKey == todayKey } }

    val todayOrders = remember(orders, todayKey) { orders.filter { it.dayKey == todayKey && it.status != OrderStatus.DIBATALKAN } }
    val todayExpenses = remember(expenses, todayKey) { expenses.filter { it.dayKey == todayKey } }
    val cashRev = remember(todayOrders) { todayOrders.sumOf { it.cashPaidAmount } }
    val qrisRev = remember(todayOrders) { todayOrders.sumOf { it.qrisPaidAmount } }
    val totalCups = remember(todayOrders) { todayOrders.sumOf { it.cupCount } }
    val totalHpp = remember(todayOrders) { todayOrders.sumOf { it.hppTotal } }
    val totalExp = remember(todayExpenses) { todayExpenses.sumOf { it.amount } }

    var showBukaKasir by remember { mutableStateOf(false) }
    var showNegativeConfirm by remember { mutableStateOf(false) }
    var actualRaw by remember(existingClose?.id) {
        mutableStateOf(existingClose?.actualCash?.takeIf { it > 0L }?.toString() ?: "")
    }
    var note by remember(existingClose?.id) { mutableStateOf(existingClose?.note.orEmpty()) }
    var savedNotice by remember { mutableStateOf("") }

    val opening = todaySession?.openingCash ?: 0L
    // Pengeluaran toko berada di luar laci harian
    val expected = opening + cashRev
    val actual = Formatters.parseRupiahInput(actualRaw)
    val diff = actual - expected
    val setorKas = actual - opening
    val setorQris = qrisRev
    val netProfit = (cashRev + qrisRev) - totalHpp - totalExp

    val postCloseChanged = existingClose != null && (
        existingClose.cashRevenue != cashRev ||
            existingClose.qrisRevenue != qrisRev ||
            existingClose.orderCountAtClose != todayOrders.size
        )

    val closeEntity = DailyCloseEntity(
        id = existingClose?.id ?: 0L,
        dayKey = todayKey,
        openedAt = todaySession?.openedAt ?: Formatters.todayRange().first,
        closedAt = System.currentTimeMillis(),
        openingCash = opening,
        cashRevenue = cashRev,
        qrisRevenue = qrisRev,
        totalCups = totalCups,
        totalExpenses = totalExp,
        expectedCash = expected,
        actualCash = actual,
        cashDifference = diff,
        totalHpp = totalHpp,
        estimatedNetProfit = netProfit,
        note = note.trim(),
        postedCashDelta = setorKas,
        postedQrisDelta = setorQris,
        orderCountAtClose = todayOrders.size
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (todaySession == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp, isActive = true)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Belum ada modal laci hari ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandColors.WarningSoft,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showBukaKasir = true },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Buka Kasir") }
            }
        }

        if (postCloseChanged) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp, isActive = true)
                    .padding(12.dp)
            ) {
                Text(
                    "Ada transaksi baru / perubahan setelah tutup kasir sebelumnya. Simpan ulang untuk memperbarui setoran secara idempoten (tanpa duplikat).",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandColors.WarningSoft
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(key = "kelola_card_tutup_kasir")
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Rekap Hari Ini ($todayKey)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Modal Laci (Buka Kasir)", color = tokens.textSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppMoneyText(amount = opening, color = tokens.textPrimary)
                    OutlinedButton(
                        onClick = { showBukaKasir = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                }
            }
            SummaryRow("Tunai (inc. Split)", cashRev, tokens.textPrimary)
            SummaryRow("QRIS (inc. Split)", qrisRev, tokens.textPrimary)
            SummaryRow("Pengeluaran Toko (Info)", totalExp, BrandColors.Danger)
            SummaryRow("Est. Laba Bersih", netProfit, if (netProfit >= 0) BrandColors.SuccessSoft else BrandColors.Danger)
            HorizontalDivider(color = tokens.dividerColor)
            SummaryRow("Kas Laci Seharusnya", expected, tokens.accentPrimary)
        }

        OutlinedTextField(
            value = actualRaw,
            onValueChange = { actualRaw = it.filter { c -> c.isDigit() } },
            label = { Text("Uang Fisik Dihitung (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (actualRaw.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 18.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SummaryRow("Selisih Laci", diff, if (diff == 0L) BrandColors.SuccessSoft else BrandColors.WarningSoft)
                SummaryRow("Setoran Bersih Uang Kas", setorKas, if (setorKas >= 0L) BrandColors.SuccessSoft else BrandColors.Danger)
                SummaryRow("Setoran Bersih Uang QRIS", setorQris, tokens.accentPrimary)
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Catatan tutup kasir (opsional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val recap = WhatsAppRecapFormatter.formatDailyCloseRecap(settings, closeEntity)
                    shareTextIntent(context, recap)
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rekap WA")
            }
            CrimsonPillButton(
                text = if (existingClose == null) "Simpan Tutup Kasir" else "Perbarui Tutup Kasir",
                onClick = {
                    if (setorKas < 0L) {
                        showNegativeConfirm = true
                    } else {
                        viewModel.saveDailyCloseIdempotent(closeEntity) {
                            savedNotice = "Tutup kasir $todayKey tersimpan & saldo Kas/QRIS diperbarui."
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
        if (savedNotice.isNotBlank()) {
            Text(savedNotice, style = MaterialTheme.typography.bodySmall, color = BrandColors.SuccessSoft)
        }
    }

    BukaKasirDialog(
        visible = showBukaKasir,
        dayKey = todayKey,
        initialOpeningCash = opening,
        initialNote = todaySession?.note.orEmpty(),
        onDismiss = { showBukaKasir = false },
        onSave = { nextOpening, sNote ->
            viewModel.saveCashierSession(todayKey, nextOpening, sNote)
        }
    )

    AppDialog(
        visible = showNegativeConfirm,
        onDismiss = { showNegativeConfirm = false },
        title = "Uang Fisik Lebih Kecil dari Modal?"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Uang fisik (${Formatters.formatRupiah(actual)}) lebih kecil dari modal laci (${Formatters.formatRupiah(opening)}). Setoran Kas akan tercatat ${Formatters.formatRupiah(setorKas)}. Lanjutkan?",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showNegativeConfirm = false },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Periksa Lagi") }
                CrimsonPillButton(
                    text = "Tetap Simpan",
                    onClick = {
                        showNegativeConfirm = false
                        viewModel.saveDailyCloseIdempotent(closeEntity) {
                            savedNotice = "Tutup kasir $todayKey tersimpan dengan selisih negatif."
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
