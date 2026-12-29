package com.aistudio.nescoffee.kasirpos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.nescoffee.kasirpos.audio.VoicePackEngine
import com.aistudio.nescoffee.kasirpos.data.backup.AppChangelog
import com.aistudio.nescoffee.kasirpos.data.backup.DataIntegrityChecker
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.qris.QrisListenerBinder
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.motion.DisplayRefreshRateController
import com.aistudio.nescoffee.kasirpos.ui.navigation.AppRoute
import com.aistudio.nescoffee.kasirpos.ui.navigation.MainTab
import com.aistudio.nescoffee.kasirpos.ui.navigation.NavigationController
import com.aistudio.nescoffee.kasirpos.ui.navigation.SettingsSubRoute
import com.aistudio.nescoffee.kasirpos.ui.screens.BackupSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.DataSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.EmployeeDetailScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.FiturSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.KasScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.KaryawanScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.KelolaHubScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.LaporanBulananScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.MenuResepScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.NewKasirScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.NewLaporanScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PembayaranQrisSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PengaturanHubScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PengeluaranScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PengingatSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PesananScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.PromoScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.RingkasanMingguanScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.StokScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.SuaraQrisSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.TampilanSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.TentangSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.TokoSettingsScreen
import com.aistudio.nescoffee.kasirpos.ui.screens.TutupKasirScreen
import com.aistudio.nescoffee.kasirpos.ui.shell.MainShell
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.NescaffeeLiquidGlassTheme
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.KasirViewModel
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel
import com.aistudio.nescoffee.kasirpos.work.ReminderScheduler
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as NescaffeeApp).container

        setContent {
            val settingsNullable by appContainer.settingsRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val settings = settingsNullable ?: AppSettings()
            var showWhatsNew by remember { mutableStateOf(false) }
            val lowStockCount by appContainer.posRepository.lowStockCount
                .collectAsStateWithLifecycle(initialValue = 0)
            val qrisStatus by QrisListenerBinder.status.collectAsStateWithLifecycle()
            val nav = remember { NavigationController() }
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current

            val kasirViewModel: KasirViewModel = viewModel(
                factory = KasirViewModel.Factory(appContainer.posRepository)
            )
            val manageViewModel: ManageViewModel = viewModel(
                factory = ManageViewModel.Factory(appContainer.posRepository)
            )

            // Inisialisasi paket suara lokal, cek integritas 1x per versionCode, dan sinkron pengingat
            LaunchedEffect(Unit) {
                VoicePackEngine.ensureBuiltInPacks(appContainer.posRepository)
                DataIntegrityChecker.runAndPersistOnceIfNeeded(
                    repository = appContainer.posRepository,
                    settingsRepo = appContainer.settingsRepository,
                    force = false
                )
                ReminderScheduler.sync(applicationContext, appContainer.settingsRepository.getCurrent())
            }

            // Refresh jujur 3 status pendengar QRIS & refresh rate layar tiap ON_RESUME
            DisposableEffect(lifecycleOwner, settings.qrisListenerEnabled, settings.motionLevel) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        QrisListenerBinder.refresh(applicationContext, settings.qrisListenerEnabled, autoRebind = true)
                        DisplayRefreshRateController.applyToActivity(this@MainActivity, settings.motionLevel)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            LaunchedEffect(settings.qrisListenerEnabled) {
                QrisListenerBinder.refresh(applicationContext, settings.qrisListenerEnabled, autoRebind = true)
            }

            LaunchedEffect(settings.motionLevel) {
                DisplayRefreshRateController.applyToActivity(this@MainActivity, settings.motionLevel)
            }

            LaunchedEffect(settingsNullable?.lastSeenChangelogVersionCode) {
                val loaded = settingsNullable ?: return@LaunchedEffect
                if (loaded.lastSeenChangelogVersionCode < BuildConfig.VERSION_CODE) {
                    showWhatsNew = true
                }
            }

            val registerOverlay: (Boolean) -> Unit = { open ->
                if (open) nav.registerOverlayOpen() else nav.registerOverlayClose()
            }

            val updateSettings: ((AppSettings) -> AppSettings) -> Unit = { transform ->
                scope.launch { appContainer.settingsRepository.update(transform) }
            }

            NescaffeeLiquidGlassTheme(settings = settings) {
                MainShell(
                    nav = nav,
                    settings = settings,
                    lowStockCount = lowStockCount,
                    qrisStatusLabel = qrisStatus.shortHeaderLabel,
                    qrisStatusActive = qrisStatus.isFullyOperational,
                    onExit = { finish() },
                    kasirContent = { mod ->
                        NewKasirScreen(
                            viewModel = kasirViewModel,
                            settings = settings,
                            onChangeLayoutMode = { mode -> updateSettings { it.copy(kasirLayoutMode = mode) } },
                            onOpenMenuResep = { nav.push(AppRoute.MenuResep) },
                            onRegisterOverlay = registerOverlay,
                            modifier = mod
                        )
                    },
                    pesananContent = { mod ->
                        PesananScreen(
                            viewModel = kasirViewModel,
                            settings = settings,
                            onGoKasir = { nav.selectTab(MainTab.KASIR) },
                            onEditOrderGoKasir = { nav.selectTab(MainTab.KASIR) },
                            onOpenTutupKasir = { nav.push(AppRoute.TutupKasir) },
                            onRegisterOverlay = registerOverlay,
                            modifier = mod
                        )
                    },
                    laporanContent = { mod ->
                        NewLaporanScreen(
                            viewModel = manageViewModel,
                            onOpenRoute = { nav.push(it) },
                            onGoKasir = { nav.selectTab(MainTab.KASIR) },
                            onRegisterOverlay = registerOverlay,
                            modifier = mod
                        )
                    },
                    kelolaContent = { mod ->
                        KelolaHubScreen(
                            viewModel = manageViewModel,
                            onOpenRoute = { nav.push(it) },
                            modifier = mod
                        )
                    },
                    detailContent = { route, mod ->
                        when (route) {
                            AppRoute.Stok -> StokScreen(manageViewModel, registerOverlay, mod)
                            AppRoute.Kas -> KasScreen(
                                viewModel = manageViewModel,
                                onRegisterOverlay = registerOverlay,
                                onOpenTutupKasir = { nav.push(AppRoute.TutupKasir) },
                                onOpenEmployee = { empId -> nav.push(AppRoute.EmployeeDetail(empId)) },
                                modifier = mod
                            )
                            AppRoute.Pengeluaran -> PengeluaranScreen(manageViewModel, registerOverlay, mod)
                            AppRoute.Promo -> PromoScreen(manageViewModel, registerOverlay, mod)
                            AppRoute.Karyawan -> KaryawanScreen(
                                viewModel = manageViewModel,
                                onOpenEmployeeDetail = { nav.push(AppRoute.EmployeeDetail(it)) },
                                onRegisterOverlay = registerOverlay,
                                modifier = mod
                            )
                            is AppRoute.EmployeeDetail -> EmployeeDetailScreen(
                                employeeId = route.employeeId,
                                viewModel = manageViewModel,
                                settings = settings,
                                onUpdateSettings = updateSettings,
                                onRegisterOverlay = registerOverlay,
                                modifier = mod
                            )
                            AppRoute.MenuResep -> MenuResepScreen(manageViewModel, registerOverlay, mod)
                            AppRoute.RingkasanMingguan -> RingkasanMingguanScreen(manageViewModel, mod)
                            AppRoute.LaporanBulanan -> LaporanBulananScreen(manageViewModel, settings, mod)
                            AppRoute.TutupKasir -> TutupKasirScreen(manageViewModel, settings, mod)
                            AppRoute.Pengaturan -> PengaturanHubScreen(
                                settings = settings,
                                onOpenSub = { sub -> nav.push(AppRoute.SettingsSub(sub)) },
                                modifier = mod
                            )
                            is AppRoute.SettingsSub -> when (route.sub) {
                                SettingsSubRoute.TOKO -> TokoSettingsScreen(settings, updateSettings, mod)
                                SettingsSubRoute.TAMPILAN -> TampilanSettingsScreen(settings, updateSettings, mod)
                                SettingsSubRoute.PEMBAYARAN_QRIS -> PembayaranQrisSettingsScreen(settings, updateSettings, mod)
                                SettingsSubRoute.SUARA_QRIS -> SuaraQrisSettingsScreen(
                                    settings = settings,
                                    repository = appContainer.posRepository,
                                    onUpdate = updateSettings,
                                    onRegisterOverlay = registerOverlay,
                                    modifier = mod
                                )
                                SettingsSubRoute.BACKUP -> BackupSettingsScreen(
                                    settings = settings,
                                    repository = appContainer.posRepository,
                                    settingsRepo = appContainer.settingsRepository,
                                    modifier = mod
                                )
                                SettingsSubRoute.PENGINGAT -> PengingatSettingsScreen(settings, updateSettings, mod)
                                SettingsSubRoute.FITUR -> FiturSettingsScreen(settings, updateSettings, mod)
                                SettingsSubRoute.DATA -> DataSettingsScreen(
                                    settings = settings,
                                    repository = appContainer.posRepository,
                                    settingsRepo = appContainer.settingsRepository,
                                    onRegisterOverlay = registerOverlay,
                                    modifier = mod
                                )
                                SettingsSubRoute.TENTANG -> TentangSettingsScreen(mod)
                            }
                        }
                    }
                )

                val latestEntry = AppChangelog.ENTRIES.firstOrNull()
                if (latestEntry != null) {
                    val tokens = LocalLiquidGlassTokens.current
                    AppDialog(
                        visible = showWhatsNew,
                        onDismiss = {
                            showWhatsNew = false
                            updateSettings { it.copy(lastSeenChangelogVersionCode = BuildConfig.VERSION_CODE) }
                        },
                        title = "Yang Baru di v${latestEntry.versionName}",
                        onRegisterOverlay = registerOverlay
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            latestEntry.notes.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                            CrimsonPillButton(
                                text = "Mengerti",
                                onClick = {
                                    showWhatsNew = false
                                    updateSettings { it.copy(lastSeenChangelogVersionCode = BuildConfig.VERSION_CODE) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
