package dev.arya.investmenttracker.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.arya.investmenttracker.data.repository.AssetRepository
import dev.arya.investmenttracker.domain.model.PeriodReport
import dev.arya.investmenttracker.domain.model.ReportPeriod
import dev.arya.investmenttracker.domain.service.ReportService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class ReportsUiState(
    val selectedPeriod: ReportPeriod = ReportPeriod.DAILY,
    val report: PeriodReport? = null,
    val isEmpty: Boolean = true
)

class ReportsViewModel(
    private val repository: AssetRepository,
    private val reportService: ReportService
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ReportPeriod.DAILY)

    val uiState: StateFlow<ReportsUiState> = combine(
        repository.assetsFlow,
        repository.valuationsFlow,
        selectedPeriod
    ) { assets, valuations, period ->
        if (assets.isEmpty()) {
            ReportsUiState(selectedPeriod = period, report = null, isEmpty = true)
        } else {
            val report = reportService.generatePeriodReport(
                period = period,
                assets = assets,
                valuationsByAsset = valuations,
                asOfDate = LocalDate.now()
            )
            ReportsUiState(selectedPeriod = period, report = report, isEmpty = false)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState()
    )

    fun selectPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }

    fun buildShareableText(formatCurrency: (Double) -> String): String? {
        val currentReport = uiState.value.report ?: return null
        return reportService.formatReportAsText(currentReport, formatCurrency)
    }

    class Factory(
        private val repository: AssetRepository,
        private val reportService: ReportService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(repository, reportService) as T
        }
    }
}
