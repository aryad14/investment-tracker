package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.DefaultCategories
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.MetricValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalyticsEngineTest {

    @Test
    fun buildPortfolioOverview_computesAllocationDrawdownAndComparisons() {
        val today = LocalDate.of(2026, 12, 5)
        val categories = DefaultCategories.all.associateBy { it.id }

        val stock = Investment(
            id = "s1", portfolioId = "p1", categoryId = "cat_indian_stocks",
            name = "Bluechip", investmentDate = today.minusDays(90),
            initialInvestedPaise = 100_000_00L, currentValuePaise = 120_000_00L,
            createdAt = today.minusDays(90), updatedAt = today
        )
        val fd = Investment(
            id = "f1", portfolioId = "p1", categoryId = "cat_fd",
            name = "Bank FD", investmentDate = today.minusDays(90),
            initialInvestedPaise = 100_000_00L, currentValuePaise = 105_000_00L,
            createdAt = today.minusDays(90), updatedAt = today
        )

        val pSnaps = listOf(
            DailyPortfolioSnapshot("1", "p1", today.minusDays(35), 2_000_00L, 210_000_00L, true, "", 1L),
            DailyPortfolioSnapshot("2", "p1", today.minusDays(10), 5_000_00L, 230_000_00L, true, "", 1L),
            DailyPortfolioSnapshot("3", "p1", today.minusDays(3), -2_300_00L, 207_000_00L, true, "", 1L),
            DailyPortfolioSnapshot("4", "p1", today, 18_000_00L, 225_000_00L, true, "", 1L)
        )

        val (overview, _) = AnalyticsEngine.buildPortfolioOverview(
            portfolioId = "p1",
            investments = listOf(stock, fd),
            categoriesById = categories,
            transactions = emptyList(),
            portfolioSnapshots = pSnaps,
            investmentSnapshots = emptyList(),
            asOfDate = today
        )

        assertEquals(225_000_00L, overview.totalCurrentValuePaise)
        assertEquals(200_000_00L, overview.totalInvestedCapitalPaise)
        assertEquals(25_000_00L, overview.totalUnrealizedPnlPaise)
        assertEquals(2, overview.allocations.size)
        assertTrue(overview.maxDrawdownPercent is MetricValue.Available)
        assertEquals(-10.0, (overview.maxDrawdownPercent as MetricValue.Available).value.toDouble(), 0.1)

        val timeline = DailyPnlCalculator.resolveDailyTimeline(pSnaps, emptyList())
        val points = AnalyticsEngine.buildHistoricalChartPoints(timeline, ChartPeriod.ALL_TIME, today)
        assertEquals(4, points.size)
        assertTrue(points[1].isMissingGapBefore) // gap between -35 and -10 days

        val comparisons = AnalyticsEngine.computePeriodComparisons(timeline, today)
        assertEquals(3, comparisons.size)
    }

    @Test
    fun projectGoal_calculatesProgressAndMonthlySavings() {
        val today = LocalDate.of(2026, 12, 5)
        val goal = FinancialGoal(
            id = "g1",
            name = "Emergency Fund",
            categoryLabel = "Emergency",
            targetAmountPaise = 120_000_00L,
            currentAmountPaise = 60_000_00L,
            targetDate = today.plusMonths(12),
            expectedAnnualReturnBps = 1000,
            createdAt = today
        )
        val proj = AnalyticsEngine.projectGoal(goal, today)
        assertEquals(50.0, proj.progressPercent.toDouble(), 0.1)
        assertEquals(60_000_00L, proj.remainingPaise)
        assertEquals(5_000_00L, (proj.requiredMonthlySavingsZeroReturnPaise as MetricValue.Available).value)
        assertTrue((proj.requiredMonthlySavingsAssumedReturnPaise as MetricValue.Available).value < 5_000_00L)
        assertTrue(proj.assumptionNote.contains("not guaranteed"))
    }
}
