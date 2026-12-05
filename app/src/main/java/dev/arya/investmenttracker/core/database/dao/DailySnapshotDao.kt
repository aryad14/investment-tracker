package dev.arya.investmenttracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.arya.investmenttracker.core.database.entity.DailyInvestmentSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.DailyPortfolioSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySnapshotDao {
    @Query("SELECT * FROM daily_portfolio_snapshots WHERE portfolioId = :portfolioId ORDER BY dateEpochDay ASC")
    fun observePortfolioSnapshots(portfolioId: String): Flow<List<DailyPortfolioSnapshotEntity>>

    @Query("SELECT * FROM daily_portfolio_snapshots")
    suspend fun getAllPortfolioSnapshotsOnce(): List<DailyPortfolioSnapshotEntity>

    @Query("SELECT * FROM daily_portfolio_snapshots WHERE portfolioId = :portfolioId AND dateEpochDay = :dateEpochDay")
    suspend fun getPortfolioSnapshotForDate(portfolioId: String, dateEpochDay: Long): DailyPortfolioSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPortfolioSnapshot(entity: DailyPortfolioSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPortfolioSnapshots(entities: List<DailyPortfolioSnapshotEntity>)

    @Query("DELETE FROM daily_portfolio_snapshots WHERE id = :id")
    suspend fun deletePortfolioSnapshotById(id: String)

    @Query("SELECT * FROM daily_investment_snapshots WHERE portfolioId = :portfolioId ORDER BY dateEpochDay ASC")
    fun observeInvestmentSnapshotsByPortfolio(portfolioId: String): Flow<List<DailyInvestmentSnapshotEntity>>

    @Query("SELECT * FROM daily_investment_snapshots WHERE investmentId = :investmentId ORDER BY dateEpochDay ASC")
    fun observeInvestmentSnapshotsByInvestment(investmentId: String): Flow<List<DailyInvestmentSnapshotEntity>>

    @Query("SELECT * FROM daily_investment_snapshots")
    suspend fun getAllInvestmentSnapshotsOnce(): List<DailyInvestmentSnapshotEntity>

    @Query("SELECT * FROM daily_investment_snapshots WHERE investmentId = :investmentId AND dateEpochDay = :dateEpochDay")
    suspend fun getInvestmentSnapshotForDate(investmentId: String, dateEpochDay: Long): DailyInvestmentSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvestmentSnapshot(entity: DailyInvestmentSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllInvestmentSnapshots(entities: List<DailyInvestmentSnapshotEntity>)

    @Query("DELETE FROM daily_investment_snapshots WHERE id = :id")
    suspend fun deleteInvestmentSnapshotById(id: String)

    @Query("DELETE FROM daily_portfolio_snapshots")
    suspend fun deleteAllPortfolioSnapshots()

    @Query("DELETE FROM daily_investment_snapshots")
    suspend fun deleteAllInvestmentSnapshots()
}
