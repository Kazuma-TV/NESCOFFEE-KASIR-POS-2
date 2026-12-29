package com.aistudio.nescoffee.kasirpos.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File

fun Modifier.liquidGlassRimLight(
    cornerRadius: Dp = 20.dp, isDark: Boolean, enabled: Boolean = true, isActive: Boolean = false,
    accent: Color = BrandColors.CrimsonMain, strokeWidthDp: Float = 1.0f
): Modifier {
    if (!enabled) return this
    return this.drawWithCache {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val strokePx = strokeWidthDp.dp.toPx()
        val halfStroke = strokePx / 2f
        val topLeftColor = when {
            isActive -> accent.copy(alpha = if (isDark) 0.78f else 0.65f)
            isDark -> Color.White.copy(alpha = 0.28f)
            else -> Color.White.copy(alpha = 0.88f)
        }
        val midColor = when {
            isActive -> Color.White.copy(alpha = if (isDark) 0.16f else 0.30f)
            isDark -> Color.White.copy(alpha = 0.06f)
            else -> Color.Black.copy(alpha = 0.07f)
        }
        val bottomRightColor = when {
            isActive -> accent.copy(alpha = if (isDark) 0.36f else 0.28f)
            isDark -> Color.White.copy(alpha = 0.12f)
            else -> Color.Black.copy(alpha = 0.09f)
        }
        val brush = Brush.linearGradient(listOf(topLeftColor, midColor, bottomRightColor), Offset.Zero, Offset(size.width, size.height))
        val rectSize = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f))
        val cr = CornerRadius((radiusPx - halfStroke).coerceAtLeast(0f), (radiusPx - halfStroke).coerceAtLeast(0f))
        onDrawWithContent {
            drawContent()
            drawRoundRect(brush, Offset(halfStroke, halfStroke), rectSize, cr, style = Stroke(strokePx))
        }
    }
}

@Composable
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 20.dp, elevated: Boolean = false, isActive: Boolean = false, applyBlurWhenAllowed: Boolean = false
): Modifier {
    val tokens = LocalLiquidGlassTokens.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = when {
        isActive -> tokens.pillActiveFill
        elevated -> tokens.cardFillElevated
        else -> tokens.cardFill
    }
    // RenderEffect tidak pernah diterapkan ke parent berisi teks/ikon agar teks tetap 100% tajam.
    // Gunakan Modifier.liquidGlassBackdrop pada Box(Modifier.matchParentSize()) di belakang konten bila butuh blur.
    return this.clip(shape)
        .background(fill, shape)
        .liquidGlassRimLight(cornerRadius, tokens.isDark, tokens.rimLightEnabled, isActive, tokens.accentPrimary, tokens.rimWidthDp)
}

@Composable
fun Modifier.liquidGlassBackdrop(
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    isActive: Boolean = false,
    useSidebarBlur: Boolean = false,
    blurIntensityOverride: Float? = null,
    clipShape: RoundedCornerShape? = null
): Modifier {
    val tokens = LocalLiquidGlassTokens.current
    val motionPaused = LocalGlassMotionPause.current
    val density = LocalDensity.current.density
    val shape = remember(cornerRadius, clipShape) { clipShape ?: RoundedCornerShape(cornerRadius) }
    val fill = when {
        isActive -> tokens.pillActiveFill
        elevated -> tokens.cardFillElevated
        else -> tokens.cardFill
    }
    val useOverride = useSidebarBlur || blurIntensityOverride != null
    val allowed = if (useOverride) tokens.sidebarRenderEffectAllowed else tokens.renderEffectAllowed
    val blurDp = if (blurIntensityOverride != null) {
        LiquidGlassThemePolicy.quantizeBlurDp(blurIntensityOverride)
    } else if (useSidebarBlur) {
        tokens.sidebarDiscreteBlurDp
    } else {
        tokens.discreteBlurDp
    }
    val effect = remember(allowed, blurDp, motionPaused, density) {
        if (allowed && blurDp > 0 && !motionPaused) RenderEffectCachePool.get(blurDp, density) else null
    }
    return this.clip(shape)
        .let { if (effect != null) it.graphicsLayer { renderEffect = effect } else it }
        .background(fill, shape)
}

