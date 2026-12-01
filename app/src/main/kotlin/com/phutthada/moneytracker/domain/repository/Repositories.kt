package com.phutthada.moneytracker.domain.repository

import com.phutthada.moneytracker.domain.model.AppLanguage
import com.phutthada.moneytracker.domain.model.AppThemeMode
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.SecurityState
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeTransactions(): Flow<List<Transaction>>
    suspend fun getAllTransactions(): List<Transaction>
    suspend fun upsert(item: Transaction)
    suspend fun upsertAll(items: List<Transaction>)
    suspend fun deleteById(id: String)
    suspend fun replaceAll(items: List<Transaction>)
    suspend fun clearAll()
}

interface ScheduledPaymentRepository {
    fun observeScheduledPayments(): Flow<List<ScheduledPayment>>
    suspend fun getAllScheduledPayments(): List<ScheduledPayment>
    suspend fun getById(id: String): ScheduledPayment?
    suspend fun upsert(item: ScheduledPayment)
    suspend fun upsertAll(items: List<ScheduledPayment>)
    suspend fun deleteById(id: String)
    suspend fun replaceAll(items: List<ScheduledPayment>)
    suspend fun clearAll()
}

interface BudgetRepository {
    fun observeBudgetPlan(): Flow<BudgetPlan>
    suspend fun getBudgetPlan(): BudgetPlan
    suspend fun saveBudgetPlan(plan: BudgetPlan)
}

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setUserName(name: String)
    suspend fun setSlipAutoSave(enabled: Boolean)
}

interface SecurityRepository {
    fun observeSecurityState(): Flow<SecurityState>
    suspend fun setPin(pin: String)
    suspend fun verifyPin(pin: String): Boolean
    suspend fun clearPin()
    suspend fun setBiometricsEnabled(enabled: Boolean)
    fun lock()
    fun unlock()
    fun markActive(epochMillis: Long = System.currentTimeMillis())
}
