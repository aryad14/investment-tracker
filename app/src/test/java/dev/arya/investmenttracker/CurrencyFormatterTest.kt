package dev.arya.investmenttracker

import dev.arya.investmenttracker.core.common.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class CurrencyFormatterTest {

    @Test
    fun formatPaise_usesIndianNumberingAndRupees() {
        assertEquals("₹1,00,000.00", CurrencyFormatter.formatPaise(10_000_000L))
        assertEquals("-₹25,430.50", CurrencyFormatter.formatPaise(-2_543_050L))
        assertEquals("₹0.00", CurrencyFormatter.formatPaise(0L))
        assertEquals("₹1,00,000", CurrencyFormatter.formatPaise(10_000_000L, showDecimals = false))
    }

    @Test
    fun formatCompactPaise_formatsLakhsAndCrores() {
        assertEquals("₹1.50L", CurrencyFormatter.formatCompactPaise(15_000_000L))
        assertEquals("₹2.50Cr", CurrencyFormatter.formatCompactPaise(2_500_000_000L))
        assertEquals("+₹12.5K", CurrencyFormatter.formatSignedCompactPaise(1_250_000L))
        assertEquals("-₹12.5K", CurrencyFormatter.formatSignedCompactPaise(-1_250_000L))
    }

    @Test
    fun parsers_convertRupeesAndQuantitiesWithoutFloatDrift() {
        assertEquals(123_456_78L, CurrencyFormatter.parseRupeesToPaise("1,23,456.78"))
        assertEquals(-50_000_00L, CurrencyFormatter.parseRupeesToPaise("-50000"))
        assertEquals(12_500_000L, CurrencyFormatter.parseQuantityToMicros("12.5"))
        assertEquals("12.5", CurrencyFormatter.microsToString(12_500_000L))
        assertEquals(725, CurrencyFormatter.parsePercentToBps("7.25%"))
        assertEquals("+12.50%", CurrencyFormatter.formatPercent(BigDecimal("12.5")))
    }
}
