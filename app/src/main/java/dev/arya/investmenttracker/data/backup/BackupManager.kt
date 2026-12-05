package dev.arya.investmenttracker.data.backup

import androidx.room.withTransaction
import dev.arya.investmenttracker.BuildConfig
import dev.arya.investmenttracker.core.database.PersonalWealthDatabase
import dev.arya.investmenttracker.core.database.dao.BackupMetadataDao
import dev.arya.investmenttracker.core.database.dao.CategoryDao
import dev.arya.investmenttracker.core.database.dao.DailySnapshotDao
import dev.arya.investmenttracker.core.database.dao.GoalDao
import dev.arya.investmenttracker.core.database.dao.InvestmentDao
import dev.arya.investmenttracker.core.database.dao.NoteDao
import dev.arya.investmenttracker.core.database.dao.PortfolioDao
import dev.arya.investmenttracker.core.database.dao.TransactionDao
import dev.arya.investmenttracker.core.database.entity.BackupMetadataEntity
import dev.arya.investmenttracker.core.database.entity.DailyInvestmentSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.DailyPortfolioSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.FinancialGoalEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentCategoryEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentEntity
import dev.arya.investmenttracker.core.database.entity.PortfolioEntity
import dev.arya.investmenttracker.core.database.entity.TransactionEntity
import dev.arya.investmenttracker.core.database.entity.UserNoteEntity
import dev.arya.investmenttracker.core.security.KeystoreCryptoManager
import dev.arya.investmenttracker.domain.model.BackupCategoryDto
import dev.arya.investmenttracker.domain.model.BackupDailyInvestmentDto
import dev.arya.investmenttracker.domain.model.BackupDailyPortfolioDto
import dev.arya.investmenttracker.domain.model.BackupGoalDto
import dev.arya.investmenttracker.domain.model.BackupInvestmentDto
import dev.arya.investmenttracker.domain.model.BackupNoteDto
import dev.arya.investmenttracker.domain.model.BackupPayload
import dev.arya.investmenttracker.domain.model.BackupPortfolioDto
import dev.arya.investmenttracker.domain.model.BackupTransactionDto
import dev.arya.investmenttracker.domain.model.RestorePreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    private val database: PersonalWealthDatabase,
    private val portfolioDao: PortfolioDao,
    private val categoryDao: CategoryDao,
    private val investmentDao: InvestmentDao,
    private val transactionDao: TransactionDao,
    private val dailySnapshotDao: DailySnapshotDao,
    private val goalDao: GoalDao,
    private val noteDao: NoteDao,
    private val backupMetadataDao: BackupMetadataDao,
    private val cryptoManager: KeystoreCryptoManager
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun createBackup(encryptWithKeystore: Boolean): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rawPayload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtEpochMillis = now,
            portfolios = portfolioDao.getAllPortfoliosOnce().map { it.toDto() },
            categories = categoryDao.getAllCategoriesOnce().map { it.toDto() },
            investments = investmentDao.getAllOnce().map { it.toDto() },
            transactions = transactionDao.getAllOnce().map { it.toDto() },
            dailyPortfolioSnapshots = dailySnapshotDao.getAllPortfolioSnapshotsOnce().map { it.toDto() },
            dailyInvestmentSnapshots = dailySnapshotDao.getAllInvestmentSnapshotsOnce().map { it.toDto() },
            goals = goalDao.getAllGoalsOnce().map { it.toDto() },
            notes = noteDao.getAllNotesOnce().map { it.toDto() },
            checksumSha256 = ""
        )

        val canonicalJson = json.encodeToString(BackupPayload.serializer(), rawPayload)
        val checksum = cryptoManager.sha256(canonicalJson)
        val signedPayload = rawPayload.copy(checksumSha256 = checksum)
        val encoded = json.encodeToString(BackupPayload.serializer(), signedPayload)

        backupMetadataDao.insert(
            BackupMetadataEntity(
                id = UUID.randomUUID().toString(),
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                createdAtEpochMillis = now,
                isEncrypted = encryptWithKeystore,
                checksumSha256 = checksum,
                recordCountSummary = "${rawPayload.portfolios.size} portfolios, ${rawPayload.investments.size} investments, ${rawPayload.transactions.size} transactions"
            )
        )

        if (encryptWithKeystore) cryptoManager.encrypt(encoded) else encoded
    }

    suspend fun parseAndPreview(rawContent: String): Pair<BackupPayload?, RestorePreview> =
        withContext(Dispatchers.IO) {
            val errors = mutableListOf<String>()
            val decodedJson = runCatching {
                if (cryptoManager.isEncryptedBackup(rawContent)) {
                    cryptoManager.decrypt(rawContent)
                } else {
                    rawContent
                }
            }.getOrElse { ex ->
                return@withContext null to RestorePreview(
                    schemaVersion = 0,
                    exportedAtEpochMillis = 0L,
                    portfolioCount = 0,
                    investmentCount = 0,
                    transactionCount = 0,
                    dailySnapshotCount = 0,
                    goalCount = 0,
                    duplicatePortfolioIds = 0,
                    duplicateInvestmentIds = 0,
                    isValid = false,
                    validationErrors = listOf("Unable to decrypt backup: ${ex.message ?: "Keystore key mismatch"}")
                )
            }

            val payload = runCatching {
                json.decodeFromString(BackupPayload.serializer(), decodedJson)
            }.getOrElse { ex ->
                return@withContext null to RestorePreview(
                    schemaVersion = 0,
                    exportedAtEpochMillis = 0L,
                    portfolioCount = 0,
                    investmentCount = 0,
                    transactionCount = 0,
                    dailySnapshotCount = 0,
                    goalCount = 0,
                    duplicatePortfolioIds = 0,
                    duplicateInvestmentIds = 0,
                    isValid = false,
                    validationErrors = listOf("Invalid JSON backup format: ${ex.message}")
                )
            }

            if (payload.schemaVersion > BackupPayload.CURRENT_SCHEMA_VERSION || payload.schemaVersion < 1) {
                errors += "Unsupported backup schema version: ${payload.schemaVersion}"
            }

            if (payload.checksumSha256.isNotBlank()) {
                val stripped = payload.copy(checksumSha256 = "")
                val expectedChecksum = cryptoManager.sha256(json.encodeToString(BackupPayload.serializer(), stripped))
                if (expectedChecksum != payload.checksumSha256) {
                    errors += "Checksum mismatch — backup file may be corrupted or modified"
                }
            }

            // Referential integrity validation
            val portfolioIds = payload.portfolios.map { it.id }.toSet()
            val categoryIds = payload.categories.map { it.id }.toSet()
            val investmentIds = payload.investments.map { it.id }.toSet()

            if (payload.investments.any { it.portfolioId !in portfolioIds }) {
                errors += "Some investments reference missing portfolios"
            }
            if (payload.investments.any { it.categoryId !in categoryIds }) {
                errors += "Some investments reference missing categories"
            }
            if (payload.transactions.any { it.investmentId !in investmentIds }) {
                errors += "Some transactions reference missing investments"
            }

            val existingPortfolioIds = portfolioDao.getAllPortfoliosOnce().map { it.id }.toSet()
            val existingInvestmentIds = investmentDao.getAllOnce().map { it.id }.toSet()

            val preview = RestorePreview(
                schemaVersion = payload.schemaVersion,
                exportedAtEpochMillis = payload.exportedAtEpochMillis,
                portfolioCount = payload.portfolios.size,
                investmentCount = payload.investments.size,
                transactionCount = payload.transactions.size,
                dailySnapshotCount = payload.dailyPortfolioSnapshots.size + payload.dailyInvestmentSnapshots.size,
                goalCount = payload.goals.size,
                duplicatePortfolioIds = payload.portfolios.count { it.id in existingPortfolioIds },
                duplicateInvestmentIds = payload.investments.count { it.id in existingInvestmentIds },
                isValid = errors.isEmpty(),
                validationErrors = errors
            )
            payload to preview
        }

    suspend fun restoreBackup(payload: BackupPayload, replaceExisting: Boolean) =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                if (replaceExisting) {
                    dailySnapshotDao.deleteAllInvestmentSnapshots()
                    dailySnapshotDao.deleteAllPortfolioSnapshots()
                    transactionDao.deleteAll()
                    noteDao.deleteAll()
                    goalDao.deleteAll()
                    investmentDao.deleteAll()
                    portfolioDao.deleteAll()
                    categoryDao.deleteAll()
                }
                categoryDao.upsertAll(payload.categories.map { it.toEntity() })
                portfolioDao.upsertAll(payload.portfolios.map { it.toEntity() })
                investmentDao.upsertAll(payload.investments.map { it.toEntity() })
                transactionDao.upsertAll(payload.transactions.map { it.toEntity() })
                dailySnapshotDao.upsertAllPortfolioSnapshots(payload.dailyPortfolioSnapshots.map { it.toEntity() })
                dailySnapshotDao.upsertAllInvestmentSnapshots(payload.dailyInvestmentSnapshots.map { it.toEntity() })
                goalDao.upsertAll(payload.goals.map { it.toEntity() })
                noteDao.upsertAll(payload.notes.map { it.toEntity() })
            }
        }

    private fun PortfolioEntity.toDto() = BackupPortfolioDto(
        id, name, description, colorHex, isArchived, isDemoData, createdAtEpochDay, sortOrder
    )
    private fun BackupPortfolioDto.toEntity() = PortfolioEntity(
        id, name, description, colorHex, isArchived, isDemoData, createdAtEpochDay, sortOrder
    )
    private fun InvestmentCategoryEntity.toDto() = BackupCategoryDto(
        id, name, code, assetClassGroup, trackingKind, colorHex, isSystemDefault, sortOrder
    )
    private fun BackupCategoryDto.toEntity() = InvestmentCategoryEntity(
        id, name, code, assetClassGroup, trackingKind, colorHex, isSystemDefault, sortOrder
    )
    private fun InvestmentEntity.toDto() = BackupInvestmentDto(
        id, portfolioId, categoryId, name, symbol, investmentDateEpochDay, initialInvestedPaise,
        currentValuePaise, quantityMicros, purchasePricePaise, currentUnitPricePaise, principalPaise,
        interestRateBps, maturityDateEpochDay, compoundingFrequency, tagsCsv, notes, isArchived,
        isDemoData, createdAtEpochDay, updatedAtEpochDay
    )
    private fun BackupInvestmentDto.toEntity() = InvestmentEntity(
        id, portfolioId, categoryId, name, symbol, investmentDateEpochDay, initialInvestedPaise,
        currentValuePaise, quantityMicros, purchasePricePaise, currentUnitPricePaise, principalPaise,
        interestRateBps, maturityDateEpochDay, compoundingFrequency, tagsCsv, notes, isArchived,
        isDemoData, createdAtEpochDay, updatedAtEpochDay
    )
    private fun TransactionEntity.toDto() = BackupTransactionDto(
        id, portfolioId, investmentId, type, dateEpochDay, quantityMicros, pricePaise, amountPaise, chargesPaise, notes, createdAtMillis
    )
    private fun BackupTransactionDto.toEntity() = TransactionEntity(
        id, portfolioId, investmentId, type, dateEpochDay, quantityMicros, pricePaise, amountPaise, chargesPaise, notes, createdAtMillis
    )
    private fun DailyPortfolioSnapshotEntity.toDto() = BackupDailyPortfolioDto(
        id, portfolioId, dateEpochDay, dailyPnlPaise, closingValuePaise, isIndependentEntry, notes, updatedAtMillis
    )
    private fun BackupDailyPortfolioDto.toEntity() = DailyPortfolioSnapshotEntity(
        id, portfolioId, dateEpochDay, dailyPnlPaise, closingValuePaise, isIndependentEntry, notes, updatedAtMillis
    )
    private fun DailyInvestmentSnapshotEntity.toDto() = BackupDailyInvestmentDto(
        id, portfolioId, investmentId, dateEpochDay, dailyPnlPaise, closingValuePaise, notes, updatedAtMillis
    )
    private fun BackupDailyInvestmentDto.toEntity() = DailyInvestmentSnapshotEntity(
        id, portfolioId, investmentId, dateEpochDay, dailyPnlPaise, closingValuePaise, notes, updatedAtMillis
    )
    private fun FinancialGoalEntity.toDto() = BackupGoalDto(
        id, portfolioId, name, categoryLabel, targetAmountPaise, currentAmountPaise, targetDateEpochDay, expectedAnnualReturnBps, notes, isCompleted, createdAtEpochDay
    )
    private fun BackupGoalDto.toEntity() = FinancialGoalEntity(
        id, portfolioId, name, categoryLabel, targetAmountPaise, currentAmountPaise, targetDateEpochDay, expectedAnnualReturnBps, notes, isCompleted, createdAtEpochDay
    )
    private fun UserNoteEntity.toDto() = BackupNoteDto(
        id, portfolioId, investmentId, title, content, dateEpochDay, updatedAtMillis
    )
    private fun BackupNoteDto.toEntity() = UserNoteEntity(
        id, portfolioId, investmentId, title, content, dateEpochDay, updatedAtMillis
    )
}
