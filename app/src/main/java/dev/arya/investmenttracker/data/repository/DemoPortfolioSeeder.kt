package dev.arya.investmenttracker.data.repository

import dev.arya.investmenttracker.domain.model.CompoundingFrequency
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import java.time.LocalDate

data class DemoBundle(
    val portfolio: Portfolio,
    val investments: List<Investment>,
    val transactions: List<Transaction>,
    val portfolioSnapshots: List<DailyPortfolioSnapshot>,
    val investmentSnapshots: List<DailyInvestmentSnapshot>,
    val goals: List<FinancialGoal>
)

object DemoPortfolioSeeder {

    fun createDemoBundle(portfolioId: String, refDate: LocalDate): DemoBundle {
        val portfolio = Portfolio(
            id = portfolioId,
            name = "Demo Portfolio (Sample)",
            description = "Explicitly labelled sample data to explore analytics",
            colorHex = 0xFF0F6D59L,
            isArchived = false,
            isDemoData = true,
            createdAt = refDate.minusDays(180),
            sortOrder = 99
        )

        val stockId = "${portfolioId}_stock_1"
        val mfId = "${portfolioId}_mf_1"
        val sgbId = "${portfolioId}_sgb_1"
        val fdId = "${portfolioId}_fd_1"
        val ppfId = "${portfolioId}_ppf_1"

        val investments = listOf(
            Investment(
                id = stockId,
                portfolioId = portfolioId,
                categoryId = "cat_indian_stocks",
                name = "TCS & Bluechip Equity (Demo)",
                symbol = "TCS",
                investmentDate = refDate.minusDays(150),
                initialInvestedPaise = 120_000_00L,
                currentValuePaise = 142_800_00L,
                quantityMicros = 35_000_000L,
                purchasePricePaise = 3_428_57L,
                currentUnitPricePaise = 4_080_00L,
                tags = listOf("Demo", "Core"),
                notes = "Sample equity holding",
                isDemoData = true,
                createdAt = refDate.minusDays(150),
                updatedAt = refDate
            ),
            Investment(
                id = mfId,
                portfolioId = portfolioId,
                categoryId = "cat_mutual_funds",
                name = "Nifty 50 Direct Index Fund (Demo)",
                symbol = "NIFTY50",
                investmentDate = refDate.minusDays(180),
                initialInvestedPaise = 180_000_00L,
                currentValuePaise = 204_500_00L,
                quantityMicros = 910_500_000L,
                purchasePricePaise = 197_69L,
                currentUnitPricePaise = 224_60L,
                tags = listOf("Demo", "Index"),
                notes = "Sample index fund",
                isDemoData = true,
                createdAt = refDate.minusDays(180),
                updatedAt = refDate
            ),
            Investment(
                id = sgbId,
                portfolioId = portfolioId,
                categoryId = "cat_sgb",
                name = "Sovereign Gold Bond 2029 (Demo)",
                symbol = "SGB29",
                investmentDate = refDate.minusDays(120),
                initialInvestedPaise = 65_000_00L,
                currentValuePaise = 72_400_00L,
                quantityMicros = 10_000_000L,
                purchasePricePaise = 6_500_00L,
                currentUnitPricePaise = 7_240_00L,
                tags = listOf("Demo", "Hedge"),
                notes = "Sample SGB holding",
                isDemoData = true,
                createdAt = refDate.minusDays(120),
                updatedAt = refDate
            ),
            Investment(
                id = fdId,
                portfolioId = portfolioId,
                categoryId = "cat_fd",
                name = "SBI Term Deposit (Demo)",
                symbol = "FD-SBI",
                investmentDate = refDate.minusDays(160),
                initialInvestedPaise = 150_000_00L,
                currentValuePaise = 154_800_00L,
                principalPaise = 150_000_00L,
                interestRateBps = 725,
                maturityDate = refDate.plusDays(205),
                compoundingFrequency = CompoundingFrequency.QUARTERLY,
                tags = listOf("Demo", "Debt"),
                notes = "Sample fixed deposit",
                isDemoData = true,
                createdAt = refDate.minusDays(160),
                updatedAt = refDate
            ),
            Investment(
                id = ppfId,
                portfolioId = portfolioId,
                categoryId = "cat_ppf",
                name = "Public Provident Fund (Demo)",
                symbol = "PPF",
                investmentDate = refDate.minusDays(175),
                initialInvestedPaise = 75_000_00L,
                currentValuePaise = 77_650_00L,
                principalPaise = 75_000_00L,
                interestRateBps = 710,
                maturityDate = refDate.plusYears(14),
                compoundingFrequency = CompoundingFrequency.YEARLY,
                tags = listOf("Demo", "Tax-Free"),
                notes = "Sample PPF account",
                isDemoData = true,
                createdAt = refDate.minusDays(175),
                updatedAt = refDate
            )
        )

        val nowMs = System.currentTimeMillis()
        val transactions = listOf(
            Transaction(
                id = "${portfolioId}_tx_1",
                portfolioId = portfolioId,
                investmentId = stockId,
                type = TransactionType.ADDITIONAL_INVESTMENT,
                date = refDate.minusDays(60),
                quantityMicros = 5_000_000L,
                pricePaise = 3_600_00L,
                amountPaise = 18_000_00L,
                chargesPaise = 45_00L,
                notes = "Added on dip (Demo)",
                createdAtMillis = nowMs - 60_000L
            ),
            Transaction(
                id = "${portfolioId}_tx_2",
                portfolioId = portfolioId,
                investmentId = stockId,
                type = TransactionType.DIVIDEND,
                date = refDate.minusDays(25),
                amountPaise = 1_450_00L,
                notes = "Interim dividend (Demo)",
                createdAtMillis = nowMs - 25_000L
            ),
            Transaction(
                id = "${portfolioId}_tx_3",
                portfolioId = portfolioId,
                investmentId = sgbId,
                type = TransactionType.INTEREST,
                date = refDate.minusDays(15),
                amountPaise = 812_50L,
                notes = "Semi-annual 2.5% SGB interest (Demo)",
                createdAtMillis = nowMs - 15_000L
            )
        )

        val pnlPatternPaise = longArrayOf(
            2_450_00L, -1_120_00L, 3_180_00L, 1_850_00L, -2_340_00L,
            4_120_00L, 960_00L, -640_00L, 2_890_00L, 1_540_00L,
            -1_780_00L, 3_650_00L, 0L, 2_120_00L, -950_00L,
            3_410_00L, 1_920_00L, -1_410_00L, 2_760_00L, 1_680_00L
        )
        var runningClosing = 625_000_00L
        val portfolioSnapshots = pnlPatternPaise.mapIndexed { idx, pnl ->
            val daysAgo = (pnlPatternPaise.size - 1 - idx).toLong()
            runningClosing += pnl
            DailyPortfolioSnapshot(
                id = "${portfolioId}_psnap_$idx",
                portfolioId = portfolioId,
                date = refDate.minusDays(daysAgo),
                dailyPnlPaise = pnl,
                closingValuePaise = runningClosing,
                isIndependentEntry = true,
                notes = "Sample daily entry",
                updatedAtMillis = nowMs
            )
        }

        val goals = listOf(
            FinancialGoal(
                id = "demo_goal_1",
                portfolioId = portfolioId,
                name = "Emergency Corpus (Demo)",
                categoryLabel = "Emergency Fund",
                targetAmountPaise = 600_000_00L,
                currentAmountPaise = 385_000_00L,
                targetDate = refDate.plusMonths(12),
                expectedAnnualReturnBps = 700,
                notes = "6 months living expenses",
                createdAt = refDate.minusDays(30)
            ),
            FinancialGoal(
                id = "demo_goal_2",
                portfolioId = portfolioId,
                name = "Home Down Payment (Demo)",
                categoryLabel = "House Purchase",
                targetAmountPaise = 2_500_000_00L,
                currentAmountPaise = 652_150_00L,
                targetDate = refDate.plusMonths(36),
                expectedAnnualReturnBps = 1100,
                notes = "Long-term housing goal",
                createdAt = refDate.minusDays(30)
            )
        )

        return DemoBundle(
            portfolio = portfolio,
            investments = investments,
            transactions = transactions,
            portfolioSnapshots = portfolioSnapshots,
            investmentSnapshots = emptyList(),
            goals = goals
        )
    }
}
