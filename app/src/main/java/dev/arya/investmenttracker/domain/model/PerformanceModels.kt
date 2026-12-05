package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

enum class TrendDirection {
    UP,
    DOWN,
    FLAT
}

data class PeriodDelta(
    val changeAmount: Double,
    val changePercent: Double?,
    val baselineValue: Double?,
    val baselineDate: LocalDate?
)

data class ValuationPoint(
    val date: LocalDate,
    val value: Double,
    val isProjected: Boolean = false
)

data class AssetPerformance(
    val asset: Asset,
    val currentValue: Double,
    val effectiveInvestedAmount: Double,
    val lastUpdated: LocalDate?,
    val totalGain: Double,
    val totalGainPercent: Double,
    val cagrPercent: Double?,
    val dailyDelta: PeriodDelta,
    val weeklyDelta: PeriodDelta,
    val monthlyDelta: PeriodDelta,
    val trendDirection: TrendDirection,
    val historyPoints: List<ValuationPoint>
)

enum class ProjectionHorizon(val label: String, val months: Int) {
    THREE_MONTHS("3M", 3),
    SIX_MONTHS("6M", 6),
    ONE_YEAR("1Y", 12),
    THREE_YEARS("3Y", 36),
    FIVE_YEARS("5Y", 60)
}

data class AssetProjection(
    val horizon: ProjectionHorizon,
    val projectedValue: Double,
    val projectedGain: Double,
    val projectedGainPercent: Double,
    val annualizedRateUsed: Double,
    val points: List<ValuationPoint>
)

data class AllocationSlice(
    val type: AssetType,
    val currentValue: Double,
    val investedAmount: Double,
    val sharePercent: Double,
    val assetCount: Int
)

data class PortfolioSummary(
    val totalCurrentValue: Double,
    val totalInvestedAmount: Double,
    val totalGain: Double,
    val totalGainPercent: Double,
    val dailyDelta: PeriodDelta,
    val weeklyDelta: PeriodDelta,
    val monthlyDelta: PeriodDelta,
    val allocations: List<AllocationSlice>,
    val topPerformer: AssetPerformance?,
    val worstPerformer: AssetPerformance?,
    val assetCount: Int
)
