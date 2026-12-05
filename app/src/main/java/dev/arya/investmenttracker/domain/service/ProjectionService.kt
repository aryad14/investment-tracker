package dev.arya.investmenttracker.domain.service

import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.AssetProjection
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ProjectionHorizon
import dev.arya.investmenttracker.domain.model.ValuationPoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

class ProjectionService {

    fun computeProjection(
        performance: AssetPerformance,
        horizon: ProjectionHorizon,
        asOfDate: LocalDate = LocalDate.now()
    ): AssetProjection {
        val asset = performance.asset
        val annualRatePercent = resolveAnnualRatePercent(performance)
        val annualRate = annualRatePercent / 100.0
        val monthlyRate = (1.0 + annualRate).coerceAtLeast(0.01).pow(1.0 / 12.0) - 1.0

        val startDate = performance.lastUpdated ?: asOfDate
        val monthlySip = if (asset.type == AssetType.SIP) {
            (asset.sipMonthlyAmount ?: 0.0).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val points = mutableListOf<ValuationPoint>()
        var runningValue = performance.currentValue
        var additionalInvested = 0.0

        points += ValuationPoint(date = startDate, value = runningValue, isProjected = true)

        for (month in 1..horizon.months) {
            runningValue = runningValue * (1.0 + monthlyRate) + monthlySip
            additionalInvested += monthlySip
            points += ValuationPoint(
                date = startDate.plusMonths(month.toLong()),
                value = runningValue.coerceAtLeast(0.0),
                isProjected = true
            )
        }

        val projectedValue = runningValue.coerceAtLeast(0.0)
        val totalProjectedCost = performance.currentValue + additionalInvested
        val projectedGain = projectedValue - totalProjectedCost
        val projectedGainPercent = if (totalProjectedCost > 0.0) {
            (projectedGain / totalProjectedCost) * 100.0
        } else {
            0.0
        }

        return AssetProjection(
            horizon = horizon,
            projectedValue = projectedValue,
            projectedGain = projectedGain,
            projectedGainPercent = projectedGainPercent,
            annualizedRateUsed = annualRatePercent,
            points = points
        )
    }

    private fun resolveAnnualRatePercent(performance: AssetPerformance): Double {
        val asset = performance.asset
        val fallbackRate = asset.expectedAnnualReturnPercent ?: asset.type.defaultExpectedReturnPercent

        if (asset.type == AssetType.FIXED_DEPOSIT || asset.type == AssetType.BONDS) {
            return fallbackRate
        }

        val cagr = performance.cagrPercent ?: return fallbackRate
        val history = performance.historyPoints
        if (history.size < 3) return fallbackRate

        val spanDays = ChronoUnit.DAYS.between(history.first().date, history.last().date)
        if (spanDays < 14L) return fallbackRate

        val clampedCagr = cagr.coerceIn(-35.0, 50.0)
        return if (spanDays >= 90L) {
            clampedCagr
        } else {
            (clampedCagr * 0.5) + (fallbackRate * 0.5)
        }
    }
}
