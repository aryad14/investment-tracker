package dev.arya.investmenttracker.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_portfolio_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["portfolioId", "dateEpochDay"], unique = true)
    ]
)
data class DailyPortfolioSnapshotEntity(
    @PrimaryKey val id: String,
    val portfolioId: String,
    val dateEpochDay: Long,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long?,
    val isIndependentEntry: Boolean,
    val notes: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "daily_investment_snapshots",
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
        Index(value = ["investmentId", "dateEpochDay"], unique = true)
    ]
)
data class DailyInvestmentSnapshotEntity(
    @PrimaryKey val id: String,
    val portfolioId: String,
    val investmentId: String,
    val dateEpochDay: Long,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long?,
    val notes: String,
    val updatedAtMillis: Long
)
