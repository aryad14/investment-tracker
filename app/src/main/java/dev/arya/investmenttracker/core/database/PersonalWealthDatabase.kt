package dev.arya.investmenttracker.core.database

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.arya.investmenttracker.core.database.dao.BackupMetadataDao
import dev.arya.investmenttracker.core.database.dao.CategoryDao
import dev.arya.investmenttracker.core.database.dao.DailySnapshotDao
import dev.arya.investmenttracker.core.database.dao.GoalDao
import dev.arya.investmenttracker.core.database.dao.InvestmentDao
import dev.arya.investmenttracker.core.database.dao.NoteDao
import dev.arya.investmenttracker.core.database.dao.PortfolioDao
import dev.arya.investmenttracker.core.database.dao.SettingsDao
import dev.arya.investmenttracker.core.database.dao.TransactionDao
import dev.arya.investmenttracker.core.database.entity.AppSettingsEntity
import dev.arya.investmenttracker.core.database.entity.BackupMetadataEntity
import dev.arya.investmenttracker.core.database.entity.DailyInvestmentSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.DailyPortfolioSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.FinancialGoalEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentCategoryEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentEntity
import dev.arya.investmenttracker.core.database.entity.PortfolioEntity
import dev.arya.investmenttracker.core.database.entity.TransactionEntity
import dev.arya.investmenttracker.core.database.entity.UserNoteEntity
import dev.arya.investmenttracker.domain.model.DefaultCategories

@Database(
    entities = [
        PortfolioEntity::class,
        InvestmentCategoryEntity::class,
        InvestmentEntity::class,
        TransactionEntity::class,
        DailyPortfolioSnapshotEntity::class,
        DailyInvestmentSnapshotEntity::class,
        FinancialGoalEntity::class,
        UserNoteEntity::class,
        AppSettingsEntity::class,
        BackupMetadataEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class PersonalWealthDatabase : RoomDatabase() {
    abstract fun portfolioDao(): PortfolioDao
    abstract fun categoryDao(): CategoryDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun transactionDao(): TransactionDao
    abstract fun dailySnapshotDao(): DailySnapshotDao
    abstract fun goalDao(): GoalDao
    abstract fun noteDao(): NoteDao
    abstract fun settingsDao(): SettingsDao
    abstract fun backupMetadataDao(): BackupMetadataDao

    companion object {
        const val DATABASE_NAME = "personal_wealth.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_metadata` (
                        `id` TEXT NOT NULL,
                        `schemaVersion` INTEGER NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL,
                        `isEncrypted` INTEGER NOT NULL,
                        `checksumSha256` TEXT NOT NULL,
                        `recordCountSummary` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun seedDefaults(db: SupportSQLiteDatabase) {
            DefaultCategories.all.forEach { category ->
                val values = ContentValues().apply {
                    put("id", category.id)
                    put("name", category.name)
                    put("code", category.code)
                    put("assetClassGroup", category.assetClassGroup)
                    put("trackingKind", category.trackingKind.name)
                    put("colorHex", category.colorHex)
                    put("isSystemDefault", if (category.isSystemDefault) 1 else 0)
                    put("sortOrder", category.sortOrder)
                }
                db.insert("investment_categories", SQLiteDatabase.CONFLICT_IGNORE, values)
            }
        }
    }
}
