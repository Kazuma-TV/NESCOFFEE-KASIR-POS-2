package com.aistudio.nescoffee.kasirpos.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(val index: Int, val label: String, val routeTag: String) {
    KASIR(0, "Kasir", "tab_kasir"),
    PESANAN(1, "Pesanan", "tab_pesanan"),
    LAPORAN(2, "Laporan", "tab_laporan"),
    KELOLA(3, "Kelola", "tab_kelola");

    fun icon(): ImageVector = when (this) {
        KASIR -> Icons.Rounded.PointOfSale
        PESANAN -> Icons.AutoMirrored.Rounded.ReceiptLong
        LAPORAN -> Icons.Rounded.Assessment
        KELOLA -> Icons.Rounded.DashboardCustomize
    }

    companion object {
        fun fromIndex(index: Int): MainTab = entries.firstOrNull { it.index == index } ?: KASIR
    }
}

enum class SettingsSubRoute(val title: String) {
    TOKO("Profil Toko"),
    TAMPILAN("Tampilan & Kaca"),
    PEMBAYARAN_QRIS("Pembayaran QRIS"),
    SUARA_QRIS("Suara & Notifikasi QRIS"),
    BACKUP("Cadangkan & Pulihkan"),
    PENGINGAT("Pengingat Otomatis"),
    FITUR("Fitur Kasir"),
    DATA("Data & Integritas"),
    TENTANG("Tentang Aplikasi")
}

@Immutable
sealed interface AppRoute {
    val title: String

    data object Stok : AppRoute { override val title: String = "Stok Bahan" }
    data object Kas : AppRoute { override val title: String = "Kas & Modal" }
    data object Pengeluaran : AppRoute { override val title: String = "Pengeluaran" }
    data object Promo : AppRoute { override val title: String = "Promo" }
    data object Karyawan : AppRoute { override val title: String = "Karyawan" }
    data class EmployeeDetail(val employeeId: Long) : AppRoute { override val title: String = "Hitung Gaji" }
    data object MenuResep : AppRoute { override val title: String = "Menu & Resep" }
    data object RingkasanMingguan : AppRoute { override val title: String = "Ringkasan Mingguan" }
    data object LaporanBulanan : AppRoute { override val title: String = "Laporan Bulanan" }
    data object TutupKasir : AppRoute { override val title: String = "Tutup Kasir" }
    data object Pengaturan : AppRoute { override val title: String = "Pengaturan" }
    data class SettingsSub(val sub: SettingsSubRoute) : AppRoute { override val title: String = sub.title }
}

enum class BackAction {
    DISMISS_OVERLAY,
    CLOSE_SIDEBAR,
    POP_ROUTE,
    GO_TO_KASIR_TAB,
    EXIT
}

/**
 * Prioritas tombol Back resmi Nescaffee Kasir v2.0.0:
 * DISMISS_OVERLAY -> CLOSE_SIDEBAR -> POP_ROUTE -> GO_TO_KASIR_TAB -> EXIT
 */
object SidebarBackPriority {
    fun resolve(
        hasOverlay: Boolean,
        isSidebarOpen: Boolean,
        backStackSize: Int,
        activeTab: MainTab
    ): BackAction = when {
        hasOverlay -> BackAction.DISMISS_OVERLAY
        isSidebarOpen -> BackAction.CLOSE_SIDEBAR
        backStackSize > 0 -> BackAction.POP_ROUTE
        activeTab != MainTab.KASIR -> BackAction.GO_TO_KASIR_TAB
        else -> BackAction.EXIT
    }
}

class NavigationController {
    var activeTab by mutableStateOf(MainTab.KASIR)
        private set

    var isSidebarOpen by mutableStateOf(false)
        private set

    private val backStack = mutableStateListOf<AppRoute>()

    val currentRoute: AppRoute?
        get() = backStack.lastOrNull()

    val backStackSize: Int
        get() = backStack.size

    private var overlayDepth by mutableIntStateOf(0)

    val hasOverlay: Boolean
        get() = overlayDepth > 0

    fun selectTab(tab: MainTab) {
        activeTab = tab
        if (backStack.isNotEmpty()) {
            backStack.clear()
        }
    }

    fun push(route: AppRoute) {
        if (backStack.lastOrNull() == route) return
        backStack.add(route)
    }

    fun replaceTop(route: AppRoute) {
        if (backStack.isNotEmpty()) {
            backStack[backStack.lastIndex] = route
        } else {
            backStack.add(route)
        }
    }

    fun popRoute(): Boolean {
        if (backStack.isEmpty()) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun clearToTab(tab: MainTab) {
        backStack.clear()
        activeTab = tab
    }

    fun openSidebar() {
        isSidebarOpen = true
    }

    fun closeSidebar() {
        isSidebarOpen = false
    }

    fun toggleSidebar() {
        isSidebarOpen = !isSidebarOpen
    }

    fun registerOverlayOpen() {
        overlayDepth += 1
    }

    fun registerOverlayClose() {
        if (overlayDepth > 0) overlayDepth -= 1
    }

    fun resolveBackAction(): BackAction = SidebarBackPriority.resolve(
        hasOverlay = hasOverlay,
        isSidebarOpen = isSidebarOpen,
        backStackSize = backStack.size,
        activeTab = activeTab
    )

    @Composable
    fun isOnRootTab(): Boolean = currentRoute == null
}
