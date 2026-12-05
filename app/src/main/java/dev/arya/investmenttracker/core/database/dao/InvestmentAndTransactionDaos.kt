package dev.arya.investmenttracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.arya.investmenttracker.core.database.entity.InvestmentEntity
import dev.arya.investmenttracker.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investments WHERE portfolioId = :portfolioId ORDER BY isArchived ASC, updatedAtEpochDay DESC")
    fun observeByPortfolio(portfolioId: String): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investments ORDER BY updatedAtEpochDay DESC")
    fun observeAll(): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investments WHERE id = :id")
    fun observeById(id: String): Flow<InvestmentEntity?>

    @Query("SELECT * FROM investments WHERE id = :id")
    suspend fun getById(id: String): InvestmentEntity?

    @Query("SELECT * FROM investments")
    suspend fun getAllOnce(): List<InvestmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InvestmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<InvestmentEntity>)

    @Query("UPDATE investments SET isArchived = :archived, updatedAtEpochDay = :updatedAtEpochDay WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAtEpochDay: Long)

    @Query("UPDATE investments SET currentValuePaise = :valuePaise, updatedAtEpochDay = :updatedAtEpochDay WHERE id = :id")
    suspend fun updateCurrentValue(id: String, valuePaise: Long, updatedAtEpochDay: Long)

    @Query("DELETE FROM investments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM investments")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE portfolioId = :portfolioId ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeByPortfolio(portfolioId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE investmentId = :investmentId ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeByInvestment(investmentId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
