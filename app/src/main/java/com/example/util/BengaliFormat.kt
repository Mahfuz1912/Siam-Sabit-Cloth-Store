package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Centralized Bengali digit, Bangladeshi Taka (poisha-safe), and Asia/Dhaka date formatter.
 * Monetary math MUST always remain in Long poisha (100 poisha = 1 BDT).
 */
object BengaliFormat {
    val DHAKA_TZ: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            if (idx >= 0) sb.append(('0' + idx)) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatInt(value: Long): String = toBengaliDigits(groupSouthAsian(value))

    fun formatInt(value: Int): String = formatInt(value.toLong())

    fun formatQuantity(value: Int): String = toBengaliDigits(value.toString())

    /**
     * Format Long poisha to Bangladeshi Taka with South Asian grouping and Bengali digits.
     * Example: 125000L -> "৳১,২৫০", 125050L -> "৳১,২৫০.৫০", -50000L -> "-৳৫০০"
     */
    fun formatTaka(poisha: Long, showZeroDecimals: Boolean = false): String {
        val isNegative = poisha < 0L
        val absPoisha = abs(poisha)
        val taka = absPoisha / 100L
        val remPoisha = absPoisha % 100L
        val groupedTaka = groupSouthAsian(taka)
        val amount = if (remPoisha == 0L && !showZeroDecimals) {
            groupedTaka
        } else {
            val dec = remPoisha.toString().padStart(2, '0')
            "$groupedTaka.$dec"
        }
        val sign = if (isNegative) "-" else ""
        return "$sign৳${toBengaliDigits(amount)}"
    }

    /**
     * Compact amount for chart axis labels: ৳১৫হ, ৳২.৫ল etc.
     */
    fun formatCompactTaka(poisha: Long): String {
        val absTaka = abs(poisha) / 100L
        val sign = if (poisha < 0L) "-" else ""
        return when {
            absTaka >= 10_000_000L -> "$sign৳${toBengaliDigits(formatOneDecimal(absTaka, 10_000_000L))}কো"
            absTaka >= 100_000L -> "$sign৳${toBengaliDigits(formatOneDecimal(absTaka, 100_000L))}ল"
            absTaka >= 1_000L -> "$sign৳${toBengaliDigits(formatOneDecimal(absTaka, 1_000L))}হ"
            else -> "$sign৳${toBengaliDigits(absTaka.toString())}"
        }
    }

    private fun formatOneDecimal(value: Long, divisor: Long): String {
        val whole = value / divisor
        val tenths = ((value % divisor) * 10L) / divisor
        return if (tenths == 0L) "$whole" else "$whole.$tenths"
    }

    /**
     * Indian/Bangladeshi lakh-crore grouping: 1234567 -> "12,34,567"
     */
    internal fun groupSouthAsian(value: Long): String {
        val isNeg = value < 0L
        val raw = abs(value).toString()
        if (raw.length <= 3) return if (isNeg) "-$raw" else raw
        val lastThree = raw.substring(raw.length - 3)
        var rest = raw.substring(0, raw.length - 3)
        val sb = StringBuilder()
        while (rest.length > 2) {
            sb.insert(0, "," + rest.substring(rest.length - 2))
            rest = rest.substring(0, rest.length - 2)
        }
        val result = "$rest$sb,$lastThree"
        return if (isNeg) "-$result" else result
    }

    /**
     * Parse Bengali or English numeric Taka text into integer Long poisha safely without Double drift.
     * Returns null if invalid or negative when allowNegative = false.
     */
    fun parseTakaToPoisha(raw: String, allowNegative: Boolean = false): Long? {
        val cleaned = toEnglishDigits(raw)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val isNegative = cleaned.startsWith("-")
        if (isNegative && !allowNegative) return null
        val unsigned = if (isNegative) cleaned.substring(1) else cleaned
        if (unsigned.isEmpty()) return null

        val parts = unsigned.split(".")
        if (parts.size > 2) return null
        val wholeStr = parts[0].ifEmpty { "0" }
        val fracStr = if (parts.size == 2) parts[1] else ""
        if (!wholeStr.all { it in '0'..'9' } || !fracStr.all { it in '0'..'9' }) return null

        val whole = wholeStr.toLongOrNull() ?: return null
        val poishaPart = when {
            fracStr.isEmpty() -> 0L
            fracStr.length == 1 -> (fracStr[0] - '0') * 10L
            else -> fracStr.substring(0, 2).toLong()
        }
        val total = try {
            Math.addExact(Math.multiplyExact(whole, 100L), poishaPart)
        } catch (_: ArithmeticException) {
            return null
        }
        return if (isNegative) -total else total
    }

