package dev.arya.investmenttracker.domain.model

enum class TrackingKind {
    QUANTITY_BASED,
    INTEREST_BASED,
    VALUE_BASED
}

enum class CompoundingFrequency(val label: String, val periodsPerYear: Int) {
    MONTHLY("Monthly", 12),
    QUARTERLY("Quarterly", 4),
    HALF_YEARLY("Half-Yearly", 2),
    YEARLY("Yearly", 1),
    SIMPLE("Simple Interest", 0)
}

data class InvestmentCategory(
    val id: String,
    val name: String,
    val code: String,
    val assetClassGroup: String,
    val trackingKind: TrackingKind,
    val colorHex: Long,
    val isSystemDefault: Boolean = true,
    val sortOrder: Int = 0
)

object DefaultCategories {
    val all: List<InvestmentCategory> = listOf(
        InvestmentCategory("cat_indian_stocks", "Indian Stocks", "EQ", "Equity", TrackingKind.QUANTITY_BASED, 0xFF0E6BA8L, true, 1),
        InvestmentCategory("cat_mutual_funds", "Mutual Funds", "MF", "Equity & Hybrid", TrackingKind.QUANTITY_BASED, 0xFF0F6D59L, true, 2),
        InvestmentCategory("cat_etfs", "ETFs", "ETF", "Index & Commodity", TrackingKind.QUANTITY_BASED, 0xFF0284C7L, true, 3),
        InvestmentCategory("cat_gold", "Gold", "GOLD", "Precious Metals", TrackingKind.QUANTITY_BASED, 0xFFD97706L, true, 4),
        InvestmentCategory("cat_sgb", "Sovereign Gold Bonds", "SGB", "Precious Metals", TrackingKind.QUANTITY_BASED, 0xFFB45309L, true, 5),
        InvestmentCategory("cat_fd", "Fixed Deposits", "FD", "Fixed Income", TrackingKind.INTEREST_BASED, 0xFF146C2EL, true, 6),
        InvestmentCategory("cat_rd", "Recurring Deposits", "RD", "Fixed Income", TrackingKind.INTEREST_BASED, 0xFF15803DL, true, 7),
        InvestmentCategory("cat_ppf", "PPF", "PPF", "Retirement & Tax", TrackingKind.INTEREST_BASED, 0xFF0D9488L, true, 8),
        InvestmentCategory("cat_epf", "EPF", "EPF", "Retirement & Tax", TrackingKind.INTEREST_BASED, 0xFF0F766EL, true, 9),
        InvestmentCategory("cat_nps", "NPS", "NPS", "Retirement & Tax", TrackingKind.VALUE_BASED, 0xFF6D28D9L, true, 10),
        InvestmentCategory("cat_bonds", "Bonds", "BOND", "Fixed Income", TrackingKind.INTEREST_BASED, 0xFF4F46E5L, true, 11),
        InvestmentCategory("cat_crypto", "Cryptocurrency", "CRYP", "Digital Assets", TrackingKind.QUANTITY_BASED, 0xFF9333EAL, true, 12),
        InvestmentCategory("cat_real_estate", "Real Estate", "RE", "Real Assets", TrackingKind.VALUE_BASED, 0xFFBE185DL, true, 13),
        InvestmentCategory("cat_cash", "Cash and Savings", "CASH", "Liquidity", TrackingKind.VALUE_BASED, 0xFF4E6073L, true, 14),
        InvestmentCategory("cat_custom", "Custom Investments", "CUST", "Other", TrackingKind.VALUE_BASED, 0xFF64748BL, true, 15)
    )
}
