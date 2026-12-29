package com.aistudio.nescoffee.kasirpos.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.ContrastMode
import com.aistudio.nescoffee.kasirpos.data.settings.EffectLevel
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.data.settings.ThemeMode
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class LiquidGlassTokens(
    val isDark: Boolean, val highContrast: Boolean, val blurIntensity: Float, val discreteBlurDp: Int,
    val renderEffectAllowed: Boolean, val rimLightEnabled: Boolean, val cardFill: Color, val cardFillElevated: Color,
    val pillFill: Color, val pillActiveFill: Color, val dividerColor: Color, val textPrimary: Color,
    val textSecondary: Color, val baseBackground: Color, val scrimColor: Color, val rimWidthDp: Float,
    val accentPrimary: Color, val accentDeep: Color,
    val sidebarBlurIntensity: Float = 0.65f, val sidebarDiscreteBlurDp: Int = 14,
    val sidebarRenderEffectAllowed: Boolean = false
)

object LiquidGlassThemePolicy {
    val BLUR_BUCKETS_DP = intArrayOf(0, 4, 8, 14, 20, 26)
    fun quantizeBlurDp(intensity: Float): Int {
        val c = intensity.coerceIn(0f, 1f)
        return BLUR_BUCKETS_DP[when {
            c <= 0.04f -> 0; c < 0.25f -> 1; c < 0.45f -> 2; c < 0.68f -> 3; c < 0.88f -> 4; else -> 5
        }]
    }
    fun resolveIsDark(mode: ThemeMode, systemDark: Boolean, hourOfDay: Int, darkStartHour: Int, darkEndHour: Int): Boolean = when (mode) {
        ThemeMode.TERANG -> false; ThemeMode.GELAP -> true; ThemeMode.IKUTI_SISTEM -> systemDark
        ThemeMode.JADWAL -> when {
            darkStartHour == darkEndHour -> systemDark
            darkStartHour < darkEndHour -> hourOfDay in darkStartHour until darkEndHour
            else -> hourOfDay >= darkStartHour || hourOfDay < darkEndHour
        }
    }
    fun resolveRenderEffectAllowed(
        apiLevel: Int, discreteBlurDp: Int, effectLevel: EffectLevel, motionLevel: MotionLevel,
        highContrast: Boolean, isLowRamDevice: Boolean
    ): Boolean = apiLevel >= Build.VERSION_CODES.S && discreteBlurDp > 0 && effectLevel == EffectLevel.PENUH &&
        motionLevel != MotionLevel.HEMAT && motionLevel != MotionLevel.MATI && !highContrast && !isLowRamDevice

    fun buildTokens(settings: AppSettings, isDark: Boolean, highContrast: Boolean, isLowRamDevice: Boolean, apiLevel: Int = Build.VERSION.SDK_INT): LiquidGlassTokens {
        val blur = settings.glassBlurIntensity.coerceIn(0f, 1f)
        val blurDp = quantizeBlurDp(blur)
        val hasCustomBg = settings.customBgPath.isNotBlank()
        val cardAlpha = if (highContrast) (if (isDark) 0.90f else 0.95f) else {
            val minA = if (hasCustomBg) 0.50f else 0.34f
            val maxA = if (isDark) 0.80f else 0.88f
            minA + (maxA - minA) * blur
        }
        val sidebarBlur = settings.sidebarGlassBlurIntensity.coerceIn(0f, 1f)
        val sidebarBlurDp = quantizeBlurDp(sidebarBlur)
        val cardBase = if (isDark) Color(0xFF1A1B20) else Color(0xFFFFFFFF)
        val elevatedBase = if (isDark) Color(0xFF23252C) else Color(0xFFFFFFFF)
        return LiquidGlassTokens(
            isDark = isDark, highContrast = highContrast, blurIntensity = blur, discreteBlurDp = blurDp,
            renderEffectAllowed = resolveRenderEffectAllowed(apiLevel, blurDp, settings.effectLevel, settings.motionLevel, highContrast, isLowRamDevice),
            rimLightEnabled = settings.rimLightEnabled,
            cardFill = cardBase.copy(alpha = cardAlpha),
            cardFillElevated = elevatedBase.copy(alpha = (cardAlpha + 0.08f).coerceAtMost(if (highContrast) 0.96f else 0.92f)),
            pillFill = cardBase.copy(alpha = (cardAlpha + 0.04f).coerceAtMost(0.92f)),
            pillActiveFill = if (isDark) Color.White.copy(alpha = 0.14f) else BrandColors.CrimsonMain.copy(alpha = 0.12f),
            dividerColor = if (isDark) Color.White.copy(alpha = if (highContrast) 0.22f else 0.11f) else Color.Black.copy(alpha = if (highContrast) 0.18f else 0.08f),
            textPrimary = if (isDark) BrandColors.DarkText else BrandColors.LightText,
            textSecondary = if (isDark) (if (highContrast) Color(0xFFD0D4DE) else BrandColors.DarkTextMuted) else (if (highContrast) Color(0xFF333742) else BrandColors.LightTextMuted),
            baseBackground = if (isDark) BrandColors.DarkBase else BrandColors.LightBase,
            scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.42f),
            rimWidthDp = if (highContrast) 1.25f else 1.0f,
            accentPrimary = BrandColors.CrimsonMain, accentDeep = BrandColors.CrimsonDeep,
            sidebarBlurIntensity = sidebarBlur, sidebarDiscreteBlurDp = sidebarBlurDp,
            sidebarRenderEffectAllowed = resolveRenderEffectAllowed(apiLevel, sidebarBlurDp, settings.effectLevel, settings.motionLevel, highContrast, isLowRamDevice)
        )
    }
}

