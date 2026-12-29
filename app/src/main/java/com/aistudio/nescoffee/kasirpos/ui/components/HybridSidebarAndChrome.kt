package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.BuildConfig
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.motion.AppMotionEngine
import com.aistudio.nescoffee.kasirpos.ui.motion.FluidPillMorphCalculator
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberAppHaptics
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberEffectiveMotionLevel
import com.aistudio.nescoffee.kasirpos.ui.navigation.AppRoute
import com.aistudio.nescoffee.kasirpos.ui.navigation.MainTab
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalGlassMotionPause
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.RenderEffectCachePool
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassBackdrop
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassRimLight
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Kontainer Hybrid Left Slide-Out Sidebar (280..300dp, maks 82% lebar layar).
 * - Di 4 Tab utama: edge-drag kiri DINONAKTIFKAN (hanya via ikon hamburger).
 * - Di Layar Detail: slide-to-open aktif DI DALAM system gesture inset kiri (~28dp).
 * - Keyboard otomatis tertutup saat sidebar dibuka.
 */
@Composable
fun HybridSidebarContainer(
    isOpen: Boolean,
    allowEdgeSwipeToOpen: Boolean,
    storeName: String,
    qrisStatusLabel: String,
    qrisStatusActive: Boolean,
    lowStockCount: Int,
    hasIntegrityIssue: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onNavigateRoute: (AppRoute) -> Unit,
    onOpenQrisSettings: () -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val motionPaused = LocalGlassMotionPause.current
    val density = LocalDensity.current
    val motion = rememberEffectiveMotionLevel()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(if (isOpen) 1f else 0f) }
    var isDragging by remember { mutableStateOf(false) }

    val systemLeftInsetPx = WindowInsets.systemGestures.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr)
    val safeStartThresholdPx = systemLeftInsetPx.coerceAtLeast(with(density) { 28.dp.roundToPx() })

    LaunchedEffect(isOpen) {
        if (isOpen) {
            keyboard?.hide()
            focusManager.clearFocus()
        }
        val target = if (isOpen) 1f else 0f
        if (motion == MotionLevel.MATI) {
            progress.snapTo(target)
        } else {
            progress.animateTo(target, AppMotionEngine.spatialSpring(dampingRatio = 0.88f, stiffness = 420f))
        }
        isDragging = false
        onDragStateChange(progress.value > 0.005f && progress.value < 0.995f)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val drawerWidthDp = (maxWidth * 0.82f).coerceIn(260.dp, 300.dp)
        val drawerWidthPx = with(density) { drawerWidthDp.toPx() }

        val gestureMod = if (allowEdgeSwipeToOpen && !isOpen) {
            Modifier.pointerInput(drawerWidthPx, safeStartThresholdPx) {
                var startedValid = false
                var totalDx = 0f
                var totalDy = 0f
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        startedValid = start.x >= safeStartThresholdPx && start.x <= safeStartThresholdPx + with(density) { 72.dp.toPx() }
                        totalDx = 0f
                        totalDy = 0f
                        if (startedValid) {
                            keyboard?.hide()
                            focusManager.clearFocus()
                            isDragging = true
                            onDragStateChange(true)
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!startedValid) return@detectHorizontalDragGestures
                        totalDx += dragAmount
                        if (totalDx > 0f && abs(totalDx) > abs(totalDy) * 1.5f) {
                            scope.launch {
                                val next = (progress.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                                progress.snapTo(next)
                            }
                        }
                    },
                    onDragCancel = {
                        if (startedValid) {
                            scope.launch {
                                progress.animateTo(0f, AppMotionEngine.spatialSpring())
                                isDragging = false
                                onDragStateChange(false)
                            }
                        }
                        startedValid = false
                    },
                    onDragEnd = {
                        if (startedValid) {
                            val shouldOpen = progress.value >= 0.30f
                            onOpenChange(shouldOpen)
                            scope.launch {
                                progress.animateTo(if (shouldOpen) 1f else 0f, AppMotionEngine.spatialSpring())
                                isDragging = false
                                onDragStateChange(false)
                            }
                        }
                        startedValid = false
                    }
                )
            }
        } else {
            Modifier
        }

        val sidebarBackdropBlurEffect = remember(
            tokens.sidebarRenderEffectAllowed,
            tokens.sidebarDiscreteBlurDp,
            motionPaused,
            density.density
        ) {
            if (tokens.sidebarRenderEffectAllowed && tokens.sidebarDiscreteBlurDp > 0 && !motionPaused) {
                RenderEffectCachePool.get(tokens.sidebarDiscreteBlurDp, density.density)
            } else {
                null
            }
        }
        val shouldBlurBehindSidebar = progress.value > 0.001f && !isDragging && sidebarBackdropBlurEffect != null

        Box(modifier = Modifier.fillMaxSize().then(gestureMod)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = if (shouldBlurBehindSidebar) sidebarBackdropBlurEffect else null
                    }
            ) {
                content()
            }

            if (progress.value > 0.004f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress.value }
                        .background(tokens.scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onOpenChange(false) }
                        )
                        .pointerInput(drawerWidthPx) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount ->
                                    if (dragAmount < 0f || progress.value < 1f) {
                                        isDragging = true
                                        onDragStateChange(true)
                                        scope.launch {
                                            progress.snapTo((progress.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    onDragStateChange(false)
                                },
                                onDragEnd = {
                                    val keepOpen = progress.value >= 0.65f
                                    onOpenChange(keepOpen)
                                    scope.launch {
                                        progress.animateTo(if (keepOpen) 1f else 0f, AppMotionEngine.spatialSpring())
                                        isDragging = false
                                        onDragStateChange(false)
                                    }
                                }
                            )
                        }
                )

                val sidebarShape = remember { RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp) }
                Surface(
                    shape = sidebarShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(drawerWidthDp)
                        .graphicsLayer {
                            translationX = -drawerWidthPx * (1f - progress.value)
                        }
                        .clip(sidebarShape)
                        .liquidGlassRimLight(
                            cornerRadius = 28.dp,
                            isDark = tokens.isDark,
                            enabled = tokens.rimLightEnabled,
                            strokeWidthDp = tokens.rimWidthDp
                        )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .liquidGlassBackdrop(
                                    cornerRadius = 28.dp,
                                    elevated = true,
                                    useSidebarBlur = true,
                                    blurIntensityOverride = tokens.sidebarBlurIntensity,
                                    clipShape = sidebarShape
                                )
                        )
                        SidebarContent(
                            storeName = storeName.ifBlank { "Nescaffee Kasir" },
                            qrisStatusLabel = qrisStatusLabel,
                            qrisStatusActive = qrisStatusActive,
                            lowStockCount = lowStockCount,
                            hasIntegrityIssue = hasIntegrityIssue,
                            onSelectRoute = { route ->
                                scope.launch {
                                    onOpenChange(false)
                                    delay(140)
                                    onNavigateRoute(route)
                                }
                            },
                            onSelectQrisStatus = {
                                scope.launch {
                                    onOpenChange(false)
                                    delay(140)
                                    onOpenQrisSettings()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarContent(
    storeName: String,
    qrisStatusLabel: String,
    qrisStatusActive: Boolean,
    lowStockCount: Int,
    hasIntegrityIssue: Boolean,
    onSelectRoute: (AppRoute) -> Unit,
    onSelectQrisStatus: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val haptics = rememberAppHaptics()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = storeName,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Surface(
            onClick = {
                haptics.tick()
                onSelectQrisStatus()
            },
            shape = RoundedCornerShape(999.dp),
            color = if (qrisStatusActive) BrandColors.Success.copy(alpha = 0.16f) else tokens.pillFill,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sidebar_qris_status")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (qrisStatusActive) BrandColors.SuccessSoft else BrandColors.WarningSoft)
                )
                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(16.dp))
                Text(
                    text = qrisStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = tokens.dividerColor)
        Spacer(modifier = Modifier.height(4.dp))

        SidebarMenuItem("Stok", Icons.Rounded.Inventory2, showBadge = lowStockCount > 0) {
            haptics.tick(); onSelectRoute(AppRoute.Stok)
        }
        SidebarMenuItem("Kas", Icons.Rounded.AccountBalanceWallet) {
            haptics.tick(); onSelectRoute(AppRoute.Kas)
        }
        SidebarMenuItem("Pengeluaran", Icons.AutoMirrored.Rounded.ReceiptLong) {
            haptics.tick(); onSelectRoute(AppRoute.Pengeluaran)
        }
        SidebarMenuItem("Promo", Icons.Rounded.LocalOffer) {
            haptics.tick(); onSelectRoute(AppRoute.Promo)
        }
        SidebarMenuItem("Karyawan", Icons.Rounded.Badge) {
            haptics.tick(); onSelectRoute(AppRoute.Karyawan)
        }
        SidebarMenuItem("Menu & Resep", Icons.Rounded.RestaurantMenu) {
            haptics.tick(); onSelectRoute(AppRoute.MenuResep)
        }

        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(color = tokens.dividerColor)
        SidebarMenuItem(
            label = "Pengaturan",
            icon = Icons.Rounded.Settings,
            showBadge = hasIntegrityIssue,
            testTag = "sidebar_settings"
        ) {
            haptics.tick(); onSelectRoute(AppRoute.Pengaturan)
        }
        Text(
            text = "Nescaffee Kasir • v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp)
        )
    }
}

@Composable
private fun SidebarMenuItem(
    label: String,
    icon: ImageVector,
    showBadge: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = (if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BrandColors.CrimsonMain)
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Top bar 4 tab utama:
 * - Hamburger kiri (>= 48.dp, testTag = "btn_open_sidebar")
 * - Pojok kanan atas WAJIB KOSONG
 */
@Composable
fun AppTabTopBar(
    title: String,
    subtitle: String? = null,
    onOpenSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onOpenSidebar,
            modifier = Modifier.testTag("btn_open_sidebar")
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Buka menu samping",
                tint = tokens.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Pojok kanan atas sengaja dikosongkan sesuai aturan hybrid navigation
        Spacer(modifier = Modifier.width(48.dp))
    }
}

@Composable
fun AppDetailTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("btn_back")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                tint = tokens.textPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, end = 12.dp)
                .semantics { heading() }
        )
    }
}

