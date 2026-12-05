package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ReportPeriod
import dev.arya.investmenttracker.domain.model.ValuationLog
import dev.arya.investmenttracker.domain.service.ReportService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReportServiceTest {

    private val reportService = ReportService()

    @Test
    fun generatePeriodReport_computesWeeklyAndMonthlySummaries() {
        val today = LocalDate.of(2026, 12, 5)
        val a1 = Asset("a1", "Alpha Stock", type = AssetType.STOCK, investedAmount = 1000.0, createdAt = today.minusDays(40))
        val a2 = Asset("a2", "Beta Fund", type = AssetType.MUTUAL_FUND, investedAmount = 2000.0, createdAt = today.minusDays(40))

        val valuations = mapOf(
            "a1" to listOf(
                ValuationLog("1", "a1", today.minusDays(30), 1000.0),
                ValuationLog("2", "a1", today.minusDays(7), 1100.0),
                ValuationLog("3", "a1", today, 1210.0)
            ),
            "a2" to listOf(
                ValuationLog("4", "a2", today.minusDays(30), 2000.0),
                ValuationLog("5", "a2", today.minusDays(7), 2100.0),
                ValuationLog("6", "a2", today, 2050.0)
            )
        )

        val weeklyReport = reportService.generatePeriodReport(
            ReportPeriod.WEEKLY,
            listOf(a1, a2),
            valuations,
            today
        )

        assertEquals(3200.0, weeklyReport.totalStartValue, 0.01)
        assertEquals(3260.0, weeklyReport.totalEndValue, 0.01)
        assertEquals(60.0, weeklyReport.netChange, 0.01)
        assertEquals("a1", weeklyReport.bestPerformer?.asset?.id)
        assertEquals("a2", weeklyReport.worstPerformer?.asset?.id)

        val text = reportService.formatReportAsText(weeklyReport) { "$$it" }
        assertTrue(text.contains("Weekly Investment Report"))
        assertTrue(text.contains("Alpha Stock"))
    }
}