@Composable
fun LiquidGlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val settings = LocalAppSettings.current
    val tokens = LocalLiquidGlassTokens.current
    val targetPath = when {
        settings.customBgBlur > 0.05f && settings.customBgBlurredPath.isNotBlank() -> settings.customBgBlurredPath
        settings.customBgPath.isNotBlank() -> settings.customBgPath
        else -> ""
    }
    val customBitmap = remember(targetPath) {
        if (targetPath.isBlank()) null else runCatching {
            val file = File(targetPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 })?.asImageBitmap() else null
        }.getOrNull()
    }
    val stops = remember(settings.gradientTemplate, tokens.isDark) { gradientPaletteFor(settings.gradientTemplate, tokens.isDark) }
    val dualLeft = remember(settings.gradientColorLeftHex, stops.topPrimary) { parseHexColor(settings.gradientColorLeftHex, stops.topPrimary) }
    val dualRight = remember(settings.gradientColorRightHex, stops.topSecondary) { parseHexColor(settings.gradientColorRightHex, stops.topSecondary) }

    val bgOpacity = settings.customBgOpacity.coerceIn(0f, 1f)
    val showCustomBg = customBitmap != null && bgOpacity > 0.001f

    Box(
        modifier = modifier.fillMaxSize().drawWithCache {
            val base = tokens.baseBackground
            val intensity = settings.gradientIntensity.coerceIn(0f, 1f)
            val blend = settings.gradientBlendIntensity.coerceIn(0f, 1f)
            val topAlpha = (if (tokens.isDark) 0.92f else 0.85f) * intensity
            val bgBrush = Brush.verticalGradient(
                0.0f to stops.topPrimary.copy(alpha = topAlpha),
                0.28f to stops.topSecondary.copy(alpha = topAlpha * 0.42f),
                0.68f to base, 1.0f to base
            )
            val radiusScale = 0.60f + 0.55f * blend
            val leftSpot = Brush.radialGradient(
                0.0f to dualLeft.copy(alpha = topAlpha * (0.65f + 0.35f * blend)),
                0.55f to dualLeft.copy(alpha = topAlpha * 0.28f * blend),
                1.0f to Color.Transparent,
                center = Offset(size.width * 0.12f, size.height * 0.04f),
                radius = (size.maxDimension * radiusScale).coerceAtLeast(1f)
            )
            val rightSpot = Brush.radialGradient(
                0.0f to dualRight.copy(alpha = topAlpha * (0.65f + 0.35f * blend)),
                0.55f to dualRight.copy(alpha = topAlpha * 0.28f * blend),
                1.0f to Color.Transparent,
                center = Offset(size.width * 0.88f, size.height * 0.06f),
                radius = (size.maxDimension * radiusScale).coerceAtLeast(1f)
            )
            val fadeToBase = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.45f to base.copy(alpha = 0.65f),
                0.78f to base,
                1.0f to base
            )
            onDrawBehind {
                drawRect(base)
                if ((!showCustomBg || bgOpacity < 0.999f) && intensity > 0.01f) {
                    if (settings.gradientDualEnabled) {
                        drawRect(leftSpot)
                        drawRect(rightSpot)
                        drawRect(fadeToBase)
                    } else {
                        drawRect(bgBrush)
                    }
                }
            }
        }
    ) {
        if (customBitmap != null && bgOpacity > 0.001f) {
            Image(
                customBitmap,
                null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = bgOpacity }
            )
            val effectiveScrim = (settings.customBgScrim.coerceIn(0f, 0.85f) * bgOpacity)
            if (effectiveScrim > 0.001f) {
                Box(Modifier.fillMaxSize().background((if (tokens.isDark) Color.Black else Color.White).copy(alpha = effectiveScrim)))
            }
        }
        if (tokens.highContrast) {
            Box(Modifier.fillMaxSize().background(if (tokens.isDark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.25f)))
        }
        content()
    }
}

