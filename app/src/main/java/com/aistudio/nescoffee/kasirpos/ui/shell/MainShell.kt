package com.aistudio.nescoffee.kasirpos.ui.shell

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.components.AppDetailTopBar
import com.aistudio.nescoffee.kasirpos.ui.components.AppTabTopBar
import com.aistudio.nescoffee.kasirpos.ui.components.FloatingBottomTabBar
import com.aistudio.nescoffee.kasirpos.ui.components.HybridSidebarContainer
import com.aistudio.nescoffee.kasirpos.ui.motion.AppMotionEngine
import com.aistudio.nescoffee.kasirpos.ui.motion.LocalNavAnimatedVisibilityScope
import com.aistudio.nescoffee.kasirpos.ui.motion.LocalSharedTransitionScope
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberEffectiveMotionLevel
import com.aistudio.nescoffee.kasirpos.ui.navigation.AppRoute
import com.aistudio.nescoffee.kasirpos.ui.navigation.BackAction
import com.aistudio.nescoffee.kasirpos.ui.navigation.MainTab
import com.aistudio.nescoffee.kasirpos.ui.navigation.NavigationController
import com.aistudio.nescoffee.kasirpos.ui.navigation.SettingsSubRoute
import com.aistudio.nescoffee.kasirpos.ui.theme.LiquidGlassBackground
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalGlassMotionPause
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MainShell(
    nav: NavigationController,
    settings: AppSettings,
    lowStockCount: Int,
    qrisStatusLabel: String,
    qrisStatusActive: Boolean,
    onExit: () -> Unit,
    kasirContent: @Composable (Modifier) -> Unit,
    pesananContent: @Composable (Modifier) -> Unit,
    laporanContent: @Composable (Modifier) -> Unit,
    kelolaContent: @Composable (Modifier) -> Unit,
    detailContent: @Composable (AppRoute, Modifier) -> Unit
) {
    val motion = rememberEffectiveMotionLevel()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = nav.activeTab.index) { MainTab.entries.size }
    var sidebarDragging by remember { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var routeTransitionRunning by remember { mutableStateOf(false) }

    LaunchedEffect(nav.activeTab) {
        if (pagerState.currentPage != nav.activeTab.index) {
            if (motion == MotionLevel.MATI) {
                pagerState.scrollToPage(nav.activeTab.index)
            } else {
                pagerState.animateScrollToPage(nav.activeTab.index)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            val settled = MainTab.fromIndex(pagerState.currentPage)
            if (nav.activeTab != settled && nav.currentRoute == null) {
                nav.selectTab(settled)
            }
        }
    }

    val motionPaused = pagerState.isScrollInProgress || sidebarDragging || routeTransitionRunning || backProgress > 0.001f

    if (!nav.hasOverlay) {
        PredictiveBackHandler { progressFlow ->
            try {
                progressFlow.collect { event ->
                    backProgress = event.progress
                }
                backProgress = 0f
                when (nav.resolveBackAction()) {
                    BackAction.DISMISS_OVERLAY -> Unit
                    BackAction.CLOSE_SIDEBAR -> nav.closeSidebar()
                    BackAction.POP_ROUTE -> nav.popRoute()
                    BackAction.GO_TO_KASIR_TAB -> {
                        nav.selectTab(MainTab.KASIR)
                        scope.launch { pagerState.animateScrollToPage(MainTab.KASIR.index) }
                    }
                    BackAction.EXIT -> onExit()
                }
            } catch (_: CancellationException) {
                backProgress = 0f
            }
        }
    }

    val currentRoute = nav.currentRoute

    CompositionLocalProvider(LocalGlassMotionPause provides motionPaused) {
        LiquidGlassBackground {
            HybridSidebarContainer(
                isOpen = nav.isSidebarOpen,
                allowEdgeSwipeToOpen = currentRoute != null,
                storeName = settings.storeName,
                qrisStatusLabel = qrisStatusLabel,
                qrisStatusActive = qrisStatusActive,
                lowStockCount = lowStockCount,
                hasIntegrityIssue = settings.lastIntegrityIssueCount > 0,
                onOpenChange = { open -> if (open) nav.openSidebar() else nav.closeSidebar() },
                onNavigateRoute = { route -> nav.push(route) },
                onOpenQrisSettings = { nav.push(AppRoute.SettingsSub(SettingsSubRoute.SUARA_QRIS)) },
                onDragStateChange = { dragging -> sidebarDragging = dragging }
            ) {
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this@SharedTransitionLayout) {
                        AnimatedContent(
                            targetState = currentRoute,
                            transitionSpec = {
                                if (motion == MotionLevel.MATI) {
                                    fadeIn(AppMotionEngine.effectsTween(0)) togetherWith fadeOut(AppMotionEngine.effectsTween(0))
                                } else if (targetState != null && initialState == null) {
                                    (slideInHorizontally(AppMotionEngine.spatialSpring<IntOffset>(0.86f, 400f)) { it / 5 } +
                                        fadeIn(AppMotionEngine.effectsTween(180))) togetherWith
                                        fadeOut(AppMotionEngine.effectsTween(140))
                                } else if (targetState == null && initialState != null) {
                                    fadeIn(AppMotionEngine.effectsTween(160)) togetherWith
                                        (slideOutHorizontally(AppMotionEngine.effectsTween<IntOffset>(160)) { it / 5 } +
                                            fadeOut(AppMotionEngine.effectsTween(140)))
                                } else {
                                    fadeIn(AppMotionEngine.effectsTween(160)) togetherWith fadeOut(AppMotionEngine.effectsTween(140))
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                if (currentRoute != null && backProgress > 0f) {
                                    translationX = backProgress * 48f
                                    alpha = 1f - backProgress * 0.08f
                                }
                            },
                            label = "shell_route_axis"
                        ) { route ->
                            LaunchedEffect(this.transition.isRunning) {
                                routeTransitionRunning = this@AnimatedContent.transition.isRunning
                            }
                            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this@AnimatedContent) {
                                if (route == null) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            AppTabTopBar(
                                                title = when (nav.activeTab) {
                                                    MainTab.KASIR -> settings.storeName.ifBlank { "Nescaffee Kasir" }
                                                    else -> nav.activeTab.label
                                                },
                                                subtitle = if (nav.activeTab == MainTab.KASIR) "Kasir Cepat Offline" else null,
                                                onOpenSidebar = { nav.openSidebar() }
                                            )
                                            HorizontalPager(
                                                state = pagerState,
                                                beyondViewportPageCount = 1,
                                                modifier = Modifier.weight(1f)
                                            ) { page ->
                                                val tabModifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(bottom = 86.dp)
                                                when (MainTab.fromIndex(page)) {
                                                    MainTab.KASIR -> kasirContent(tabModifier)
                                                    MainTab.PESANAN -> pesananContent(tabModifier)
                                                    MainTab.LAPORAN -> laporanContent(tabModifier)
                                                    MainTab.KELOLA -> kelolaContent(tabModifier)
                                                }
                                            }
                                        }
                                        val pageOffsetFraction by remember(pagerState) {
                                            derivedStateOf { pagerState.currentPageOffsetFraction }
                                        }
                                        FloatingBottomTabBar(
                                            currentIndex = pagerState.currentPage,
                                            pageOffsetFraction = pageOffsetFraction,
                                            onSelectTab = { tab ->
                                                nav.selectTab(tab)
                                                scope.launch {
                                                    if (motion == MotionLevel.MATI) {
                                                        pagerState.scrollToPage(tab.index)
                                                    } else {
                                                        pagerState.animateScrollToPage(tab.index)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        AppDetailTopBar(
                                            title = route.title,
                                            onBack = { nav.popRoute() }
                                        )
                                        detailContent(route, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
