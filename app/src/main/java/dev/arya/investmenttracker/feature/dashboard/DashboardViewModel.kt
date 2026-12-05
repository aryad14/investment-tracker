package dev.arya.investmenttracker.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.PortfolioOverviewSummary
import dev.arya.investmenttracker.domain.model.RecentActivityItem
import dev.arya.investmenttracker.domain.model.RecentActivityKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val activePortfolio: Portfolio? = null,
    val portfolios: List<Portfolio> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val overview: PortfolioOverviewSummary? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.ONE_MONTH,
    val chartPoints: List<ChartPoint> = emptyList(),
    val recentActivity: List<RecentActivityItem> = emptyList(),
    val isRefreshing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ChartPeriod.ONE_MONTH)
    private val isRefreshing = MutableStateFlow(false)

    private val activePortfolioFlow = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow
    ) { portfolios, prefs ->
        val active = portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
        Triple(active, portfolios, prefs)
    }

    val uiState: StateFlow<DashboardUiState> = activePortfolioFlow.flatMapLatest { (active, portfolios, prefs) ->
        if (active == null) {
            flowOf(
                DashboardUiState(
                    isLoading = false,
                    activePortfolio = null,
                    portfolios = portfolios,
                    preferences = prefs
                )
            )
        } else {
            combine(
                repository.observeInvestments(active.id),
                repository.observeCategories(),
                repository.observeTransactions(active.id),
                repository.observePortfolioSnapshots(active.id),
                repository.observeInvestmentSnapshots(active.id),
                selectedPeriod,
                isRefreshing
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val investments = values[0] as List<dev.arya.investmenttracker.domain.model.Investment>
                @Suppress("UNCHECKED_CAST")
                val categories = values[1] as List<dev.arya.investmenttracker.domain.model.InvestmentCategory>
                @Suppress("UNCHECKED_CAST")
                val transactions = values[2] as List<dev.arya.investmenttracker.domain.model.Transaction>
                @Suppress("UNCHECKED_CAST")
                val pSnaps = values[3] as List<DailyPortfolioSnapshot>
                @Suppress("UNCHECKED_CAST")
                val iSnaps = values[4] as List<dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot>
                val period = values[5] as ChartPeriod
                val refreshing = values[6] as Boolean

                val today = LocalDate.now()
                val categoriesById = categories.associateBy { it.id }

                val (overview, _) = AnalyticsEngine.buildPortfolioOverview(
                    portfolioId = active.id,
                    investments = investments,
                    categoriesById = categoriesById,
                    transactions = transactions,
                    portfolioSnapshots = pSnaps,
                    investmentSnapshots = iSnaps,
                    asOfDate = today,
                    fyStartMonth = prefs.financialYearStartMonth
                )

                val timeline = DailyPnlCalculator.resolveDailyTimeline(pSnaps, iSnaps)
                val chartPoints = AnalyticsEngine.buildHistoricalChartPoints(timeline, period, today)

                val activity = buildRecentActivity(investments, transactions, timeline)

                DashboardUiState(
                    isLoading = false,
                    activePortfolio = active,
                    portfolios = portfolios,
                    preferences = prefs,
                    overview = overview,
                    selectedPeriod = period,
                    chartPoints = chartPoints,
                    recentActivity = activity,
                    isRefreshing = refreshing
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun selectPeriod(period: ChartPeriod) {
        selectedPeriod.value = period
    }

    fun stepPeriod(forward: Boolean) {
        val all = ChartPeriod.entries
        val idx = all.indexOf(selectedPeriod.value)
        val nextIdx = if (forward) (idx + 1).coerceAtMost(all.lastIndex) else (idx - 1).coerceAtLeast(0)
        selectedPeriod.value = all[nextIdx]
    }

    fun selectPortfolio(portfolioId: String) {
        viewModelScope.launch {
            preferencesRepository.setActivePortfolioId(portfolioId)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            kotlinx.coroutines.delay(250)
            isRefreshing.value = false
        }
    }

    fun quickRecordPortfolioDailyPnl(date: LocalDate, pnlPaise: Long, closingValuePaise: Long?, notes: String) {
        val activeId = uiState.value.activePortfolio?.id ?: return
        viewModelScope.launch {
            repository.upsertPortfolioDailySnapshot(
                DailyPortfolioSnapshot(
                    id = UUID.randomUUID().toString(),
                    portfolioId = activeId,
                    date = date,
                    dailyPnlPaise = pnlPaise,
                    closingValuePaise = closingValuePaise,
                    isIndependentEntry = true,
                    notes = notes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun buildRecentActivity(
        investments: List<dev.arya.investmenttracker.domain.model.Investment>,
        transactions: List<dev.arya.investmenttracker.domain.model.Transaction>,
        timeline: List<dev.arya.investmenttracker.domain.model.ResolvedDailyPnl>
    ): List<RecentActivityItem> {
        val invMap = investments.associateBy { it.id }
        val items = mutableListOf<RecentActivityItem>()

        investments.take(3).forEach { inv ->
            items += RecentActivityItem(
                id = "inv_${inv.id}",
                title = inv.name,
                subtitle = "Holding added",
                date = inv.investmentDate,
                amountPaise = inv.currentValuePaise,
                isSignedPnl = false,
                kind = RecentActivityKind.INVESTMENT_ADDED,
                targetInvestmentId = inv.id
            )
        }

        transactions.take(4).forEach { tx ->
            items += RecentActivityItem(
                id = "tx_${tx.id}",
                title = "${tx.type.label} • ${invMap[tx.investmentId]?.name ?: "Asset"}",
                subtitle = tx.notes.ifBlank { "Transaction" },
                date = tx.date,
                amountPaise = tx.amountPaise,
                isSignedPnl = false,
                kind = RecentActivityKind.TRANSACTION,
                targetInvestmentId = tx.investmentId
            )
        }

        timeline.takeLast(4).forEach { day ->
            items += RecentActivityItem(
                id = "pnl_${day.date}",
                title = "Daily P&L",
                subtitle = day.source.label,
                date = day.date,
                amountPaise = day.netPnlPaise,
                isSignedPnl = true,
                kind = RecentActivityKind.DAILY_PNL
            )
        }

        return items.sortedByDescending { it.date }.take(6)
    }
}
