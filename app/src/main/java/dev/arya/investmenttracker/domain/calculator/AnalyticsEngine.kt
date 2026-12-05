package dev.arya.investmenttracker.domain.calculator

import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.domain.model.AllocationItem
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPnlSource
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.GoalProjection
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.PeriodComparison
import dev.arya.investmenttracker.domain.model.PortfolioOverviewSummary
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.pow

object AnalyticsEngine {

    private val hundred = BigDecimal(100)

    fun buildPortfolioOverview(
        portfolioId: String,
        investments: List<Investment>,
        categoriesById: Map<String, InvestmentCategory>,
        transactions: List<Transaction>,
        portfolioSnapshots: List<DailyPortfolioSnapshot>,
        investmentSnapshots: List<DailyInvestmentSnapshot>,
        asOfDate: LocalDate = LocalDate.now(),
        fyStartMonth: Int = 4
    ): Pair<PortfolioOverviewSummary, List<InvestmentValuationSummary>> {
        val activeInvestments = investments.filter { !it.isArchived }
        val txByInvestment = transactions.groupBy { it.investmentId }
        val snapByInvestment = investmentSnapshots.groupBy { it.investmentId }

        val investmentSummaries = activeInvestments.mapNotNull { inv ->
            val cat = categoriesById[inv.categoryId] ?: return@mapNotNull null
            InvestmentCalculator.summarizeInvestment(
                investment = inv,
                category = cat,
                transactions = txByInvestment[inv.id].orEmpty(),
                dailySnapshots = snapByInvestment[inv.id].orEmpty(),
                asOfDate = asOfDate
            )
        }

        val totalCurrentValue = investmentSummaries.sumOf { it.currentValuePaise }
        val totalInvested = investmentSummaries.sumOf { it.costBasisPaise }
        val totalUnrealized = investmentSummaries.sumOf { it.unrealizedPnlPaise }
        val totalRealized = investmentSummaries.sumOf { it.realizedPnlPaise }
        val totalIncome = investmentSummaries.sumOf { it.totalIncomePaise }
        val totalCharges = investmentSummaries.sumOf { it.totalChargesPaise }
        val totalNetProfit = totalUnrealized + totalRealized + totalIncome - totalCharges

        val overallReturnPercent: MetricValue<BigDecimal> = if (totalInvested > 0L) {
            MetricValue.Available(
                BigDecimal.valueOf(totalUnrealized)
                    .multiply(hundred)
                    .divide(BigDecimal.valueOf(totalInvested), 2, RoundingMode.HALF_UP)
            )
        } else {
            MetricValue.InsufficientData("No invested capital")
        }

        val timeline = DailyPnlCalculator.resolveDailyTimeline(portfolioSnapshots, investmentSnapshots)
            .filter { !it.date.isAfter(asOfDate) }

        val todayRecord = timeline.lastOrNull { it.date == asOfDate && it.source != DailyPnlSource.NONE }
        val todayPnl: MetricValue<Long> = if (todayRecord != null) {
            MetricValue.Available(todayRecord.netPnlPaise)
        } else {
            MetricValue.InsufficientData("No P&L recorded today")
        }

        val currentMonth = YearMonth.from(asOfDate)
        val monthEntries = timeline.filter { YearMonth.from(it.date) == currentMonth && it.source != DailyPnlSource.NONE }
        val monthlyPnl: MetricValue<Long> = if (monthEntries.isNotEmpty()) {
            MetricValue.Available(monthEntries.sumOf { it.netPnlPaise })
        } else {
            MetricValue.InsufficientData("No daily P&L entries this month")
        }

        val fyStart = DateUtils.financialYearStart(asOfDate, fyStartMonth)
        val fyEntries = timeline.filter { !it.date.isBefore(fyStart) && it.source != DailyPnlSource.NONE }
        val fyPnl: MetricValue<Long> = if (fyEntries.isNotEmpty()) {
            MetricValue.Available(fyEntries.sumOf { it.netPnlPaise })
        } else {
            MetricValue.InsufficientData("No daily P&L entries in current FY")
        }

        // Portfolio-level XIRR across all investments' cash flows + total current value
        val portfolioCashFlows = buildPortfolioCashFlows(activeInvestments, transactions, totalCurrentValue, asOfDate)
        val portfolioXirr = XirrCalculator.calculatePercent(portfolioCashFlows)

        val earliestDate = activeInvestments.minOfOrNull { it.investmentDate }
        val totalHoldingDays = earliestDate?.let { ChronoUnit.DAYS.between(it, asOfDate) } ?: 0L
        val portfolioCagr = InvestmentCalculator.computeCagr(totalInvested, totalCurrentValue, totalHoldingDays)

        val closingSeries = timeline.mapNotNull { day ->
            day.closingValuePaise?.let { ChartPoint(day.date, it) }
        }
        val maxDrawdown = computeMaxDrawdown(closingSeries)

        val allocations = computeAllocations(investmentSummaries, totalCurrentValue, totalNetProfit)

        val profitableCount = investmentSummaries.count { it.netProfitPaise > 0L }
        val lossCount = investmentSummaries.count { it.netProfitPaise < 0L }

        val bestInvestment = investmentSummaries
            .filter { it.absoluteReturnPercent is MetricValue.Available }
            .maxByOrNull { (it.absoluteReturnPercent as MetricValue.Available).value }

        val worstInvestment = investmentSummaries
            .filter { it.absoluteReturnPercent is MetricValue.Available }
            .minByOrNull { (it.absoluteReturnPercent as MetricValue.Available).value }

        val bestDay = timeline.filter { it.source != DailyPnlSource.NONE }.maxByOrNull { it.netPnlPaise }
        val worstDay = timeline.filter { it.source != DailyPnlSource.NONE }.minByOrNull { it.netPnlPaise }

        val summary = PortfolioOverviewSummary(
            portfolioId = portfolioId,
            totalCurrentValuePaise = totalCurrentValue,
            totalInvestedCapitalPaise = totalInvested,
            totalUnrealizedPnlPaise = totalUnrealized,
            totalRealizedPnlPaise = totalRealized,
            totalIncomePaise = totalIncome,
            totalNetProfitPaise = totalNetProfit,
            overallReturnPercent = overallReturnPercent,
            todayPnlPaise = todayPnl,
            todayPnlSource = todayRecord?.source ?: DailyPnlSource.NONE,
            monthlyPnlPaise = monthlyPnl,
            fyPnlPaise = fyPnl,
            xirrPercent = portfolioXirr,
            cagrPercent = portfolioCagr,
            maxDrawdownPercent = maxDrawdown,
            totalInvestmentsCount = investmentSummaries.size,
            profitableCount = profitableCount,
            lossMakingCount = lossCount,
            bestInvestment = bestInvestment,
            worstInvestment = worstInvestment,
            bestDay = bestDay,
            worstDay = worstDay,
            allocations = allocations
        )

        return summary to investmentSummaries
    }

