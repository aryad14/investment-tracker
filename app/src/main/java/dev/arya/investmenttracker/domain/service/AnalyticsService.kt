package dev.arya.investmenttracker.domain.service

import dev.arya.investmenttracker.domain.model.AllocationSlice
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.PeriodDelta
import dev.arya.investmenttracker.domain.model.PortfolioSummary
import dev.arya.investmenttracker.domain.model.TrendDirection
import dev.arya.investmenttracker.domain.model.ValuationLog
import dev.arya.investmenttracker.domain.model.ValuationPoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

class AnalyticsService {

    fun computeAssetPerformance(
        asset: Asset,
        logs: List<ValuationLog>,
        asOfDate: LocalDate = LocalDate.now()
    ): AssetPerformance {
        val sortedLogs = logs.sortedBy { it.date }
        val effectiveInvested = asset.investedAmount + sortedLogs.sumOf { it.investedDelta }
        val latestLog = sortedLogs.lastOrNull()
        val currentValue = latestLog?.value ?: asset.investedAmount
        val lastUpdated = latestLog?.date

        val totalGain = currentValue - effectiveInvested
        val totalGainPercent = if (effectiveInvested > 0.0) {
            (totalGain / effectiveInvested) * 100.0
        } else {
            0.0
        }

        val referenceDate = lastUpdated ?: asOfDate
        val dailyDelta = computeDelta(sortedLogs, currentValue, referenceDate.minusDays(1))
        val weeklyDelta = computeDelta(sortedLogs, currentValue, referenceDate.minusDays(7))
        val monthlyDelta = computeDelta(sortedLogs, currentValue, referenceDate.minusDays(30))

        val startDate = sortedLogs.firstOrNull()?.date ?: asset.createdAt
        val holdingDays = ChronoUnit.DAYS.between(startDate, referenceDate).coerceAtLeast(0L)
        val cagrPercent = if (
            holdingDays >= 7L &&
            effectiveInvested > 0.0 &&
            currentValue > 0.0
        ) {
            val years = holdingDays / 365.0
            ((currentValue / effectiveInvested).pow(1.0 / years) - 1.0) * 100.0
        } else {
            null
        }

        val referencePercent = dailyDelta.changePercent ?: weeklyDelta.changePercent ?: totalGainPercent
        val trendDirection = when {
            referencePercent > 0.05 -> TrendDirection.UP
            referencePercent < -0.05 -> TrendDirection.DOWN
            else -> TrendDirection.FLAT
        }

        val historyPoints = if (sortedLogs.isEmpty()) {
            listOf(ValuationPoint(date = asset.createdAt, value = asset.investedAmount))
        } else {
            sortedLogs.map { ValuationPoint(date = it.date, value = it.value) }
        }

        return AssetPerformance(
            asset = asset,
            currentValue = currentValue,
            effectiveInvestedAmount = effectiveInvested,
            lastUpdated = lastUpdated,
            totalGain = totalGain,
            totalGainPercent = totalGainPercent,
            cagrPercent = cagrPercent,
            dailyDelta = dailyDelta,
            weeklyDelta = weeklyDelta,
            monthlyDelta = monthlyDelta,
            trendDirection = trendDirection,
            historyPoints = historyPoints
        )
    }

