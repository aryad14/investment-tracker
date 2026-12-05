package dev.arya.investmenttracker.data.report

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.ExportFormat
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.ReportRequest
import dev.arya.investmenttracker.domain.model.ReportType
import dev.arya.investmenttracker.domain.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun generateReportFile(
        request: ReportRequest,
        investments: List<Investment>,
        categoriesById: Map<String, InvestmentCategory>,
        transactions: List<Transaction>,
        portfolioSnapshots: List<DailyPortfolioSnapshot>,
        investmentSnapshots: List<DailyInvestmentSnapshot>
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = request.reportType.name.lowercase()
        val fileName = "personal_wealth_${safeName}_${request.endDate}.${request.format.extension}"
        val outFile = File(exportDir, fileName)

        val table = buildReportContent(
            request = request,
            investments = investments,
            categoriesById = categoriesById,
            transactions = transactions,
            portfolioSnapshots = portfolioSnapshots,
            investmentSnapshots = investmentSnapshots
        )

        when (request.format) {
            ExportFormat.CSV -> writeCsv(outFile, table, includeBom = false)
            ExportFormat.EXCEL_CSV -> writeCsv(outFile, table, includeBom = true)
            ExportFormat.PDF -> writePdf(outFile, table)
        }
        outFile
    }

    private data class ReportTable(
        val title: String,
        val metadataLines: List<String>,
        val headers: List<String>,
        val rows: List<List<String>>,
        val footnotes: List<String>
    )

    private fun buildReportContent(
        request: ReportRequest,
        investments: List<Investment>,
        categoriesById: Map<String, InvestmentCategory>,
        transactions: List<Transaction>,
        portfolioSnapshots: List<DailyPortfolioSnapshot>,
        investmentSnapshots: List<DailyInvestmentSnapshot>
    ): ReportTable {
        val (overview, invSummaries) = AnalyticsEngine.buildPortfolioOverview(
            portfolioId = request.portfolioId,
            investments = investments,
            categoriesById = categoriesById,
            transactions = transactions,
            portfolioSnapshots = portfolioSnapshots,
            investmentSnapshots = investmentSnapshots,
            asOfDate = request.endDate,
            fyStartMonth = request.financialYearStartMonth
        )
        val timeline = DailyPnlCalculator.resolveDailyTimeline(portfolioSnapshots, investmentSnapshots)
            .filter { !it.date.isBefore(request.startDate) && !it.date.isAfter(request.endDate) }

        val metadata = listOf(
            "Portfolio: ${request.portfolioName}",
            "Reporting Period: ${DateUtils.formatFull(request.startDate)} to ${DateUtils.formatFull(request.endDate)}",
            "Generated On: ${DateUtils.formatFull(LocalDate.now())} | Currency: INR (₹)",
            "Methodology: Weighted-average cost basis; Daily P&L prevents double-counting independent vs investment entries."
        )
        val footnotes = listOf(
            "Data-Entry Limitation: All valuations, transactions, and daily P&L figures are manually entered by the user.",
            "Missing-Data Disclosure: Intervals without recorded snapshots are marked Insufficient data rather than interpolated."
        )

        return when (request.reportType) {
            ReportType.PORTFOLIO_SUMMARY -> ReportTable(
                title = "Portfolio Summary Report",
                metadataLines = metadata,
                headers = listOf("Metric", "Value"),
                rows = listOf(
                    listOf("Total Current Value", CurrencyFormatter.formatPaise(overview.totalCurrentValuePaise)),
                    listOf("Total Cost Basis (Invested)", CurrencyFormatter.formatPaise(overview.totalInvestedCapitalPaise)),
                    listOf("Unrealized P&L", CurrencyFormatter.formatSignedPaise(overview.totalUnrealizedPnlPaise)),
                    listOf("Realized P&L", CurrencyFormatter.formatSignedPaise(overview.totalRealizedPnlPaise)),
                    listOf("Dividends & Interest", CurrencyFormatter.formatPaise(overview.totalIncomePaise)),
                    listOf("Net Profit", CurrencyFormatter.formatSignedPaise(overview.totalNetProfitPaise)),
                    listOf("Overall Return %", formatMetricPct(overview.overallReturnPercent)),
                    listOf("Portfolio XIRR", formatMetricPct(overview.xirrPercent)),
                    listOf("Portfolio CAGR", formatMetricPct(overview.cagrPercent)),
                    listOf("Active Investments", "${overview.totalInvestmentsCount}")
                ),
                footnotes = footnotes
            )

            ReportType.INVESTMENT_WISE -> ReportTable(
                title = "Investment-wise Summary Report",
                metadataLines = metadata,
                headers = listOf("Investment", "Category", "Cost Basis", "Current Value", "Unrealized P&L", "Return %"),
                rows = invSummaries.map {
                    listOf(
                        it.investment.name,
                        it.category.name,
                        CurrencyFormatter.formatPaise(it.costBasisPaise),
                        CurrencyFormatter.formatPaise(it.currentValuePaise),
                        CurrencyFormatter.formatSignedPaise(it.unrealizedPnlPaise),
                        formatMetricPct(it.absoluteReturnPercent)
                    )
                },
                footnotes = footnotes
            )

            ReportType.DAILY_PNL -> ReportTable(
                title = "Daily P&L Report",
                metadataLines = metadata,
                headers = listOf("Date", "Daily P&L", "Closing Value", "Source Attribution"),
                rows = timeline.sortedByDescending { it.date }.map {
                    listOf(
                        DateUtils.formatFull(it.date),
                        CurrencyFormatter.formatSignedPaise(it.netPnlPaise),
                        it.closingValuePaise?.let { v -> CurrencyFormatter.formatPaise(v) } ?: "Not recorded",
                        it.source.label
                    )
                },
                footnotes = footnotes
            )

            ReportType.MONTHLY_PERFORMANCE -> {
                val byMonth = timeline.groupBy { YearMonth.from(it.date) }.toSortedMap()
                ReportTable(
                    title = "Monthly Performance Report",
                    metadataLines = metadata,
                    headers = listOf("Month", "Recorded Days", "Net P&L", "Profitable Days", "Loss Days"),
                    rows = byMonth.entries.map { (ym, entries) ->
                        listOf(
                            DateUtils.formatMonthYear(ym),
                            "${entries.size}",
                            CurrencyFormatter.formatSignedPaise(entries.sumOf { it.netPnlPaise }),
                            "${entries.count { it.netPnlPaise > 0L }}",
                            "${entries.count { it.netPnlPaise < 0L }}"
                        )
                    },
                    footnotes = footnotes
                )
            }

            ReportType.YEARLY_PERFORMANCE -> {
                val byFy = timeline.groupBy {
                    DateUtils.financialYearLabel(it.date, request.financialYearStartMonth)
                }
                ReportTable(
                    title = "Yearly Financial Performance Report",
                    metadataLines = metadata,
                    headers = listOf("Financial Year", "Recorded Days", "Cumulative P&L", "Best Day"),
                    rows = byFy.entries.map { (fy, entries) ->
                        val best = entries.maxByOrNull { it.netPnlPaise }
                        listOf(
                            fy,
                            "${entries.size}",
                            CurrencyFormatter.formatSignedPaise(entries.sumOf { it.netPnlPaise }),
                            best?.let { "${DateUtils.formatShort(it.date)} (${CurrencyFormatter.formatSignedPaise(it.netPnlPaise)})" }
                                ?: "Insufficient data"
                        )
                    },
                    footnotes = footnotes
                )
            }

            ReportType.TRANSACTION_HISTORY -> {
                val invNames = investments.associate { it.id to it.name }
                val filteredTx = transactions.filter {
                    !it.date.isBefore(request.startDate) && !it.date.isAfter(request.endDate)
                }.sortedByDescending { it.date }
                ReportTable(
                    title = "Transaction Ledger Report",
                    metadataLines = metadata,
                    headers = listOf("Date", "Investment", "Type", "Quantity", "Amount", "Charges"),
                    rows = filteredTx.map { tx ->
                        listOf(
                            DateUtils.formatFull(tx.date),
                            invNames[tx.investmentId] ?: "Unknown",
                            tx.type.label,
                            tx.quantityMicros?.let { CurrencyFormatter.microsToString(it) } ?: "—",
                            CurrencyFormatter.formatPaise(tx.amountPaise),
                            CurrencyFormatter.formatPaise(tx.chargesPaise)
                        )
                    },
                    footnotes = footnotes
                )
            }

            ReportType.ASSET_ALLOCATION -> ReportTable(
                title = "Asset Allocation Report",
                metadataLines = metadata,
                headers = listOf("Category", "Holdings", "Cost Basis", "Current Value", "Weight %"),
                rows = overview.allocations.map {
                    listOf(
                        it.category.name,
                        "${it.investmentCount}",
                        CurrencyFormatter.formatPaise(it.investedBasisPaise),
                        CurrencyFormatter.formatPaise(it.currentValuePaise),
                        "${it.allocationPercent.toPlainString()}%"
                    )
                },
                footnotes = footnotes
            )

            ReportType.PNL_STATEMENT -> ReportTable(
                title = "Profit & Loss Statement",
                metadataLines = metadata,
                headers = listOf("Investment", "Unrealized P&L", "Realized P&L", "Income (Div/Int)", "Charges", "Net P&L"),
                rows = invSummaries.map {
                    listOf(
                        it.investment.name,
                        CurrencyFormatter.formatSignedPaise(it.unrealizedPnlPaise),
                        CurrencyFormatter.formatSignedPaise(it.realizedPnlPaise),
                        CurrencyFormatter.formatPaise(it.totalIncomePaise),
                        CurrencyFormatter.formatPaise(it.totalChargesPaise),
                        CurrencyFormatter.formatSignedPaise(it.netProfitPaise)
                    )
                },
                footnotes = footnotes
            )
        }
    }

    private fun formatMetricPct(metric: MetricValue<java.math.BigDecimal>): String {
        return when (metric) {
            is MetricValue.Available -> CurrencyFormatter.formatPercent(metric.value)
            is MetricValue.InsufficientData -> "Insufficient data"
        }
    }

    private fun writeCsv(file: File, table: ReportTable, includeBom: Boolean) {
        FileOutputStream(file).use { fos ->
            if (includeBom) {
                fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            }
            val sb = StringBuilder()
            sb.appendLine(csvCell(table.title))
            table.metadataLines.forEach { sb.appendLine(csvCell(it)) }
            sb.appendLine()
            sb.appendLine(table.headers.joinToString(",") { csvCell(it) })
            table.rows.forEach { row ->
                sb.appendLine(row.joinToString(",") { csvCell(it) })
            }
            sb.appendLine()
            table.footnotes.forEach { sb.appendLine(csvCell(it)) }
            fos.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun writePdf(file: File, table: ReportTable) {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 width in points
        val pageHeight = 842 // A4 height in points
        val margin = 36f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0E6BA8")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 9.5f
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin + 16f

        canvas.drawText("Personal Wealth — ${table.title}", margin, y, titlePaint)
        y += 20f
        table.metadataLines.forEach { line ->
            canvas.drawText(line, margin, y, metaPaint)
            y += 14f
        }
        y += 8f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 18f

        val colCount = table.headers.size.coerceAtLeast(1)
        val colWidth = (pageWidth - margin * 2) / colCount

        fun drawRow(cells: List<String>, paint: Paint, yPos: Float) {
            cells.forEachIndexed { idx, cell ->
                val x = margin + idx * colWidth
                val maxChars = ((colWidth / 5.2f).toInt()).coerceAtLeast(8)
                val text = if (cell.length > maxChars) cell.take(maxChars - 1) + "…" else cell
                canvas.drawText(text, x, yPos, paint)
            }
        }

        drawRow(table.headers, headerPaint, y)
        y += 8f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 16f

        if (table.rows.isEmpty()) {
            canvas.drawText("No records found for the selected reporting period.", margin, y, metaPaint)
            y += 18f
        } else {
            table.rows.forEach { row ->
                if (y > pageHeight - 80f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = margin + 16f
                    drawRow(table.headers, headerPaint, y)
                    y += 18f
                }
                drawRow(row, bodyPaint, y)
                y += 16f
            }
        }

        y += 12f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f
        table.footnotes.forEach { note ->
            canvas.drawText(note, margin, y, metaPaint)
            y += 13f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }
}
