package dev.arya.investmenttracker.domain.service

import dev.arya.investmenttracker.domain.model.AllocationSlice
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetPeriodReportItem
import dev.arya.investmenttracker.domain.model.PeriodReport
import dev.arya.investmenttracker.domain.model.ReportPeriod
import dev.arya.investmenttracker.domain.model.ValuationLog
import java.time.LocalDate

class ReportService {

    fun generatePeriodReport(
        period: ReportPeriod,
        assets: List<Asset>,
        valuationsByAsset: Map<String, List<ValuationLog>>,
        asOfDate: LocalDate = LocalDate.now()
    ): PeriodReport {
        val periodStartDate = asOfDate.minusDays(period.days)

        val items = assets.map { asset ->
            val logs = valuationsByAsset[asset.id].orEmpty().sortedBy { it.date }
            val effectiveInvested = asset.investedAmount + logs.sumOf { it.investedDelta }
            val endValue = logs.lastOrNull()?.value ?: asset.investedAmount

            val startLog = logs.lastOrNull { !it.date.isAfter(periodStartDate) }
                ?: logs.firstOrNull { !it.date.isBefore(periodStartDate) && it.date.isBefore(logs.lastOrNull()?.date ?: asOfDate) }
            val startValue = startLog?.value ?: asset.investedAmount

            val periodChange = endValue - startValue
            val periodChangePercent = if (startValue > 0.0) {
                (periodChange / startValue) * 100.0
            } else {
                null
            }

            val totalGain = endValue - effectiveInvested
            val totalGainPercent = if (effectiveInvested > 0.0) {
                (totalGain / effectiveInvested) * 100.0
            } else {
                0.0
            }

            val logsInPeriod = logs.count {
                !it.date.isBefore(periodStartDate) && !it.date.isAfter(asOfDate)
            }

            AssetPeriodReportItem(
                asset = asset,
                startValue = startValue,
                endValue = endValue,
                periodChange = periodChange,
                periodChangePercent = periodChangePercent,
                totalGain = totalGain,
                totalGainPercent = totalGainPercent,
                logsInPeriod = logsInPeriod
            )
        }.sortedByDescending { it.periodChangePercent ?: Double.NEGATIVE_INFINITY }

        val totalStart = items.sumOf { it.startValue }
        val totalEnd = items.sumOf { it.endValue }
        val netChange = totalEnd - totalStart
        val netChangePercent = if (totalStart > 0.0) (netChange / totalStart) * 100.0 else null

        val typeBreakdown = items
            .groupBy { it.asset.type }
            .map { (type, group) ->
                val valueSum = group.sumOf { it.endValue }
                val investedSum = group.sumOf { it.asset.investedAmount }
                val share = if (totalEnd > 0.0) (valueSum / totalEnd) * 100.0 else 0.0
                AllocationSlice(
                    type = type,
                    currentValue = valueSum,
                    investedAmount = investedSum,
                    sharePercent = share,
                    assetCount = group.size
                )
            }
            .sortedByDescending { it.currentValue }

        return PeriodReport(
            period = period,
            asOfDate = asOfDate,
            periodStartDate = periodStartDate,
            totalStartValue = totalStart,
            totalEndValue = totalEnd,
            netChange = netChange,
            netChangePercent = netChangePercent,
            bestPerformer = items.maxByOrNull { it.periodChangePercent ?: Double.NEGATIVE_INFINITY },
            worstPerformer = items.minByOrNull { it.periodChangePercent ?: Double.POSITIVE_INFINITY },
            items = items,
            typeBreakdown = typeBreakdown
        )
    }

    fun formatReportAsText(
        report: PeriodReport,
        formatCurrency: (Double) -> String
    ): String {
        return buildString {
            appendLine("${report.period.label} Investment Report (${report.periodStartDate} to ${report.asOfDate})")
            appendLine("Portfolio Value: ${formatCurrency(report.totalEndValue)}")
            val pctStr = report.netChangePercent?.let { String.format("%+.2f%%", it) } ?: "N/A"
            appendLine("${report.period.label} Change: ${formatCurrency(report.netChange)} ($pctStr)")
            appendLine()
            appendLine("Asset Breakdown:")
            report.items.forEach { item ->
                val itemPct = item.periodChangePercent?.let { String.format("%+.2f%%", it) } ?: "N/A"
                appendLine("- ${item.asset.name} (${item.asset.type.displayName}): ${formatCurrency(item.endValue)} | ${formatCurrency(item.periodChange)} ($itemPct)")
            }
        }
    }
}
