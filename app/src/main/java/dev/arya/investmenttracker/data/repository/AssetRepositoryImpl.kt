package dev.arya.investmenttracker.data.repository

import dev.arya.investmenttracker.data.local.InvestmentDatabaseHelper
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.model.ValuationLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

interface PortfolioLocalStore {
    fun getAllAssets(): List<Asset>
    fun upsertAsset(asset: Asset)
    fun deleteAsset(assetId: String)
    fun getAllValuations(): List<ValuationLog>
    fun upsertValuation(log: ValuationLog)
    fun deleteValuation(valuationId: String)
}

class SqlitePortfolioLocalStore(
    private val dbHelper: InvestmentDatabaseHelper
) : PortfolioLocalStore {
    override fun getAllAssets(): List<Asset> = dbHelper.getAllAssets()
    override fun upsertAsset(asset: Asset) = dbHelper.upsertAsset(asset)
    override fun deleteAsset(assetId: String) = dbHelper.deleteAsset(assetId)
    override fun getAllValuations(): List<ValuationLog> = dbHelper.getAllValuations()
    override fun upsertValuation(log: ValuationLog) = dbHelper.upsertValuation(log)
    override fun deleteValuation(valuationId: String) = dbHelper.deleteValuation(valuationId)
}

class AssetRepositoryImpl(
    private val localStore: PortfolioLocalStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AssetRepository {

    private val mutex = Mutex()

    private val _assetsFlow = MutableStateFlow<List<Asset>>(emptyList())
    override val assetsFlow: StateFlow<List<Asset>> = _assetsFlow.asStateFlow()

    private val _valuationsFlow = MutableStateFlow<Map<String, List<ValuationLog>>>(emptyMap())
    override val valuationsFlow: StateFlow<Map<String, List<ValuationLog>>> = _valuationsFlow.asStateFlow()

    override suspend fun refresh() {
        mutex.withLock {
            loadFromStoreLocked()
        }
    }

    override suspend fun addOrUpdateAsset(asset: Asset, initialCurrentValue: Double?) {
        mutex.withLock {
            withContext(ioDispatcher) {
                localStore.upsertAsset(asset)
                if (initialCurrentValue != null) {
                    val existingLogs = localStore.getAllValuations().any { it.assetId == asset.id }
                    if (!existingLogs) {
                        localStore.upsertValuation(
                            ValuationLog(
                                id = UUID.randomUUID().toString(),
                                assetId = asset.id,
                                date = asset.createdAt,
                                value = initialCurrentValue,
                                note = "Initial valuation"
                            )
                        )
                    }
                }
            }
            loadFromStoreLocked()
        }
    }

    override suspend fun deleteAsset(assetId: String) {
        mutex.withLock {
            withContext(ioDispatcher) {
                localStore.deleteAsset(assetId)
            }
            loadFromStoreLocked()
        }
    }

    override suspend fun logValuation(
        assetId: String,
        date: LocalDate,
        value: Double,
        investedDelta: Double,
        note: String?
    ) {
        mutex.withLock {
            withContext(ioDispatcher) {
                val existingForDate = localStore.getAllValuations()
                    .firstOrNull { it.assetId == assetId && it.date == date }
                val log = ValuationLog(
                    id = existingForDate?.id ?: UUID.randomUUID().toString(),
                    assetId = assetId,
                    date = date,
                    value = value,
                    investedDelta = investedDelta,
                    note = note
                )
                localStore.upsertValuation(log)
            }
            loadFromStoreLocked()
        }
    }

    override suspend fun deleteValuation(valuationId: String) {
        mutex.withLock {
            withContext(ioDispatcher) {
                localStore.deleteValuation(valuationId)
            }
            loadFromStoreLocked()
        }
    }

    override suspend fun seedSamplePortfolio(referenceDate: LocalDate) {
        mutex.withLock {
            withContext(ioDispatcher) {
                if (localStore.getAllAssets().isNotEmpty()) return@withContext

                val stockId = UUID.randomUUID().toString()
                val mfId = UUID.randomUUID().toString()
                val sipId = UUID.randomUUID().toString()
                val fdId = UUID.randomUUID().toString()

                val sampleAssets = listOf(
                    Asset(
                        id = stockId,
                        name = "Tech Leaders Equity",
                        symbol = "TECH",
                        type = AssetType.STOCK,
                        investedAmount = 50000.0,
                        units = 25.0,
                        expectedAnnualReturnPercent = 14.0,
                        createdAt = referenceDate.minusDays(45),
                        notes = "Long-term core equity"
                    ),
                    Asset(
                        id = mfId,
                        name = "Nifty 50 Index Fund",
                        symbol = "NIFTY50",
                        type = AssetType.MUTUAL_FUND,
                        investedAmount = 80000.0,
                        units = 410.5,
                        expectedAnnualReturnPercent = 12.0,
                        createdAt = referenceDate.minusDays(60)
                    ),
                    Asset(
                        id = sipId,
                        name = "Flexi Cap Growth SIP",
                        symbol = "FLEXI",
                        type = AssetType.SIP,
                        investedAmount = 30000.0,
                        units = 185.0,
                        expectedAnnualReturnPercent = 13.5,
                        sipMonthlyAmount = 5000.0,
                        createdAt = referenceDate.minusDays(90)
                    ),
                    Asset(
                        id = fdId,
                        name = "Reserve Bank Fixed Deposit",
                        symbol = "FD-2027",
                        type = AssetType.FIXED_DEPOSIT,
                        investedAmount = 100000.0,
                        expectedAnnualReturnPercent = 7.25,
                        maturityDate = referenceDate.plusYears(1),
                        createdAt = referenceDate.minusDays(120)
                    )
                )

                sampleAssets.forEach { localStore.upsertAsset(it) }

                val dayOffsets = listOf(35L, 28L, 21L, 14L, 7L, 3L, 1L, 0L)
                val stockValues = listOf(51200.0, 52400.0, 51900.0, 53800.0, 54500.0, 55100.0, 55800.0, 56450.0)
                val mfValues = listOf(82100.0, 82900.0, 83400.0, 84200.0, 85100.0, 85700.0, 86200.0, 86900.0)
                val sipValues = listOf(30800.0, 31200.0, 31750.0, 32100.0, 32600.0, 32950.0, 33300.0, 33650.0)
                val fdValues = listOf(101800.0, 101940.0, 102080.0, 102220.0, 102360.0, 102440.0, 102480.0, 102500.0)

                dayOffsets.forEachIndexed { idx, offset ->
                    val logDate = referenceDate.minusDays(offset)
                    localStore.upsertValuation(
                        ValuationLog(UUID.randomUUID().toString(), stockId, logDate, stockValues[idx])
                    )
                    localStore.upsertValuation(
                        ValuationLog(UUID.randomUUID().toString(), mfId, logDate, mfValues[idx])
                    )
                    localStore.upsertValuation(
                        ValuationLog(UUID.randomUUID().toString(), sipId, logDate, sipValues[idx])
                    )
                    localStore.upsertValuation(
                        ValuationLog(UUID.randomUUID().toString(), fdId, logDate, fdValues[idx])
                    )
                }
            }
            loadFromStoreLocked()
        }
    }

    private suspend fun loadFromStoreLocked() {
        val (assets, groupedValuations) = withContext(ioDispatcher) {
            val loadedAssets = localStore.getAllAssets()
            val loadedValuations = localStore.getAllValuations()
                .groupBy { it.assetId }
                .mapValues { (_, list) -> list.sortedBy { it.date } }
            loadedAssets to loadedValuations
        }
        _assetsFlow.value = assets
        _valuationsFlow.value = groupedValuations
    }
}
