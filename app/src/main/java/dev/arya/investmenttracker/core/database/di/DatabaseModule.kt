package dev.arya.investmenttracker.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.arya.investmenttracker.core.database.PersonalWealthDatabase
import dev.arya.investmenttracker.core.database.dao.BackupMetadataDao
import dev.arya.investmenttracker.core.database.dao.CategoryDao
import dev.arya.investmenttracker.core.database.dao.DailySnapshotDao
import dev.arya.investmenttracker.core.database.dao.GoalDao
import dev.arya.investmenttracker.core.database.dao.InvestmentDao
import dev.arya.investmenttracker.core.database.dao.NoteDao
import dev.arya.investmenttracker.core.database.dao.PortfolioDao
import dev.arya.investmenttracker.core.database.dao.SettingsDao
import dev.arya.investmenttracker.core.database.dao.TransactionDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PersonalWealthDatabase {
        return Room.databaseBuilder(
            context,
            PersonalWealthDatabase::class.java,
            PersonalWealthDatabase.DATABASE_NAME
        )
            .addMigrations(PersonalWealthDatabase.MIGRATION_1_2)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    PersonalWealthDatabase.seedDefaults(db)
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    // Ensure default categories always exist if user cleared/migrated
                    PersonalWealthDatabase.seedDefaults(db)
                }
            })
            .build()
    }

    @Provides fun providePortfolioDao(db: PersonalWealthDatabase): PortfolioDao = db.portfolioDao()
    @Provides fun provideCategoryDao(db: PersonalWealthDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideInvestmentDao(db: PersonalWealthDatabase): InvestmentDao = db.investmentDao()
    @Provides fun provideTransactionDao(db: PersonalWealthDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideDailySnapshotDao(db: PersonalWealthDatabase): DailySnapshotDao = db.dailySnapshotDao()
    @Provides fun provideGoalDao(db: PersonalWealthDatabase): GoalDao = db.goalDao()
    @Provides fun provideNoteDao(db: PersonalWealthDatabase): NoteDao = db.noteDao()
    @Provides fun provideSettingsDao(db: PersonalWealthDatabase): SettingsDao = db.settingsDao()
    @Provides fun provideBackupMetadataDao(db: PersonalWealthDatabase): BackupMetadataDao = db.backupMetadataDao()
}
