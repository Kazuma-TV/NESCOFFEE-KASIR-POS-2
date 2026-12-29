package com.aistudio.nescoffee.kasirpos.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberEffectiveMotionLevel
import com.aistudio.nescoffee.kasirpos.util.CustomBackgroundStorage
import java.io.File

private const val GRADIENT_TRANSITION_MS = 600

fun Modifier.liquidGlassRimLight(
    cornerRadius: Dp = 20.dp,
    isDark: Boolean,
    enabled: Boolean = true,
    isActive: Boolean = false,
    accent: Color = BrandColors.CrimsonMain,
    strokeWidthDp: Float = 1.0f,
    rimAlphaOverride: Float? = null
): Modifier {
    if (!enabled) return this
    return this.drawWithCache {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val strokePx = strokeWidthDp.dp.toPx()
        val halfStroke = strokePx / 2f
        val baseTopAlpha = rimAlphaOverride ?: if (isDark) 0.28f else 0.88f
        val topLeftColor = when {
            isActive -> accent.copy(alpha = if (isDark) 0.78f else 0.65f)
            else -> Color.White.copy(alpha = baseTopAlpha.coerceIn(0f, 1f))
        }
        val midColor = when {
            isActive -> Color.White.copy(alpha = if (isDark) 0.16f else 0.30f)
            isDark -> Color.White.copy(alpha = (baseTopAlpha * 0.24f).coerceIn(0f, 0.35f))
            else -> Color.Black.copy(alpha = 0.07f)
        }
        val bottomRightColor = when {
            isActive -> accent.copy(alpha = if (isDark) 0.36f else 0.28f)
            isDark -> Color.White.copy(alpha = (baseTopAlpha * 0.45f).coerceIn(0f, 0.55f))
            else -> Color.Black.copy(alpha = 0.09f)
        }
        val brush = Brush.linearGradient(
            listOf(topLeftColor, midColor, bottomRightColor),
            Offset.Zero,
            Offset(size.width, size.height)
        )
        val rectSize = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        )
        val cr = CornerRadius(
            (radiusPx - halfStroke).coerceAtLeast(0f),
            (radiusPx - halfStroke).coerceAtLeast(0f)
        )
        onDrawWithContent {
            drawContent()
            drawRoundRect(brush, Offset(halfStroke, halfStroke), rectSize, cr, style = Stroke(strokePx))
        }
    }
}

@Composable
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    isActive: Boolean = false,
    applyBlurWhenAllowed: Boolean = false,
    role: GlassSurfaceRole = GlassSurfaceRole.CARD
): Modifier {
    val tokens = LocalLiquidGlassTokens.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = when {
        isActive -> tokens.pillActiveFill
        role == GlassSurfaceRole.PILL -> tokens.pillFill
        role == GlassSurfaceRole.SIDEBAR_CARD -> if (elevated) tokens.sidebarCardFill else tokens.sidebarCardItemFill
        elevated -> tokens.cardFillElevated
        else -> tokens.cardFill
    }
    val rimAlphaOverride = if (role == GlassSurfaceRole.SIDEBAR_CARD) tokens.sidebarCardRimAlpha else null
    // RenderEffect tidak pernah diterapkan ke parent berisi teks/ikon agar teks tetap 100% tajam.
    return this.clip(shape)
        .background(fill, shape)
        .liquidGlassRimLight(
            cornerRadius = cornerRadius,
            isDark = tokens.isDark,
            enabled = tokens.rimLightEnabled,
            isActive = isActive,
            accent = tokens.accentPrimary,
            strokeWidthDp = tokens.rimWidthDp,
            rimAlphaOverride = rimAlphaOverride
        )
}

@Composable
fun Modifier.liquidGlassBackdrop(
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false,
    isActive: Boolean = false,
    useSidebarBlur: Boolean = false,
    blurIntensityOverride: Float? = null,
    clipShape: RoundedCornerShape? = null,
    role: GlassSurfaceRole = if (useSidebarBlur) GlassSurfaceRole.SIDEBAR_CARD else GlassSurfaceRole.CARD
): Modifier {
    val tokens = LocalLiquidGlassTokens.current
    val motionPaused = LocalGlassMotionPause.current
    val density = LocalDensity.current.density
    val shape = remember(cornerRadius, clipShape) { clipShape ?: RoundedCornerShape(cornerRadius) }
    val fill = when {
        isActive -> tokens.pillActiveFill
        role == GlassSurfaceRole.PILL -> tokens.pillFill
        role == GlassSurfaceRole.SIDEBAR_CARD -> if (elevated) tokens.sidebarCardFill else tokens.sidebarCardItemFill
        elevated -> tokens.cardFillElevated
        else -> tokens.cardFill
    }

    // Panel/kartu sidebar hanya mengatur tingkat frost/tint matte karena konten di belakangnya
    // sudah di-blur optik realtime oleh Slider 3 (sidebar_glass_blur_intensity).
    val effect = if (role == GlassSurfaceRole.SIDEBAR_CARD || useSidebarBlur) {
        null
    } else {
        val allowed = when {
            blurIntensityOverride != null -> tokens.cardRenderEffectAllowed || tokens.renderEffectAllowed
            role == GlassSurfaceRole.PILL -> tokens.renderEffectAllowed
            else -> tokens.cardRenderEffectAllowed
        }
        val blurDp = when {
            blurIntensityOverride != null -> LiquidGlassThemePolicy.quantizeBlurDp(blurIntensityOverride)
            role == GlassSurfaceRole.PILL -> tokens.discreteBlurDp
            else -> tokens.cardDiscreteBlurDp
        }
        remember(allowed, blurDp, motionPaused, density) {
            if (allowed && blurDp > 0 && !motionPaused) RenderEffectCachePool.get(blurDp, density) else null
        }
    }

    return this.clip(shape)
        .let { if (effect != null) it.graphicsLayer { renderEffect = effect } else it }
        .background(fill, shape)
}

