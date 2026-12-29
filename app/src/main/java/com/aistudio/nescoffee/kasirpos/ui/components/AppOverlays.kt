package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.motion.AppMotionEngine
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberAppHaptics
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberEffectiveMotionLevel
import com.aistudio.nescoffee.kasirpos.ui.motion.sharedContainerBounds
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.GlassSurfaceRole
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Sheet kaca tunggal dengan tinggi stabil + GPU translationY saat drag tutup
 * dan dukungan Predictive Back kontinu.
 */
@Composable
fun AppSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onRegisterOverlay: ((Boolean) -> Unit)? = null,
    sharedBoundsKey: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val motion = rememberEffectiveMotionLevel()
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    DisposableEffect(visible) {
        if (visible) onRegisterOverlay?.invoke(true)
        onDispose { if (visible) onRegisterOverlay?.invoke(false) }
    }

    LaunchedEffect(visible) {
        if (visible) {
            dragOffset.snapTo(0f)
            backProgress = 0f
        }
    }

    if (visible) {
        PredictiveBackHandler { progressFlow ->
            try {
                progressFlow.collect { event ->
                    backProgress = event.progress
                }
                backProgress = 0f
                onDismiss()
            } catch (_: CancellationException) {
                backProgress = 0f
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(AppMotionEngine.effectsTween(if (motion == MotionLevel.MATI) 0 else 170)),
        exit = fadeOut(AppMotionEngine.effectsTween(if (motion == MotionLevel.MATI) 0 else 150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.scrimColor.copy(alpha = (tokens.scrimColor.alpha * (1f - backProgress * 0.45f)).coerceIn(0f, 1f)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (motion == MotionLevel.MATI) fadeIn() else slideInVertically(
                    animationSpec = AppMotionEngine.spatialSpring<IntOffset>(dampingRatio = 0.86f, stiffness = 360f)
                ) { it },
                exit = if (motion == MotionLevel.MATI) fadeOut() else slideOutVertically(
                    animationSpec = AppMotionEngine.effectsTween<IntOffset>(160)
                ) { it }
            ) {
                val sheetVisibilityScope = this
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .let { base ->
                            if (!sharedBoundsKey.isNullOrBlank()) {
                                base.sharedContainerBounds(
                                    key = sharedBoundsKey,
                                    animatedVisibilityScope = sheetVisibilityScope
                                )
                            } else {
                                base
                            }
                        }
                        .graphicsLayer {
                            translationY = dragOffset.value + (backProgress * 140f)
                        }
                        .liquidGlassSurface(cornerRadius = 28.dp, elevated = true, applyBlurWhenAllowed = false)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                scope.launch {
                                    dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f))
                                }
                            },
                            onDragStopped = { velocity ->
                                if (dragOffset.value > 150f || velocity > 900f) {
                                    scope.launch {
                                        dragOffset.snapTo(0f)
                                        onDismiss()
                                    }
                                } else {
                                    scope.launch {
                                        dragOffset.animateTo(0f, AppMotionEngine.spatialSpring())
                                    }
                                }
                            }
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.textSecondary.copy(alpha = 0.35f))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!title.isNullOrBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = tokens.dividerColor)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    content()
                }
            }
        }
    }
}

@Composable
fun AppDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    onRegisterOverlay: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    DisposableEffect(visible) {
        if (visible) onRegisterOverlay?.invoke(true)
        onDispose { if (visible) onRegisterOverlay?.invoke(false) }
    }
    if (!visible) return

    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { }
            onDismiss()
        } catch (_: CancellationException) {
            // Dibatalkan oleh pengguna
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .liquidGlassSurface(cornerRadius = 26.dp, elevated = true, applyBlurWhenAllowed = true)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            content()
        }
    }
}

@Composable
fun <T> SlidingPillRow(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    tagPrefix: String = "pill"
) {
    val tokens = LocalLiquidGlassTokens.current
    val haptics = rememberAppHaptics()

    val rowModifier = modifier
        .liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
        .padding(4.dp)
        .let { if (scrollable) it.horizontalScroll(rememberScrollState()) else it }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, item ->
            val selected = item == selectedItem
            val itemMod = (if (!scrollable) Modifier.weight(1f) else Modifier)
                .heightIn(min = 48.dp)
                .testTag("${tagPrefix}_$idx")
            Surface(
                onClick = {
                    if (!selected) {
                        haptics.tick()
                        onSelect(item)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) BrandColors.CrimsonMain else Color.Transparent,
                modifier = itemMod
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) BrandColors.OnCrimson else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun <T> VerticalSubAxis(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val motion = rememberEffectiveMotionLevel()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (motion == MotionLevel.MATI) {
                fadeIn(AppMotionEngine.effectsTween(0)) togetherWith fadeOut(AppMotionEngine.effectsTween(0))
            } else {
                (slideInVertically(AppMotionEngine.spatialSpring<IntOffset>(0.88f, 420f)) { it / 10 } +
                    fadeIn(AppMotionEngine.effectsTween(170))) togetherWith
                    (slideOutVertically(AppMotionEngine.effectsTween<IntOffset>(130)) { -it / 12 } +
                        fadeOut(AppMotionEngine.effectsTween(120)))
            }
        },
        label = "vertical_sub_axis"
    ) { state ->
        content(state)
    }
}
