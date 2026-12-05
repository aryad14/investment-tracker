package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPnlSource
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.MetricValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DailyPnlCalculatorTest {

    @Test
    fun resolveDailyTimeline_neverDoubleCountsIndependentAndInvestmentSnapshots() {
        val d1 = LocalDate.of(2026, 12, 1)
        val d2 = LocalDate.of(2026, 12, 2)

        val portfolioSnaps = listOf(
            // Independent portfolio P&L on d1: +₹1,500
            DailyPortfolioSnapshot("p1", "port1", d1, 150_000L, 1_150_000L, isIndependentEntry = true, updatedAtMillis = 1L)
        )
        val investmentSnaps = listOf(
            // Individual entries on d1 sum to ₹1,200 (must NOT be added to ₹1,500!)
            DailyInvestmentSnapshot("i1", "port1", "inv1", d1, 80_000L, null, updatedAtMillis = 1L),
            DailyInvestmentSnapshot("i2", "port1", "inv2", d1, 40_000L, null, updatedAtMillis = 1L),
            // On d2 there is NO independent portfolio snapshot, so individual entries sum to -₹300
            DailyInvestmentSnapshot("i3", "port1", "inv1", d2, -50_000L, 500_000L, updatedAtMillis = 2L),
            DailyInvestmentSnapshot("i4", "port1", "inv2", d2, 20_000L, 620_000L, updatedAtMillis = 2L)
        )

        val resolved = DailyPnlCalculator.resolveDailyTimeline(portfolioSnaps, investmentSnaps)

        assertEquals(2, resolved.size)
        assertEquals(DailyPnlSource.INDEPENDENT_PORTFOLIO, resolved[0].source)
        assertEquals(150_000L, resolved[0].netPnlPaise)

        assertEquals(DailyPnlSource.AGGREGATED_INVESTMENTS, resolved[1].source)
        assertEquals(-30_000L, resolved[1].netPnlPaise)
        assertEquals(1_120_000L, resolved[1].closingValuePaise)
    }

    @Test
    fun computeStatsForMonth_distinguishesZeroNeutralFromMissingDaysAndTracksStreaks() {
        val ym = YearMonth.of(2026, 12)
        val snaps = listOf(
            DailyPortfolioSnapshot("1", "p", ym.atDay(1), 10_000L, null, true, "", 1L),
            DailyPortfolioSnapshot("2", "p", ym.atDay(2), 20_000L, null, true, "", 1L),
            DailyPortfolioSnapshot("3", "p", ym.atDay(3), 0L, null, true, "", 1L), // explicit zero
            DailyPortfolioSnapshot("4", "p", ym.atDay(4), -5_000L, null, true, "", 1L)
        )
        val timeline = DailyPnlCalculator.resolveDailyTimeline(snaps, emptyList())
        val stats = DailyPnlCalculator.computeStatsForMonth(ym, timeline, today = ym.atDay(5))

        assertEquals(2, stats.profitableDays)
        assertEquals(1, stats.lossMakingDays)
        assertEquals(1, stats.neutralDays)
        assertEquals(1, stats.missingDaysInMonth) // day 5 is missing
        assertEquals(2, stats.longestProfitStreak)
        assertEquals(1, stats.longestLossStreak)
        assertEquals(25_000L, stats.monthlyCumulativePnlPaise)
        assertEquals(50.0, (stats.winRatePercent as MetricValue.Available).value.toDouble(), 0.1)
    }

    @Test
    fun computeDailyPnlFromValuations_adjustsForExternalCashFlow() {
        // Prev closing ₹10,000, deposited ₹2,000 today, ending closing ₹12,500 -> profit = ₹500
        val pnl = DailyPnlCalculator.computeDailyPnlFromValuations(
            closingValuePaise = 1_250_000L,
            previousClosingValuePaise = 1_000_000L,
            externalNetCashFlowPaise = 200_000L
        )
        assertEquals(50_000L, pnl)
        assertTrue(pnl > 0L)
    }
}