    fun buildHistoricalChartPoints(
        timeline: List<ResolvedDailyPnl>,
        period: ChartPeriod,
        asOfDate: LocalDate = LocalDate.now()
    ): List<ChartPoint> {
        val cutoff = period.days?.let { asOfDate.minusDays(it) }
        val pointsWithClosing = timeline
            .filter { it.closingValuePaise != null && (cutoff == null || !it.date.isBefore(cutoff)) }
            .sortedBy { it.date }

        if (pointsWithClosing.isEmpty()) return emptyList()

        return pointsWithClosing.mapIndexed { idx, entry ->
            val hasGap = idx > 0 && ChronoUnit.DAYS.between(pointsWithClosing[idx - 1].date, entry.date) > 1L
            ChartPoint(
                date = entry.date,
                valuePaise = entry.closingValuePaise!!,
                isMissingGapBefore = hasGap
            )
        }
    }

    fun computeMaxDrawdown(series: List<ChartPoint>): MetricValue<BigDecimal> {
        if (series.size < 2) {
            return MetricValue.InsufficientData("At least 2 historical closing valuations required")
        }
        var peak = series.first().valuePaise
        var maxDrawdownPct = 0.0
        for (point in series) {
            if (point.valuePaise > peak) {
                peak = point.valuePaise
            } else if (peak > 0L) {
                val dd = ((peak - point.valuePaise).toDouble() / peak.toDouble()) * 100.0
                if (dd > maxDrawdownPct) maxDrawdownPct = dd
            }
        }
        return MetricValue.Available(
            BigDecimal.valueOf(-maxDrawdownPct).setScale(2, RoundingMode.HALF_UP)
        )
    }

