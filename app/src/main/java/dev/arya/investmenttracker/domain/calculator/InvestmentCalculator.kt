package dev.arya.investmenttracker.domain.calculator

import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

/**
 * Pure financial valuation engine using weighted-average cost basis accounting.
 * Monetary math uses Long minor units (paise) and BigDecimal only.
 */
object InvestmentCalculator {

    private val hundred = BigDecimal(100)
    private val microScale = BigDecimal(1_000_000)

    fun summarizeInvestment(
        investment: Investment,
        category: InvestmentCategory,
        transactions: List<Transaction>,
        dailySnapshots: List<DailyInvestmentSnapshot>,
        asOfDate: LocalDate
    ): InvestmentValuationSummary {
        val sortedTx = transactions
            .filter { !it.date.isAfter(asOfDate) }
            .sortedWith(compareBy<Transaction> { it.date }.thenBy { it.createdAtMillis })

        val sortedSnapshots = dailySnapshots
            .filter { !it.date.isAfter(asOfDate) }
            .sortedBy { it.date }

        var costBasisPaise = investment.initialInvestedPaise
        var totalCapitalAddedPaise = investment.initialInvestedPaise
        var totalWithdrawnPaise = 0L
        var realizedPnlPaise = 0L
        var totalIncomePaise = 0L
        var totalChargesPaise = 0L
        var currentQuantityMicros: Long? = investment.quantityMicros

        val cashFlows = mutableListOf<DatedCashFlow>()
        if (investment.initialInvestedPaise > 0L) {
            cashFlows += DatedCashFlow(investment.investmentDate, -investment.initialInvestedPaise)
        }

        for (tx in sortedTx) {
            when (tx.type) {
                TransactionType.BUY,
                TransactionType.ADDITIONAL_INVESTMENT,
                TransactionType.DEPOSIT -> {
                    val grossOutflow = tx.amountPaise + tx.chargesPaise
                    costBasisPaise += grossOutflow
                    totalCapitalAddedPaise += grossOutflow
                    totalChargesPaise += tx.chargesPaise
                    if (tx.quantityMicros != null && tx.quantityMicros > 0L) {
                        currentQuantityMicros = (currentQuantityMicros ?: 0L) + tx.quantityMicros
                    }
                    if (grossOutflow > 0L) {
                        cashFlows += DatedCashFlow(tx.date, -grossOutflow)
                    }
                }

                TransactionType.SELL -> {
                    val netProceeds = (tx.amountPaise - tx.chargesPaise).coerceAtLeast(0L)
                    totalChargesPaise += tx.chargesPaise
                    totalWithdrawnPaise += netProceeds

                    val soldQty = tx.quantityMicros
                    val openQty = currentQuantityMicros
                    if (soldQty != null && soldQty > 0L && openQty != null && openQty > 0L) {
                        val effectiveSold = soldQty.coerceAtMost(openQty)
                        val costOfSold = BigDecimal.valueOf(costBasisPaise)
                            .multiply(BigDecimal.valueOf(effectiveSold))
                            .divide(BigDecimal.valueOf(openQty), 0, RoundingMode.HALF_UP)
                            .longValueExact()
                        costBasisPaise = (costBasisPaise - costOfSold).coerceAtLeast(0L)
                        realizedPnlPaise += (netProceeds - costOfSold)
                        currentQuantityMicros = (openQty - effectiveSold).coerceAtLeast(0L)
                    } else {
                        // Non-unit partial sale: reduce cost basis up to remaining basis, excess is realized gain
                        val basisReduced = netProceeds.coerceAtMost(costBasisPaise)
                        costBasisPaise -= basisReduced
                        realizedPnlPaise += (netProceeds - basisReduced)
                    }
                    if (netProceeds > 0L) {
                        cashFlows += DatedCashFlow(tx.date, netProceeds)
                    }
                }

                TransactionType.WITHDRAWAL -> {
                    // Withdrawals are capital returns, never losses
                    val netOut = (tx.amountPaise - tx.chargesPaise).coerceAtLeast(0L)
                    totalChargesPaise += tx.chargesPaise
                    totalWithdrawnPaise += netOut
                    costBasisPaise = (costBasisPaise - netOut).coerceAtLeast(0L)
                    if (netOut > 0L) {
                        cashFlows += DatedCashFlow(tx.date, netOut)
                    }
                }

                TransactionType.DIVIDEND,
                TransactionType.INTEREST -> {
                    val netIncome = (tx.amountPaise - tx.chargesPaise).coerceAtLeast(0L)
                    totalChargesPaise += tx.chargesPaise
                    totalIncomePaise += netIncome
                    if (netIncome > 0L) {
                        cashFlows += DatedCashFlow(tx.date, netIncome)
                    }
                }

                TransactionType.BONUS,
                TransactionType.STOCK_SPLIT -> {
                    if (tx.quantityMicros != null && tx.quantityMicros > 0L) {
                        currentQuantityMicros = (currentQuantityMicros ?: 0L) + tx.quantityMicros
                    }
                }

                TransactionType.FEES,
                TransactionType.BROKERAGE,
                TransactionType.TAX -> {
                    val fee = tx.amountPaise + tx.chargesPaise
                    totalChargesPaise += fee
                    if (fee > 0L) {
                        cashFlows += DatedCashFlow(tx.date, -fee)
                    }
                }

                TransactionType.CUSTOM -> {
                    if (tx.amountPaise != 0L) {
                        cashFlows += DatedCashFlow(tx.date, tx.amountPaise)
                    }
                    totalChargesPaise += tx.chargesPaise
                }
            }
        }

        val latestClosingSnapshot = sortedSnapshots.lastOrNull { it.closingValuePaise != null }
        val currentValuePaise = if (
            latestClosingSnapshot != null &&
            !latestClosingSnapshot.date.isBefore(investment.updatedAt)
        ) {
            latestClosingSnapshot.closingValuePaise!!
        } else {
            investment.currentValuePaise
        }

        val unrealizedPnlPaise = currentValuePaise - costBasisPaise
        val netProfitPaise = unrealizedPnlPaise + realizedPnlPaise + totalIncomePaise - totalChargesPaise

        val absoluteReturnPercent: MetricValue<BigDecimal> = if (costBasisPaise > 0L) {
            val pct = BigDecimal.valueOf(unrealizedPnlPaise)
                .multiply(hundred)
                .divide(BigDecimal.valueOf(costBasisPaise), 2, RoundingMode.HALF_UP)
            MetricValue.Available(pct)
        } else if (totalCapitalAddedPaise > 0L) {
            val pct = BigDecimal.valueOf(netProfitPaise)
                .multiply(hundred)
                .divide(BigDecimal.valueOf(totalCapitalAddedPaise), 2, RoundingMode.HALF_UP)
            MetricValue.Available(pct)
        } else {
            MetricValue.InsufficientData("Cost basis is zero")
        }

        val holdingDays = ChronoUnit.DAYS.between(investment.investmentDate, asOfDate).coerceAtLeast(0L)
        val cagrPercent: MetricValue<BigDecimal> = computeCagr(
            initialBasisPaise = costBasisPaise,
            finalValuePaise = currentValuePaise,
            holdingDays = holdingDays
        )

        if (currentValuePaise > 0L) {
            cashFlows += DatedCashFlow(asOfDate, currentValuePaise)
        }
        val xirrPercent = XirrCalculator.calculatePercent(cashFlows)

        val averageCostPerUnitPaise = if (currentQuantityMicros != null && currentQuantityMicros > 0L && costBasisPaise > 0L) {
            BigDecimal.valueOf(costBasisPaise)
                .multiply(microScale)
                .divide(BigDecimal.valueOf(currentQuantityMicros), 0, RoundingMode.HALF_UP)
                .longValueExact()
        } else {
            null
        }

        val todayEntry = sortedSnapshots.lastOrNull { it.date == asOfDate }
        val todayPnlPaise: MetricValue<Long> = if (todayEntry != null) {
            MetricValue.Available(todayEntry.dailyPnlPaise)
        } else {
            MetricValue.InsufficientData("No entry recorded for today")
        }

        return InvestmentValuationSummary(
            investment = investment,
            category = category,
            costBasisPaise = costBasisPaise,
            totalCapitalAddedPaise = totalCapitalAddedPaise,
            totalWithdrawnPaise = totalWithdrawnPaise,
            currentValuePaise = currentValuePaise,
            unrealizedPnlPaise = unrealizedPnlPaise,
            realizedPnlPaise = realizedPnlPaise,
            totalIncomePaise = totalIncomePaise,
            totalChargesPaise = totalChargesPaise,
            netProfitPaise = netProfitPaise,
            absoluteReturnPercent = absoluteReturnPercent,
            cagrPercent = cagrPercent,
            xirrPercent = xirrPercent,
            holdingDays = holdingDays,
            currentQuantityMicros = currentQuantityMicros,
            averageCostPerUnitPaise = averageCostPerUnitPaise,
            todayPnlPaise = todayPnlPaise
        )
    }

    fun computeCagr(
        initialBasisPaise: Long,
        finalValuePaise: Long,
        holdingDays: Long
    ): MetricValue<BigDecimal> {
        if (holdingDays < 30L) {
            return MetricValue.InsufficientData("CAGR requires at least 30 days of holding duration")
        }
        if (initialBasisPaise <= 0L || finalValuePaise <= 0L) {
            return MetricValue.InsufficientData("CAGR requires positive starting and ending values")
        }
        val years = holdingDays.toDouble() / 365.0
        val ratio = finalValuePaise.toDouble() / initialBasisPaise.toDouble()
        val cagr = (ratio.pow(1.0 / years) - 1.0) * 100.0
        if (!cagr.isFinite()) {
            return MetricValue.InsufficientData("Insufficient data for CAGR")
        }
        return MetricValue.Available(BigDecimal.valueOf(cagr).setScale(2, RoundingMode.HALF_UP))
    }
}
