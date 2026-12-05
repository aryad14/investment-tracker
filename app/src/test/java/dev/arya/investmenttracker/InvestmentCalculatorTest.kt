package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.calculator.InvestmentCalculator
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DefaultCategories
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InvestmentCalculatorTest {

    private val stockCat = DefaultCategories.all.first { it.id == "cat_indian_stocks" }

    @Test
    fun weightedAverageCostBasis_handlesMultiplePurchasesPartialSalesDividendsAndFees() {
        val d0 = LocalDate.of(2026, 1, 1)
        val asOf = LocalDate.of(2026, 7, 1)

        // Initial: 10 shares @ ₹100 = ₹1,000
        val inv = Investment(
            id = "inv1",
            portfolioId = "p1",
            categoryId = stockCat.id,
            name = "Test Equity",
            investmentDate = d0,
            initialInvestedPaise = 100_000L, // ₹1,000
            currentValuePaise = 150_000L,    // ₹1,500 (if 10 shares remain)
            quantityMicros = 10_000_000L,    // 10.0 units
            createdAt = d0,
            updatedAt = d0
        )

        val txs = listOf(
            // Same-day additional buy: 10 shares for ₹2,000 + ₹0 charges -> total 20 shares, basis ₹3,000 (avg ₹150)
            Transaction(
                id = "t1", portfolioId = "p1", investmentId = "inv1",
                type = TransactionType.BUY, date = d0.plusDays(10),
                quantityMicros = 10_000_000L, pricePaise = 20_000L,
                amountPaise = 200_000L, chargesPaise = 0L, createdAtMillis = 1L
            ),
            // Same-day partial sell: 5 shares sold for ₹1,000 (₹200/share), charges ₹50
            // Cost of 5 sold shares = 5/20 * ₹3,000 = ₹750. Net proceeds = ₹950 -> Realized P&L = +₹200!
            // Remaining basis = ₹2,250, remaining qty = 15 shares.
            Transaction(
                id = "t2", portfolioId = "p1", investmentId = "inv1",
                type = TransactionType.SELL, date = d0.plusDays(10),
                quantityMicros = 5_000_000L, pricePaise = 20_000L,
                amountPaise = 100_000L, chargesPaise = 5_000L, createdAtMillis = 2L
            ),
            // Dividend income: ₹150 (tracked separately, not reducing cost basis!)
            Transaction(
                id = "t3", portfolioId = "p1", investmentId = "inv1",
                type = TransactionType.DIVIDEND, date = d0.plusDays(40),
                amountPaise = 15_000L, chargesPaise = 0L, createdAtMillis = 3L
            )
        )

        val snaps = listOf(
            // Latest closing valuation on asOf: ₹2,700 for remaining 15 shares -> Unrealized P&L = 2700 - 2250 = +₹450
            DailyInvestmentSnapshot(
                id = "s1", portfolioId = "p1", investmentId = "inv1",
                date = asOf, dailyPnlPaise = 5_000L, closingValuePaise = 270_000L,
                updatedAtMillis = 10L
            )
        )

        val summary = InvestmentCalculator.summarizeInvestment(inv, stockCat, txs, snaps, asOf)

        assertEquals(225_000L, summary.costBasisPaise)
        assertEquals(15_000_000L, summary.currentQuantityMicros)
        assertEquals(20_000L, summary.realizedPnlPaise)
        assertEquals(15_000L, summary.totalIncomePaise)
        assertEquals(270_000L, summary.currentValuePaise)
        assertEquals(45_000L, summary.unrealizedPnlPaise)
        assertEquals(20.0, (summary.absoluteReturnPercent as MetricValue.Available).value.toDouble(), 0.01)
        assertTrue(summary.cagrPercent is MetricValue.Available)
        assertTrue(summary.xirrPercent is MetricValue.Available)
    }

    @Test
    fun withdrawal_reducesCostBasisWithoutRecordingLoss() {
        val d0 = LocalDate.of(2026, 5, 1)
        val inv = Investment(
            id = "inv2", portfolioId = "p1", categoryId = stockCat.id,
            name = "Liquid Fund", investmentDate = d0,
            initialInvestedPaise = 100_000L, currentValuePaise = 60_000L,
            createdAt = d0, updatedAt = d0
        )
        val txs = listOf(
            Transaction(
                id = "w1", portfolioId = "p1", investmentId = "inv2",
                type = TransactionType.WITHDRAWAL, date = d0.plusDays(5),
                amountPaise = 40_000L, createdAtMillis = 1L
            )
        )

        val summary = InvestmentCalculator.summarizeInvestment(inv, stockCat, txs, emptyList(), d0.plusDays(10))

        assertEquals(60_000L, summary.costBasisPaise)
        assertEquals(0L, summary.unrealizedPnlPaise)
        assertEquals(0L, summary.realizedPnlPaise)
        assertTrue(summary.cagrPercent is MetricValue.InsufficientData) // < 30 days
    }

    @Test
    fun zeroInvestment_returnsInsufficientDataForReturnPercentages() {
        val d0 = LocalDate.of(2026, 5, 1)
        val inv = Investment(
            id = "inv3", portfolioId = "p1", categoryId = stockCat.id,
            name = "Zero Asset", investmentDate = d0,
            initialInvestedPaise = 0L, currentValuePaise = 0L,
            createdAt = d0, updatedAt = d0
        )
        val summary = InvestmentCalculator.summarizeInvestment(inv, stockCat, emptyList(), emptyList(), d0.plusDays(40))
        assertTrue(summary.absoluteReturnPercent is MetricValue.InsufficientData)
        assertTrue(summary.cagrPercent is MetricValue.InsufficientData)
        assertTrue(summary.xirrPercent is MetricValue.InsufficientData)
    }
}
