package com.aistudio.nescoffee.kasirpos.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalAppSettings
import kotlin.math.abs

/**
 * Mesin fisika tunggal Nescaffee Kasir v2.0.0:
 * - SpatialSpring untuk posisi, ukuran, scale, container transform
 * - EffectsCurve untuk fade/opacity/warna (nol bounce, nol overshoot visual)
 */
object AppMotionEngine {
    val EffectsEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> spatialSpring(
        dampingRatio: Float = 0.84f,
        stiffness: Float = 380f,
        visibilityThreshold: T? = null
    ) = spring<T>(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
        visibilityThreshold = visibilityThreshold
    )

    fun spatialFloatSpring(
        dampingRatio: Float = 0.84f,
        stiffness: Float = 380f
    ) = spring<Float>(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
        visibilityThreshold = 0.001f
    )

    fun spatialIntOffsetSpring(
        dampingRatio: Float = 0.84f,
        stiffness: Float = 380f
    ) = spring<IntOffset>(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
        visibilityThreshold = IntOffset(1, 1)
    )

    fun <T> spatialSpringSnappy(visibilityThreshold: T? = null) = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 520f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> effectsTween(durationMs: Int = 180) = tween<T>(
        durationMillis = durationMs,
        easing = EffectsEasing
    )
}

@Immutable
data class PillMorphGeometry(
    val leftPx: Float,
    val widthPx: Float,
    val stretchFactor: Float
)

/**
 * Kalkulator stretch/squash fluida indikator tab & sliding pill.
 * Saat sedang berpindah antar slot, lebar memanjang halus lalu kembali presisi.
 */
object FluidPillMorphCalculator {
    fun compute(
        pageOffsetFraction: Float,
        currentIndex: Int,
        tabCount: Int,
        containerWidthPx: Float
    ): PillMorphGeometry {
        if (tabCount <= 0 || containerWidthPx <= 0f) {
            return PillMorphGeometry(0f, 0f, 1f)
        }
        val slotW = containerWidthPx / tabCount.toFloat()
        val position = (currentIndex + pageOffsetFraction).coerceIn(0f, (tabCount - 1).toFloat())
        val frac = abs(position - kotlin.math.round(position))
        val stretch = 1f + (frac * 0.28f)
        val width = (slotW * stretch).coerceAtMost(containerWidthPx)
        val center = (position + 0.5f) * slotW
        val left = (center - width / 2f).coerceIn(0f, (containerWidthPx - width).coerceAtLeast(0f))
        return PillMorphGeometry(leftPx = left, widthPx = width, stretchFactor = stretch)
    }
}

@Composable
fun rememberEffectiveMotionLevel(): MotionLevel {
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    return remember(settings.motionLevel, context) {
        if (settings.motionLevel != MotionLevel.IKUTI_SISTEM) {
            settings.motionLevel
        } else {
            val scale = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
                )
            }.getOrDefault(1.0f)
            when {
                scale <= 0.05f -> MotionLevel.MATI
                scale < 0.7f -> MotionLevel.HEMAT
                else -> MotionLevel.PENUH
            }
        }
    }
}

interface AppHaptics {
    fun tick()
    fun confirm()
    fun reject()
}

@Composable
fun rememberAppHaptics(): AppHaptics {
    val enabled = LocalAppSettings.current.hapticsEnabled
    val haptic = LocalHapticFeedback.current
    return remember(enabled, haptic) {
        object : AppHaptics {
            override fun tick() {
                if (enabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            override fun confirm() {
                if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }

            override fun reject() {
                if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
}

@Composable
fun Modifier.tactilePressScale(
    pressed: Boolean,
    pressedScale: Float = 0.96f
): Modifier {
    val level = rememberEffectiveMotionLevel()
    val target = if (pressed && level != MotionLevel.MATI) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = if (level == MotionLevel.MATI) {
            tween(0)
        } else {
            AppMotionEngine.spatialSpringSnappy()
        },
        label = "tactile_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.rimCatchlightSweep(
    progress: Float,
    cornerRadius: Dp = 20.dp,
    enabled: Boolean = true
): Modifier {
    if (!enabled || progress <= 0.001f || progress >= 0.999f) return this
    return this.drawWithCache {
        val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val x = size.width * progress
        val brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
            start = Offset(x - size.width * 0.35f, 0f),
            end = Offset(x + size.width * 0.35f, size.height)
        )
        onDrawWithContent {
            drawContent()
            drawRoundRect(
                brush = brush,
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

fun Modifier.trackPressState(onPressChanged: (Boolean) -> Unit): Modifier =
    this.pointerInput(onPressChanged) {
        detectTapGestures(
            onPress = {
                onPressChanged(true)
                tryAwaitRelease()
                onPressChanged(false)
            }
        )
    }

val SpringStiffnessNoBounce: Float = Spring.StiffnessMediumLow
