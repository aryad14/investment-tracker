package dev.arya.investmenttracker.feature.daily_pnl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.DailyPnlCalculator
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.DailyStatsSummary
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl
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
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

data class DailyPnlUiState(
    val activePortfolioId: String? = null,
    val activePortfolioName: String = "",
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val investments: List<Investment> = emptyList(),
    val investmentNamesById: Map<String, String> = emptyMap(),
    val resolvedByDate: Map<LocalDate, ResolvedDailyPnl> = emptyMap(),
    val monthEntries: List<ResolvedDailyPnl> = emptyList(),
    val monthStats: DailyStatsSummary = DailyPnlCalculator.computeStats(emptyList()),
    val selectedDayRecord: ResolvedDailyPnl? = null,
    val preferences: UserPreferences = UserPreferences()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DailyPnlViewModel @Inject constructor(
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    private val activePortfolioFlow = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow
    ) { portfolios, prefs ->
        val active = portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
        active to prefs
    }

    val uiState: StateFlow<DailyPnlUiState> = activePortfolioFlow.flatMapLatest { (active, prefs) ->
        if (active == null) {
            flowOf(DailyPnlUiState(preferences = prefs))
        } else {
            combine(
                repository.observeInvestments(active.id),
                repository.observePortfolioSnapshots(active.id),
                repository.observeInvestmentSnapshots(active.id),
                currentMonth,
                selectedDate
            ) { investments, pSnaps, iSnaps, month, selDate ->
                val timeline = DailyPnlCalculator.resolveDailyTimeline(pSnaps, iSnaps)
                val byDate = timeline.associateBy { it.date }
                val monthEntries = timeline.filter { YearMonth.from(it.date) == month }
                val monthStats = DailyPnlCalculator.computeStatsForMonth(month, timeline, LocalDate.now())

                DailyPnlUiState(
                    activePortfolioId = active.id,
                    activePortfolioName = active.name,
                    currentMonth = month,
                    selectedDate = selDate,
                    investments = investments.filter { !it.isArchived },
                    investmentNamesById = investments.associate { it.id to it.name },
                    resolvedByDate = byDate,
                    monthEntries = monthEntries,
                    monthStats = monthStats,
                    selectedDayRecord = byDate[selDate],
                    preferences = prefs
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyPnlUiState())

    fun previousMonth() {
        currentMonth.value = currentMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        currentMonth.value = currentMonth.value.plusMonths(1)
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        currentMonth.value = YearMonth.from(date)
    }

    fun savePortfolioDailyPnl(
        date: LocalDate,
        pnlPaise: Long,
        closingValuePaise: Long?,
        notes: String
    ) {
        val portfolioId = uiState.value.activePortfolioId ?: return
        viewModelScope.launch {
            repository.upsertPortfolioDailySnapshot(
                DailyPortfolioSnapshot(
                    id = UUID.randomUUID().toString(),
                    portfolioId = portfolioId,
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

    fun saveInvestmentDailyPnl(
        investmentId: String,
        date: LocalDate,
        pnlPaise: Long,
        closingValuePaise: Long?,
        notes: String
    ) {
        val portfolioId = uiState.value.activePortfolioId ?: return
        viewModelScope.launch {
            repository.upsertInvestmentDailySnapshot(
                DailyInvestmentSnapshot(
                    id = UUID.randomUUID().toString(),
                    portfolioId = portfolioId,
                    investmentId = investmentId,
                    date = date,
                    dailyPnlPaise = pnlPaise,
                    closingValuePaise = closingValuePaise,
                    notes = notes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deletePortfolioSnapshot(id: String) {
        viewModelScope.launch {
            repository.deletePortfolioDailySnapshot(id)
        }
    }

    fun deleteInvestmentSnapshot(id: String) {
        viewModelScope.launch {
            repository.deleteInvestmentDailySnapshot(id)
        }
    }
}
