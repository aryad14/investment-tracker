package dev.arya.investmenttracker.domain.calculator

import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPnlSource
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.DailyStatsSummary
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Reconciles portfolio-level and investment-level daily P&L records without double-counting.
 * Precedence rule:
 * 1. Independently recorded DailyPortfolioSnapshot for a date takes precedence as authoritative portfolio P&L.
 * 2. Otherwise, DailyInvestmentSnapshots for that date are summed.
 */
object DailyPnlCalculator {

    private val hundred = BigDecimal(100)

    /**
     * Standard cash-flow adjusted daily P&L formula:
     * Daily P&L = Closing Value - Previous Closing Value - External Net Cash Flow
     */
    fun computeDailyPnlFromValuations(
        closingValuePaise: Long,
        previousClosingValuePaise: Long,
        externalNetCashFlowPaise: Long = 0L
    ): Long {
        return closingValuePaise - previousClosingValuePaise - externalNetCashFlowPaise
    }

    fun resolveDailyTimeline(
        portfolioSnapshots: List<DailyPortfolioSnapshot>,
        investmentSnapshots: List<DailyInvestmentSnapshot>
    ): List<ResolvedDailyPnl> {
        val portfolioByDate = portfolioSnapshots.associateBy { it.date }
        val investmentsByDate = investmentSnapshots.groupBy { it.date }
        val allDates = (portfolioByDate.keys + investmentsByDate.keys).distinct().sorted()

        return allDates.map { date ->
            val pEntry = portfolioByDate[date]
            val iEntries = investmentsByDate[date].orEmpty()

            when {
                pEntry != null && pEntry.isIndependentEntry -> {
                    ResolvedDailyPnl(
                        date = date,
                        netPnlPaise = pEntry.dailyPnlPaise,
                        closingValuePaise = pEntry.closingValuePaise,
                        source = DailyPnlSource.INDEPENDENT_PORTFOLIO,
                        portfolioEntry = pEntry,
                        investmentEntries = iEntries
                    )
                }
                iEntries.isNotEmpty() -> {
                    val sumPnl = iEntries.sumOf { it.dailyPnlPaise }
                    val allHaveClosing = iEntries.all { it.closingValuePaise != null }
                    val sumClosing = if (allHaveClosing) {
                        iEntries.sumOf { it.closingValuePaise ?: 0L }
                    } else {
                        pEntry?.closingValuePaise
                    }
                    ResolvedDailyPnl(
                        date = date,
                        netPnlPaise = sumPnl,
                        closingValuePaise = sumClosing,
                        source = DailyPnlSource.AGGREGATED_INVESTMENTS,
                        portfolioEntry = pEntry,
                        investmentEntries = iEntries
                    )
                }
                else -> {
                    ResolvedDailyPnl(
                        date = date,
                        netPnlPaise = 0L,
                        closingValuePaise = null,
                        source = DailyPnlSource.NONE,
                        portfolioEntry = null,
                        investmentEntries = emptyList()
                    )
                }
            }
        }
    }

    fun computeStatsForMonth(
        month: YearMonth,
        timeline: List<ResolvedDailyPnl>,
        today: LocalDate = LocalDate.now()
    ): DailyStatsSummary {
        val monthEntries = timeline.filter {
            YearMonth.from(it.date) == month && it.source != DailyPnlSource.NONE
        }.sortedBy { it.date }

        val daysInMonthUpToToday = when {
            month.isAfter(YearMonth.from(today)) -> 0
            month == YearMonth.from(today) -> today.dayOfMonth
            else -> month.lengthOfMonth()
        }

        val missingDays = (daysInMonthUpToToday - monthEntries.size).coerceAtLeast(0)
        return computeStats(monthEntries, missingDays)
    }

    fun computeStats(
        recordedDays: List<ResolvedDailyPnl>,
        missingDays: Int = 0
    ): DailyStatsSummary {
        val active = recordedDays
            .filter { it.source != DailyPnlSource.NONE }
            .sortedBy { it.date }

        val profitDays = active.filter { it.netPnlPaise > 0L }
        val lossDays = active.filter { it.netPnlPaise < 0L }
        val neutralDays = active.count { it.netPnlPaise == 0L }

        val decisiveCount = profitDays.size + lossDays.size
        val winRate: MetricValue<BigDecimal> = if (active.isNotEmpty()) {
            val pct = BigDecimal.valueOf(profitDays.size.toLong())
                .multiply(hundred)
                .divide(BigDecimal.valueOf(active.size.toLong()), 1, RoundingMode.HALF_UP)
            MetricValue.Available(pct)
        } else {
            MetricValue.InsufficientData("No daily P&L records available")
        }

        val avgProfit: MetricValue<Long> = if (profitDays.isNotEmpty()) {
            MetricValue.Available(profitDays.sumOf { it.netPnlPaise } / profitDays.size)
        } else {
            MetricValue.InsufficientData("No profitable days recorded")
        }

        val avgLoss: MetricValue<Long> = if (lossDays.isNotEmpty()) {
            MetricValue.Available(lossDays.sumOf { it.netPnlPaise } / lossDays.size)
        } else {
            MetricValue.InsufficientData("No loss-making days recorded")
        }

        var longestWinStreak = 0
        var longestLossStreak = 0
        var curWin = 0
        var curLoss = 0

        for (day in active) {
            when {
                day.netPnlPaise > 0L -> {
                    curWin++
                    curLoss = 0
                    if (curWin > longestWinStreak) longestWinStreak = curWin
                }
                day.netPnlPaise < 0L -> {
                    curLoss++
                    curWin = 0
                    if (curLoss > longestLossStreak) longestLossStreak = curLoss
                }
                else -> {
                    curWin = 0
                    curLoss = 0
                }
            }
        }

        val bestDay = active.maxByOrNull { it.netPnlPaise }
        val worstDay = active.minByOrNull { it.netPnlPaise }
        val cumulative = active.sumOf { it.netPnlPaise }

        return DailyStatsSummary(
            profitableDays = profitDays.size,
            lossMakingDays = lossDays.size,
            neutralDays = neutralDays,
            missingDaysInMonth = missingDays,
            totalRecordedDays = active.size,
            winRatePercent = winRate,
            averageDailyProfitPaise = avgProfit,
            averageDailyLossPaise = avgLoss,
            bestDay = bestDay,
            worstDay = worstDay,
            longestProfitStreak = longestWinStreak,
            longestLossStreak = longestLossStreak,
            monthlyCumulativePnlPaise = cumulative
        )
    }
}
