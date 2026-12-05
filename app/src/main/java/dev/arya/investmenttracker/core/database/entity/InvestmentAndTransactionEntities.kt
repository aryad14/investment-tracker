package dev.arya.investmenttracker.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "investments",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolioId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InvestmentCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["portfolioId"]),
        Index(value = ["categoryId"]),
        Index(value = ["isArchived"]),
        Index(value = ["isDemoData"])
    ]
)
data class InvestmentEntity(
    @PrimaryKey val id: String,
    val portfolioId: String,
    val categoryId: String,
    val name: String,
    val symbol: String?,
    val investmentDateEpochDay: Long,
    val initialInvestedPaise: Long,
    val currentValuePaise: Long,
    val quantityMicros: Long?,
    val purchasePricePaise: Long?,
    val currentUnitPricePaise: Long?,
    val principalPaise: Long?,
    val interestRateBps: Int?,
    val maturityDateEpochDay: Long?,
    val compoundingFrequency: String?,
    val tagsCsv: String,
    val notes: String,
    val isArchived: Boolean,
    val isDemoData: Boolean,
    val createdAtEpochDay: Long,
    val updatedAtEpochDay: Long
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolioId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InvestmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["investmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["portfolioId", "dateEpochDay"]),
        Index(value = ["investmentId", "dateEpochDay"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val portfolioId: String,
    val investmentId: String,
    val type: String,
    val dateEpochDay: Long,
    val quantityMicros: Long?,
    val pricePaise: Long?,
    val amountPaise: Long,
    val chargesPaise: Long,
    val notes: String,
    val createdAtMillis: Long
)
