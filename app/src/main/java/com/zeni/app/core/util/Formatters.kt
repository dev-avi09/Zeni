package com.zeni.app.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

object Formatters {

    private val dayFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")

    fun formatCurrency(paise: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
        formatter.currency = Currency.getInstance("INR")
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        return formatter.format(BigDecimal.valueOf(paise, 2))
    }

    /** Converts an INR text input into integer paise. Returns null for invalid values. */
    fun parseAmountToPaise(input: String): Long? = parseAmountToPaise(input, allowZero = false)

    /**
     * Converts an INR text input into integer paise. Zero is allowed only for settings
     * such as the opening balance; transactions must still be strictly positive.
     */
    fun parseAmountToPaise(input: String, allowZero: Boolean): Long? {
        val normalized = input.trim()
            .replace(Regex("(?i)inr"), "")
            .replace(Regex("[,\\s₹]"), "")
        if (normalized.isEmpty()) return null
        return try {
            val rupees = BigDecimal(normalized).setScale(2, RoundingMode.UNNECESSARY)
            val paise = rupees.movePointRight(2).longValueExact()
            if (paise > 0L || (allowZero && paise == 0L)) paise else null
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    /** Formats basis points (1% = 100) without using floating point arithmetic. */
    fun formatPercentage(basisPoints: Int): String {
        val sign = if (basisPoints < 0) "-" else ""
        val magnitude = if (basisPoints == Int.MIN_VALUE) Int.MAX_VALUE else kotlin.math.abs(basisPoints)
        val whole = magnitude / 100
        val fraction = magnitude % 100
        return "$sign$whole.${fraction.toString().padStart(2, '0')}%"
    }

    /** Short currency label for chart axes and centres; full values remain available in legends. */
    fun formatCompactCurrency(paise: Long): String {
        val rupees = paise / 100L
        val sign = if (rupees < 0L) "-" else ""
        val magnitude = if (rupees == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(rupees)
        return when {
            magnitude >= 10_000_000L -> "$sign₹${magnitude / 10_000_000L}Cr"
            magnitude >= 100_000L -> "$sign₹${magnitude / 100_000L}L"
            magnitude >= 1_000L -> "$sign₹${magnitude / 1_000L}k"
            else -> "$sign₹$magnitude"
        }
    }

    /** Converts integer paise back into the plain rupee text used by the amount field. */
    fun formatAmountInput(paise: Long): String =
        BigDecimal.valueOf(paise, 2).setScale(2).toPlainString()

    fun formatDate(millis: Long): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
            .format(shortDateFormatter)

    fun formatDay(millis: Long): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
            .format(dayFormatter)

    fun formatDateTime(millis: Long): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
            .format(dateTimeFormatter)

    fun startOfDay(millis: Long): Long =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
            .toLocalDate()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    fun dateToMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun millisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
}
