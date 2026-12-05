package dev.arya.investmenttracker.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.Portfolio
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: WealthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    fun createFirstPortfolio(name: String, description: String) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Personal Portfolio" }
            val portfolioId = UUID.randomUUID().toString()
            repository.upsertPortfolio(
                Portfolio(
                    id = portfolioId,
                    name = cleanName,
                    description = description.trim(),
                    createdAt = LocalDate.now(),
                    sortOrder = 0
                )
            )
            preferencesRepository.setActivePortfolioId(portfolioId)
            preferencesRepository.setDemoMode(false)
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun startWithDemoPortfolio() {
        viewModelScope.launch {
            val demoId = repository.createDemoPortfolio()
            preferencesRepository.setActivePortfolioId(demoId)
            preferencesRepository.setDemoMode(true)
            preferencesRepository.setOnboardingCompleted(true)
        }
    }
}
