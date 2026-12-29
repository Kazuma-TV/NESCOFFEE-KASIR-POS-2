package com.aistudio.nescoffee.kasirpos.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    private val symbols = DecimalFormatSymbols(indonesiaLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val rupiahLock = Any()
    private val rupiahFormat = DecimalFormat("#,##0", symbols)
    private val decimalLock = Any()
    private val decimalFormat = DecimalFormat("#,##0.##", symbols)
    private val dayKeyFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val dateDisplayFmt = ThreadLocal.withInitial { SimpleDateFormat("dd MMM yyyy", indonesiaLocale) }
    private val shortDateFmt = ThreadLocal.withInitial { SimpleDateFormat("dd MMM", indonesiaLocale) }
    private val timeFmt = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", indonesiaLocale) }
    private val dateTimeFmt = ThreadLocal.withInitial { SimpleDateFormat("dd MMM yyyy, HH:mm", indonesiaLocale) }
    private val monthDisplayFmt = ThreadLocal.withInitial { SimpleDateFormat("MMMM yyyy", indonesiaLocale) }

    val DIGITS_ONLY_REGEX: Regex = Regex("[^0-9]")

    fun formatRupiahNumber(amount: Long): String = synchronized(rupiahLock) { rupiahFormat.format(abs(amount)) }
    fun formatRupiah(amount: Long): String = if (amount < 0L) "-Rp ${formatRupiahNumber(amount)}" else "Rp ${formatRupiahNumber(amount)}"
    fun formatNumberCompact(amount: Long): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0L) "-" else ""
        return when {
            absVal >= 1_000_000L -> {
                val jt = absVal / 100_000L
                val whole = jt / 10L; val dec = jt % 10L
                if (dec == 0L) "${prefix}${whole}jt" else "${prefix}${whole},${dec}jt"
            }
            absVal >= 1_000L -> "${prefix}${absVal / 1_000L}rb"
            else -> "$prefix$absVal"
        }
    }
    fun formatQty(qty: Double): String = synchronized(decimalLock) { decimalFormat.format(qty) }
    fun dayKey(millis: Long = System.currentTimeMillis()): String = dayKeyFmt.get()!!.format(Date(millis))
    fun formatDate(millis: Long): String = dateDisplayFmt.get()!!.format(Date(millis))
    fun formatShortDate(millis: Long): String = shortDateFmt.get()!!.format(Date(millis))
    fun formatTime(millis: Long): String = timeFmt.get()!!.format(Date(millis))
    fun formatDateTime(millis: Long): String = dateTimeFmt.get()!!.format(Date(millis))
    fun formatMonth(millis: Long): String = monthDisplayFmt.get()!!.format(Date(millis))
    fun parseRupiahInput(raw: String): Long = raw.replace(DIGITS_ONLY_REGEX, "").toLongOrNull() ?: 0L

    fun todayRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999)
        return start to cal.timeInMillis
    }

    fun lastDaysRange(days: Int, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val (_, end) = todayRange(nowMillis)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1).coerceAtLeast(0))
        }
        return cal.timeInMillis to end
    }

    fun currentMonthRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999)
        return start to cal.timeInMillis
    }

    fun previousMonthRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis; add(Calendar.MONTH, -1) }
        return currentMonthRange(cal.timeInMillis)
    }

    fun weekRangeMondayToSunday(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis; firstDayOfWeek = Calendar.MONDAY; set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 6)
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999)
        return start to cal.timeInMillis
    }

    fun hourOfDay(millis: Long): Int {
        return Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)
    }

    fun enumerateDayKeys(startMillis: Long, endMillis: Long): List<String> {
        val result = mutableListOf<String>()
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = endMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        while (!cal.after(endCal) && result.size < 400) {
            result.add(dayKey(cal.timeInMillis))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }
}
