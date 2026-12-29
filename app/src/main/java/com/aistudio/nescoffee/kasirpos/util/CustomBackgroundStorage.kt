package com.aistudio.nescoffee.kasirpos.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SavedBackgroundResult(val originalPath: String, val blurredPath: String)

object CustomBackgroundStorage {
    private const val MAX_DIMENSION = 1440
    private const val BLUR_SCALE_WIDTH = 360
    private const val BG_DIR = "backgrounds"
    private const val BG_FILE = "custom_bg.jpg"
    private const val BG_BLUR_FILE = "custom_bg_blur.jpg"

    private const val BG_BLUR_PREFIX = "custom_bg_blur"

    /**
     * Pemetaan kontinu tanpa dead-zone untuk GPU RenderEffect (API 31+):
     * <= 0.0001f -> 0dp (tanpa blur), > 0.0001f -> 0.5dp..36.0dp tegas.
     */
    fun computeBackgroundBlurRadiusDp(slider: Float): Float {
        val clamped = slider.coerceIn(0f, 1f)
        if (clamped <= 0.0001f) return 0f
        return (0.5f + clamped * 35.5f).coerceAtMost(36f)
    }

    /**
     * Kuantisasi radius blur ke resolusi 0.5 px untuk cache RenderEffect tanpa alokasi berlebih.
     */
    fun computeBackgroundBlurQuantizedKey(radiusPx: Float): Int {
        if (radiusPx <= 0.25f) return 0
        return (radiusPx * 2f).roundToInt().coerceAtLeast(1)
    }

    /**
     * Radius integer untuk pure-Kotlin stack blur fallback (API 24–30):
     * <= 0.0001f -> 0 (tanpa blur), > 0.0001f -> 1..28 tanpa dead-zone 0%–4%.
     */
    fun computeStackBlurRadius(slider: Float): Int {
        val clamped = slider.coerceIn(0f, 1f)
        if (clamped <= 0.0001f) return 0
        return (clamped * 28f).roundToInt().coerceIn(1, 28)
    }

    private fun dir(context: Context): File = File(context.filesDir, BG_DIR).apply { mkdirs() }

