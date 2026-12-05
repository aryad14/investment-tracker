package dev.arya.investmenttracker.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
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

data class TransactionLedgerUiState(
    val activePortfolioId: String? = null,
    val investments: List<Investment> = emptyList(),
    val investmentNamesById: Map<String, String> = emptyMap(),
    val transactions: List<Transaction> = emptyList(),
    val filterType: TransactionType? = null,
    val filterInvestmentId: String? = null,
    val searchQuery: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionLedgerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val initialInvestmentId: String? = savedStateHandle["investmentId"]
    private val filterType = MutableStateFlow<TransactionType?>(null)
    private val filterInvestmentId = MutableStateFlow(initialInvestmentId)
    private val searchQuery = MutableStateFlow("")

    private val activePortfolioFlow = combine(
        repository.observeActivePortfolios(),
        preferencesRepository.preferencesFlow
    ) { portfolios, prefs ->
        portfolios.firstOrNull { it.id == prefs.activePortfolioId } ?: portfolios.firstOrNull()
    }

    val uiState: StateFlow<TransactionLedgerUiState> = activePortfolioFlow.flatMapLatest { active ->
        if (active == null) {
            flowOf(TransactionLedgerUiState())
        } else {
            combine(
                repository.observeInvestments(active.id),
                repository.observeTransactions(active.id),
                filterType,
                filterInvestmentId,
                searchQuery
            ) { investments, transactions, fType, fInvId, query ->
                val namesMap = investments.associate { it.id to it.name }
                val filtered = transactions.filter { tx ->
                    val matchesType = fType == null || tx.type == fType
                    val matchesInv = fInvId == null || tx.investmentId == fInvId
                    val q = query.trim()
                    val matchesQuery = q.isEmpty() ||
                        (namesMap[tx.investmentId]?.contains(q, ignoreCase = true) == true) ||
                        tx.type.label.contains(q, ignoreCase = true) ||
                        tx.notes.contains(q, ignoreCase = true)
                    matchesType && matchesInv && matchesQuery
                }.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAtMillis })

                TransactionLedgerUiState(
                    activePortfolioId = active.id,
                    investments = investments,
                    investmentNamesById = namesMap,
                    transactions = filtered,
                    filterType = fType,
                    filterInvestmentId = fInvId,
                    searchQuery = query
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionLedgerUiState())

    fun selectFilterType(type: TransactionType?) {
        filterType.value = type
    }

    fun clearInvestmentFilter() {
        filterInvestmentId.value = null
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun upsertTransaction(
        existingId: String?,
        investmentId: String,
        type: TransactionType,
        date: LocalDate,
        quantityMicros: Long?,
        pricePaise: Long?,
        amountPaise: Long,
        chargesPaise: Long,
        notes: String
    ) {
        val portfolioId = uiState.value.activePortfolioId ?: return
        viewModelScope.launch {
            repository.upsertTransaction(
                Transaction(
                    id = existingId ?: UUID.randomUUID().toString(),
                    portfolioId = portfolioId,
                    investmentId = investmentId,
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

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }
}
