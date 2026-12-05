package dev.arya.investmenttracker.data.repository

import dev.arya.investmenttracker.core.database.entity.BackupMetadataEntity
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.UserNote
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface WealthRepository {
    fun observeActivePortfolios(): Flow<List<Portfolio>>
    fun observeAllPortfolios(): Flow<List<Portfolio>>
    fun observeCategories(): Flow<List<InvestmentCategory>>
    fun observeInvestments(portfolioId: String): Flow<List<Investment>>
    fun observeAllInvestments(): Flow<List<Investment>>
    fun observeInvestment(investmentId: String): Flow<Investment?>
    fun observeTransactions(portfolioId: String): Flow<List<Transaction>>
    fun observeTransactionsForInvestment(investmentId: String): Flow<List<Transaction>>
    fun observeAllTransactions(): Flow<List<Transaction>>
    fun observePortfolioSnapshots(portfolioId: String): Flow<List<DailyPortfolioSnapshot>>
    fun observeInvestmentSnapshots(portfolioId: String): Flow<List<DailyInvestmentSnapshot>>
    fun observeSnapshotsForInvestment(investmentId: String): Flow<List<DailyInvestmentSnapshot>>
    fun observeGoals(): Flow<List<FinancialGoal>>
    fun observeNotes(): Flow<List<UserNote>>
    fun observeBackupHistory(): Flow<List<BackupMetadataEntity>>

    suspend fun upsertPortfolio(portfolio: Portfolio)
    suspend fun deletePortfolio(portfolioId: String)
    suspend fun upsertCategory(category: InvestmentCategory)
    suspend fun deleteCustomCategory(categoryId: String)

    suspend fun upsertInvestment(investment: Investment)
    suspend fun setInvestmentArchived(investmentId: String, archived: Boolean)
    suspend fun deleteInvestment(investmentId: String)

    suspend fun upsertTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transactionId: String)

    suspend fun upsertPortfolioDailySnapshot(snapshot: DailyPortfolioSnapshot)
    suspend fun deletePortfolioDailySnapshot(snapshotId: String)
    suspend fun upsertInvestmentDailySnapshot(snapshot: DailyInvestmentSnapshot)
    suspend fun deleteInvestmentDailySnapshot(snapshotId: String)

    suspend fun upsertGoal(goal: FinancialGoal)
    suspend fun deleteGoal(goalId: String)
    suspend fun upsertNote(note: UserNote)
    suspend fun deleteNote(noteId: String)

    suspend fun createDemoPortfolio(referenceDate: LocalDate = LocalDate.now()): String
    suspend fun clearDemoData()
    suspend fun ensureDefaultPortfolioIfEmpty(portfolioName: String = "Personal Portfolio"): String
}
