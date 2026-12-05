package dev.arya.investmenttracker

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.arya.investmenttracker.core.database.PersonalWealthDatabase
import dev.arya.investmenttracker.core.database.entity.DailyPortfolioSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentEntity
import dev.arya.investmenttracker.core.database.entity.PortfolioEntity
import dev.arya.investmenttracker.core.database.entity.TransactionEntity
import dev.arya.investmenttracker.core.security.KeystoreCryptoManager
import dev.arya.investmenttracker.data.backup.BackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseAndBackupTest {

    private lateinit var db: PersonalWealthDatabase
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PersonalWealthDatabase::class.java)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    PersonalWealthDatabase.seedDefaults(db)
                }
            })
            .build()

        backupManager = BackupManager(
            database = db,
            portfolioDao = db.portfolioDao(),
            categoryDao = db.categoryDao(),
            investmentDao = db.investmentDao(),
            transactionDao = db.transactionDao(),
            dailySnapshotDao = db.dailySnapshotDao(),
            goalDao = db.goalDao(),
            noteDao = db.noteDao(),
            backupMetadataDao = db.backupMetadataDao(),
            cryptoManager = KeystoreCryptoManager()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomDatabase_enforcesForeignKeysAndCascadeDelete() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        val categories = db.categoryDao().getAllCategoriesOnce()
        assertEquals(15, categories.size)

        db.portfolioDao().upsert(
            PortfolioEntity("p1", "Core", "", 0xFF0E6BA8L, false, false, today, 0)
        )
        db.investmentDao().upsert(
            InvestmentEntity(
                id = "i1", portfolioId = "p1", categoryId = "cat_indian_stocks",
                name = "Infosys", symbol = "INFY", investmentDateEpochDay = today,
                initialInvestedPaise = 100_000L, currentValuePaise = 110_000L,
                quantityMicros = null, purchasePricePaise = null, currentUnitPricePaise = null,
                principalPaise = null, interestRateBps = null, maturityDateEpochDay = null,
                compoundingFrequency = null, tagsCsv = "", notes = "",
                isArchived = false, isDemoData = false, createdAtEpochDay = today, updatedAtEpochDay = today
            )
        )
        db.transactionDao().upsert(
            TransactionEntity("t1", "p1", "i1", "BUY", today, null, null, 50_000L, 0L, "", 1L)
        )
        db.dailySnapshotDao().upsertPortfolioSnapshot(
            DailyPortfolioSnapshotEntity("s1", "p1", today, 5_000L, 115_000L, true, "", 1L)
        )

        assertEquals(1, db.investmentDao().getAllOnce().size)
        assertEquals(1, db.transactionDao().getAllOnce().size)

        // Delete portfolio -> cascades to investment, transaction, snapshot
        db.portfolioDao().deleteById("p1")
        assertTrue(db.investmentDao().getAllOnce().isEmpty())
        assertTrue(db.transactionDao().getAllOnce().isEmpty())
        assertTrue(db.dailySnapshotDao().getAllPortfolioSnapshotsOnce().isEmpty())
    }

    @Test
    fun backupAndRestore_validatesDetectsDuplicatesAndDecryptsKeystoreBackup() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        db.portfolioDao().upsert(
            PortfolioEntity("p1", "Main", "", 0xFF0E6BA8L, false, false, today, 0)
        )
        db.investmentDao().upsert(
            InvestmentEntity(
                id = "i1", portfolioId = "p1", categoryId = "cat_fd",
                name = "HDFC FD", symbol = "FD1", investmentDateEpochDay = today,
                initialInvestedPaise = 500_000L, currentValuePaise = 510_000L,
                quantityMicros = null, purchasePricePaise = null, currentUnitPricePaise = null,
                principalPaise = 500_000L, interestRateBps = 700, maturityDateEpochDay = today + 365,
                compoundingFrequency = "QUARTERLY", tagsCsv = "", notes = "",
                isArchived = false, isDemoData = false, createdAtEpochDay = today, updatedAtEpochDay = today
            )
        )

        val encrypted = backupManager.createBackup(encryptWithKeystore = true)
        assertTrue(encrypted.startsWith("PWENC_V1:"))

        val (payload, preview) = backupManager.parseAndPreview(encrypted)
        assertNotNull(payload)
        assertTrue(preview.isValid)
        assertEquals(1, preview.portfolioCount)
        assertEquals(1, preview.investmentCount)
        assertEquals(1, preview.duplicatePortfolioIds)
        assertEquals(1, preview.duplicateInvestmentIds)

        // Wipe and restore
        db.portfolioDao().deleteById("p1")
        assertTrue(db.portfolioDao().getAllPortfoliosOnce().isEmpty())

        backupManager.restoreBackup(payload!!, replaceExisting = true)
        assertEquals(1, db.portfolioDao().getAllPortfoliosOnce().size)
        assertEquals("HDFC FD", db.investmentDao().getAllOnce().first().name)

        // Corrupted JSON check
        val (_, badPreview) = backupManager.parseAndPreview("{corrupted_json")
        assertFalse(badPreview.isValid)
    }
}
