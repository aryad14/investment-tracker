package dev.arya.investmenttracker.ui.screens.assets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.arya.investmenttracker.data.repository.AssetRepository
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.domain.service.AnalyticsService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AssetSortOption(val label: String) {
    VALUE_DESC("Highest Value"),
    GAIN_PERCENT_DESC("Best Return %"),
    DAILY_CHANGE_DESC("Today's Gain"),
    NAME_ASC("Name A-Z")
}

data class AssetsUiState(
    val items: List<AssetPerformance> = emptyList(),
    val selectedType: AssetType? = null,
    val searchQuery: String = "",
    val sortOption: AssetSortOption = AssetSortOption.VALUE_DESC,
    val totalCount: Int = 0
)

class AssetsViewModel(
    private val repository: AssetRepository,
    private val analyticsService: AnalyticsService
) : ViewModel() {

    private val selectedType = MutableStateFlow<AssetType?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(AssetSortOption.VALUE_DESC)

    val uiState: StateFlow<AssetsUiState> = combine(
        repository.assetsFlow,
        repository.valuationsFlow,
        selectedType,
        searchQuery,
        sortOption
    ) { assets, valuations, filterType, query, sort ->
        val today = LocalDate.now()
        val performances = assets.map { asset ->
            analyticsService.computeAssetPerformance(asset, valuations[asset.id].orEmpty(), today)
        }

        val filtered = performances.filter { perf ->
            val matchesType = filterType == null || perf.asset.type == filterType
            val trimmed = query.trim()
            val matchesQuery = trimmed.isEmpty() ||
                perf.asset.name.contains(trimmed, ignoreCase = true) ||
                (perf.asset.symbol?.contains(trimmed, ignoreCase = true) == true)
            matchesType && matchesQuery
        }

        val sorted = when (sort) {
            AssetSortOption.VALUE_DESC -> filtered.sortedByDescending { it.currentValue }
            AssetSortOption.GAIN_PERCENT_DESC -> filtered.sortedByDescending { it.totalGainPercent }
            AssetSortOption.DAILY_CHANGE_DESC -> filtered.sortedByDescending {
                it.dailyDelta.changePercent ?: Double.NEGATIVE_INFINITY
            }
            AssetSortOption.NAME_ASC -> filtered.sortedBy { it.asset.name.lowercase() }
        }

        AssetsUiState(
            items = sorted,
            selectedType = filterType,
            searchQuery = query,
            sortOption = sort,
            totalCount = assets.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AssetsUiState()
    )

    fun selectType(type: AssetType?) {
        selectedType.value = type
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectSortOption(option: AssetSortOption) {
        sortOption.value = option
    }

    fun addOrUpdateAsset(asset: Asset, initialCurrentValue: Double?) {
        viewModelScope.launch {
            repository.addOrUpdateAsset(asset, initialCurrentValue)
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            repository.deleteAsset(assetId)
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

    class Factory(
        private val repository: AssetRepository,
        private val analyticsService: AnalyticsService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AssetsViewModel(repository, analyticsService) as T
        }
    }
}
