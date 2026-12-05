package dev.arya.investmenttracker.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.arya.investmenttracker.data.repository.AssetRepository
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.PortfolioSummary
import dev.arya.investmenttracker.domain.model.ValuationLog
import dev.arya.investmenttracker.domain.model.ValuationPoint
import dev.arya.investmenttracker.domain.service.AnalyticsService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardUiState(
    val summary: PortfolioSummary = PortfolioSummary(
        totalCurrentValue = 0.0,
        totalInvestedAmount = 0.0,
        totalGain = 0.0,
        totalGainPercent = 0.0,
        dailyDelta = dev.arya.investmenttracker.domain.model.PeriodDelta(0.0, null, null, null),
        weeklyDelta = dev.arya.investmenttracker.domain.model.PeriodDelta(0.0, null, null, null),
        monthlyDelta = dev.arya.investmenttracker.domain.model.PeriodDelta(0.0, null, null, null),
        allocations = emptyList(),
        topPerformer = null,
        worstPerformer = null,
        assetCount = 0
    ),
    val assetPerformances: List<AssetPerformance> = emptyList(),
    val portfolioTrajectory: List<ValuationPoint> = emptyList(),
    val isEmpty: Boolean = true
)

class DashboardViewModel(
    private val repository: AssetRepository,
    private val analyticsService: AnalyticsService
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.assetsFlow,
        repository.valuationsFlow
    ) { assets, valuations ->
        val today = LocalDate.now()
        val summary = analyticsService.computePortfolioSummary(assets, valuations, today)
        val performances = assets.map { asset ->
            analyticsService.computeAssetPerformance(asset, valuations[asset.id].orEmpty(), today)
        }.sortedByDescending { it.currentValue }

        val trajectory = buildPortfolioTrajectory(assets, valuations)
        DashboardUiState(
            summary = summary,
            assetPerformances = performances,
            portfolioTrajectory = trajectory,
            isEmpty = assets.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun addAsset(asset: Asset, initialCurrentValue: Double?) {
        viewModelScope.launch {
            repository.addOrUpdateAsset(asset, initialCurrentValue)
        }
    }

    fun logValuation(
        assetId: String,
        date: LocalDate,
        value: Double,
        investedDelta: Double = 0.0,
        note: String? = null
    ) {
        viewModelScope.launch {
            repository.logValuation(assetId, date, value, investedDelta, note)
        }
    }

    fun seedSamplePortfolio() {
        viewModelScope.launch {
            repository.seedSamplePortfolio()
        }
    }

    private fun buildPortfolioTrajectory(
        assets: List<Asset>,
        valuations: Map<String, List<ValuationLog>>
    ): List<ValuationPoint> {
        if (assets.isEmpty()) return emptyList()
        val allDates = valuations.values.flatten().map { it.date }.distinct().sorted()
        if (allDates.isEmpty()) return emptyList()

        return allDates.map { date ->
            val sumOnDate = assets.sumOf { asset ->
                val logs = valuations[asset.id].orEmpty()
                val latestOnOrBefore = logs.lastOrNull { !it.date.isAfter(date) }
                when {
                    latestOnOrBefore != null -> latestOnOrBefore.value
                    !asset.createdAt.isAfter(date) -> asset.investedAmount
                    else -> 0.0
                }
            }
            ValuationPoint(date = date, value = sumOnDate)
        }
    }

    class Factory(
        private val repository: AssetRepository,
        private val analyticsService: AnalyticsService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, analyticsService) as T
        }
    }
}
