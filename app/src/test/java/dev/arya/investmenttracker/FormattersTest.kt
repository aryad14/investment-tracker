package dev.arya.investmenttracker

import dev.arya.investmenttracker.ui.components.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun currency_formatsInIndianRupees() {
        val formatted = Formatters.currency(125000.0)
        assertTrue(formatted.contains("₹"))
        assertTrue(formatted.contains("1,25,000"))
    }

    @Test
    fun compactCurrency_usesLakhsAndCroresWithRupeeSymbol() {
        assertEquals("₹1.50L", Formatters.compactCurrency(150_000.0))
        assertEquals("₹2.50Cr", Formatters.compactCurrency(25_000_000.0))
        assertEquals("₹12.5K", Formatters.compactCurrency(12_500.0))
    }

    @Test
    fun signedCurrency_includesSignAndRupeeSymbol() {
        val pos = Formatters.signedCurrency(500.0)
        val neg = Formatters.signedCurrency(-500.0)
        assertTrue(pos.startsWith("+₹"))
        assertTrue(neg.startsWith("-₹"))
    }
}
