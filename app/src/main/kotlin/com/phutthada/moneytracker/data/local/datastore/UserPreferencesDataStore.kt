package com.phutthada.moneytracker.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.phutthada.moneytracker.domain.model.AppLanguage
import com.phutthada.moneytracker.domain.model.AppThemeMode
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.UserSettings
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class StoredSecurityData(
    val isPinEnabled: Boolean,
    val isBiometricsEnabled: Boolean,
    val pinHash: String?,
    val pinSalt: String?,
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val PLANNED_INCOME = doublePreferencesKey("budget_planned_income")
        val TARGET_DAILY_ALLOWANCE = doublePreferencesKey("budget_target_daily_allowance")
        val TARGET_MONTHLY_SAVINGS = doublePreferencesKey("budget_target_monthly_savings")
        val PLANNED_FIXED_COSTS = doublePreferencesKey("budget_planned_fixed_costs")
        val PENDING_SALARY = doublePreferencesKey("budget_pending_salary")
        val AUTO_SYNC_FIXED = booleanPreferencesKey("budget_auto_sync_fixed")

        val THEME_MODE = stringPreferencesKey("settings_theme_mode")
        val LANGUAGE = stringPreferencesKey("settings_language")
        val USER_NAME = stringPreferencesKey("settings_user_name")
        val SLIP_AUTO_SAVE = booleanPreferencesKey("settings_slip_auto_save")

        val PIN_ENABLED = booleanPreferencesKey("security_pin_enabled")
        val BIOMETRICS_ENABLED = booleanPreferencesKey("security_biometrics_enabled")
        val PIN_HASH = stringPreferencesKey("security_pin_hash")
        val PIN_SALT = stringPreferencesKey("security_pin_salt")
    }

    val budgetPlanFlow: Flow<BudgetPlan> = dataStore.data.map { prefs ->
        mapBudgetPlan(prefs)
    }

    suspend fun getBudgetPlan(): BudgetPlan = mapBudgetPlan(dataStore.data.first())

    suspend fun saveBudgetPlan(plan: BudgetPlan) {
        dataStore.edit { prefs ->
            prefs[Keys.PLANNED_INCOME] = plan.plannedIncome
            prefs[Keys.TARGET_DAILY_ALLOWANCE] = plan.targetDailyAllowance
            prefs[Keys.TARGET_MONTHLY_SAVINGS] = plan.targetMonthlySavings
            prefs[Keys.PLANNED_FIXED_COSTS] = plan.plannedFixedCosts
            prefs[Keys.PENDING_SALARY] = plan.pendingSalary
            prefs[Keys.AUTO_SYNC_FIXED] = plan.autoSyncFixedWithSchedules
        }
    }

    val userSettingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            themeMode = AppThemeMode.fromWireName(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            userName = prefs[Keys.USER_NAME] ?: "",
            slipAutoSave = prefs[Keys.SLIP_AUTO_SAVE] ?: false,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.wireName }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setUserName(name: String) {
        dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setSlipAutoSave(enabled: Boolean) {
        dataStore.edit { it[Keys.SLIP_AUTO_SAVE] = enabled }
    }

    val securityDataFlow: Flow<StoredSecurityData> = dataStore.data.map { prefs ->
        mapSecurity(prefs)
    }

    suspend fun getSecurityData(): StoredSecurityData = mapSecurity(dataStore.data.first())

    suspend fun savePinCredentials(hash: String, salt: String) {
        dataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPinCredentials() {
        dataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.BIOMETRICS_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setBiometricsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRICS_ENABLED] = enabled }
    }

    private fun mapBudgetPlan(prefs: Preferences): BudgetPlan = BudgetPlan(
        plannedIncome = prefs[Keys.PLANNED_INCOME] ?: 45000.0,
        targetDailyAllowance = prefs[Keys.TARGET_DAILY_ALLOWANCE] ?: 350.0,
        targetMonthlySavings = prefs[Keys.TARGET_MONTHLY_SAVINGS] ?: 10000.0,
        plannedFixedCosts = prefs[Keys.PLANNED_FIXED_COSTS] ?: 12500.0,
        pendingSalary = prefs[Keys.PENDING_SALARY] ?: 0.0,
        autoSyncFixedWithSchedules = prefs[Keys.AUTO_SYNC_FIXED] ?: false,
    )

    private fun mapSecurity(prefs: Preferences): StoredSecurityData = StoredSecurityData(
        isPinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
        isBiometricsEnabled = prefs[Keys.BIOMETRICS_ENABLED] ?: false,
        pinHash = prefs[Keys.PIN_HASH],
        pinSalt = prefs[Keys.PIN_SALT],
    )
}