    /**
     * Convert poisha to plain editable string (English digits, no commas) for TextField initial values.
     */
    fun poishaToEditable(poisha: Long): String {
        if (poisha == 0L) return ""
        val absP = abs(poisha)
        val whole = absP / 100L
        val rem = absP % 100L
        val sign = if (poisha < 0L) "-" else ""
        return if (rem == 0L) "$sign$whole" else "$sign$whole.${rem.toString().padStart(2, '0')}"
    }

    fun formatDate(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        sdf.timeZone = DHAKA_TZ
        return toBengaliDigits(sdf.format(Date(epochMs)))
    }

    fun formatDateTime(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm", Locale.US)
        sdf.timeZone = DHAKA_TZ
        val cal = Calendar.getInstance(DHAKA_TZ).apply { timeInMillis = epochMs }
        val period = if (cal.get(Calendar.HOUR_OF_DAY) < 12) "সকাল" else if (cal.get(Calendar.HOUR_OF_DAY) < 18) "দুপুর" else "রাত"
        return "${toBengaliDigits(sdf.format(Date(epochMs)))} $period"
    }

    fun formatDayKey(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = DHAKA_TZ
        return sdf.format(Date(epochMs))
    }

    fun formatShortDayMonth(epochMs: Long): String {
        val cal = Calendar.getInstance(DHAKA_TZ).apply { timeInMillis = epochMs }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = bengaliMonthShort(cal.get(Calendar.MONTH))
        return "${toBengaliDigits(day.toString())} $month"
    }

    fun formatMonthYear(epochMs: Long): String {
        val cal = Calendar.getInstance(DHAKA_TZ).apply { timeInMillis = epochMs }
        val month = bengaliMonthName(cal.get(Calendar.MONTH))
        val year = toBengaliDigits(cal.get(Calendar.YEAR).toString())
        return "$month $year"
    }

    fun bengaliMonthName(zeroBasedMonth: Int): String = when (zeroBasedMonth) {
        0 -> "জানুয়ারি"
        1 -> "ফেব্রুয়ারি"
        2 -> "মার্চ"
        3 -> "এপ্রিল"
        4 -> "মে"
        5 -> "জুন"
        6 -> "জুলাই"
        7 -> "আগস্ট"
        8 -> "সেপ্টেম্বর"
        9 -> "অক্টোবর"
        10 -> "নভেম্বর"
        else -> "ডিসেম্বর"
    }

    fun bengaliMonthShort(zeroBasedMonth: Int): String = when (zeroBasedMonth) {
        0 -> "জানু"
        1 -> "ফেব্রু"
        2 -> "মার্চ"
        3 -> "এপ্রি"
        4 -> "মে"
        5 -> "জুন"
        6 -> "জুলা"
        7 -> "আগ"
        8 -> "সেপ্টে"
        9 -> "অক্টো"
        10 -> "নভে"
        else -> "ডিসে"
    }

    fun bengaliWeekdayShort(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.SATURDAY -> "শনি"
        Calendar.SUNDAY -> "রবি"
        Calendar.MONDAY -> "সোম"
        Calendar.TUESDAY -> "মঙ্গল"
        Calendar.WEDNESDAY -> "বুধ"
        Calendar.THURSDAY -> "বৃহঃ"
        else -> "শুক্র"
    }

    fun startOfDay(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfMonth(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfMonth(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfYear(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfYear(epochMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance(DHAKA_TZ).apply {
            timeInMillis = epochMs
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun formatInvoiceNumber(prefix: String, sequence: Long): String {
        val padded = sequence.toString().padStart(5, '0')
        return "$prefix-${toBengaliDigits(padded)}"
    }

    fun displayPhone(phone: String): String = toBengaliDigits(phone)
}
