package dev.arya.investmenttracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.arya.investmenttracker.core.database.entity.InvestmentCategoryEntity
import dev.arya.investmenttracker.core.database.entity.PortfolioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    @Query("SELECT * FROM portfolios WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAtEpochDay ASC")
    fun observeActivePortfolios(): Flow<List<PortfolioEntity>>

    @Query("SELECT * FROM portfolios ORDER BY sortOrder ASC, createdAtEpochDay ASC")
    fun observeAllPortfolios(): Flow<List<PortfolioEntity>>

    @Query("SELECT * FROM portfolios")
    suspend fun getAllPortfoliosOnce(): List<PortfolioEntity>

    @Query("SELECT * FROM portfolios WHERE id = :id")
    suspend fun getById(id: String): PortfolioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PortfolioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PortfolioEntity>)

    @Query("DELETE FROM portfolios WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM portfolios WHERE isDemoData = 1")
    suspend fun deleteDemoPortfolios()

    @Query("DELETE FROM portfolios")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM investment_categories ORDER BY sortOrder ASC, name ASC")
    fun observeAllCategories(): Flow<List<InvestmentCategoryEntity>>

    @Query("SELECT * FROM investment_categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategoriesOnce(): List<InvestmentCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InvestmentCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<InvestmentCategoryEntity>)

    @Query("DELETE FROM investment_categories WHERE id = :id AND isSystemDefault = 0")
    suspend fun deleteCustomCategory(id: String)

    @Query("DELETE FROM investment_categories")
    suspend fun deleteAll()
}
