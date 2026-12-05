package dev.arya.investmenttracker.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.arya.investmenttracker.core.database.entity.BackupMetadataEntity
import dev.arya.investmenttracker.core.datastore.UserPreferences
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import dev.arya.investmenttracker.core.designsystem.ThemePreference
import dev.arya.investmenttracker.core.security.BiometricAuthManager
import dev.arya.investmenttracker.data.backup.BackupManager
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.domain.model.BackupPayload
import dev.arya.investmenttracker.domain.model.RestorePreview
import dev.arya.investmenttracker.worker.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val backupHistory: List<BackupMetadataEntity> = emptyList(),
    val canUseBiometrics: Boolean = false,
    val pendingBackupContentToExport: Pair<String, String>? = null, // filename to content
    val pendingRestorePair: Pair<BackupPayload?, RestorePreview>? = null,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val wealthRepository: WealthRepository,
    private val backupManager: BackupManager,
    private val biometricAuthManager: BiometricAuthManager
) : ViewModel() {

    private val pendingExport = MutableStateFlow<Pair<String, String>?>(null)
    private val pendingRestore = MutableStateFlow<Pair<BackupPayload?, RestorePreview>?>(null)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        wealthRepository.observeBackupHistory(),
        pendingExport,
        pendingRestore,
        message
    ) { prefs, history, exportPair, restorePair, msg ->
        SettingsUiState(
            preferences = prefs,
            backupHistory = history,
            canUseBiometrics = biometricAuthManager.canAuthenticate(),
            pendingBackupContentToExport = exportPair,
            pendingRestorePair = restorePair,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(theme: ThemePreference) = viewModelScope.launch {
        preferencesRepository.setThemePreference(theme)
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setDynamicColor(enabled)
    }

    fun setCompactCurrency(compact: Boolean) = viewModelScope.launch {
        preferencesRepository.setCompactCurrency(compact)
    }

    fun setShowDecimals(show: Boolean) = viewModelScope.launch {
        preferencesRepository.setShowDecimals(show)
    }

    fun setFinancialYearStartMonth(month: Int) = viewModelScope.launch {
        preferencesRepository.setFinancialYearStartMonth(month)
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setHapticsEnabled(enabled)
    }

    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setReducedMotion(enabled)
    }

    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBiometricLockEnabled(enabled)
    }

    fun setDailyReminder(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setDailyReminder(enabled)
        ReminderScheduler.updateSchedule(context, enabled)
    }

    fun toggleDemoMode(enable: Boolean) = viewModelScope.launch {
        if (enable) {
            val demoId = wealthRepository.createDemoPortfolio()
            preferencesRepository.setDemoMode(true)
            preferencesRepository.setActivePortfolioId(demoId)
            message.value = "Demo portfolio added (labelled [Demo]). Real portfolios remain untouched."
        } else {
            wealthRepository.clearDemoData()
            preferencesRepository.setDemoMode(false)
            val fallbackId = wealthRepository.ensureDefaultPortfolioIfEmpty()
            preferencesRepository.setActivePortfolioId(fallbackId)
            message.value = "Demo data cleared."
        }
    }

    fun prepareBackupExport(encrypted: Boolean) = viewModelScope.launch {
        runCatching {
            backupManager.createBackup(encryptWithKeystore = encrypted)
        }.onSuccess { content ->
            val ext = if (encrypted) "pwenc" else "json"
            val name = "personal_wealth_backup_${System.currentTimeMillis()}.$ext"
            preferencesRepository.setLastBackupMillis(System.currentTimeMillis())
            pendingExport.value = name to content
        }.onFailure { ex ->
            message.value = "Backup failed: ${ex.message}"
        }
    }

    fun consumePendingExport() {
        pendingExport.value = null
    }

    fun inspectBackupForRestore(rawContent: String) = viewModelScope.launch {
        val preview = backupManager.parseAndPreview(rawContent)
        pendingRestore.value = preview
    }

    fun confirmRestore(replaceExisting: Boolean) = viewModelScope.launch {
        val payload = pendingRestore.value?.first
        if (payload == null) {
            pendingRestore.value = null
            return@launch
        }
        runCatching {
            backupManager.restoreBackup(payload, replaceExisting)
        }.onSuccess {
            val firstPortfolio = payload.portfolios.firstOrNull()?.id
            if (firstPortfolio != null) preferencesRepository.setActivePortfolioId(firstPortfolio)
            pendingRestore.value = null
            message.value = "Backup restored successfully (${payload.investments.size} investments)."
        }.onFailure { ex ->
            pendingRestore.value = null
            message.value = "Restore failed safely (rolled back): ${ex.message}"
        }
    }

    fun dismissRestorePreview() {
        pendingRestore.value = null
    }

    fun clearMessage() {
        message.value = null
    }
}
