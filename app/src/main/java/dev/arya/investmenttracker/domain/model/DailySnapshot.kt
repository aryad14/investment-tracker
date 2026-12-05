package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class DailyPortfolioSnapshot(
    val id: String,
    val portfolioId: String,
    val date: LocalDate,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long? = null,
    val isIndependentEntry: Boolean = true,
    val notes: String = "",
    val updatedAtMillis: Long
)

data class DailyInvestmentSnapshot(
    val id: String,
    val portfolioId: String,
    val investmentId: String,
    val date: LocalDate,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long? = null,
    val notes: String = "",
    val updatedAtMillis: Long
)

enum class DailyPnlSource(val label: String) {
    INDEPENDENT_PORTFOLIO("Independently recorded portfolio P&L"),
    AGGREGATED_INVESTMENTS("Calculated from individual investment P&L"),
    NONE("No record")
}

data class ResolvedDailyPnl(
    val date: LocalDate,
    val netPnlPaise: Long,
    val closingValuePaise: Long?,
    val source: DailyPnlSource,
    val portfolioEntry: DailyPortfolioSnapshot?,
    val investmentEntries: List<DailyInvestmentSnapshot>
)