/**
 * 1 Composable tunggal untuk me-render Foto Latar di background seluruh aplikasi
 * maupun preview di TampilanSettingsScreen (zero duplikasi logika blur).
 *
 * - Android 12+ (API 31+, termasuk Android 13): SELALU memuat file asli `custom_bg.jpg`
 *   dengan GPU RenderEffect realtime kontinu (0.5 dp – 36.0 dp, resolusi 0.5 px) tanpa dead-zone
 *   dan tidak pernah diblokir oleh EffectLevel, MotionLevel, maupun status drag.
 * - Android 7–11 (API 24–30): memuat cache `custom_bg_blur_<rev>.jpg` hasil fastStackBlur.
 */
@Composable
fun CustomBackgroundLayer(
    originalPath: String,
    blurredPath: String,
    blurNormalized: Float,
    opacity: Float,
    scrim: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val safeOpacity = opacity.coerceIn(0f, 1f)
    if (originalPath.isBlank() || safeOpacity <= 0.001f) return

    val density = LocalDensity.current
    val isGpuBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val safeBlur = blurNormalized.coerceIn(0f, 1f)

    val loadPath = remember(isGpuBlur, originalPath, blurredPath, safeBlur) {
        if (isGpuBlur) {
            originalPath
        } else {
            val blurFile = blurredPath.takeIf { it.isNotBlank() }?.let(::File)
            if (safeBlur > 0.0001f && blurFile != null && blurFile.exists()) blurredPath else originalPath
        }
    }

    val lastModified = remember(loadPath) {
        runCatching { File(loadPath).lastModified() }.getOrDefault(0L)
    }

    val bitmap = remember(loadPath, lastModified) {
        runCatching {
            val file = File(loadPath)
            if (!file.exists()) {
                null
            } else {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = if (isGpuBlur) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }
        }.getOrNull()
    } ?: return

    val radiusDp = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(safeBlur)
    val radiusPx = with(density) { radiusDp.dp.toPx() }
    val blurKey = CustomBackgroundStorage.computeBackgroundBlurQuantizedKey(radiusPx)

    val activeRenderEffect = if (isGpuBlur) {
        remember(blurKey) {
            if (blurKey <= 0) {
                null
            } else {
                val r = blurKey / 2f
                AndroidRenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP).asComposeRenderEffect()
            }
        }
    } else {
        null
    }

    val overscanScale = if (isGpuBlur && blurKey > 0) {
        1f + ((blurKey / 2f) / 600f).coerceAtMost(0.08f)
    } else {
        1f
    }

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    alpha = safeOpacity
                    scaleX = overscanScale
                    scaleY = overscanScale
                    renderEffect = activeRenderEffect
                }
        )
        val effectiveScrim = scrim.coerceIn(0f, 0.85f) * safeOpacity
        if (effectiveScrim > 0.001f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background((if (isDark) Color.Black else Color.White).copy(alpha = effectiveScrim))
            )
        }
    }
}

