package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

enum class ReportType(val label: String, val description: String) {
    PORTFOLIO_SUMMARY("Portfolio Summary", "Overall capital, current value, returns & allocation"),
    INVESTMENT_WISE("Investment-wise Summary", "Cost basis, current value, realized & unrealized P&L"),
    DAILY_PNL("Daily P&L Report", "Daily profit/loss ledger with source attribution"),
    MONTHLY_PERFORMANCE("Monthly Performance", "Month-by-month cumulative P&L breakdown"),
    YEARLY_PERFORMANCE("Yearly Performance", "Financial-year summary and returns"),
    TRANSACTION_HISTORY("Transaction History", "Complete ledger of buys, sells, income & charges"),
    ASSET_ALLOCATION("Asset Allocation", "Category-wise value, weight & profit contribution"),
    PNL_STATEMENT("Profit & Loss Statement", "Realized, unrealized, dividend/interest & charges")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PDF("PDF Document", "pdf", "application/pdf"),
    CSV("Standard CSV", "csv", "text/csv"),
    EXCEL_CSV("Excel CSV (UTF-8 BOM)", "csv", "text/csv")
}

data class ReportRequest(
    val portfolioId: String,
    val portfolioName: String,
    val reportType: ReportType,
    val format: ExportFormat,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val financialYearStartMonth: Int = 4
)
