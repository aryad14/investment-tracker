package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class Asset(
    val id: String,
    val name: String,
    val symbol: String? = null,
    val type: AssetType,
    val investedAmount: Double,
    val units: Double? = null,
    val expectedAnnualReturnPercent: Double? = null,
    val sipMonthlyAmount: Double? = null,
    val maturityDate: LocalDate? = null,
    val createdAt: LocalDate,
    val notes: String? = null
)
