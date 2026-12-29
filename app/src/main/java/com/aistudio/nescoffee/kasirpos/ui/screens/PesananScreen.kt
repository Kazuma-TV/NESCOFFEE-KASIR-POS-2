package com.aistudio.nescoffee.kasirpos.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.domain.ReceiptFormatter
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.EmptyStateCard
import com.aistudio.nescoffee.kasirpos.ui.components.OptionalLabel
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.components.VerticalSubAxis
import com.aistudio.nescoffee.kasirpos.ui.model.OrderWithItemsUi
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberAppHaptics
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.GlassSurfaceRole
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.KasirViewModel
import com.aistudio.nescoffee.kasirpos.util.Formatters

private enum class PesananSegment(val label: String) {
    BERJALAN("Berjalan"),
    HARI_INI("Hari Ini"),
    RIWAYAT("Riwayat")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PesananScreen(
    viewModel: KasirViewModel,
    settings: AppSettings,
    onGoKasir: () -> Unit,
    onEditOrderGoKasir: () -> Unit = onGoKasir,
    onOpenTutupKasir: () -> Unit = {},
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val allOrders by viewModel.ordersWithItems.collectAsStateWithLifecycle()
    val dailyCloses by viewModel.dailyCloses.collectAsStateWithLifecycle()
    val undoPair by viewModel.lastUndoOrder.collectAsStateWithLifecycle()
    val closedDays = remember(dailyCloses) { dailyCloses.map { it.dayKey }.toSet() }

    var segment by remember { mutableStateOf(PesananSegment.BERJALAN) }
    var cardSwipeMode by remember { mutableStateOf(false) }
    var selectedOrder by remember { mutableStateOf<OrderWithItemsUi?>(null) }
    var cancelTarget by remember { mutableStateOf<OrderWithItemsUi?>(null) }
    var deleteStep1Target by remember { mutableStateOf<OrderWithItemsUi?>(null) }
    var deleteStep2Target by remember { mutableStateOf<OrderWithItemsUi?>(null) }

    val todayKey = remember { Formatters.dayKey() }
    val filteredOrders = remember(allOrders, segment, todayKey) {
        when (segment) {
            PesananSegment.BERJALAN -> allOrders.filter { it.order.status == OrderStatus.DIPROSES }
            PesananSegment.HARI_INI -> allOrders.filter { it.order.dayKey == todayKey }
            PesananSegment.RIWAYAT -> allOrders
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SlidingPillRow(
                    items = PesananSegment.entries,
                    selectedItem = segment,
                    labelProvider = { it.label },
                    onSelect = { segment = it },
                    modifier = Modifier.weight(1f),
                    tagPrefix = "pesanan_seg"
                )
                IconButton(
                    onClick = { haptics.tick(); cardSwipeMode = !cardSwipeMode },
                    modifier = Modifier
                        .liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
                        .testTag("btn_toggle_pesanan_mode")
                ) {
                    Icon(
                        imageVector = if (cardSwipeMode) Icons.Rounded.ViewAgenda else Icons.Rounded.Style,
                        contentDescription = "Ubah tampilan pesanan",
                        tint = tokens.textPrimary
                    )
                }
            }

            if (undoPair != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 16.dp, isActive = true)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Status pesanan diperbarui", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    TextButton(onClick = { viewModel.undoLastOrderStatus() }) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Urungkan")
                    }
                }
            }

            VerticalSubAxis(targetState = segment to cardSwipeMode, modifier = Modifier.weight(1f)) { (_, swipeMode) ->
                if (filteredOrders.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        message = when (segment) {
                            PesananSegment.BERJALAN -> "Tidak ada pesanan yang sedang dibuat."
                            PesananSegment.HARI_INI -> "Belum ada transaksi hari ini."
                            PesananSegment.RIWAYAT -> "Belum ada riwayat pesanan."
                        },
                        ctaLabel = "Buka Kasir",
                        onCtaClick = onGoKasir
                    )
                } else if (swipeMode) {
                    val top = filteredOrders.first()
                    var dragX by remember(top.order.id) { mutableFloatStateOf(0f) }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    translationX = dragX
                                    rotationZ = dragX / 42f
                                }
                                .pointerInput(top.order.id) {
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { _, d -> dragX += d },
                                        onDragEnd = {
                                            when {
                                                dragX > 160f -> {
                                                    haptics.confirm()
                                                    viewModel.updateOrderStatus(top.order, OrderStatus.SELESAI)
                                                }
                                                dragX < -160f -> {
                                                    haptics.reject()
                                                    viewModel.updateOrderStatus(top.order, OrderStatus.DIBATALKAN)
                                                }
                                            }
                                            dragX = 0f
                                        },
                                        onDragCancel = { dragX = 0f }
                                    )
                                }
                                .liquidGlassSurface(cornerRadius = 26.dp, elevated = true)
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Antrean #${top.order.queueNumber}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "${top.order.customerName.ifBlank { "Pelanggan" }} • ${top.order.paymentMethod}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                                HorizontalDivider(color = tokens.dividerColor)
                                top.items.forEach { it ->
                                    Text("${it.quantity}x ${it.itemName} ${if (it.variantSummary.isNotBlank()) "(${it.variantSummary})" else ""}", color = tokens.textPrimary)
                                }
                                HorizontalDivider(color = tokens.dividerColor)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Geser kiri: Batal • Kanan: Selesai", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                    AppMoneyText(amount = top.order.total, color = tokens.accentPrimary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.updateOrderStatus(top.order, OrderStatus.DIBATALKAN) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = BrandColors.Danger)
                                Text(" Batal", color = BrandColors.Danger)
                            }
                            CrimsonPillButton(
                                text = "Selesai",
                                icon = Icons.Rounded.CheckCircle,
                                onClick = { viewModel.updateOrderStatus(top.order, OrderStatus.SELESAI) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredOrders, key = { it.order.id }, contentType = { "order_row" }) { oi ->
                            val statusColor = when (oi.order.status) {
                                OrderStatus.SELESAI -> BrandColors.SuccessSoft
                                OrderStatus.DIBATALKAN -> BrandColors.Danger
                                else -> BrandColors.WarningSoft
                            }
                            Surface(
                                onClick = { selectedOrder = oi },
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassSurface(cornerRadius = 20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${oi.order.queueNumber} • ${oi.order.customerName.ifBlank { "Pelanggan" }}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.textPrimary
                                        )
                                        Text(
                                            text = "${oi.order.cupCount} cup • ${oi.order.paymentMethod} • ${Formatters.formatTime(oi.order.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        AppMoneyText(amount = oi.order.total, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                        Text(oi.order.status, style = MaterialTheme.typography.labelSmall, color = statusColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AppSheet(
            visible = selectedOrder != null,
            onDismiss = { selectedOrder = null },
            title = selectedOrder?.let { "Detail Pesanan #${it.order.queueNumber}" },
            subtitle = selectedOrder?.let { "${Formatters.formatDateTime(it.order.createdAt)} • ${it.order.paymentMethod}" },
            onRegisterOverlay = onRegisterOverlay
        ) {
            val oi = selectedOrder ?: return@AppSheet
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                oi.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            val freeTag = if (item.isPromoFree) " (Gratis Promo)" else ""
                            Text("${item.quantity}x ${item.itemName}$freeTag", color = tokens.textPrimary)
                            if (item.variantSummary.isNotBlank()) {
                                Text(item.variantSummary, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                            if (item.note.isNotBlank()) {
                                Text("Catatan: ${item.note}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                        }
                        AppMoneyText(
                            amount = item.lineTotal,
                            color = if (item.isPromoFree) BrandColors.SuccessSoft else tokens.textSecondary
                        )
                    }
                }
                HorizontalDivider(color = tokens.dividerColor)
                if (oi.order.paymentMethod == PaymentMethod.SPLIT) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tunai", color = tokens.textSecondary)
                        AppMoneyText(amount = oi.order.cashPaidAmount, color = tokens.textPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("QRIS", color = tokens.textSecondary)
                        AppMoneyText(amount = oi.order.qrisPaidAmount, color = tokens.textPrimary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    AppMoneyText(amount = oi.order.total, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                }
                val isClosedDay = oi.order.dayKey in closedDays
                if (isClosedDay) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 14.dp, isActive = true)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Hari ${oi.order.dayKey} sudah Tutup Kasir. Perbarui Tutup Kasir jika mengubah pesanan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandColors.WarningSoft,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { selectedOrder = null; onOpenTutupKasir() }) {
                            Text("Tutup Kasir")
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            shareTextIntent(context, ReceiptFormatter.formatPlainText(settings, oi.order, oi.items))
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Struk")
                    }
                    if (oi.order.status == OrderStatus.DIPROSES) {
                        CrimsonPillButton(
                            text = "Tandai Selesai",
                            onClick = {
                                viewModel.updateOrderStatus(oi.order, OrderStatus.SELESAI)
                                selectedOrder = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (oi.order.status != OrderStatus.DIBATALKAN) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.startEditingOrder(oi)
                                selectedOrder = null
                                onEditOrderGoKasir()
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Edit")
                        }
                        OutlinedButton(
                            onClick = {
                                cancelTarget = oi
                                selectedOrder = null
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = BrandColors.WarningSoft, modifier = Modifier.size(16.dp))
                            Text(" Batalkan", color = BrandColors.WarningSoft)
                        }
                    }
                }
                TextButton(
                    onClick = {
                        deleteStep1Target = oi
                        selectedOrder = null
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = BrandColors.Danger, modifier = Modifier.size(16.dp))
                    Text(" Hapus Permanen Pesanan", color = BrandColors.Danger)
                }
            }
        }

        // Dialog Batalkan Pesanan dengan alasan
        val cancelReasons = remember { listOf("Salah input", "Pelanggan batal", "Stok habis", "Duplikat") }
        var selectedReason by remember(cancelTarget?.order?.id) { mutableStateOf(cancelReasons.first()) }
        var cancelExtraNote by remember(cancelTarget?.order?.id) { mutableStateOf("") }
        cancelTarget?.let { target ->
            AppDialog(
                visible = true,
                onDismiss = { cancelTarget = null },
                title = "Batalkan Pesanan #${target.order.queueNumber}?"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Stok bahan bersih dari pesanan ini akan otomatis dikembalikan.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cancelReasons.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cancelExtraNote,
                        onValueChange = { cancelExtraNote = it },
                        label = { OptionalLabel("Catatan tambahan") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { cancelTarget = null }, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Kembali")
                        }
                        CrimsonPillButton(
                            text = "Ya, Batalkan",
                            onClick = {
                                viewModel.cancelOrderWithReason(target.order.id, selectedReason, cancelExtraNote)
                                cancelTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Konfirmasi Hapus Permanen Langkah 1
        deleteStep1Target?.let { target ->
            AppDialog(
                visible = true,
                onDismiss = { deleteStep1Target = null },
                title = "Hapus Pesanan #${target.order.queueNumber}?"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tindakan ini akan menghapus pesanan senilai ${Formatters.formatRupiah(target.order.total)} beserta itemnya. Jika belum dibatalkan, stok bersih akan dikembalikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { deleteStep1Target = null }, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Batal")
                        }
                        CrimsonPillButton(
                            text = "Lanjutkan",
                            onClick = {
                                deleteStep2Target = target
                                deleteStep1Target = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Konfirmasi Hapus Permanen Langkah 2 (Final)
        deleteStep2Target?.let { target ->
            AppDialog(
                visible = true,
                onDismiss = { deleteStep2Target = null },
                title = "Yakin Hapus Permanen?"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Data yang dihapus tidak dapat dipulihkan lagi kecuali dari file backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandColors.Danger
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { deleteStep2Target = null }, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Urungkan")
                        }
                        CrimsonPillButton(
                            text = "Hapus Sekarang",
                            onClick = {
                                viewModel.deleteOrderPermanently(target.order.id)
                                deleteStep2Target = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
