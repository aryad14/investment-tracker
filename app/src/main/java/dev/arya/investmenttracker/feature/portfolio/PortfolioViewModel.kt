package dev.arya.investmenttracker.feature.portfolio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.Portfolio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

enum class InvestmentSortOption(val label: String) {
    CURRENT_VALUE_DESC("Current Value"),
    INVESTED_DESC("Invested Amount"),
    PROFIT_DESC("Highest Profit"),
    LOSS_DESC("Biggest Loss"),
    RETURN_PCT_DESC("Return %"),
    NAME_ASC("Name A–Z"),
    DATE_ADDED_DESC("Date Added")
}

data class PortfolioUiState(
    val activePortfolio: Portfolio? = null,
    val portfolios: List<Portfolio> = emptyList(),
    val categories: List<InvestmentCategory> = emptyList(),
    val investments: List<InvestmentValuationSummary> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val sortOption: InvestmentSortOption = InvestmentSortOption.CURRENT_VALUE_DESC,
    val showArchived: Boolean = false,
    val preferences: UserPreferences = UserPreferences()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PortfolioViewModel @Inject constructor(
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(InvestmentSortOption.CURRENT_VALUE_DESC)
    private val showArchived = MutableStateFlow(false)

    private val activePortfolioFlow = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow
    ) { portfolios, prefs ->
        val active = portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
        Triple(active, portfolios, prefs)
    }

    val uiState: StateFlow<PortfolioUiState> = activePortfolioFlow.flatMapLatest { (active, portfolios, prefs) ->
        if (active == null) {
            flowOf(PortfolioUiState(portfolios = portfolios, preferences = prefs))
        } else {
            combine(
                repository.observeInvestments(active.id),
                repository.observeCategories(),
                repository.observeTransactions(active.id),
                repository.observeInvestmentSnapshots(active.id),
                selectedCategoryId,
                searchQuery,
                sortOption,
                showArchived
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val rawInvestments = values[0] as List<dev.arya.investmenttracker.domain.model.Investment>
                @Suppress("UNCHECKED_CAST")
                val categories = values[1] as List<InvestmentCategory>
                @Suppress("UNCHECKED_CAST")
                val transactions = values[2] as List<dev.arya.investmenttracker.domain.model.Transaction>
                @Suppress("UNCHECKED_CAST")
                val iSnaps = values[3] as List<dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot>
                val filterCatId = values[4] as String?
                val query = values[5] as String
                val sort = values[6] as InvestmentSortOption
                val archivedOnly = values[7] as Boolean

                val catMap = categories.associateBy { it.id }
                val today = LocalDate.now()

                val pool = rawInvestments.filter { if (archivedOnly) true else !it.isArchived }
                val txByInv = transactions.groupBy { it.investmentId }
                val snapByInv = iSnaps.groupBy { it.investmentId }

                val summaries = pool.mapNotNull { inv ->
                    val cat = catMap[inv.categoryId] ?: return@mapNotNull null
                    dev.arya.investmenttracker.domain.calculator.InvestmentCalculator.summarizeInvestment(
                        investment = inv,
                        category = cat,
                        transactions = txByInv[inv.id].orEmpty(),
                        dailySnapshots = snapByInv[inv.id].orEmpty(),
                        asOfDate = today
                    )
                }

                val filtered = summaries.filter { summary ->
                    val matchesCat = filterCatId == null || summary.category.id == filterCatId
                    val trimmed = query.trim()
                    val matchesSearch = trimmed.isEmpty() ||
                        summary.investment.name.contains(trimmed, ignoreCase = true) ||
                        (summary.investment.symbol?.contains(trimmed, ignoreCase = true) == true) ||
                        summary.category.name.contains(trimmed, ignoreCase = true) ||
                        summary.investment.tags.any { it.contains(trimmed, ignoreCase = true) }
                    matchesCat && matchesSearch
                }

                val sorted = when (sort) {
                    InvestmentSortOption.CURRENT_VALUE_DESC -> filtered.sortedByDescending { it.currentValuePaise }
                    InvestmentSortOption.INVESTED_DESC -> filtered.sortedByDescending { it.costBasisPaise }
                    InvestmentSortOption.PROFIT_DESC -> filtered.sortedByDescending { it.netProfitPaise }
                    InvestmentSortOption.LOSS_DESC -> filtered.sortedBy { it.netProfitPaise }
                    InvestmentSortOption.RETURN_PCT_DESC -> filtered.sortedByDescending {
                        (it.absoluteReturnPercent as? MetricValue.Available)?.value ?: BigDecimal(-999_999)
                    }
                    InvestmentSortOption.NAME_ASC -> filtered.sortedBy { it.investment.name.lowercase() }
                    InvestmentSortOption.DATE_ADDED_DESC -> filtered.sortedByDescending { it.investment.investmentDate }
                }

                PortfolioUiState(
                    activePortfolio = active,
                    portfolios = portfolios,
                    categories = categories,
                    investments = sorted,
                    selectedCategoryId = filterCatId,
                    searchQuery = query,
                    sortOption = sort,
                    showArchived = archivedOnly,
                    preferences = prefs
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PortfolioUiState()
    )

    fun selectCategory(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun selectSort(option: InvestmentSortOption) {
        sortOption.value = option
    }

    fun toggleShowArchived() {
        showArchived.value = !showArchived.value
    }

    fun selectPortfolio(portfolioId: String) {
        viewModelScope.launch {
            preferencesRepository.setActivePortfolioId(portfolioId)
        }
    }

    fun createPortfolio(name: String, description: String) {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            repository.upsertPortfolio(
                Portfolio(
                    id = id,
                    name = name.trim(),
                    description = description.trim(),
                    createdAt = LocalDate.now(),
                    sortOrder = uiState.value.portfolios.size
                )
            )
            preferencesRepository.setActivePortfolioId(id)
        }
    }

    fun renamePortfolio(portfolio: Portfolio, newName: String, newDesc: String) {
        viewModelScope.launch {
            repository.upsertPortfolio(
                portfolio.copy(name = newName.trim(), description = newDesc.trim())
            )
        }
    }

    fun deletePortfolio(portfolioId: String) {
        viewModelScope.launch {
            repository.deletePortfolio(portfolioId)
        }
    }
}
