package dev.arya.investmenttracker.data.local

import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ValuationLog
import org.json.JSONObject
import java.time.LocalDate

internal object SerializationCodec {

    fun encodeAsset(asset: Asset): String {
        return JSONObject().apply {
            put("id", asset.id)
            put("name", asset.name)
            putOpt("symbol", asset.symbol)
            put("type", asset.type.name)
            put("investedAmount", asset.investedAmount)
            if (asset.units != null) put("units", asset.units)
            if (asset.expectedAnnualReturnPercent != null) {
                put("expectedAnnualReturnPercent", asset.expectedAnnualReturnPercent)
            }
            if (asset.sipMonthlyAmount != null) {
                put("sipMonthlyAmount", asset.sipMonthlyAmount)
            }
            if (asset.maturityDate != null) {
                put("maturityDate", asset.maturityDate.toEpochDay())
            }
            put("createdAt", asset.createdAt.toEpochDay())
            putOpt("notes", asset.notes)
        }.toString()
    }

    fun decodeAsset(json: String): Asset {
        val obj = JSONObject(json)
        return Asset(
            id = obj.getString("id"),
            name = obj.getString("name"),
            symbol = obj.optString("symbol", "").ifBlank { null },
            type = AssetType.valueOf(obj.getString("type")),
            investedAmount = obj.getDouble("investedAmount"),
            units = if (obj.has("units")) obj.getDouble("units") else null,
            expectedAnnualReturnPercent = if (obj.has("expectedAnnualReturnPercent")) {
                obj.getDouble("expectedAnnualReturnPercent")
            } else {
                null
            },
            sipMonthlyAmount = if (obj.has("sipMonthlyAmount")) {
                obj.getDouble("sipMonthlyAmount")
            } else {
                null
            },
            maturityDate = if (obj.has("maturityDate")) {
                LocalDate.ofEpochDay(obj.getLong("maturityDate"))
            } else {
                null
            },
            createdAt = LocalDate.ofEpochDay(obj.getLong("createdAt")),
            notes = obj.optString("notes", "").ifBlank { null }
        )
    }

    fun encodeValuation(log: ValuationLog): String {
        return JSONObject().apply {
            put("id", log.id)
            put("assetId", log.assetId)
            put("date", log.date.toEpochDay())
            put("value", log.value)
            put("investedDelta", log.investedDelta)
            putOpt("note", log.note)
        }.toString()
    }

    fun decodeValuation(json: String): ValuationLog {
        val obj = JSONObject(json)
        return ValuationLog(
            id = obj.getString("id"),
            assetId = obj.getString("assetId"),
            date = LocalDate.ofEpochDay(obj.getLong("date")),
            value = obj.getDouble("value"),
            investedDelta = obj.optDouble("investedDelta", 0.0),
            note = obj.optString("note", "").ifBlank { null }
        )
    }
}
