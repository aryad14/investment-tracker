package dev.arya.investmenttracker.feature.investment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.InvestmentCalculator
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

data class InvestmentDetailUiState(
    val summary: InvestmentValuationSummary? = null,
    val chartPoints: List<ChartPoint> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val dailySnapshots: List<DailyInvestmentSnapshot> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val isMissing: Boolean = false
)

@HiltViewModel
class InvestmentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WealthRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val investmentId: String = checkNotNull(savedStateHandle["investmentId"])

    val uiState: StateFlow<InvestmentDetailUiState> = combine(
        repository.observeInvestment(investmentId),
        repository.observeCategories(),
        repository.observeTransactionsForInvestment(investmentId),
        repository.observeSnapshotsForInvestment(investmentId),
        preferencesRepository.preferencesFlow
    ) { investment, categories, transactions, snapshots, prefs ->
        if (investment == null) {
            InvestmentDetailUiState(isMissing = true, preferences = prefs)
        } else {
            val cat = categories.firstOrNull { it.id == investment.categoryId }
                ?: categories.first()
            val today = LocalDate.now()
            val summary = InvestmentCalculator.summarizeInvestment(
                investment = investment,
                category = cat,
                transactions = transactions,
                dailySnapshots = snapshots,
                asOfDate = today
            )

            val closingSnaps = snapshots.filter { it.closingValuePaise != null }.sortedBy { it.date }
            val chartPoints = closingSnaps.mapIndexed { idx, snap ->
                val gap = idx > 0 && ChronoUnit.DAYS.between(closingSnaps[idx - 1].date, snap.date) > 1L
                ChartPoint(snap.date, snap.closingValuePaise!!, gap)
            }

            InvestmentDetailUiState(
                summary = summary,
                chartPoints = chartPoints,
                transactions = transactions.sortedByDescending { it.date },
                dailySnapshots = snapshots.sortedByDescending { it.date },
                preferences = prefs,
                isMissing = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InvestmentDetailUiState()
    )

    fun recordDailyPnl(date: LocalDate, pnlPaise: Long, closingValuePaise: Long?, notes: String) {
        val inv = uiState.value.summary?.investment ?: return
        viewModelScope.launch {
            repository.upsertInvestmentDailySnapshot(
                DailyInvestmentSnapshot(
                    id = UUID.randomUUID().toString(),
                    portfolioId = inv.portfolioId,
                    investmentId = inv.id,
                    date = date,
                    dailyPnlPaise = pnlPaise,
                    closingValuePaise = closingValuePaise,
                    notes = notes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun addTransaction(
        type: TransactionType,
        date: LocalDate,
        quantityMicros: Long?,
        pricePaise: Long?,
        amountPaise: Long,
        chargesPaise: Long,
        notes: String
    ) {
        val inv = uiState.value.summary?.investment ?: return
        viewModelScope.launch {
            repository.upsertTransaction(
                Transaction(
                    id = UUID.randomUUID().toString(),
                    portfolioId = inv.portfolioId,
                    investmentId = inv.id,
                    type = type,
                    date = date,
                    quantityMicros = quantityMicros,
                    pricePaise = pricePaise,
                    amountPaise = amountPaise,
                    chargesPaise = chargesPaise,
                    notes = notes,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleArchive() {
        val inv = uiState.value.summary?.investment ?: return
        viewModelScope.launch {
            repository.setInvestmentArchived(inv.id, !inv.isArchived)
        }
    }

    fun deleteInvestment() {
        viewModelScope.launch {
            repository.deleteInvestment(investmentId)
        }
    }
}
