package com.aistudio.nescoffee.kasirpos.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.cbrt
import kotlin.math.pow

/**
 * Interpolator warna perseptual Oklab murni Kotlin (matriks standar Björn Ottosson).
 * Menghindari warna abu-abu mati / pergeseran hue liar saat transisi antar warna gradasi kontras.
 */
object OklabColorInterpolator {
    data class Oklab(val l: Float, val a: Float, val b: Float, val alpha: Float = 1f)
    data class Rgba(val r: Float, val g: Float, val b: Float, val alpha: Float = 1f)

    fun srgbToLinear(c: Float): Float {
        val v = c.coerceIn(0f, 1f)
        return if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    }

    fun linearToSrgb(c: Float): Float {
        val v = c.coerceIn(0f, 1f)
        return if (v <= 0.0031308f) v * 12.92f else 1.055f * v.pow(1f / 2.4f) - 0.055f
    }

    fun srgbToOklab(r: Float, g: Float, b: Float, alpha: Float = 1f): Oklab {
        val lr = srgbToLinear(r)
        val lg = srgbToLinear(g)
        val lb = srgbToLinear(b)

        val l = 0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb
        val m = 0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb
        val s = 0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb

        val lCbrt = cbrt(l.toDouble()).toFloat()
        val mCbrt = cbrt(m.toDouble()).toFloat()
        val sCbrt = cbrt(s.toDouble()).toFloat()

        return Oklab(
            l = 0.2104542553f * lCbrt + 0.7936177850f * mCbrt - 0.0040720468f * sCbrt,
            a = 1.9779984951f * lCbrt - 2.4285922050f * mCbrt + 0.4505937099f * sCbrt,
            b = 0.0259040371f * lCbrt + 0.7827717662f * mCbrt - 0.8086757660f * sCbrt,
            alpha = alpha.coerceIn(0f, 1f)
        )
    }

    fun oklabToSrgb(lab: Oklab): Rgba {
        val lCbrt = lab.l + 0.3963377774f * lab.a + 0.2158037573f * lab.b
        val mCbrt = lab.l - 0.1055613458f * lab.a - 0.0638541728f * lab.b
        val sCbrt = lab.l - 0.0894841775f * lab.a - 1.2914855480f * lab.b

        val l = lCbrt * lCbrt * lCbrt
        val m = mCbrt * mCbrt * mCbrt
        val s = sCbrt * sCbrt * sCbrt

        val lr = 4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s
        val lg = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s
        val lb = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s

        return Rgba(
            r = linearToSrgb(lr).coerceIn(0f, 1f),
            g = linearToSrgb(lg).coerceIn(0f, 1f),
            b = linearToSrgb(lb).coerceIn(0f, 1f),
            alpha = lab.alpha.coerceIn(0f, 1f)
        )
    }

    fun lerp(start: Color, stop: Color, fraction: Float): Color {
        val t = fraction.coerceIn(0f, 1f)
        if (t <= 0f) return start
        if (t >= 1f) return stop
        val fromLab = srgbToOklab(start.red, start.green, start.blue, start.alpha)
        val toLab = srgbToOklab(stop.red, stop.green, stop.blue, stop.alpha)
        val mixed = Oklab(
            l = fromLab.l + (toLab.l - fromLab.l) * t,
            a = fromLab.a + (toLab.a - fromLab.a) * t,
            b = fromLab.b + (toLab.b - fromLab.b) * t,
            alpha = fromLab.alpha + (toLab.alpha - fromLab.alpha) * t
        )
        val out = oklabToSrgb(mixed)
        return Color(red = out.r, green = out.g, blue = out.b, alpha = out.alpha)
    }
}
