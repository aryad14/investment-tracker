package dev.arya.investmenttracker.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "portfolios",
    indices = [Index(value = ["sortOrder"]), Index(value = ["isDemoData"])]
)
data class PortfolioEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val colorHex: Long,
    val isArchived: Boolean,
    val isDemoData: Boolean,
    val createdAtEpochDay: Long,
    val sortOrder: Int
)

@Entity(
    tableName = "investment_categories",
    indices = [Index(value = ["sortOrder"])]
)
data class InvestmentCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val assetClassGroup: String,
    val trackingKind: String,
    val colorHex: Long,
    val isSystemDefault: Boolean,
    val sortOrder: Int
)
