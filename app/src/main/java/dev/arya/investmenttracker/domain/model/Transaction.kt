package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

enum class TransactionType(
    val label: String,
    val supportsQuantity: Boolean,
    val isCapitalInflowToAsset: Boolean,
    val isCapitalOutflowFromAsset: Boolean,
    val isIncome: Boolean,
    val isExpense: Boolean
) {
    BUY("Buy", true, true, false, false, false),
    SELL("Sell", true, false, true, false, false),
    ADDITIONAL_INVESTMENT("Additional Investment", true, true, false, false, false),
    WITHDRAWAL("Withdrawal", false, false, true, false, false),
    DIVIDEND("Dividend", false, false, false, true, false),
    INTEREST("Interest", false, false, false, true, false),
    DEPOSIT("Deposit", false, true, false, false, false),
    BONUS("Bonus Units/Shares", true, false, false, false, false),
    STOCK_SPLIT("Stock Split", true, false, false, false, false),
    FEES("Fees", false, false, false, false, true),
    BROKERAGE("Brokerage", false, false, false, false, true),
    TAX("Tax", false, false, false, false, true),
    CUSTOM("Custom Transaction", false, false, false, false, false)
}

data class Transaction(
    val id: String,
    val portfolioId: String,
    val investmentId: String,
    val type: TransactionType,
    val date: LocalDate,
    val quantityMicros: Long? = null,
    val pricePaise: Long? = null,
    val amountPaise: Long,
    val chargesPaise: Long = 0L,
    val notes: String = "",
    val createdAtMillis: Long
)
