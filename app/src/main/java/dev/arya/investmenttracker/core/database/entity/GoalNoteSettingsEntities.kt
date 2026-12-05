package dev.arya.investmenttracker.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "financial_goals",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolioId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["portfolioId"])]
)
data class FinancialGoalEntity(
    @PrimaryKey val id: String,
    val portfolioId: String?,
    val name: String,
    val categoryLabel: String,
    val targetAmountPaise: Long,
    val currentAmountPaise: Long,
    val targetDateEpochDay: Long,
    val expectedAnnualReturnBps: Int,
    val notes: String,
    val isCompleted: Boolean,
    val createdAtEpochDay: Long
)

@Entity(
    tableName = "user_notes",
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
    indices = [Index(value = ["portfolioId"]), Index(value = ["investmentId"])]
)
data class UserNoteEntity(
    @PrimaryKey val id: String,
    val portfolioId: String?,
    val investmentId: String?,
    val title: String,
    val content: String,
    val dateEpochDay: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val activePortfolioId: String?,
    val themeMode: String,
    val dynamicColor: Boolean,
    val financialYearStartMonth: Int,
    val biometricLockEnabled: Boolean,
    val onboardingCompleted: Boolean,
    val isDemoMode: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "backup_metadata")
data class BackupMetadataEntity(
    @PrimaryKey val id: String,
    val schemaVersion: Int,
    val createdAtEpochMillis: Long,
    val isEncrypted: Boolean,
    val checksumSha256: String,
    val recordCountSummary: String
)
