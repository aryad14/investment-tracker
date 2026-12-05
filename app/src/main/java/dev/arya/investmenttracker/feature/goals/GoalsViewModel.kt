package dev.arya.investmenttracker.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.calculator.AnalyticsEngine
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.GoalProjection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class GoalsUiState(
    val goals: List<GoalProjection> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: WealthRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<GoalsUiState> = combine(
        repository.observeGoals(),
        preferencesRepository.preferencesFlow
    ) { goals, prefs ->
        val today = LocalDate.now()
        GoalsUiState(
            goals = goals.map { AnalyticsEngine.projectGoal(it, today) },
            preferences = prefs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState())

    fun upsertGoal(
        existing: FinancialGoal?,
        name: String,
        categoryLabel: String,
        targetAmountPaise: Long,
        currentAmountPaise: Long,
        targetDate: LocalDate,
        expectedAnnualReturnBps: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.upsertGoal(
                FinancialGoal(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    portfolioId = existing?.portfolioId ?: uiState.value.preferences.activePortfolioId,
                    name = name.trim(),
                    categoryLabel = categoryLabel.trim().ifBlank { "Custom" },
                    targetAmountPaise = targetAmountPaise,
                    currentAmountPaise = currentAmountPaise,
                    targetDate = targetDate,
                    expectedAnnualReturnBps = expectedAnnualReturnBps,
                    notes = notes.trim(),
                    isCompleted = currentAmountPaise >= targetAmountPaise,
                    createdAt = existing?.createdAt ?: LocalDate.now()
                )
            )
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }
}