    fun computePortfolioSummary(
        assets: List<Asset>,
        valuationsByAsset: Map<String, List<ValuationLog>>,
        asOfDate: LocalDate = LocalDate.now()
    ): PortfolioSummary {
        if (assets.isEmpty()) {
            val emptyDelta = PeriodDelta(0.0, null, null, null)
            return PortfolioSummary(
                totalCurrentValue = 0.0,
                totalInvestedAmount = 0.0,
                totalGain = 0.0,
                totalGainPercent = 0.0,
                dailyDelta = emptyDelta,
                weeklyDelta = emptyDelta,
                monthlyDelta = emptyDelta,
                allocations = emptyList(),
                topPerformer = null,
                worstPerformer = null,
                assetCount = 0
            )
        }

        val performances = assets.map { asset ->
            computeAssetPerformance(asset, valuationsByAsset[asset.id].orEmpty(), asOfDate)
        }

        val totalCurrent = performances.sumOf { it.currentValue }
        val totalInvested = performances.sumOf { it.effectiveInvestedAmount }
        val totalGain = totalCurrent - totalInvested
        val totalGainPercent = if (totalInvested > 0.0) (totalGain / totalInvested) * 100.0 else 0.0

        val dailyDelta = aggregatePortfolioDelta(performances) { it.dailyDelta }
        val weeklyDelta = aggregatePortfolioDelta(performances) { it.weeklyDelta }
        val monthlyDelta = aggregatePortfolioDelta(performances) { it.monthlyDelta }

        val allocations = performances
            .groupBy { it.asset.type }
            .map { (type, group) ->
                val groupValue = group.sumOf { it.currentValue }
                val groupInvested = group.sumOf { it.effectiveInvestedAmount }
                val share = if (totalCurrent > 0.0) (groupValue / totalCurrent) * 100.0 else 0.0
                AllocationSlice(
                    type = type,
                    currentValue = groupValue,
                    investedAmount = groupInvested,
                    sharePercent = share,
                    assetCount = group.size
                )
            }
            .sortedByDescending { it.currentValue }

        val topPerformer = performances.maxByOrNull { it.totalGainPercent }
        val worstPerformer = performances.minByOrNull { it.totalGainPercent }

        return PortfolioSummary(
            totalCurrentValue = totalCurrent,
            totalInvestedAmount = totalInvested,
            totalGain = totalGain,
            totalGainPercent = totalGainPercent,
            dailyDelta = dailyDelta,
            weeklyDelta = weeklyDelta,
            monthlyDelta = monthlyDelta,
            allocations = allocations,
            topPerformer = topPerformer,
            worstPerformer = worstPerformer,
            assetCount = performances.size
        )
    }

    private fun computeDelta(
        sortedLogs: List<ValuationLog>,
        currentValue: Double,
        targetDate: LocalDate
    ): PeriodDelta {
        if (sortedLogs.size < 2) {
            return PeriodDelta(
                changeAmount = 0.0,
                changePercent = null,
                baselineValue = null,
                baselineDate = null
            )
        }
        val latestDate = sortedLogs.last().date
        val baseline = sortedLogs.lastOrNull { !it.date.isAfter(targetDate) && it.date.isBefore(latestDate) }
            ?: sortedLogs.firstOrNull { it.date.isBefore(latestDate) }
            ?: return PeriodDelta(0.0, null, null, null)

        val change = currentValue - baseline.value
        val pct = if (baseline.value > 0.0) (change / baseline.value) * 100.0 else null
        return PeriodDelta(
            changeAmount = change,
            changePercent = pct,
            baselineValue = baseline.value,
            baselineDate = baseline.date
        )
    }

    private fun aggregatePortfolioDelta(
        performances: List<AssetPerformance>,
        selector: (AssetPerformance) -> PeriodDelta
    ): PeriodDelta {
        var baselineSum = 0.0
        var changeSum = 0.0
        var hasBaseline = false
        var earliestDate: LocalDate? = null

        performances.forEach { perf ->
            val delta = selector(perf)
            val baseline = delta.baselineValue
            if (baseline != null) {
                hasBaseline = true
                baselineSum += baseline
                changeSum += delta.changeAmount
                val date = delta.baselineDate
                if (date != null && (earliestDate == null || date.isBefore(earliestDate))) {
                    earliestDate = date
                }
            }
        }

        if (!hasBaseline) {
            return PeriodDelta(0.0, null, null, null)
        }
        val pct = if (baselineSum > 0.0) (changeSum / baselineSum) * 100.0 else null
        return PeriodDelta(
            changeAmount = changeSum,
            changePercent = pct,
            baselineValue = baselineSum,
            baselineDate = earliestDate
        )
    }
}
