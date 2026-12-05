package dev.arya.investmenttracker.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.arya.investmenttracker.data.security.CryptoService
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.ValuationLog

class InvestmentDatabaseHelper(
    context: Context,
    private val cryptoService: CryptoService
) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_ASSETS (
                $COL_ID TEXT PRIMARY KEY,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_PAYLOAD TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_VALUATIONS (
                $COL_ID TEXT PRIMARY KEY,
                $COL_ASSET_ID TEXT NOT NULL,
                $COL_DATE_EPOCH INTEGER NOT NULL,
                $COL_PAYLOAD TEXT NOT NULL,
                UNIQUE($COL_ASSET_ID, $COL_DATE_EPOCH) ON CONFLICT REPLACE
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_valuations_asset_date ON $TABLE_VALUATIONS ($COL_ASSET_ID, $COL_DATE_EPOCH)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun getAllAssets(): List<Asset> {
        val results = mutableListOf<Asset>()
        readableDatabase.rawQuery(
            "SELECT $COL_PAYLOAD FROM $TABLE_ASSETS ORDER BY $COL_CREATED_AT DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val encrypted = cursor.getString(0)
                val json = cryptoService.decrypt(encrypted)
                results += SerializationCodec.decodeAsset(json)
            }
        }
        return results
    }

    fun upsertAsset(asset: Asset) {
        val encrypted = cryptoService.encrypt(SerializationCodec.encodeAsset(asset))
        val values = ContentValues().apply {
            put(COL_ID, asset.id)
            put(COL_CREATED_AT, asset.createdAt.toEpochDay())
            put(COL_PAYLOAD, encrypted)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_ASSETS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteAsset(assetId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_VALUATIONS, "$COL_ASSET_ID = ?", arrayOf(assetId))
            db.delete(TABLE_ASSETS, "$COL_ID = ?", arrayOf(assetId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllValuations(): List<ValuationLog> {
        val results = mutableListOf<ValuationLog>()
        readableDatabase.rawQuery(
            "SELECT $COL_PAYLOAD FROM $TABLE_VALUATIONS ORDER BY $COL_DATE_EPOCH ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val encrypted = cursor.getString(0)
                val json = cryptoService.decrypt(encrypted)
                results += SerializationCodec.decodeValuation(json)
            }
        }
        return results
    }

    fun upsertValuation(log: ValuationLog) {
        val encrypted = cryptoService.encrypt(SerializationCodec.encodeValuation(log))
        val values = ContentValues().apply {
            put(COL_ID, log.id)
            put(COL_ASSET_ID, log.assetId)
            put(COL_DATE_EPOCH, log.date.toEpochDay())
            put(COL_PAYLOAD, encrypted)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_VALUATIONS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteValuation(valuationId: String) {
        writableDatabase.delete(TABLE_VALUATIONS, "$COL_ID = ?", arrayOf(valuationId))
    }

    private companion object {
        const val DATABASE_NAME = "investment_tracker_secure.db"
        const val DATABASE_VERSION = 1
        const val TABLE_ASSETS = "assets"
        const val TABLE_VALUATIONS = "valuations"
        const val COL_ID = "id"
        const val COL_ASSET_ID = "asset_id"
        const val COL_CREATED_AT = "created_at_epoch"
        const val COL_DATE_EPOCH = "date_epoch"
        const val COL_PAYLOAD = "encrypted_payload"
    }
}
