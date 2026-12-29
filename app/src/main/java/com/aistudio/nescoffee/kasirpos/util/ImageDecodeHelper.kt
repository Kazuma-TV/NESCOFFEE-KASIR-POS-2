package com.aistudio.nescoffee.kasirpos.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

sealed class ImageDecodeResult {
    data class Success(val bitmap: Bitmap) : ImageDecodeResult()
    data class Failure(val userMessage: String, val cause: Throwable? = null) : ImageDecodeResult()
}

object ImageDecodeHelper {
    private const val TAG = "ImageDecodeHelper"
    private const val TMP_DIR = "img_tmp"

    /**
     * Mendekode gambar dari URI dengan single-stream copy ke cache lokal (aman untuk Photo Picker
     * & OpenDocument tanpa persistable permission), menghasilkan software ARGB_8888 mutable bitmap.
     */
    suspend fun decodeFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1600
    ): ImageDecodeResult = withContext(Dispatchers.IO) {
        val safeMaxDim = maxDimension.coerceIn(128, 4096)
        val tmpDir = File(context.cacheDir, TMP_DIR).apply { mkdirs() }
        val tmpFile = File(tmpDir, "decode_${UUID.randomUUID()}.tmp")

        try {
            val stream = try {
                context.contentResolver.openInputStream(uri)
            } catch (se: SecurityException) {
                Log.w(TAG, "Izin baca URI ditolak: $uri", se)
                return@withContext ImageDecodeResult.Failure(
                    "Izin membaca gambar ditolak. Pilih ulang foto dari galeri atau gunakan opsi Pilih lewat File.",
                    se
                )
            } catch (e: Exception) {
                Log.w(TAG, "Gagal membuka stream URI: $uri", e)
                return@withContext ImageDecodeResult.Failure(
                    "Tidak dapat membuka file gambar yang dipilih.",
                    e
                )
            }

            if (stream == null) {
                Log.w(TAG, "ContentResolver mengembalikan stream kosong untuk $uri")
                return@withContext ImageDecodeResult.Failure(
                    "File gambar kosong atau tidak tersedia di perangkat."
                )
            }

            val bytesCopied = stream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val count = input.copyTo(output)
                    output.flush()
                    count
                }
            }

            if (bytesCopied <= 0L || !tmpFile.exists() || tmpFile.length() <= 0L) {
                return@withContext ImageDecodeResult.Failure(
                    "Isi file gambar kosong. Coba pilih foto lain."
                )
            }

            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                decodeWithImageDecoder(tmpFile, safeMaxDim)
            } else {
                decodeWithBitmapFactory(tmpFile, safeMaxDim)
            }

            if (decoded == null) {
                ImageDecodeResult.Failure(
                    "Format gambar tidak didukung atau file rusak. Gunakan PNG, JPG, atau WEBP."
                )
            } else {
                ImageDecodeResult.Success(decoded)
            }
        } catch (oom: OutOfMemoryError) {
            Log.w(TAG, "OutOfMemory saat decode gambar", oom)
            ImageDecodeResult.Failure(
                "Ukuran gambar terlalu besar untuk memori perangkat. Coba pilih foto resolusi lebih kecil.",
                oom
            )
        } catch (e: Exception) {
            Log.w(TAG, "Gagal mendekode gambar dari $uri", e)
            ImageDecodeResult.Failure(
                "Gagal membaca foto (${e.localizedMessage ?: "error tidak diketahui"}).",
                e
            )
        } finally {
            if (tmpFile.exists()) {
                runCatching { tmpFile.delete() }
            }
        }
    }

    private fun decodeWithImageDecoder(file: File, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val source = ImageDecoder.createSource(file)
            val bmp = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val longest = max(w, h)
                if (longest > maxDim) {
                    val ratio = maxDim.toFloat() / longest.toFloat()
                    val tw = (w * ratio).roundToInt().coerceAtLeast(1)
                    val th = (h * ratio).roundToInt().coerceAtLeast(1)
                    decoder.setTargetSize(tw, th)
                }
            }
            if (bmp.config != Bitmap.Config.ARGB_8888) {
                val copy = bmp.copy(Bitmap.Config.ARGB_8888, true)
                bmp.recycle()
                copy
            } else {
                bmp
            }
        } catch (e: Exception) {
            Log.w(TAG, "ImageDecoder gagal, mencoba fallback BitmapFactory", e)
            decodeWithBitmapFactory(file, maxDim)
        }
    }

    private fun decodeWithBitmapFactory(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val longest = max(raw.width, raw.height)
        val scaled = if (longest > maxDim) {
            val ratio = maxDim.toFloat() / longest.toFloat()
            val tw = (raw.width * ratio).roundToInt().coerceAtLeast(1)
            val th = (raw.height * ratio).roundToInt().coerceAtLeast(1)
            val s = Bitmap.createScaledBitmap(raw, tw, th, true)
            if (s !== raw) raw.recycle()
            s
        } else {
            raw
        }
        return if (scaled.config != Bitmap.Config.ARGB_8888 || !scaled.isMutable) {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
            scaled.recycle()
            copy
        } else {
            scaled
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDim) {
            longest /= 2
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}
