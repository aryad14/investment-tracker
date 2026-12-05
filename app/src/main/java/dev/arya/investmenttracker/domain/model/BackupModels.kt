package dev.arya.investmenttracker.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String,
    val exportedAtEpochMillis: Long,
    val portfolios: List<BackupPortfolioDto>,
    val categories: List<BackupCategoryDto>,
    val investments: List<BackupInvestmentDto>,
    val transactions: List<BackupTransactionDto>,
    val dailyPortfolioSnapshots: List<BackupDailyPortfolioDto>,
    val dailyInvestmentSnapshots: List<BackupDailyInvestmentDto>,
    val goals: List<BackupGoalDto>,
    val notes: List<BackupNoteDto>,
    val checksumSha256: String = ""
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupPortfolioDto(
    val id: String,
    val name: String,
    val description: String,
    val colorHex: Long,
    val isArchived: Boolean,
    val isDemoData: Boolean,
    val createdAtEpochDay: Long,
    val sortOrder: Int
)

@Serializable
data class BackupCategoryDto(
    val id: String,
    val name: String,
    val code: String,
    val assetClassGroup: String,
    val trackingKind: String,
    val colorHex: Long,
    val isSystemDefault: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupInvestmentDto(
    val id: String,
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

@Serializable
data class BackupTransactionDto(
    val id: String,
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

@Serializable
data class BackupDailyPortfolioDto(
    val id: String,
    val portfolioId: String,
    val dateEpochDay: Long,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long?,
    val isIndependentEntry: Boolean,
    val notes: String,
    val updatedAtMillis: Long
)

@Serializable
data class BackupDailyInvestmentDto(
    val id: String,
    val portfolioId: String,
    val investmentId: String,
    val dateEpochDay: Long,
    val dailyPnlPaise: Long,
    val closingValuePaise: Long?,
    val notes: String,
    val updatedAtMillis: Long
)

@Serializable
data class BackupGoalDto(
    val id: String,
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

@Serializable
data class BackupNoteDto(
    val id: String,
    val portfolioId: String?,
    val investmentId: String?,
    val title: String,
    val content: String,
    val dateEpochDay: Long,
    val updatedAtMillis: Long
)

data class RestorePreview(
    val schemaVersion: Int,
    val exportedAtEpochMillis: Long,
    val portfolioCount: Int,
    val investmentCount: Int,
    val transactionCount: Int,
    val dailySnapshotCount: Int,
    val goalCount: Int,
    val duplicatePortfolioIds: Int,
    val duplicateInvestmentIds: Int,
    val isValid: Boolean,
    val validationErrors: List<String>
)
