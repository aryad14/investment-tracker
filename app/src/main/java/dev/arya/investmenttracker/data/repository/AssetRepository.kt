package dev.arya.investmenttracker.data.repository

import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.ValuationLog
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

interface AssetRepository {
    val assetsFlow: StateFlow<List<Asset>>
    val valuationsFlow: StateFlow<Map<String, List<ValuationLog>>>

    suspend fun refresh()
    suspend fun addOrUpdateAsset(asset: Asset, initialCurrentValue: Double? = null)
    suspend fun deleteAsset(assetId: String)
    suspend fun logValuation(
        assetId: String,
        date: LocalDate,
        value: Double,
        investedDelta: Double = 0.0,
        note: String? = null
    )
    suspend fun deleteValuation(valuationId: String)
    suspend fun seedSamplePortfolio(referenceDate: LocalDate = LocalDate.now())
}
