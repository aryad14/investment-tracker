package dev.arya.investmenttracker.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {

    private val indiaLocale: Locale = Locale.Builder()
        .setLanguage("en")
        .setRegion("IN")
        .build()

    private val hundred = BigDecimal(100)

    fun paiseToRupees(paise: Long): BigDecimal {
        return BigDecimal.valueOf(paise).divide(hundred, 2, RoundingMode.HALF_UP)
    }

    fun rupeesToPaise(rupees: BigDecimal): Long {
        return rupees.multiply(hundred).setScale(0, RoundingMode.HALF_UP).longValueExact()
    }

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₹", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val bd = BigDecimal(cleaned)
            rupeesToPaise(bd)
        }.getOrNull()
    }

    fun parseQuantityToMicros(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            BigDecimal(cleaned)
                .multiply(BigDecimal(1_000_000))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }

    fun microsToString(micros: Long): String {
        return BigDecimal.valueOf(micros)
            .divide(BigDecimal(1_000_000), 6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun parsePercentToBps(input: String): Int? {
        val cleaned = input.trim().replace("%", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            BigDecimal(cleaned)
                .multiply(hundred)
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact()
        }.getOrNull()
    }

    fun formatPaise(
        paise: Long,
        showDecimals: Boolean = true,
        compact: Boolean = false
    ): String {
        if (compact) {
            return formatCompactPaise(paise)
        }
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val rupees = absPaise / 100L
        val remPaise = (absPaise % 100L).toInt()
        val grouped = formatIndianGrouping(rupees)
        val sign = if (isNegative) "-" else ""
        return if (showDecimals) {
            String.format(indiaLocale, "%s₹%s.%02d", sign, grouped, remPaise)
        } else {
            val roundedRupees = (absPaise + 50L) / 100L
            "$sign₹${formatIndianGrouping(roundedRupees)}"
        }
    }

    fun formatSignedPaise(paise: Long, showDecimals: Boolean = true): String {
        return when {
            paise > 0L -> "+${formatPaise(paise, showDecimals)}"
            paise < 0L -> "-${formatPaise(abs(paise), showDecimals)}"
            else -> formatPaise(0L, showDecimals)
        }
    }

    fun formatCompactPaise(paise: Long): String {
        val isNegative = paise < 0L
        val absRupees = abs(paise) / 100.0
        val sign = if (isNegative) "-" else ""
        return when {
            absRupees >= 10_000_000.0 -> String.format(indiaLocale, "%s₹%.2fCr", sign, absRupees / 10_000_000.0)
            absRupees >= 100_000.0 -> String.format(indiaLocale, "%s₹%.2fL", sign, absRupees / 100_000.0)
            absRupees >= 1_000.0 -> String.format(indiaLocale, "%s₹%.1fK", sign, absRupees / 1_000.0)
            else -> formatPaise(paise, showDecimals = false)
        }
    }

    fun formatSignedCompactPaise(paise: Long): String {
        return when {
            paise > 0L -> "+${formatCompactPaise(paise)}"
            paise < 0L -> "-${formatCompactPaise(abs(paise))}"
            else -> formatCompactPaise(0L)
        }
    }

    fun formatPercent(percent: BigDecimal?): String {
        if (percent == null) return "Insufficient data"
        val scaled = percent.setScale(2, RoundingMode.HALF_UP)
        val prefix = if (scaled > BigDecimal.ZERO) "+" else ""
        return "$prefix${scaled.toPlainString()}%"
    }

    fun formatBpsAsPercent(bps: Int): String {
        val pct = BigDecimal.valueOf(bps.toLong()).divide(hundred, 2, RoundingMode.HALF_UP)
        return "${pct.stripTrailingZeros().toPlainString()}%"
    }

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
