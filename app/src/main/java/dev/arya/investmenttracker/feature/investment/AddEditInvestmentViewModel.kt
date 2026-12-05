package dev.arya.investmenttracker.feature.investment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.CompoundingFrequency
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.Portfolio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class AddEditInvestmentUiState(
    val portfolios: List<Portfolio> = emptyList(),
    val categories: List<InvestmentCategory> = emptyList(),
    val defaultPortfolioId: String? = null,
    val existingInvestment: Investment? = null,
    val isSaved: Boolean = false
)

@HiltViewModel
class AddEditInvestmentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val investmentId: String? = savedStateHandle["investmentId"]
    private val savedFlag = MutableStateFlow(false)

    val uiState: StateFlow<AddEditInvestmentUiState> = combine(
        repository.observeActivePortfolios(),
        repository.observeCategories(),
        preferencesRepository.preferencesFlow,
        if (investmentId != null) repository.observeInvestment(investmentId) else MutableStateFlow(null),
        savedFlag
    ) { portfolios, categories, prefs, existing, saved ->
        AddEditInvestmentUiState(
            portfolios = portfolios,
            categories = categories,
            defaultPortfolioId = existing?.portfolioId ?: prefs.activePortfolioId ?: portfolios.firstOrNull()?.id,
            existingInvestment = existing,
            isSaved = saved
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddEditInvestmentUiState()
    )

    fun saveInvestment(
        portfolioId: String,
        categoryId: String,
        name: String,
        symbol: String?,
        investmentDate: LocalDate,
        initialInvestedPaise: Long,
        currentValuePaise: Long,
        quantityMicros: Long?,
        purchasePricePaise: Long?,
        currentUnitPricePaise: Long?,
        principalPaise: Long?,
        interestRateBps: Int?,
        maturityDate: LocalDate?,
        compoundingFrequency: CompoundingFrequency?,
        tagsCsv: String,
        notes: String
    ) {
        viewModelScope.launch {
            val existing = uiState.value.existingInvestment
            val today = LocalDate.now()
            val tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            val entity = Investment(
                id = existing?.id ?: UUID.randomUUID().toString(),
                portfolioId = portfolioId,
                categoryId = categoryId,
                name = name.trim(),
                symbol = symbol?.trim()?.ifBlank { null },
                investmentDate = investmentDate,
                initialInvestedPaise = initialInvestedPaise,
                currentValuePaise = currentValuePaise,
                quantityMicros = quantityMicros,
                purchasePricePaise = purchasePricePaise,
                currentUnitPricePaise = currentUnitPricePaise,
                principalPaise = principalPaise,
                interestRateBps = interestRateBps,
                maturityDate = maturityDate,
                compoundingFrequency = compoundingFrequency,
                tags = tags,
                notes = notes.trim(),
                isArchived = existing?.isArchived ?: false,
                isDemoData = existing?.isDemoData ?: false,
                createdAt = existing?.createdAt ?: today,
                updatedAt = today
            )
            repository.upsertInvestment(entity)
            savedFlag.value = true
        }
    }

    fun computeValueFromUnit(quantityMicros: Long?, unitPricePaise: Long?): Long? {
        if (quantityMicros == null || unitPricePaise == null) return null
        val qty = java.math.BigDecimal.valueOf(quantityMicros)
            .divide(java.math.BigDecimal(1_000_000))
        return qty.multiply(java.math.BigDecimal.valueOf(unitPricePaise))
            .setScale(0, java.math.RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun formatPaiseForField(paise: Long?): String {
        if (paise == null) return ""
        return CurrencyFormatter.paiseToRupees(paise).stripTrailingZeros().toPlainString()
    }
}
