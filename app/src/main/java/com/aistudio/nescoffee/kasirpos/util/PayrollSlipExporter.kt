package com.aistudio.nescoffee.kasirpos.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.domain.PayrollRoundingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PayrollSlipExporter {
    private const val TAG = "PayrollSlipExporter"
    private const val PNG_WIDTH = 1080
    private const val PDF_WIDTH = 595
    private const val PDF_HEIGHT = 842

    /**
     * Normalisasi nomor WhatsApp Indonesia ke format internasional digit saja (`628...`).
     * Mengembalikan `null` jika hasil tidak valid (kurang dari 9 digit atau lebih dari 15 digit).
     */
    fun normalizeWhatsappPhone(rawPhone: String): String? {
        val digits = rawPhone.replace(Formatters.DIGITS_ONLY_REGEX, "")
        if (digits.isBlank()) return null
        val normalized = when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
        return if (normalized.length in 9..15) normalized else null
    }

    fun formatSlipText(
        storeName: String,
        record: PayrollRecordEntity,
        employee: EmployeeEntity?
    ): String = buildString {
        val safeStore = storeName.ifBlank { "Nescaffee Kasir" }
        val statusLabel = PayrollStatus.label(record.status)
        val roleText = employee?.role?.takeIf { it.isNotBlank() } ?: "Karyawan"
        appendLine("*SLIP GAJI — $safeStore*")
        appendLine("----------------------------")
        appendLine("Nama       : ${record.employeeName}")
        appendLine("Posisi     : $roleText")
        appendLine("Periode    : ${record.periodLabel}")
        if (record.totalDaysInPeriod > 0) {
            appendLine("Kehadiran  : ${record.checkedDaysCount}/${record.totalDaysInPeriod} hari")
        }
        appendLine("Status     : $statusLabel")
        appendLine("----------------------------")
        if (record.basePay > 0L) appendLine("Gaji Pokok : ${Formatters.formatRupiah(record.basePay)}")
        if (record.commissionPay > 0L) appendLine("Komisi     : ${Formatters.formatRupiah(record.commissionPay)}")
        if (record.bonusPay > 0L) appendLine("Bonus Trgt : ${Formatters.formatRupiah(record.bonusPay)}")
        if (record.manualBonusAmount > 0L) {
            val label = record.bonusNote.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            appendLine("Bonus Tamb.: ${Formatters.formatRupiah(record.manualBonusAmount)}$label")
        }
        if (record.kasbonDeduction > 0L) {
            val label = record.deductionNote.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            appendLine("Potongan   : -${Formatters.formatRupiah(record.kasbonDeduction)}$label")
        }
        if (record.roundingDelta != 0L) {
            val sign = if (record.roundingDelta > 0L) "+" else "-"
            val modeLabel = PayrollRoundingMode.fromId(record.roundingMode).label
            appendLine("Pembulatan : $sign${Formatters.formatRupiah(kotlin.math.abs(record.roundingDelta))} ($modeLabel)")
        }
        appendLine("----------------------------")
        appendLine("*TOTAL GAJI : ${Formatters.formatRupiah(record.totalPay)}*")
        appendLine("Sumber Dana: ${FundSource.label(record.fundSource)}")
        record.paidAt?.let { appendLine("Dibayar    : ${Formatters.formatDateTime(it)}") }
        if (record.note.isNotBlank()) appendLine("Catatan    : ${record.note}")
        appendLine()
        append("Dicetak dari $safeStore")
    }.trim()

    fun shareTextToWhatsapp(
        context: Context,
        phone: String?,
        message: String
    ): Result<Unit> = runCatching {
        val cleanPhone = phone?.let { normalizeWhatsappPhone(it) }
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        if (cleanPhone != null) {
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}")
            for (pkg in packages) {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, intent)) return@runCatching
            }
        } else {
            for (pkg in packages) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, intent)) return@runCatching
            }
        }
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(fallback, "Kirim Slip Gaji").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildSlipRows(record: PayrollRecordEntity, employee: EmployeeEntity?): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        rows.add("Nama" to record.employeeName)
        employee?.role?.takeIf { it.isNotBlank() }?.let { rows.add("Posisi" to it) }
        rows.add("Periode" to record.periodLabel)
        if (record.totalDaysInPeriod > 0) {
            rows.add("Kehadiran" to "${record.checkedDaysCount}/${record.totalDaysInPeriod} hari")
        }
        rows.add("Status" to PayrollStatus.label(record.status))
        rows.add("Sumber Dana" to FundSource.label(record.fundSource))
        record.paidAt?.let { rows.add("Waktu Bayar" to Formatters.formatDateTime(it)) }
        rows.add("DIVIDER" to "")
        if (record.basePay > 0L) rows.add("Gaji Pokok" to Formatters.formatRupiah(record.basePay))
        if (record.commissionPay > 0L) rows.add("Komisi Laba Kotor" to Formatters.formatRupiah(record.commissionPay))
        if (record.bonusPay > 0L) rows.add("Bonus Target Omzet" to Formatters.formatRupiah(record.bonusPay))
        if (record.manualBonusAmount > 0L) {
            val label = if (record.bonusNote.isNotBlank()) "Bonus (${record.bonusNote})" else "Bonus Tambahan"
            rows.add(label to Formatters.formatRupiah(record.manualBonusAmount))
        }
        if (record.kasbonDeduction > 0L) {
            val label = if (record.deductionNote.isNotBlank()) "Potongan (${record.deductionNote})" else "Potongan / Kasbon"
            rows.add(label to "-${Formatters.formatRupiah(record.kasbonDeduction)}")
        }
        if (record.roundingDelta != 0L) {
            val sign = if (record.roundingDelta > 0L) "+" else "-"
            val rMode = PayrollRoundingMode.fromId(record.roundingMode).label
            rows.add("Pembulatan ($rMode)" to "$sign${Formatters.formatRupiah(kotlin.math.abs(record.roundingDelta))}")
        }
        if (record.note.isNotBlank()) {
            rows.add("DIVIDER" to "")
            rows.add("Catatan" to record.note)
        }
        return rows
    }

    suspend fun exportSlipPng(
        context: Context,
        storeName: String,
        record: PayrollRecordEntity,
        employee: EmployeeEntity?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeStore = storeName.ifBlank { "Nescaffee Kasir" }
            val rows = buildSlipRows(record, employee)
            val pad = 72f
            val rowHeight = 62f
            val headerHeight = 250f
            val totalBoxHeight = 148f
            val footerHeight = 120f
            val contentHeight = rows.sumOf { if (it.first == "DIVIDER") 36.0 else rowHeight.toDouble() }.toFloat()
            val height = (pad + headerHeight + contentHeight + totalBoxHeight + footerHeight + pad).toInt()
                .coerceIn(960, 3200)

            val bitmap = Bitmap.createBitmap(PNG_WIDTH, height, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.parseColor("#FFFFFF"))

                // Header accent bar
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C4161C") }
                canvas.drawRect(0f, 0f, PNG_WIDTH.toFloat(), 18f, accentPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111318")
                    textSize = 48f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#5B6170")
                    textSize = 28f
                }
                val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when (PayrollStatus.normalize(record.status)) {
                        PayrollStatus.DIBAYAR -> Color.parseColor("#E6F6EC")
                        PayrollStatus.DITAHAN -> Color.parseColor("#FFF4E0")
                        else -> Color.parseColor("#FDECEC")
                    }
                }
                val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when (PayrollStatus.normalize(record.status)) {
                        PayrollStatus.DIBAYAR -> Color.parseColor("#166534")
                        PayrollStatus.DITAHAN -> Color.parseColor("#9A3412")
                        else -> Color.parseColor("#991B1B")
                    }
                    textSize = 26f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E4E6EC")
                    strokeWidth = 2f
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#4B5160")
                    textSize = 30f
                }
                val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111318")
                    textSize = 30f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }

                var y = pad + 56f
                canvas.drawText(safeStore, pad, y, titlePaint)
                y += 48f
                canvas.drawText("SLIP GAJI KARYAWAN • #${record.id}", pad, y, subPaint)

                val badgeLabel = PayrollStatus.label(record.status).uppercase()
                val bw = 210f
                val badgeRect = RectF(PNG_WIDTH - pad - bw, pad + 18f, PNG_WIDTH - pad, pad + 78f)
                canvas.drawRoundRect(badgeRect, 30f, 30f, badgeBg)
                canvas.drawText(badgeLabel, badgeRect.centerX(), badgeRect.centerY() + 9f, badgeText)

                y += 52f
                canvas.drawLine(pad, y, PNG_WIDTH - pad, y, dividerPaint)
                y += 56f

                for ((k, v) in rows) {
                    if (k == "DIVIDER") {
                        canvas.drawLine(pad, y - 16f, PNG_WIDTH - pad, y - 16f, dividerPaint)
                        y += 36f
                    } else {
                        val clippedK = if (k.length > 26) k.take(25) + "…" else k
                        val clippedV = if (v.length > 28) v.take(27) + "…" else v
                        canvas.drawText(clippedK, pad, y, labelPaint)
                        canvas.drawText(clippedV, PNG_WIDTH - pad, y, valuePaint)
                        y += rowHeight
                    }
                }

                y += 20f
                val totalRect = RectF(pad, y, PNG_WIDTH - pad, y + 124f)
                val totalBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14151A") }
                canvas.drawRoundRect(totalRect, 24f, 24f, totalBg)

                val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D4D7E0")
                    textSize = 30f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val totalValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FFFFFF")
                    textSize = 48f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("TOTAL DITERIMA", pad + 36f, totalRect.centerY() + 11f, totalLabelPaint)
                canvas.drawText(Formatters.formatRupiah(record.totalPay), PNG_WIDTH - pad - 36f, totalRect.centerY() + 17f, totalValuePaint)

                y = totalRect.bottom + 64f
                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#7A8090")
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("Dicetak ${Formatters.formatDateTime(System.currentTimeMillis())} • $safeStore", PNG_WIDTH / 2f, y, footerPaint)

                val outDir = File(context.cacheDir, "shared_cache").apply { mkdirs() }
                val outFile = File(outDir, "slip_gaji_${record.id}.png")
                val tmpFile = File(outDir, "slip_gaji_${record.id}.png.tmp")
                FileOutputStream(tmpFile).use { fos ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        error("Gagal menyimpan gambar slip gaji.")
                    }
                    fos.flush()
                }
                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                outFile
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    suspend fun exportSlipPdf(
        context: Context,
        storeName: String,
        record: PayrollRecordEntity,
        employee: EmployeeEntity?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeStore = storeName.ifBlank { "Nescaffee Kasir" }
            val rows = buildSlipRows(record, employee)
            val doc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C4161C") }
                canvas.drawRect(0f, 0f, PDF_WIDTH.toFloat(), 10f, accent)

                val margin = 42f
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111318")
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#5B6170")
                    textSize = 11.5f
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#4B5160")
                    textSize = 12f
                }
                val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111318")
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E4E6EC")
                    strokeWidth = 1f
                }

                var y = 62f
                canvas.drawText(safeStore, margin, y, titlePaint)
                y += 18f
                canvas.drawText("SLIP GAJI KARYAWAN • Referensi #${record.id}", margin, y, subPaint)
                y += 22f
                canvas.drawLine(margin, y, PDF_WIDTH - margin, y, divider)
                y += 28f

                for ((k, v) in rows) {
                    if (k == "DIVIDER") {
                        canvas.drawLine(margin, y - 8f, PDF_WIDTH - margin, y - 8f, divider)
                        y += 16f
                    } else {
                        val ck = if (k.length > 34) k.take(33) + "…" else k
                        val cv = if (v.length > 34) v.take(33) + "…" else v
                        canvas.drawText(ck, margin, y, labelPaint)
                        canvas.drawText(cv, PDF_WIDTH - margin, y, valPaint)
                        y += 26f
                    }
                }

                y += 12f
                val box = RectF(margin, y, PDF_WIDTH - margin, y + 54f)
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14151A") }
                canvas.drawRoundRect(box, 10f, 10f, boxPaint)
                val tLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D4D7E0")
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val tVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 19f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("TOTAL DITERIMA", margin + 18f, box.centerY() + 4f, tLabel)
                canvas.drawText(Formatters.formatRupiah(record.totalPay), PDF_WIDTH - margin - 18f, box.centerY() + 7f, tVal)

                val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#7A8090")
                    textSize = 9.5f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(
                    "Dokumen ini dibuat otomatis oleh $safeStore pada ${Formatters.formatDateTime(System.currentTimeMillis())}",
                    PDF_WIDTH / 2f,
                    PDF_HEIGHT - 36f,
                    footer
                )
                doc.finishPage(page)

                val outDir = File(context.filesDir, "exports").apply { mkdirs() }
                val outFile = File(outDir, "slip_gaji_${record.id}.pdf")
                val tmpFile = File(outDir, "slip_gaji_${record.id}.pdf.tmp")
                FileOutputStream(tmpFile).use { fos ->
                    doc.writeTo(fos)
                    fos.flush()
                }
                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                outFile
            } finally {
                doc.close()
            }
        }
    }

    fun shareSlipFile(
        context: Context,
        file: File,
        mimeType: String,
        phone: String?,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val cleanPhone = phone?.let { normalizeWhatsappPhone(it) }
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")

        if (cleanPhone != null) {
            for (pkg in packages) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra("jid", "$cleanPhone@s.whatsapp.net")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    setPackage(pkg)
                }
                if (tryStartActivity(context, intent)) return@runCatching
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "Gagal membuka aplikasi target: ${e.message}")
        false
    }
}
