package dev.arya.investmenttracker.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.arya.investmenttracker.core.designsystem.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "personal_wealth_prefs"
)

data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    val compactCurrency: Boolean = false,
    val showDecimals: Boolean = true,
    val financialYearStartMonth: Int = 4,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isDemoMode: Boolean = false,
    val activePortfolioId: String? = null,
    val dailyReminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val lastBackupEpochMillis: Long? = null
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COMPACT_CURRENCY = booleanPreferencesKey("compact_currency")
        val SHOW_DECIMALS = booleanPreferencesKey("show_decimals")
        val FY_START_MONTH = intPreferencesKey("fy_start_month")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val IS_DEMO_MODE = booleanPreferencesKey("is_demo_mode")
        val ACTIVE_PORTFOLIO_ID = stringPreferencesKey("active_portfolio_id")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            themePreference = prefs[Keys.THEME]?.let {
                runCatching { ThemePreference.valueOf(it) }.getOrDefault(ThemePreference.SYSTEM)
            } ?: ThemePreference.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            compactCurrency = prefs[Keys.COMPACT_CURRENCY] ?: false,
            showDecimals = prefs[Keys.SHOW_DECIMALS] ?: true,
            financialYearStartMonth = prefs[Keys.FY_START_MONTH] ?: 4,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            isDemoMode = prefs[Keys.IS_DEMO_MODE] ?: false,
            activePortfolioId = prefs[Keys.ACTIVE_PORTFOLIO_ID],
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            lastBackupEpochMillis = prefs[Keys.LAST_BACKUP_MILLIS]
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.userPreferencesDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setCompactCurrency(compact: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.COMPACT_CURRENCY] = compact }
    }

    suspend fun setShowDecimals(show: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SHOW_DECIMALS] = show }
    }

    suspend fun setFinancialYearStartMonth(month: Int) {
        context.userPreferencesDataStore.edit { it[Keys.FY_START_MONTH] = month.coerceIn(1, 12) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDemoMode(isDemo: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.IS_DEMO_MODE] = isDemo }
    }

    suspend fun setActivePortfolioId(portfolioId: String?) {
        context.userPreferencesDataStore.edit {
            if (portfolioId == null) it.remove(Keys.ACTIVE_PORTFOLIO_ID)
            else it[Keys.ACTIVE_PORTFOLIO_ID] = portfolioId
        }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int = 20, minute: Int = 0) {
        context.userPreferencesDataStore.edit {
            it[Keys.DAILY_REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.userPreferencesDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }
}