    private fun deleteOldBlurFiles(targetDir: File, keepFileName: String? = null) {
        targetDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.startsWith(BG_BLUR_PREFIX) && f.name.endsWith(".jpg") && f.name != keepFileName) {
                runCatching { f.delete() }
            }
        }
    }

    private fun nextBlurFile(targetDir: File): File =
        File(targetDir, "${BG_BLUR_PREFIX}_${System.currentTimeMillis()}.jpg")

    private fun writeAtomically(target: File, writeBlock: (FileOutputStream) -> Unit) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            writeBlock(fos)
            fos.flush()
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    suspend fun saveFromUri(context: Context, uri: Uri, blurStrength: Float): SavedBackgroundResult = withContext(Dispatchers.IO) {
        val decodeResult = ImageDecodeHelper.decodeFromUri(context, uri, MAX_DIMENSION)
        val decoded = when (decodeResult) {
            is ImageDecodeResult.Success -> decodeResult.bitmap
            is ImageDecodeResult.Failure -> error(decodeResult.userMessage)
        }

        val targetDir = dir(context)
        val originalFile = File(targetDir, BG_FILE)
        val blurredFile = nextBlurFile(targetDir)
        var finalBlurPath = ""

        val rgb565 = try {
            decoded.copy(Bitmap.Config.RGB_565, false)
        } catch (e: Exception) {
            decoded
        }
        try {
            writeAtomically(originalFile) { fos ->
                if (!rgb565.compress(Bitmap.CompressFormat.JPEG, 88, fos)) {
                    error("Gagal menyimpan foto latar.")
                }
            }
            if (blurStrength.coerceIn(0f, 1f) > 0f) {
                val generatedBlur = withContext(Dispatchers.Default) {
                    generateBlurredBitmap(decoded, blurStrength)
                }
                try {
                    writeAtomically(blurredFile) { fos ->
                        if (!generatedBlur.compress(Bitmap.CompressFormat.JPEG, 82, fos)) {
                            error("Gagal menyimpan cache blur foto latar.")
                        }
                    }
                    deleteOldBlurFiles(targetDir, keepFileName = blurredFile.name)
                    finalBlurPath = blurredFile.absolutePath
                } finally {
                    if (generatedBlur !== decoded && !generatedBlur.isRecycled) generatedBlur.recycle()
                }
            } else {
                deleteOldBlurFiles(targetDir, keepFileName = null)
            }
        } finally {
            if (rgb565 !== decoded && !rgb565.isRecycled) rgb565.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
        SavedBackgroundResult(originalFile.absolutePath, finalBlurPath)
    }

    suspend fun regenerateBlurCache(context: Context, originalPath: String, blurStrength: Float): String = withContext(Dispatchers.Default) {
        if (originalPath.isBlank()) return@withContext ""
        val targetDir = dir(context)
        if (blurStrength.coerceIn(0f, 1f) <= 0f) {
            withContext(Dispatchers.IO) { deleteOldBlurFiles(targetDir, keepFileName = null) }
            return@withContext ""
        }
        val sourceFile = File(originalPath)
        if (!sourceFile.exists()) return@withContext ""
        val blurredFile = nextBlurFile(targetDir)
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val src = BitmapFactory.decodeFile(sourceFile.absolutePath, opts) ?: return@withContext ""
        val blurred = generateBlurredBitmap(src, blurStrength)
        try {
            withContext(Dispatchers.IO) {
                writeAtomically(blurredFile) { fos ->
                    blurred.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                deleteOldBlurFiles(targetDir, keepFileName = blurredFile.name)
            }
        } finally {
            if (blurred !== src && !blurred.isRecycled) blurred.recycle()
            if (!src.isRecycled) src.recycle()
        }
        blurredFile.absolutePath
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        val targetDir = dir(context)
        File(targetDir, BG_FILE).delete()
        deleteOldBlurFiles(targetDir, keepFileName = null)
        File(targetDir, BG_BLUR_FILE).delete()
    }

    private fun generateBlurredBitmap(source: Bitmap, blurStrength: Float): Bitmap {
        val radius = computeStackBlurRadius(blurStrength)
        if (radius <= 0) return source
        val targetW = BLUR_SCALE_WIDTH.coerceAtLeast(64)
        val ratio = targetW.toFloat() / source.width.coerceAtLeast(1).toFloat()
        val targetH = (source.height * ratio).roundToInt().coerceAtLeast(64)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        val blurred = fastStackBlur(small, radius)
        if (blurred !== small && !small.isRecycled) small.recycle()
        return blurred
    }

    private fun fastStackBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
        val clampedRadius = radius.coerceIn(1, 28)
        val bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)
        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = clampedRadius + clampedRadius + 1
        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(max(w, h))
        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum) { it / divsum }
        val stack = Array(div) { IntArray(3) }
        val r1 = clampedRadius + 1
        var yw = 0
        var yi = 0
        for (y in 0 until h) {
            var rinsum = 0; var ginsum = 0; var binsum = 0
            var routsum = 0; var goutsum = 0; var boutsum = 0
            var rsum = 0; var gsum = 0; var bsum = 0
            for (i in -clampedRadius..clampedRadius) {
                val p = pix[yi + min(wm, max(i, 0))]
                val sir = stack[i + clampedRadius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                val rbs = r1 - abs(i)
                rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
            }
            var sp = clampedRadius
            for (x in 0 until w) {
                r[yi] = dv[rsum]; g[yi] = dv[gsum]; b[yi] = dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                val sir = stack[(sp - clampedRadius + div) % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (y == 0) vmin[x] = min(x + clampedRadius + 1, wm)
                val p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                sp = (sp + 1) % div
                val next = stack[sp]
                routsum += next[0]; goutsum += next[1]; boutsum += next[2]
                rinsum -= next[0]; ginsum -= next[1]; binsum -= next[2]
                yi++
            }
            yw += w
        }
        for (x in 0 until w) {
            var rinsum = 0; var ginsum = 0; var binsum = 0
            var routsum = 0; var goutsum = 0; var boutsum = 0
            var rsum = 0; var gsum = 0; var bsum = 0
            var yp = -clampedRadius * w
            for (i in -clampedRadius..clampedRadius) {
                yi = max(0, yp) + x
                val sir = stack[i + clampedRadius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                val rbs = r1 - abs(i)
                rsum += r[yi] * rbs; gsum += g[yi] * rbs; bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += w
            }
            yi = x
            var sp = clampedRadius
            for (y in 0 until h) {
                pix[yi] = (-0x1000000) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                val sir = stack[(sp - clampedRadius + div) % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                val p = x + vmin[y]
                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                sp = (sp + 1) % div
                val next = stack[sp]
                routsum += next[0]; goutsum += next[1]; boutsum += next[2]
                rinsum -= next[0]; ginsum -= next[1]; binsum -= next[2]
                yi += w
            }
        }
        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        val compact = bitmap.copy(Bitmap.Config.RGB_565, false)
        bitmap.recycle()
        return compact
    }
}
