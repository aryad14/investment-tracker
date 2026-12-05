package dev.arya.investmenttracker.data.repository

import androidx.room.withTransaction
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
import dev.arya.investmenttracker.core.database.mapper.toDomain
import dev.arya.investmenttracker.core.database.mapper.toEntity
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.DefaultCategories
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import dev.arya.investmenttracker.domain.model.UserNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WealthRepositoryImpl @Inject constructor(
    private val database: PersonalWealthDatabase,
    private val portfolioDao: PortfolioDao,
    private val categoryDao: CategoryDao,
    private val investmentDao: InvestmentDao,
    private val transactionDao: TransactionDao,
    private val dailySnapshotDao: DailySnapshotDao,
    private val goalDao: GoalDao,
    private val noteDao: NoteDao,
    private val backupMetadataDao: BackupMetadataDao
) : WealthRepository {

    override fun observeActivePortfolios(): Flow<List<Portfolio>> =
        portfolioDao.observeActivePortfolios().map { list -> list.map { it.toDomain() } }

    override fun observeAllPortfolios(): Flow<List<Portfolio>> =
        portfolioDao.observeAllPortfolios().map { list -> list.map { it.toDomain() } }

    override fun observeCategories(): Flow<List<InvestmentCategory>> =
        categoryDao.observeAllCategories().map { list ->
            if (list.isEmpty()) DefaultCategories.all else list.map { it.toDomain() }
        }

    override fun observeInvestments(portfolioId: String): Flow<List<Investment>> =
        investmentDao.observeByPortfolio(portfolioId).map { list -> list.map { it.toDomain() } }

    override fun observeAllInvestments(): Flow<List<Investment>> =
        investmentDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeInvestment(investmentId: String): Flow<Investment?> =
        investmentDao.observeById(investmentId).map { it?.toDomain() }

    override fun observeTransactions(portfolioId: String): Flow<List<Transaction>> =
        transactionDao.observeByPortfolio(portfolioId).map { list -> list.map { it.toDomain() } }

    override fun observeTransactionsForInvestment(investmentId: String): Flow<List<Transaction>> =
        transactionDao.observeByInvestment(investmentId).map { list -> list.map { it.toDomain() } }

    override fun observeAllTransactions(): Flow<List<Transaction>> =
        transactionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observePortfolioSnapshots(portfolioId: String): Flow<List<DailyPortfolioSnapshot>> =
        dailySnapshotDao.observePortfolioSnapshots(portfolioId).map { list -> list.map { it.toDomain() } }

    override fun observeInvestmentSnapshots(portfolioId: String): Flow<List<DailyInvestmentSnapshot>> =
        dailySnapshotDao.observeInvestmentSnapshotsByPortfolio(portfolioId).map { list -> list.map { it.toDomain() } }

    override fun observeSnapshotsForInvestment(investmentId: String): Flow<List<DailyInvestmentSnapshot>> =
        dailySnapshotDao.observeInvestmentSnapshotsByInvestment(investmentId).map { list -> list.map { it.toDomain() } }

    override fun observeGoals(): Flow<List<FinancialGoal>> =
        goalDao.observeAllGoals().map { list -> list.map { it.toDomain() } }

    override fun observeNotes(): Flow<List<UserNote>> =
        noteDao.observeAllNotes().map { list -> list.map { it.toDomain() } }

    override fun observeBackupHistory(): Flow<List<BackupMetadataEntity>> =
        backupMetadataDao.observeHistory()

    override suspend fun upsertPortfolio(portfolio: Portfolio) = withContext(Dispatchers.IO) {
        portfolioDao.upsert(portfolio.toEntity())
    }

    override suspend fun deletePortfolio(portfolioId: String) = withContext(Dispatchers.IO) {
        portfolioDao.deleteById(portfolioId)
    }

    override suspend fun upsertCategory(category: InvestmentCategory) = withContext(Dispatchers.IO) {
        categoryDao.upsert(category.toEntity())
    }

    override suspend fun deleteCustomCategory(categoryId: String) = withContext(Dispatchers.IO) {
        categoryDao.deleteCustomCategory(categoryId)
    }

    override suspend fun upsertInvestment(investment: Investment) = withContext(Dispatchers.IO) {
        investmentDao.upsert(investment.toEntity())
    }

    override suspend fun setInvestmentArchived(investmentId: String, archived: Boolean) = withContext(Dispatchers.IO) {
        investmentDao.setArchived(investmentId, archived, LocalDate.now().toEpochDay())
    }

    override suspend fun deleteInvestment(investmentId: String) = withContext(Dispatchers.IO) {
        investmentDao.deleteById(investmentId)
    }

    override suspend fun upsertTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        database.withTransaction {
            transactionDao.upsert(transaction.toEntity())
            reconcileInvestmentAfterTransaction(transaction.investmentId)
        }
    }

    override suspend fun deleteTransaction(transactionId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction
            transactionDao.deleteById(transactionId)
            reconcileInvestmentAfterTransaction(existing.investmentId)
        }
    }

    override suspend fun upsertPortfolioDailySnapshot(snapshot: DailyPortfolioSnapshot) = withContext(Dispatchers.IO) {
        val existingForDate = dailySnapshotDao.getPortfolioSnapshotForDate(
            snapshot.portfolioId,
            snapshot.date.toEpochDay()
        )
        val resolvedId = existingForDate?.id ?: snapshot.id
        dailySnapshotDao.upsertPortfolioSnapshot(snapshot.copy(id = resolvedId).toEntity())
    }

    override suspend fun deletePortfolioDailySnapshot(snapshotId: String) = withContext(Dispatchers.IO) {
        dailySnapshotDao.deletePortfolioSnapshotById(snapshotId)
    }

    override suspend fun upsertInvestmentDailySnapshot(snapshot: DailyInvestmentSnapshot) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existingForDate = dailySnapshotDao.getInvestmentSnapshotForDate(
                snapshot.investmentId,
                snapshot.date.toEpochDay()
            )
            val resolvedId = existingForDate?.id ?: snapshot.id
            val entity = snapshot.copy(id = resolvedId).toEntity()
            dailySnapshotDao.upsertInvestmentSnapshot(entity)

            if (snapshot.closingValuePaise != null) {
                val inv = investmentDao.getById(snapshot.investmentId)
                if (inv != null && snapshot.date.toEpochDay() >= inv.updatedAtEpochDay) {
                    investmentDao.updateCurrentValue(
                        id = inv.id,
                        valuePaise = snapshot.closingValuePaise,
                        updatedAtEpochDay = snapshot.date.toEpochDay()
                    )
                }
            }
        }
    }

    override suspend fun deleteInvestmentDailySnapshot(snapshotId: String) = withContext(Dispatchers.IO) {
        dailySnapshotDao.deleteInvestmentSnapshotById(snapshotId)
    }

    override suspend fun upsertGoal(goal: FinancialGoal) = withContext(Dispatchers.IO) {
        goalDao.upsert(goal.toEntity())
    }

    override suspend fun deleteGoal(goalId: String) = withContext(Dispatchers.IO) {
        goalDao.deleteById(goalId)
    }

    override suspend fun upsertNote(note: UserNote) = withContext(Dispatchers.IO) {
        noteDao.upsert(note.toEntity())
    }

    override suspend fun deleteNote(noteId: String) = withContext(Dispatchers.IO) {
        noteDao.deleteById(noteId)
    }

    override suspend fun createDemoPortfolio(referenceDate: LocalDate): String = withContext(Dispatchers.IO) {
        database.withTransaction {
            // Ensure default categories exist
            if (categoryDao.getAllCategoriesOnce().isEmpty()) {
                categoryDao.upsertAll(DefaultCategories.all.map { it.toEntity() })
            }

            // Avoid duplicating demo portfolio if already present
            val existingDemo = portfolioDao.getAllPortfoliosOnce().firstOrNull { it.isDemoData }
            if (existingDemo != null) {
                return@withTransaction existingDemo.id
            }

            val demoPortfolioId = "demo_portfolio_${UUID.randomUUID().toString().take(8)}"
            val demoData = DemoPortfolioSeeder.createDemoBundle(demoPortfolioId, referenceDate)
            portfolioDao.upsert(demoData.portfolio.toEntity())
            investmentDao.upsertAll(demoData.investments.map { it.toEntity() })
            transactionDao.upsertAll(demoData.transactions.map { it.toEntity() })
            dailySnapshotDao.upsertAllPortfolioSnapshots(demoData.portfolioSnapshots.map { it.toEntity() })
            dailySnapshotDao.upsertAllInvestmentSnapshots(demoData.investmentSnapshots.map { it.toEntity() })
            goalDao.upsertAll(demoData.goals.map { it.toEntity() })
            demoPortfolioId
        }
    }

    override suspend fun clearDemoData() = withContext(Dispatchers.IO) {
        database.withTransaction {
            portfolioDao.deleteDemoPortfolios()
            goalDao.getAllGoalsOnce()
                .filter { it.id.startsWith("demo_goal_") }
                .forEach { goalDao.deleteById(it.id) }
        }
    }

    override suspend fun ensureDefaultPortfolioIfEmpty(portfolioName: String): String = withContext(Dispatchers.IO) {
        val existing = portfolioDao.getAllPortfoliosOnce().firstOrNull { !it.isArchived }
        if (existing != null) return@withContext existing.id

        val newId = UUID.randomUUID().toString()
        portfolioDao.upsert(
            Portfolio(
                id = newId,
                name = portfolioName,
                description = "Primary manual wealth portfolio",
                createdAt = LocalDate.now(),
                sortOrder = 0
            ).toEntity()
        )
        newId
    }

    private suspend fun reconcileInvestmentAfterTransaction(investmentId: String) {
        val investment = investmentDao.getById(investmentId)?.toDomain() ?: return
        val allTx = transactionDao.getAllOnce()
            .filter { it.investmentId == investmentId }
            .map { it.toDomain() }
            .sortedWith(compareBy<Transaction> { it.date }.thenBy { it.createdAtMillis })

        var qtyMicros = investment.quantityMicros
        for (tx in allTx) {
            when (tx.type) {
                TransactionType.BUY,
                TransactionType.ADDITIONAL_INVESTMENT,
                TransactionType.BONUS,
                TransactionType.STOCK_SPLIT -> {
                    if (tx.quantityMicros != null && tx.quantityMicros > 0L) {
                        qtyMicros = (qtyMicros ?: 0L) + tx.quantityMicros
                    }
                }
                TransactionType.SELL -> {
                    if (tx.quantityMicros != null && qtyMicros != null) {
                        qtyMicros = (qtyMicros - tx.quantityMicros).coerceAtLeast(0L)
                    }
                }
                else -> Unit
            }
        }
        investmentDao.upsert(
            investment.copy(
                updatedAt = LocalDate.now()
            ).toEntity()
        )
    }
}
