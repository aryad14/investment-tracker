package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class Portfolio(
    val id: String,
    val name: String,
    val description: String = "",
    val colorHex: Long = 0xFF0E6BA8L,
    val isArchived: Boolean = false,
    val isDemoData: Boolean = false,
    val createdAt: LocalDate,
    val sortOrder: Int = 0
)