@Composable
fun LiquidGlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val settings = LocalAppSettings.current
    val tokens = LocalLiquidGlassTokens.current
    val motion = rememberEffectiveMotionLevel()

    val stops = remember(settings.gradientTemplate, tokens.isDark) {
        gradientPaletteFor(settings.gradientTemplate, tokens.isDark)
    }
    val targetLeftColor = remember(settings.gradientDualEnabled, settings.gradientColorLeftHex, stops.topPrimary) {
        if (settings.gradientDualEnabled) {
            parseHexColor(settings.gradientColorLeftHex, stops.topPrimary)
        } else {
            stops.topPrimary
        }
    }
    val targetRightColor = remember(settings.gradientDualEnabled, settings.gradientColorRightHex, stops.topSecondary) {
        if (settings.gradientDualEnabled) {
            parseHexColor(settings.gradientColorRightHex, stops.topSecondary)
        } else {
            stops.topSecondary
        }
    }
    val targetIntensity = settings.gradientIntensity.coerceIn(0f, 1f)
    val targetBlend = if (settings.gradientDualEnabled) {
        settings.gradientBlendIntensity.coerceIn(0f, 1f)
    } else {
        0.55f
    }

    // 1 kanvas gradasi persisten dengan interpolasi perseptual Oklab (~600 ms).
    var fromLeft by remember { mutableStateOf(targetLeftColor) }
    var fromRight by remember { mutableStateOf(targetRightColor) }
    var fromIntensity by remember { mutableFloatStateOf(targetIntensity) }
    var fromBlend by remember { mutableFloatStateOf(targetBlend) }

    var toLeft by remember { mutableStateOf(targetLeftColor) }
    var toRight by remember { mutableStateOf(targetRightColor) }
    var toIntensity by remember { mutableFloatStateOf(targetIntensity) }
    var toBlend by remember { mutableFloatStateOf(targetBlend) }

    val transitionProgress = remember { Animatable(1f) }

    LaunchedEffect(targetLeftColor, targetRightColor, targetIntensity, targetBlend, motion) {
        val colorChanged = targetLeftColor != toLeft || targetRightColor != toRight
        val floatChanged = targetIntensity != toIntensity || targetBlend != toBlend
        if (!colorChanged && !floatChanged) return@LaunchedEffect

        val tNow = transitionProgress.value
        val curLeft = OklabColorInterpolator.lerp(fromLeft, toLeft, tNow)
        val curRight = OklabColorInterpolator.lerp(fromRight, toRight, tNow)
        val curIntensity = fromIntensity + (toIntensity - fromIntensity) * tNow
        val curBlend = fromBlend + (toBlend - fromBlend) * tNow

        fromLeft = curLeft
        fromRight = curRight
        fromIntensity = curIntensity
        fromBlend = curBlend

        toLeft = targetLeftColor
        toRight = targetRightColor
        toIntensity = targetIntensity
        toBlend = targetBlend

        // Mode Mati atau drag slider intensitas/blending langsung 0 ms tanpa lag.
        // Pergantian warna/template/swap tetap mulus ~600 ms di mode Penuh, Ikuti Sistem, maupun Hemat.
        val shouldAnimate = colorChanged && motion != MotionLevel.MATI
        if (shouldAnimate) {
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = GRADIENT_TRANSITION_MS, easing = FastOutSlowInEasing)
            )
        } else {
            transitionProgress.snapTo(1f)
        }
    }

    val base = tokens.baseBackground
    val bgOpacity = settings.customBgOpacity.coerceIn(0f, 1f)
    val showCustomBg = settings.customBgPath.isNotBlank() && bgOpacity > 0.001f

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(base)
                val t = transitionProgress.value
                val intensity = (fromIntensity + (toIntensity - fromIntensity) * t).coerceIn(0f, 1f)
                if ((!showCustomBg || bgOpacity < 0.999f) && intensity > 0.005f) {
                    val leftColor = OklabColorInterpolator.lerp(fromLeft, toLeft, t)
                    val rightColor = OklabColorInterpolator.lerp(fromRight, toRight, t)
                    val blend = (fromBlend + (toBlend - fromBlend) * t).coerceIn(0f, 1f)
                    val topAlpha = (if (tokens.isDark) 0.92f else 0.85f) * intensity
                    val radiusScale = 0.60f + 0.55f * blend
                    val radius = (size.maxDimension * radiusScale).coerceAtLeast(1f)

                    drawRect(
                        Brush.radialGradient(
                            0.0f to leftColor.copy(alpha = topAlpha * (0.65f + 0.35f * blend)),
                            0.55f to leftColor.copy(alpha = topAlpha * 0.28f * blend),
                            1.0f to Color.Transparent,
                            center = Offset(size.width * 0.14f, size.height * 0.04f),
                            radius = radius
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            0.0f to rightColor.copy(alpha = topAlpha * (0.65f + 0.35f * blend)),
                            0.55f to rightColor.copy(alpha = topAlpha * 0.28f * blend),
                            1.0f to Color.Transparent,
                            center = Offset(size.width * 0.86f, size.height * 0.06f),
                            radius = radius
                        )
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.46f to base.copy(alpha = 0.64f),
                            0.80f to base,
                            1.0f to base
                        )
                    )
                }
            }
    ) {
        if (showCustomBg) {
            CustomBackgroundLayer(
                originalPath = settings.customBgPath,
                blurredPath = settings.customBgBlurredPath,
                blurNormalized = settings.customBgBlur,
                opacity = bgOpacity,
                scrim = settings.customBgScrim,
                isDark = tokens.isDark,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (tokens.highContrast) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        if (tokens.isDark) Color.Black.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.25f)
                    )
            )
        }
        content()
    }
}
