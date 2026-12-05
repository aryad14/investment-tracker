package dev.arya.investmenttracker

import dev.arya.investmenttracker.data.repository.AssetRepositoryImpl
import dev.arya.investmenttracker.data.repository.PortfolioLocalStore
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ValuationLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private class InMemoryPortfolioLocalStore : PortfolioLocalStore {
    private val assets = linkedMapOf<String, Asset>()
    private val valuations = linkedMapOf<String, ValuationLog>()

    override fun getAllAssets(): List<Asset> = assets.values.toList()
    override fun upsertAsset(asset: Asset) {
        assets[asset.id] = asset
    }
    override fun deleteAsset(assetId: String) {
        assets.remove(assetId)
        val toRemove = valuations.values.filter { it.assetId == assetId }.map { it.id }
        toRemove.forEach { valuations.remove(it) }
    }
    override fun getAllValuations(): List<ValuationLog> = valuations.values.sortedBy { it.date }
    override fun upsertValuation(log: ValuationLog) {
        val duplicate = valuations.values.firstOrNull {
            it.assetId == log.assetId && it.date == log.date && it.id != log.id
        }
        if (duplicate != null) valuations.remove(duplicate.id)
        valuations[log.id] = log
    }
    override fun deleteValuation(valuationId: String) {
        valuations.remove(valuationId)
    }
}

class AssetRepositoryTest {

    @Test
    fun repository_upsertsDailyValuationWithoutDuplicates() = runBlocking {
        val repo = AssetRepositoryImpl(InMemoryPortfolioLocalStore(), Dispatchers.Unconfined)
        val today = LocalDate.of(2026, 12, 5)
        val asset = Asset("id-1", "Gold ETF", type = AssetType.ETF, investedAmount = 5000.0, createdAt = today)

        repo.addOrUpdateAsset(asset, initialCurrentValue = 5100.0)
        repo.logValuation("id-1", today, 5250.0)

        val logs = repo.valuationsFlow.value["id-1"].orEmpty()
        assertEquals(1, logs.size)
        assertEquals(5250.0, logs.first().value, 0.01)

        repo.deleteAsset("id-1")
        assertTrue(repo.assetsFlow.value.isEmpty())
        assertTrue(repo.valuationsFlow.value.isEmpty())
    }

    @Test
    fun repository_seedsSamplePortfolioWhenEmpty() = runBlocking {
        val repo = AssetRepositoryImpl(InMemoryPortfolioLocalStore(), Dispatchers.Unconfined)
        repo.seedSamplePortfolio(LocalDate.of(2026, 12, 5))

        assertEquals(4, repo.assetsFlow.value.size)
        assertEquals(4, repo.valuationsFlow.value.size)
    }
}
