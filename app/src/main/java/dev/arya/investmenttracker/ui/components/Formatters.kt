package dev.arya.investmenttracker.ui.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val indiaLocale: Locale = Locale.Builder()
        .setLanguage("en")
        .setRegion("IN")
        .build()

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", indiaLocale)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", indiaLocale)

    fun currency(amount: Double): String {
        val sign = if (amount < -0.004) "-" else ""
        val absVal = abs(amount)
        val roundedPaise = (absVal * 100.0).roundToLong()
        val rupees = roundedPaise / 100L
        val paise = (roundedPaise % 100L).toInt()

        val rupeeStr = formatIndianGrouping(rupees)
        val decimalPart = if (paise == 0) "" else String.format(indiaLocale, ".%02d", paise)
        return "${sign}₹$rupeeStr$decimalPart"
    }

    fun signedCurrency(amount: Double): String {
        val absFormatted = currency(abs(amount))
        return when {
            amount > 0.004 -> "+$absFormatted"
            amount < -0.004 -> "-$absFormatted"
            else -> absFormatted
        }
    }

    fun compactCurrency(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000 -> String.format(indiaLocale, "%s₹%.2fCr", sign, absVal / 10_000_000.0)
            absVal >= 100_000 -> String.format(indiaLocale, "%s₹%.2fL", sign, absVal / 100_000.0)
            absVal >= 1_000 -> String.format(indiaLocale, "%s₹%.1fK", sign, absVal / 1_000.0)
            else -> currency(amount)
        }
    }

    fun signedPercent(percent: Double?): String {
        if (percent == null) return "—"
        return String.format(indiaLocale, "%+.2f%%", percent)
    }

    fun shortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun fullDate(date: LocalDate): String = date.format(fullDateFormatter)

    private fun formatIndianGrouping(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val lastThree = raw.takeLast(3)
        val remaining = raw.dropLast(3)
        val groupedRemaining = remaining.reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        return "$groupedRemaining,$lastThree"
    }
}
