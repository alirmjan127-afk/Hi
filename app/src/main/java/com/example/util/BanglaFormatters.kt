package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object BanglaFormatters {
    private val englishToBangla = mapOf(
        '0' to '০',
        '1' to '১',
        '2' to '২',
        '3' to '৩',
        '4' to '৪',
        '5' to '৫',
        '6' to '৬',
        '7' to '৭',
        '8' to '৮',
        '9' to '৯'
    )

    private val banglaToEnglish = englishToBangla.entries.associate { (k, v) -> v to k }

    private val banglaMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(englishToBangla[ch] ?: ch)
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(banglaToEnglish[ch] ?: ch)
        }
        return sb.toString()
    }

    fun formatBanglaInt(value: Int): String = toBanglaDigits(formatIndianNumbering(value.toLong()))

    /**
     * Formats amount in Bangladeshi Taka with South Asian grouping (e.g., ৳ ১,২৫,০০০ or ৳ ৩,৪৫০.৫০).
     */
    fun formatTaka(amount: Double, includeSymbol: Boolean = true): String {
        val isNegative = amount < 0.0
        val absolute = abs(amount)
        val wholePart = absolute.toLong()
        val fractional = ((absolute - wholePart) * 100.0).roundToLong()

        val adjustedWhole = if (fractional == 100L) wholePart + 1L else wholePart
        val adjustedFraction = if (fractional == 100L) 0L else fractional

        val groupedWhole = formatIndianNumbering(adjustedWhole)
        val rawNumber = if (adjustedFraction > 0L) {
            val fracStr = adjustedFraction.toString().padStart(2, '0')
            "$groupedWhole.$fracStr"
        } else {
            groupedWhole
        }

        val banglaNumber = toBanglaDigits(rawNumber)
        val sign = if (isNegative) "-" else ""
        return if (includeSymbol) "${sign}৳ $banglaNumber" else "$sign$banglaNumber"
    }

    private fun formatIndianNumbering(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val remaining = str.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    fun parseAmountInput(raw: String): Double? {
        val cleaned = toEnglishDigits(raw)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return if (parsed > 0.0 && parsed.isFinite()) parsed else null
    }

    fun formatBanglaDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = banglaMonths[cal.get(Calendar.MONTH)]
        val year = toBanglaDigits(cal.get(Calendar.YEAR).toString())
        return "$day $month $year"
    }

    fun formatBanglaShortDateWithRelative(millis: Long): String {
        val today = System.currentTimeMillis()
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis

        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = banglaMonths[cal.get(Calendar.MONTH)]
        val dateText = "$day $month"

        return when {
            isSameLocalDay(millis, today) -> "আজ • $dateText"
            isSameLocalDay(millis, yesterday) -> "গতকাল • $dateText"
            else -> formatBanglaDate(millis)
        }
    }

    fun formatBanglaDateTime(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val datePart = formatBanglaDate(millis)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..18 -> "বিকাল"
            in 19..20 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val timePart = toBanglaDigits("$hour12:$minute")
        return "$datePart, $period $timePart"
    }

    fun isSameLocalDay(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun normalizeBangladeshiPhoneForWhatsApp(rawPhone: String): String {
        val digitsOnly = toEnglishDigits(rawPhone).filter { it.isDigit() }
        return when {
            digitsOnly.startsWith("880") && digitsOnly.length >= 13 -> digitsOnly
            digitsOnly.startsWith("0") && digitsOnly.length == 11 -> "88$digitsOnly"
            digitsOnly.length == 10 && digitsOnly.startsWith("1") -> "880$digitsOnly"
            else -> digitsOnly
        }
    }

    fun normalizePhoneForDialer(rawPhone: String): String {
        return toEnglishDigits(rawPhone).filter { it.isDigit() || it == '+' }
    }

    fun buildWhatsAppReminderMessage(customerName: String, dueAmount: Double): String {
        val formattedDue = formatTaka(dueAmount)
        return "আসসালামু আলাইকুম $customerName,\n" +
            "আমাদের দোকানে আপনার বর্তমান মোট বাকি $formattedDue।\n" +
            "সুযোগমতো বাকি টাকা পরিশোধ করলে খুবই উপকৃত হব।\n" +
            "ধন্যবাদ।\n" +
            "— বাকির খাতা"
    }

    fun buildSmsReminderMessage(customerName: String, dueAmount: Double): String {
        val formattedDue = formatTaka(dueAmount)
        return "আসসালামু আলাইকুম $customerName, আমাদের দোকানে আপনার মোট বাকি $formattedDue। " +
            "সুযোগমতো বাকি টাকা পরিশোধ করলে খুবই উপকৃত হব। ধন্যবাদ — বাকির খাতা"
    }

    fun buildBackupFileName(millis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(millis))
        return "bakir_khata_backup_$stamp.json"
    }
}
