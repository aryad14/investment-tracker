package dev.arya.investmenttracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.arya.investmenttracker.core.database.entity.AppSettingsEntity
import dev.arya.investmenttracker.core.database.entity.BackupMetadataEntity
import dev.arya.investmenttracker.core.database.entity.FinancialGoalEntity
import dev.arya.investmenttracker.core.database.entity.UserNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM financial_goals ORDER BY isCompleted ASC, targetDateEpochDay ASC")
    fun observeAllGoals(): Flow<List<FinancialGoalEntity>>

    @Query("SELECT * FROM financial_goals")
    suspend fun getAllGoalsOnce(): List<FinancialGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FinancialGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FinancialGoalEntity>)

    @Query("DELETE FROM financial_goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM financial_goals")
    suspend fun deleteAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM user_notes ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    fun observeAllNotes(): Flow<List<UserNoteEntity>>

    @Query("SELECT * FROM user_notes")
    suspend fun getAllNotesOnce(): List<UserNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<UserNoteEntity>)

    @Query("DELETE FROM user_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM user_notes")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppSettingsEntity)
}

@Dao
interface BackupMetadataDao {
    @Query("SELECT * FROM backup_metadata ORDER BY createdAtEpochMillis DESC")
    fun observeHistory(): Flow<List<BackupMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BackupMetadataEntity)
}
