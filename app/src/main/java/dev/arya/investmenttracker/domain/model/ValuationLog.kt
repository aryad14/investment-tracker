package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class ValuationLog(
    val id: String,
    val assetId: String,
    val date: LocalDate,
    val value: Double,
    val investedDelta: Double = 0.0,
    val note: String? = null
)