    fun computePeriodComparisons(
        timeline: List<ResolvedDailyPnl>,
        asOfDate: LocalDate = LocalDate.now(),
        fyStartMonth: Int = 4
    ): List<PeriodComparison> {
        val active = timeline.filter { it.source != DailyPnlSource.NONE }

        val curMonth = YearMonth.from(asOfDate)
        val prevMonth = curMonth.minusMonths(1)
        val curMonthEntries = active.filter { YearMonth.from(it.date) == curMonth }
        val prevMonthEntries = active.filter { YearMonth.from(it.date) == prevMonth }

        val curQStart = DateUtils.quarterStart(asOfDate)
        val prevQStart = curQStart.minusMonths(3)
        val prevQEnd = curQStart.minusDays(1)
        val curQEntries = active.filter { !it.date.isBefore(curQStart) && !it.date.isAfter(asOfDate) }
        val prevQEntries = active.filter { !it.date.isBefore(prevQStart) && !it.date.isAfter(prevQEnd) }

        val curFyStart = DateUtils.financialYearStart(asOfDate, fyStartMonth)
        val prevFyStart = curFyStart.minusYears(1)
        val prevFyEnd = curFyStart.minusDays(1)
        val curFyEntries = active.filter { !it.date.isBefore(curFyStart) && !it.date.isAfter(asOfDate) }
        val prevFyEntries = active.filter { !it.date.isBefore(prevFyStart) && !it.date.isAfter(prevFyEnd) }

        return listOf(
            PeriodComparison(
                title = "Month vs Previous Month",
                currentLabel = DateUtils.formatMonthYear(curMonth),
                previousLabel = DateUtils.formatMonthYear(prevMonth),
                currentValuePaise = curMonthEntries.sumOf { it.netPnlPaise },
                previousValuePaise = prevMonthEntries.sumOf { it.netPnlPaise },
                deltaPaise = curMonthEntries.sumOf { it.netPnlPaise } - prevMonthEntries.sumOf { it.netPnlPaise },
                hasPreviousData = prevMonthEntries.isNotEmpty()
            ),
            PeriodComparison(
                title = "Quarter vs Previous Quarter",
                currentLabel = "Current Quarter",
                previousLabel = "Previous Quarter",
                currentValuePaise = curQEntries.sumOf { it.netPnlPaise },
                previousValuePaise = prevQEntries.sumOf { it.netPnlPaise },
                deltaPaise = curQEntries.sumOf { it.netPnlPaise } - prevQEntries.sumOf { it.netPnlPaise },
                hasPreviousData = prevQEntries.isNotEmpty()
            ),
            PeriodComparison(
                title = "Financial Year vs Previous FY",
                currentLabel = DateUtils.financialYearLabel(asOfDate, fyStartMonth),
                previousLabel = DateUtils.financialYearLabel(prevFyStart, fyStartMonth),
                currentValuePaise = curFyEntries.sumOf { it.netPnlPaise },
                previousValuePaise = prevFyEntries.sumOf { it.netPnlPaise },
                deltaPaise = curFyEntries.sumOf { it.netPnlPaise } - prevFyEntries.sumOf { it.netPnlPaise },
                hasPreviousData = prevFyEntries.isNotEmpty()
            )
        )
    }

