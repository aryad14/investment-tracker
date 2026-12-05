package dev.arya.investmenttracker.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.arya.investmenttracker.data.repository.AssetRepository
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.AssetProjection
import dev.arya.investmenttracker.domain.model.ProjectionHorizon
import dev.arya.investmenttracker.domain.model.ValuationLog
import dev.arya.investmenttracker.domain.service.AnalyticsService
import dev.arya.investmenttracker.domain.service.ProjectionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AssetDetailUiState(
    val performance: AssetPerformance? = null,
    val projection: AssetProjection? = null,
    val logsReversed: List<ValuationLog> = emptyList(),
    val selectedHorizon: ProjectionHorizon = ProjectionHorizon.ONE_YEAR,
    val isMissing: Boolean = false
)

class AssetDetailViewModel(
    private val assetId: String,
    private val repository: AssetRepository,
    private val analyticsService: AnalyticsService,
    private val projectionService: ProjectionService
) : ViewModel() {

    private val selectedHorizon = MutableStateFlow(ProjectionHorizon.ONE_YEAR)

    val uiState: StateFlow<AssetDetailUiState> = combine(
        repository.assetsFlow,
        repository.valuationsFlow,
        selectedHorizon
    ) { assets, valuations, horizon ->
        val asset = assets.firstOrNull { it.id == assetId }
        if (asset == null) {
            AssetDetailUiState(selectedHorizon = horizon, isMissing = true)
        } else {
            val today = LocalDate.now()
            val logs = valuations[assetId].orEmpty()
            val perf = analyticsService.computeAssetPerformance(asset, logs, today)
            val projection = projectionService.computeProjection(perf, horizon, today)
            AssetDetailUiState(
                performance = perf,
                projection = projection,
                logsReversed = logs.sortedByDescending { it.date },
                selectedHorizon = horizon,
                isMissing = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AssetDetailUiState()
    )

    fun selectHorizon(horizon: ProjectionHorizon) {
        selectedHorizon.value = horizon
    }

    fun logValuation(
        date: LocalDate,
        value: Double,
        investedDelta: Double = 0.0,
        note: String? = null
    ) {
        viewModelScope.launch {
            repository.logValuation(assetId, date, value, investedDelta, note)
        }
    }

    fun deleteValuation(valuationId: String) {
        viewModelScope.launch {
            repository.deleteValuation(valuationId)
        }
    }

    fun updateAsset(asset: Asset) {
        viewModelScope.launch {
            repository.addOrUpdateAsset(asset, initialCurrentValue = null)
        }
    }

    fun deleteAsset() {
        viewModelScope.launch {
            repository.deleteAsset(assetId)
        }
    }

    class Factory(
        private val assetId: String,
        private val repository: AssetRepository,
        private val analyticsService: AnalyticsService,
        private val projectionService: ProjectionService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AssetDetailViewModel(assetId, repository, analyticsService, projectionService) as T
        }
    }
}
