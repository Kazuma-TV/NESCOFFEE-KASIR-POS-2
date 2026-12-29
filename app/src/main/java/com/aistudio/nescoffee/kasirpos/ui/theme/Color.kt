package com.aistudio.nescoffee.kasirpos.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.aistudio.nescoffee.kasirpos.data.settings.BackgroundGradientTemplate

object BrandColors {
    val CrimsonLight = Color(0xFFD6242A)
    val CrimsonMain = Color(0xFFC4161C)
    val CrimsonDeep = Color(0xFF8E0E13)
    val OnCrimson = Color(0xFFFFFFFF)
    val LightBase = Color(0xFFF6F6F8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightText = Color(0xFF141418)
    val LightTextMuted = Color(0xFF5D606B)
    val DarkBase = Color(0xFF08080A)
    val DarkSurface = Color(0xFF141418)
    val DarkText = Color(0xFFF5F5F7)
    val DarkTextMuted = Color(0xFFA0A4B0)
    val Success = Color(0xFF16A34A)
    val SuccessSoft = Color(0xFF22C55E)
    val Warning = Color(0xFFD97706)
    val WarningSoft = Color(0xFFF59E0B)
    val Danger = Color(0xFFDC2626)
    val Info = Color(0xFF2563EB)
    val QrisBlack = Color(0xFF000000)
    val QrisWhite = Color(0xFFFFFFFF)
    val CrimsonBrush: Brush = Brush.linearGradient(colors = listOf(CrimsonLight, CrimsonMain, CrimsonDeep))
}

data class GradientStopPalette(val topPrimary: Color, val topSecondary: Color)

fun gradientPaletteFor(template: BackgroundGradientTemplate, isDark: Boolean): GradientStopPalette {
    return if (isDark) {
        when (template) {
            BackgroundGradientTemplate.POLOS -> GradientStopPalette(Color(0xFF141418), Color(0xFF08080A))
            BackgroundGradientTemplate.CRIMSON -> GradientStopPalette(Color(0xFF7D1116), Color(0xFF2E0B0E))
            BackgroundGradientTemplate.ESPRESSO -> GradientStopPalette(Color(0xFF5C3A21), Color(0xFF24160D))
            BackgroundGradientTemplate.OCEAN -> GradientStopPalette(Color(0xFF10375C), Color(0xFF0B1E30))
            BackgroundGradientTemplate.MATCHA -> GradientStopPalette(Color(0xFF1E4B35), Color(0xFF0D2118))
            BackgroundGradientTemplate.AURORA -> GradientStopPalette(Color(0xFF3A2066), Color(0xFF6B1B4A))
            BackgroundGradientTemplate.AMBER -> GradientStopPalette(Color(0xFF6B4209), Color(0xFF2B1B05))
            BackgroundGradientTemplate.VIOLET -> GradientStopPalette(Color(0xFF421C6D), Color(0xFF1D0D33))
            BackgroundGradientTemplate.TERRACOTTA -> GradientStopPalette(Color(0xFF6B2D1F), Color(0xFF2D120D))
            BackgroundGradientTemplate.ROSE -> GradientStopPalette(Color(0xFF6E1E3C), Color(0xFF2E0B1A))
            BackgroundGradientTemplate.TEAL -> GradientStopPalette(Color(0xFF0E4D52), Color(0xFF062326))
            BackgroundGradientTemplate.MIDNIGHT -> GradientStopPalette(Color(0xFF152242), Color(0xFF080D1C))
        }
    } else {
        when (template) {
            BackgroundGradientTemplate.POLOS -> GradientStopPalette(Color(0xFFEEEEF2), Color(0xFFF6F6F8))
            BackgroundGradientTemplate.CRIMSON -> GradientStopPalette(Color(0xFFF8CDD0), Color(0xFFFBE9EA))
            BackgroundGradientTemplate.ESPRESSO -> GradientStopPalette(Color(0xFFEAD7C5), Color(0xFFF5EDE5))
            BackgroundGradientTemplate.OCEAN -> GradientStopPalette(Color(0xFFCCE3F5), Color(0xFFE8F2FA))
            BackgroundGradientTemplate.MATCHA -> GradientStopPalette(Color(0xFFCDE7D8), Color(0xFFE9F4EE))
            BackgroundGradientTemplate.AURORA -> GradientStopPalette(Color(0xFFF7D1C4), Color(0xFFF2D0D8))
            BackgroundGradientTemplate.AMBER -> GradientStopPalette(Color(0xFFF8E0BA), Color(0xFFFBF2E3))
            BackgroundGradientTemplate.VIOLET -> GradientStopPalette(Color(0xFFDFCEF5), Color(0xFFF1E9FA))
            BackgroundGradientTemplate.TERRACOTTA -> GradientStopPalette(Color(0xFFF2CFC3), Color(0xFFFAF0EC))
            BackgroundGradientTemplate.ROSE -> GradientStopPalette(Color(0xFFF7CEDA), Color(0xFFFCEDF1))
            BackgroundGradientTemplate.TEAL -> GradientStopPalette(Color(0xFFC5E8E8), Color(0xFFE8F6F6))
            BackgroundGradientTemplate.MIDNIGHT -> GradientStopPalette(Color(0xFFC9D4EB), Color(0xFFEBF0F8))
        }
    }
}

fun parseHexColor(hex: String, fallback: Color = BrandColors.CrimsonMain): Color {
    val clean = hex.trim().removePrefix("#")
    val normalized = when (clean.length) {
        6 -> "FF$clean"
        8 -> clean
        else -> return fallback
    }
    val argb = normalized.toLongOrNull(16) ?: return fallback
    return Color(argb.toInt())
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

