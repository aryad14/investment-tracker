package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ProjectionHorizon
import dev.arya.investmenttracker.domain.service.AnalyticsService
import dev.arya.investmenttracker.domain.service.ProjectionService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProjectionServiceTest {

    private val analyticsService = AnalyticsService()
    private val projectionService = ProjectionService()

    @Test
    fun computeProjection_compoundsLumpSumAsset() {
        val today = LocalDate.of(2026, 12, 5)
        val fd = Asset(
            id = "fd-1",
            name = "Corporate FD",
            type = AssetType.FIXED_DEPOSIT,
            investedAmount = 10000.0,
            expectedAnnualReturnPercent = 10.0,
            createdAt = today
        )
        val perf = analyticsService.computeAssetPerformance(fd, emptyList(), today)
        val projection = projectionService.computeProjection(perf, ProjectionHorizon.ONE_YEAR, today)

        assertEquals(10.0, projection.annualizedRateUsed, 0.01)
        assertEquals(11000.0, projection.projectedValue, 5.0)
        assertEquals(13, projection.points.size) // start + 12 months
    }

    @Test
    fun computeProjection_includesMonthlySipContributions() {
        val today = LocalDate.of(2026, 12, 5)
        val sip = Asset(
            id = "sip-1",
            name = "Monthly SIP",
            type = AssetType.SIP,
            investedAmount = 10000.0,
            sipMonthlyAmount = 1000.0,
            expectedAnnualReturnPercent = 12.0,
            createdAt = today
        )
        val perf = analyticsService.computeAssetPerformance(sip, emptyList(), today)
        val projection = projectionService.computeProjection(perf, ProjectionHorizon.ONE_YEAR, today)

        // 10000 initial + 12*1000 = 22000 principal, plus compounding > 22000
        assertTrue(projection.projectedValue > 22500.0)
        assertTrue(projection.projectedGain > 500.0)
    }
}
