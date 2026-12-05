package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.TrendDirection
import dev.arya.investmenttracker.domain.model.ValuationLog
import dev.arya.investmenttracker.domain.service.AnalyticsService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalyticsServiceTest {

    private val analyticsService = AnalyticsService()

    @Test
    fun computeAssetPerformance_calculatesGainsAndDeltas() {
        val today = LocalDate.of(2026, 12, 5)
        val asset = Asset(
            id = "mf-1",
            name = "Nifty 50 Index",
            type = AssetType.MUTUAL_FUND,
            investedAmount = 10000.0,
            createdAt = today.minusDays(40)
        )
        val logs = listOf(
            ValuationLog("l1", "mf-1", today.minusDays(30), 10200.0),
            ValuationLog("l2", "mf-1", today.minusDays(7), 10800.0),
            ValuationLog("l3", "mf-1", today.minusDays(1), 11000.0),
            ValuationLog("l4", "mf-1", today, 11220.0)
        )

        val perf = analyticsService.computeAssetPerformance(asset, logs, today)

        assertEquals(11220.0, perf.currentValue, 0.01)
        assertEquals(1220.0, perf.totalGain, 0.01)
        assertEquals(12.20, perf.totalGainPercent, 0.01)
        assertEquals(220.0, perf.dailyDelta.changeAmount, 0.01)
        assertEquals(2.0, perf.dailyDelta.changePercent!!, 0.01)
        assertEquals(420.0, perf.weeklyDelta.changeAmount, 0.01)
        assertEquals(1020.0, perf.monthlyDelta.changeAmount, 0.01)
        assertEquals(TrendDirection.UP, perf.trendDirection)
        assertNotNull(perf.cagrPercent)
    }

    @Test
    fun computePortfolioSummary_aggregatesMultipleAssetTypes() {
        val today = LocalDate.of(2026, 12, 5)
        val stock = Asset("s1", "Tech Stock", type = AssetType.STOCK, investedAmount = 5000.0, createdAt = today.minusDays(10))
        val fd = Asset("f1", "Bank FD", type = AssetType.FIXED_DEPOSIT, investedAmount = 5000.0, createdAt = today.minusDays(10))

        val valuations = mapOf(
            "s1" to listOf(
                ValuationLog("v1", "s1", today.minusDays(1), 5400.0),
                ValuationLog("v2", "s1", today, 5600.0)
            ),
            "f1" to listOf(
                ValuationLog("v3", "f1", today.minusDays(1), 5050.0),
                ValuationLog("v4", "f1", today, 5060.0)
            )
        )

        val summary = analyticsService.computePortfolioSummary(listOf(stock, fd), valuations, today)

        assertEquals(10660.0, summary.totalCurrentValue, 0.01)
        assertEquals(10000.0, summary.totalInvestedAmount, 0.01)
        assertEquals(660.0, summary.totalGain, 0.01)
        assertEquals(6.6, summary.totalGainPercent, 0.01)
        assertEquals(2, summary.allocations.size)
        assertEquals("s1", summary.topPerformer?.asset?.id)
        assertEquals("f1", summary.worstPerformer?.asset?.id)
        assertTrue(summary.dailyDelta.changeAmount > 200.0)
    }
}
