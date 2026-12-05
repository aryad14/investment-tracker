package dev.arya.investmenttracker.feature.reports

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.report.ReportGenerator
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.ExportFormat
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.ReportRequest
import dev.arya.investmenttracker.domain.model.ReportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

data class ReportsUiState(
    val activePortfolio: Portfolio? = null,
    val selectedReportType: ReportType = ReportType.PORTFOLIO_SUMMARY,
    val selectedFormat: ExportFormat = ExportFormat.PDF,
    val startDate: LocalDate = DateUtils.financialYearStart(LocalDate.now(), 4),
    val endDate: LocalDate = LocalDate.now(),
    val isGenerating: Boolean = false,
    val lastGeneratedFile: File? = null,
    val lastGeneratedUri: Uri? = null,
    val statusMessage: String? = null,
    val preferences: UserPreferences = UserPreferences()
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reportGenerator: ReportGenerator
) : ViewModel() {

    private val selectedReportType = MutableStateFlow(ReportType.PORTFOLIO_SUMMARY)
    private val selectedFormat = MutableStateFlow(ExportFormat.PDF)
    private val dateRange = MutableStateFlow(
        DateUtils.financialYearStart(LocalDate.now(), 4) to LocalDate.now()
    )
    private val isGenerating = MutableStateFlow(false)
    private val lastFile = MutableStateFlow<File?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ReportsUiState> = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow,
        selectedReportType,
        selectedFormat,
        dateRange,
        isGenerating,
        lastFile,
        statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val portfolios = values[0] as List<Portfolio>
        val prefs = values[1] as UserPreferences
        val reportType = values[2] as ReportType
        val format = values[3] as ExportFormat
        @Suppress("UNCHECKED_CAST")
        val range = values[4] as Pair<LocalDate, LocalDate>
        val generating = values[5] as Boolean
        val file = values[6] as File?
        val msg = values[7] as String?

        val active = portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
        val uri = file?.let {
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
            }.getOrNull()
        }

        ReportsUiState(
            activePortfolio = active,
            selectedReportType = reportType,
            selectedFormat = format,
            startDate = range.first,
            endDate = range.second,
            isGenerating = generating,
            lastGeneratedFile = file,
            lastGeneratedUri = uri,
            statusMessage = msg,
            preferences = prefs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun selectReportType(type: ReportType) {
        selectedReportType.value = type
    }

    fun selectFormat(format: ExportFormat) {
        selectedFormat.value = format
    }

    fun setDateRange(start: LocalDate, end: LocalDate) {
        dateRange.value = if (start.isAfter(end)) end to start else start to end
    }

    fun generateReport() {
        val active = uiState.value.activePortfolio ?: return
        viewModelScope.launch {
            isGenerating.value = true
            statusMessage.value = null
            runCatching {
                val investments = repository.observeInvestments(active.id).first()
                val categories = repository.observeCategories().first().associateBy { it.id }
                val transactions = repository.observeTransactions(active.id).first()
                val pSnaps = repository.observePortfolioSnapshots(active.id).first()
                val iSnaps = repository.observeInvestmentSnapshots(active.id).first()

                val request = ReportRequest(
                    portfolioId = active.id,
                    portfolioName = active.name,
                    reportType = selectedReportType.value,
                    format = selectedFormat.value,
                    startDate = dateRange.value.first,
                    endDate = dateRange.value.second,
                    financialYearStartMonth = uiState.value.preferences.financialYearStartMonth
                )
                reportGenerator.generateReportFile(
                    request = request,
                    investments = investments,
                    categoriesById = categories,
                    transactions = transactions,
                    portfolioSnapshots = pSnaps,
                    investmentSnapshots = iSnaps
                )
            }.onSuccess { file ->
                lastFile.value = file
                statusMessage.value = "Generated ${file.name}"
            }.onFailure { ex ->
                statusMessage.value = "Failed to generate report: ${ex.message}"
            }
            isGenerating.value = false
        }
    }

    fun clearStatus() {
        statusMessage.value = null
    }
}
