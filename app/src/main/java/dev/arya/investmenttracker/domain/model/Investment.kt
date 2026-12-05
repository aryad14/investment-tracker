package dev.arya.investmenttracker.domain.model

import java.time.LocalDate

data class Investment(
    val id: String,
    val portfolioId: String,
    val categoryId: String,
    val name: String,
    val symbol: String? = null,
    val investmentDate: LocalDate,
    val initialInvestedPaise: Long,
    val currentValuePaise: Long,
    val quantityMicros: Long? = null,
    val purchasePricePaise: Long? = null,
    val currentUnitPricePaise: Long? = null,
    val principalPaise: Long? = null,
    val interestRateBps: Int? = null,
    val maturityDate: LocalDate? = null,
    val compoundingFrequency: CompoundingFrequency? = null,
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val isArchived: Boolean = false,
    val isDemoData: Boolean = false,
    val createdAt: LocalDate,
    val updatedAt: LocalDate
)
