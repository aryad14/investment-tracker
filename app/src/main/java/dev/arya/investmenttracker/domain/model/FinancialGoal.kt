package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class FinancialGoal(
    val id: String,
    val portfolioId: String? = null,
    val name: String,
    val categoryLabel: String,
    val targetAmountPaise: Long,
    val currentAmountPaise: Long,
    val targetDate: LocalDate,
    val expectedAnnualReturnBps: Int = 1000,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val createdAt: LocalDate
)

data class UserNote(
    val id: String,
    val portfolioId: String? = null,
    val investmentId: String? = null,
    val title: String,
    val content: String,
    val date: LocalDate,
    val updatedAtMillis: Long
)