@Composable
fun FloatingBottomTabBar(
    currentIndex: Int,
    pageOffsetFraction: Float,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val haptics = rememberAppHaptics()
    val tabs = MainTab.entries

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val pillShape = remember { RoundedCornerShape(999.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clip(pillShape)
                .liquidGlassRimLight(
                    cornerRadius = 999.dp,
                    isDark = tokens.isDark,
                    enabled = tokens.rimLightEnabled,
                    strokeWidthDp = tokens.rimWidthDp
                )
        ) {
            // Layer kaca buram terpisah di belakang agar ikon & teks tab tetap 100% tajam
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidGlassBackdrop(
                        cornerRadius = 999.dp,
                        elevated = true,
                        clipShape = pillShape
                    )
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val geom = FluidPillMorphCalculator.compute(
                    pageOffsetFraction = pageOffsetFraction,
                    currentIndex = currentIndex,
                    tabCount = tabs.size,
                    containerWidthPx = containerWidthPx
                )

                Box(
                    modifier = Modifier
                        .offset { IntOffset(geom.leftPx.roundToInt(), 0) }
                        .width(with(LocalDensity.current) { geom.widthPx.toDp() })
                        .height(54.dp)
                        .clip(pillShape)
                        .background(BrandColors.CrimsonBrush)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.index == currentIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (!selected) {
                                            haptics.tick()
                                            onSelectTab(tab)
                                        }
                                    }
                                )
                                .testTag(tab.routeTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon(),
                                    contentDescription = tab.label,
                                    tint = if (selected) BrandColors.OnCrimson else tokens.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) BrandColors.OnCrimson else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
