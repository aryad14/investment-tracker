package dev.arya.investmenttracker.domain.model

import java.math.BigDecimal
import java.time.LocalDate

sealed interface MetricValue<out T> {
    data class Available<T>(val value: T) : MetricValue<T>
    data class InsufficientData(val reason: String) : MetricValue<Nothing>
}

enum class ChartPeriod(val label: String, val days: Long?) {
    ONE_WEEK("1W", 7L),
    ONE_MONTH("1M", 30L),
    THREE_MONTHS("3M", 90L),
    SIX_MONTHS("6M", 180L),
    ONE_YEAR("1Y", 365L),
    ALL_TIME("All", null)
}

data class ChartPoint(
    val date: LocalDate,
    val valuePaise: Long,
    val isMissingGapBefore: Boolean = false
)

data class InvestmentValuationSummary(
    val investment: Investment,
    val category: InvestmentCategory,
    val costBasisPaise: Long,
    val totalCapitalAddedPaise: Long,
    val totalWithdrawnPaise: Long,
    val currentValuePaise: Long,
    val unrealizedPnlPaise: Long,
    val realizedPnlPaise: Long,
    val totalIncomePaise: Long,
    val totalChargesPaise: Long,
    val netProfitPaise: Long,
    val absoluteReturnPercent: MetricValue<BigDecimal>,
    val cagrPercent: MetricValue<BigDecimal>,
    val xirrPercent: MetricValue<BigDecimal>,
    val holdingDays: Long,
    val currentQuantityMicros: Long?,
    val averageCostPerUnitPaise: Long?,
    val todayPnlPaise: MetricValue<Long>
)

data class AllocationItem(
    val category: InvestmentCategory,
    val currentValuePaise: Long,
    val investedBasisPaise: Long,
    val allocationPercent: BigDecimal,
    val investmentCount: Int,
    val profitContributionPercent: MetricValue<BigDecimal>
)

data class PortfolioOverviewSummary(
    val portfolioId: String,
    val totalCurrentValuePaise: Long,
    val totalInvestedCapitalPaise: Long,
    val totalUnrealizedPnlPaise: Long,
    val totalRealizedPnlPaise: Long,
    val totalIncomePaise: Long,
    val totalNetProfitPaise: Long,
    val overallReturnPercent: MetricValue<BigDecimal>,
    val todayPnlPaise: MetricValue<Long>,
    val todayPnlSource: DailyPnlSource,
    val monthlyPnlPaise: MetricValue<Long>,
    val fyPnlPaise: MetricValue<Long>,
    val xirrPercent: MetricValue<BigDecimal>,
    val cagrPercent: MetricValue<BigDecimal>,
    val maxDrawdownPercent: MetricValue<BigDecimal>,
    val totalInvestmentsCount: Int,
    val profitableCount: Int,
    val lossMakingCount: Int,
    val bestInvestment: InvestmentValuationSummary?,
    val worstInvestment: InvestmentValuationSummary?,
    val bestDay: ResolvedDailyPnl?,
    val worstDay: ResolvedDailyPnl?,
    val allocations: List<AllocationItem>
)

data class DailyStatsSummary(
    val profitableDays: Int,
    val lossMakingDays: Int,
    val neutralDays: Int,
    val missingDaysInMonth: Int,
    val totalRecordedDays: Int,
    val winRatePercent: MetricValue<BigDecimal>,
    val averageDailyProfitPaise: MetricValue<Long>,
    val averageDailyLossPaise: MetricValue<Long>,
    val bestDay: ResolvedDailyPnl?,
    val worstDay: ResolvedDailyPnl?,
    val longestProfitStreak: Int,
    val longestLossStreak: Int,
    val monthlyCumulativePnlPaise: Long
)

data class PeriodComparison(
    val title: String,
    val currentLabel: String,
    val previousLabel: String,
    val currentValuePaise: Long,
    val previousValuePaise: Long,
    val deltaPaise: Long,
    val hasPreviousData: Boolean
)

data class GoalProjection(
    val goal: FinancialGoal,
    val progressPercent: BigDecimal,
    val remainingPaise: Long,
    val monthsRemaining: Long,
    val requiredMonthlySavingsZeroReturnPaise: MetricValue<Long>,
    val requiredMonthlySavingsAssumedReturnPaise: MetricValue<Long>,
    val assumptionNote: String
)

data class RecentActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val date: LocalDate,
    val amountPaise: Long,
    val isSignedPnl: Boolean,
    val kind: RecentActivityKind,
    val targetInvestmentId: String? = null
)

enum class RecentActivityKind {
    INVESTMENT_ADDED,
    TRANSACTION,
    DAILY_PNL
}
