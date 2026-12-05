package dev.arya.investmenttracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.Portfolio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppShellState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val portfolios: List<Portfolio> = emptyList(),
    val activePortfolio: Portfolio? = null,
    val isBiometricUnlocked: Boolean = true
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val wealthRepository: WealthRepository
) : ViewModel() {

    private val unlockedFlow = MutableStateFlow(false)
    private var initialLockEvaluated = false

    val uiState: StateFlow<AppShellState> = combine(
        preferencesRepository.preferencesFlow,
        wealthRepository.observeActivePortfolios(),
        unlockedFlow
    ) { prefs, portfolios, unlocked ->
        if (!initialLockEvaluated) {
            initialLockEvaluated = true
            unlockedFlow.value = !prefs.biometricLockEnabled
        }
        val activePortfolio = portfolios.firstOrNull { it.id == prefs.activePortfolioId }
            ?: portfolios.firstOrNull()

        if (activePortfolio != null && prefs.activePortfolioId != activePortfolio.id) {
            viewModelScope.launch {
                preferencesRepository.setActivePortfolioId(activePortfolio.id)
            }
        }

        AppShellState(
            isReady = true,
            preferences = prefs,
            portfolios = portfolios,
            activePortfolio = activePortfolio,
            isBiometricUnlocked = !prefs.biometricLockEnabled || unlocked
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppShellState()
    )

    fun markUnlocked() {
        unlockedFlow.value = true
    }

    fun selectPortfolio(portfolioId: String) {
        viewModelScope.launch {
            preferencesRepository.setActivePortfolioId(portfolioId)
        }
    }
}
