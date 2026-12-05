package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

enum class ReportPeriod(val label: String, val days: Long) {
    DAILY("Daily", 1L),
    WEEKLY("Weekly", 7L),
    MONTHLY("Monthly", 30L)
}

data class AssetPeriodReportItem(
    val asset: Asset,
    val startValue: Double,
    val endValue: Double,
    val periodChange: Double,
    val periodChangePercent: Double?,
    val totalGain: Double,
    val totalGainPercent: Double,
    val logsInPeriod: Int
)

data class PeriodReport(
    val period: ReportPeriod,
    val asOfDate: LocalDate,
    val periodStartDate: LocalDate,
    val totalStartValue: Double,
    val totalEndValue: Double,
    val netChange: Double,
    val netChangePercent: Double?,
    val bestPerformer: AssetPeriodReportItem?,
    val worstPerformer: AssetPeriodReportItem?,
    val items: List<AssetPeriodReportItem>,
    val typeBreakdown: List<AllocationSlice>
)
