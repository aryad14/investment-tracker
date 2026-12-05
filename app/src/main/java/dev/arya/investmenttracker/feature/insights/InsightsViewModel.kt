package dev.arya.investmenttracker.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.DailyStatsSummary
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary
import dev.arya.investmenttracker.domain.model.PeriodComparison
import dev.arya.investmenttracker.domain.model.PortfolioOverviewSummary
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

enum class InsightsTab(val label: String) {
    PERFORMANCE("Performance"),
    DAILY("Daily P&L"),
    ALLOCATION("Allocation")
}

data class InsightsUiState(
    val activePortfolioName: String = "",
    val selectedTab: InsightsTab = InsightsTab.PERFORMANCE,
    val selectedPeriod: ChartPeriod = ChartPeriod.THREE_MONTHS,
    val overview: PortfolioOverviewSummary? = null,
    val investmentSummaries: List<InvestmentValuationSummary> = emptyList(),
    val cumulativePnlChart: List<ChartPoint> = emptyList(),
    val dailyTimeline: List<ResolvedDailyPnl> = emptyList(),
    val dailyStats: DailyStatsSummary = DailyPnlCalculator.computeStats(emptyList()),
    val comparisons: List<PeriodComparison> = emptyList(),
    val compareLeftId: String? = null,
    val compareRightId: String? = null,
    val preferences: UserPreferences = UserPreferences()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(InsightsTab.PERFORMANCE)
    private val selectedPeriod = MutableStateFlow(ChartPeriod.THREE_MONTHS)
    private val compareLeftId = MutableStateFlow<String?>(null)
    private val compareRightId = MutableStateFlow<String?>(null)

    private val activePortfolioFlow = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow
    ) { portfolios, prefs ->
        val active = portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
        active to prefs
    }

    val uiState: StateFlow<InsightsUiState> = activePortfolioFlow.flatMapLatest { (active, prefs) ->
        if (active == null) {
            flowOf(InsightsUiState(preferences = prefs))
        } else {
            combine(
                repository.observeInvestments(active.id),
                repository.observeCategories(),
                repository.observeTransactions(active.id),
                repository.observePortfolioSnapshots(active.id),
                repository.observeInvestmentSnapshots(active.id),
                selectedTab,
                selectedPeriod,
                compareLeftId,
                compareRightId
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val investments = values[0] as List<dev.arya.investmenttracker.domain.model.Investment>
                @Suppress("UNCHECKED_CAST")
                val categories = values[1] as List<dev.arya.investmenttracker.domain.model.InvestmentCategory>
                @Suppress("UNCHECKED_CAST")
                val transactions = values[2] as List<dev.arya.investmenttracker.domain.model.Transaction>
                @Suppress("UNCHECKED_CAST")
                val pSnaps = values[3] as List<dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot>
                @Suppress("UNCHECKED_CAST")
                val iSnaps = values[4] as List<dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot>
                val tab = values[5] as InsightsTab
                val period = values[6] as ChartPeriod
                val leftId = values[7] as String?
                val rightId = values[8] as String?

                val today = LocalDate.now()
                val (overview, invSummaries) = AnalyticsEngine.buildPortfolioOverview(
                    portfolioId = active.id,
                    investments = investments,
                    categoriesById = categories.associateBy { it.id },
                    transactions = transactions,
                    portfolioSnapshots = pSnaps,
                    investmentSnapshots = iSnaps,
                    asOfDate = today,
                    fyStartMonth = prefs.financialYearStartMonth
                )

                val timeline = DailyPnlCalculator.resolveDailyTimeline(pSnaps, iSnaps)
                val cutoff = period.days?.let { today.minusDays(it) }
                val periodTimeline = timeline.filter { cutoff == null || !it.date.isBefore(cutoff) }

                var runningCumulative = 0L
                val cumulativeSeries = periodTimeline.map { day ->
                    runningCumulative += day.netPnlPaise
                    ChartPoint(day.date, runningCumulative)
                }

                val dailyStats = DailyPnlCalculator.computeStats(periodTimeline)
                val comparisons = AnalyticsEngine.computePeriodComparisons(
                    timeline = timeline,
                    asOfDate = today,
                    fyStartMonth = prefs.financialYearStartMonth
                )

                val resolvedLeft = leftId ?: invSummaries.firstOrNull()?.investment?.id
                val resolvedRight = rightId ?: invSummaries.getOrNull(1)?.investment?.id

                InsightsUiState(
                    activePortfolioName = active.name,
                    selectedTab = tab,
                    selectedPeriod = period,
                    overview = overview,
                    investmentSummaries = invSummaries.sortedByDescending { it.netProfitPaise },
                    cumulativePnlChart = cumulativeSeries,
                    dailyTimeline = periodTimeline,
                    dailyStats = dailyStats,
                    comparisons = comparisons,
                    compareLeftId = resolvedLeft,
                    compareRightId = resolvedRight,
                    preferences = prefs
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectTab(tab: InsightsTab) {
        selectedTab.value = tab
    }

    fun selectPeriod(period: ChartPeriod) {
        selectedPeriod.value = period
    }

    fun selectComparePair(leftId: String, rightId: String) {
        compareLeftId.value = leftId
        compareRightId.value = rightId
    }
}