    fun projectGoal(goal: FinancialGoal, asOfDate: LocalDate = LocalDate.now()): GoalProjection {
        val progressPercent = if (goal.targetAmountPaise > 0L) {
            BigDecimal.valueOf(goal.currentAmountPaise)
                .multiply(hundred)
                .divide(BigDecimal.valueOf(goal.targetAmountPaise), 1, RoundingMode.HALF_UP)
                .coerceIn(BigDecimal.ZERO, BigDecimal(100))
        } else {
            BigDecimal.ZERO
        }

        val remaining = (goal.targetAmountPaise - goal.currentAmountPaise).coerceAtLeast(0L)
        val monthsRemaining = ChronoUnit.MONTHS.between(
            YearMonth.from(asOfDate),
            YearMonth.from(goal.targetDate)
        ).coerceAtLeast(0L)

        val zeroReturnReq: MetricValue<Long> = when {
            remaining == 0L -> MetricValue.Available(0L)
            monthsRemaining <= 0L -> MetricValue.InsufficientData("Target date is in the current month or past")
            else -> MetricValue.Available((remaining + monthsRemaining - 1) / monthsRemaining)
        }

        val assumedReq: MetricValue<Long> = when {
            remaining == 0L -> MetricValue.Available(0L)
            monthsRemaining <= 0L -> MetricValue.InsufficientData("Target date is in the current month or past")
            else -> {
                val annualRate = goal.expectedAnnualReturnBps.toDouble() / 10_000.0
                val monthlyRate = (1.0 + annualRate).pow(1.0 / 12.0) - 1.0
                if (monthlyRate <= 0.0) {
                    zeroReturnReq
                } else {
                    val futureOfCurrent = goal.currentAmountPaise.toDouble() * (1.0 + monthlyRate).pow(monthsRemaining.toDouble())
                    val gap = (goal.targetAmountPaise.toDouble() - futureOfCurrent).coerceAtLeast(0.0)
                    if (gap == 0.0) {
                        MetricValue.Available(0L)
                    } else {
                        val annuityFactor = (((1.0 + monthlyRate).pow(monthsRemaining.toDouble()) - 1.0) / monthlyRate)
                        val monthlySavings = (gap / annuityFactor).toLong().coerceAtLeast(0L)
                        MetricValue.Available(monthlySavings)
                    }
                }
            }
        }

        val rateText = BigDecimal.valueOf(goal.expectedAnnualReturnBps.toLong())
            .divide(hundred, 2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()

        return GoalProjection(
            goal = goal,
            progressPercent = progressPercent,
            remainingPaise = remaining,
            monthsRemaining = monthsRemaining,
            requiredMonthlySavingsZeroReturnPaise = zeroReturnReq,
            requiredMonthlySavingsAssumedReturnPaise = assumedReq,
            assumptionNote = "Assumes $rateText% p.a. compounding (not guaranteed)."
        )
    }

    private fun computeAllocations(
        summaries: List<InvestmentValuationSummary>,
        totalCurrentValue: Long,
        totalNetProfit: Long
    ): List<AllocationItem> {
        return summaries
            .groupBy { it.category }
            .map { (cat, group) ->
                val groupValue = group.sumOf { it.currentValuePaise }
                val groupBasis = group.sumOf { it.costBasisPaise }
                val groupProfit = group.sumOf { it.netProfitPaise }

                val allocationPct = if (totalCurrentValue > 0L) {
                    BigDecimal.valueOf(groupValue)
                        .multiply(hundred)
                        .divide(BigDecimal.valueOf(totalCurrentValue), 2, RoundingMode.HALF_UP)
                } else {
                    BigDecimal.ZERO
                }

                val contributionPct: MetricValue<BigDecimal> = if (totalNetProfit != 0L) {
                    MetricValue.Available(
                        BigDecimal.valueOf(groupProfit)
                            .multiply(hundred)
                            .divide(BigDecimal.valueOf(kotlin.math.abs(totalNetProfit)), 2, RoundingMode.HALF_UP)
                    )
                } else {
                    MetricValue.InsufficientData("Total portfolio profit is zero")
                }

                AllocationItem(
                    category = cat,
                    currentValuePaise = groupValue,
                    investedBasisPaise = groupBasis,
                    allocationPercent = allocationPct,
                    investmentCount = group.size,
                    profitContributionPercent = contributionPct
                )
            }
            .sortedByDescending { it.currentValuePaise }
    }

    private fun buildPortfolioCashFlows(
        investments: List<Investment>,
        transactions: List<Transaction>,
        totalCurrentValuePaise: Long,
        asOfDate: LocalDate
    ): List<DatedCashFlow> {
        val flows = mutableListOf<DatedCashFlow>()
        investments.forEach { inv ->
            if (inv.initialInvestedPaise > 0L && !inv.investmentDate.isAfter(asOfDate)) {
                flows += DatedCashFlow(inv.investmentDate, -inv.initialInvestedPaise)
            }
        }
        transactions.filter { !it.date.isAfter(asOfDate) }.forEach { tx ->
            when (tx.type) {
                TransactionType.BUY,
                TransactionType.ADDITIONAL_INVESTMENT,
                TransactionType.DEPOSIT -> {
                    val out = tx.amountPaise + tx.chargesPaise
                    if (out > 0L) flows += DatedCashFlow(tx.date, -out)
                }
                TransactionType.SELL,
                TransactionType.WITHDRAWAL,
                TransactionType.DIVIDEND,
                TransactionType.INTEREST -> {
                    val inflow = (tx.amountPaise - tx.chargesPaise).coerceAtLeast(0L)
                    if (inflow > 0L) flows += DatedCashFlow(tx.date, inflow)
                }
                TransactionType.FEES,
                TransactionType.BROKERAGE,
                TransactionType.TAX -> {
                    val out = tx.amountPaise + tx.chargesPaise
                    if (out > 0L) flows += DatedCashFlow(tx.date, -out)
                }
                TransactionType.BONUS,
                TransactionType.STOCK_SPLIT,
                TransactionType.CUSTOM -> Unit
            }
        }
        if (totalCurrentValuePaise > 0L) {
            flows += DatedCashFlow(asOfDate, totalCurrentValuePaise)
        }
        return flows
    }
}