object RenderEffectCachePool {
    private val cache = ConcurrentHashMap<Int, RenderEffect>()
    fun get(blurDp: Int, density: Float): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || blurDp <= 0) return null
        val key = blurDp * 100 + (density * 10).toInt()
        return cache.getOrPut(key) {
            val radiusPx = (blurDp * density).coerceAtLeast(1f)
            AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    }
}

val LocalLiquidGlassTokens = compositionLocalOf { LiquidGlassThemePolicy.buildTokens(AppSettings(), true, false, false) }
val LocalAppSettings = compositionLocalOf { AppSettings() }
val LocalGlassMotionPause = compositionLocalOf { false }

private val NescaffeeShapes = Shapes(RoundedCornerShape(12.dp), RoundedCornerShape(18.dp), RoundedCornerShape(24.dp), RoundedCornerShape(30.dp))

@Composable
private fun rememberAmbientLightHighContrast(mode: ContrastMode): Boolean {
    if (mode == ContrastMode.MATI) return false
    if (mode == ContrastMode.HIDUP) return true
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBright by remember { mutableStateOf(false) }
    DisposableEffect(context, lifecycleOwner, mode) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sm == null || sensor == null) return@DisposableEffect onDispose { }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val lux = event?.values?.firstOrNull() ?: return
                if (!isBright && lux > 4500f) isBright = true else if (isBright && lux < 2200f) isBright = false
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        var registered = false
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> if (!registered) registered = sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                Lifecycle.Event.ON_PAUSE -> if (registered) { sm.unregisterListener(listener); registered = false }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registered = sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs); if (registered) sm.unregisterListener(listener) }
    }
    return isBright
}

@Composable
fun NescaffeeLiquidGlassTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val currentHour = remember(settings.themeMode) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isLowRam = remember(context) { (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true }
    val isDark = remember(settings.themeMode, systemDark, currentHour, settings.darkScheduleStartHour, settings.darkScheduleEndHour) {
        LiquidGlassThemePolicy.resolveIsDark(settings.themeMode, systemDark, currentHour, settings.darkScheduleStartHour, settings.darkScheduleEndHour)
    }
    val highContrast = rememberAmbientLightHighContrast(settings.contrastMode)
    val tokens = remember(settings, isDark, highContrast, isLowRam) { LiquidGlassThemePolicy.buildTokens(settings, isDark, highContrast, isLowRam) }
    val colorScheme = remember(tokens) {
        if (tokens.isDark) darkColorScheme(
            primary = BrandColors.CrimsonMain, onPrimary = BrandColors.OnCrimson, primaryContainer = BrandColors.CrimsonDeep, onPrimaryContainer = Color.White,
            secondary = Color(0xFFE0E2EC), onSecondary = Color(0xFF141418), background = tokens.baseBackground, onBackground = tokens.textPrimary,
            surface = tokens.cardFill, onSurface = tokens.textPrimary, surfaceVariant = tokens.cardFillElevated, onSurfaceVariant = tokens.textSecondary,
            outline = tokens.dividerColor, error = BrandColors.Danger, onError = Color.White
        ) else lightColorScheme(
            primary = BrandColors.CrimsonMain, onPrimary = BrandColors.OnCrimson, primaryContainer = Color(0xFFFDE8E8), onPrimaryContainer = BrandColors.CrimsonDeep,
            secondary = Color(0xFF2B2D36), onSecondary = Color.White, background = tokens.baseBackground, onBackground = tokens.textPrimary,
            surface = tokens.cardFill, onSurface = tokens.textPrimary, surfaceVariant = tokens.cardFillElevated, onSurfaceVariant = tokens.textSecondary,
            outline = tokens.dividerColor, error = BrandColors.Danger, onError = Color.White
        )
    }
    CompositionLocalProvider(LocalAppSettings provides settings, LocalLiquidGlassTokens provides tokens) {
        MaterialTheme(colorScheme = colorScheme, typography = NescaffeeTypography, shapes = NescaffeeShapes, content = content)
    }
}
