package com.phutthada.moneytracker.data.repository

import com.phutthada.moneytracker.core.security.PinHasher
import com.phutthada.moneytracker.data.local.datastore.UserPreferencesDataStore
import com.phutthada.moneytracker.data.local.db.ScheduledPaymentDao
import com.phutthada.moneytracker.data.local.db.ScheduledPaymentEntity
import com.phutthada.moneytracker.data.local.db.TransactionDao
import com.phutthada.moneytracker.data.local.db.TransactionEntity
import com.phutthada.moneytracker.domain.model.AppLanguage
import com.phutthada.moneytracker.domain.model.AppThemeMode
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.SecurityState
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.UserSettings
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.SecurityRepository
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao,
) : TransactionRepository {
    override fun observeTransactions(): Flow<List<Transaction>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllTransactions(): List<Transaction> =
        dao.getAll().map { it.toDomain() }

    override suspend fun upsert(item: Transaction) {
        dao.upsert(TransactionEntity.fromDomain(item))
    }

    override suspend fun upsertAll(items: List<Transaction>) {
        dao.upsertAll(items.map { TransactionEntity.fromDomain(it) })
    }

    override suspend fun deleteById(id: String) {
        dao.deleteById(id)
    }

    override suspend fun replaceAll(items: List<Transaction>) {
        dao.replaceAll(items.map { TransactionEntity.fromDomain(it) })
    }

    override suspend fun clearAll() {
        dao.deleteAll()
    }
}

@Singleton
class ScheduledPaymentRepositoryImpl @Inject constructor(
    private val dao: ScheduledPaymentDao,
) : ScheduledPaymentRepository {
    override fun observeScheduledPayments(): Flow<List<ScheduledPayment>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllScheduledPayments(): List<ScheduledPayment> =
        dao.getAll().map { it.toDomain() }

    override suspend fun getById(id: String): ScheduledPayment? =
        dao.getById(id)?.toDomain()

    override suspend fun upsert(item: ScheduledPayment) {
        dao.upsert(ScheduledPaymentEntity.fromDomain(item))
    }

    override suspend fun upsertAll(items: List<ScheduledPayment>) {
        dao.upsertAll(items.map { ScheduledPaymentEntity.fromDomain(it) })
    }

    override suspend fun deleteById(id: String) {
        dao.deleteById(id)
    }

    override suspend fun replaceAll(items: List<ScheduledPayment>) {
        dao.replaceAll(items.map { ScheduledPaymentEntity.fromDomain(it) })
    }

    override suspend fun clearAll() {
        dao.deleteAll()
    }
}

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val prefs: UserPreferencesDataStore,
) : BudgetRepository {
    override fun observeBudgetPlan(): Flow<BudgetPlan> = prefs.budgetPlanFlow
    override suspend fun getBudgetPlan(): BudgetPlan = prefs.getBudgetPlan()
    override suspend fun saveBudgetPlan(plan: BudgetPlan) = prefs.saveBudgetPlan(plan)
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val prefs: UserPreferencesDataStore,
) : SettingsRepository {
    override fun observeSettings(): Flow<UserSettings> = prefs.userSettingsFlow
    override suspend fun setThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)
    override suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    override suspend fun setUserName(name: String) = prefs.setUserName(name)
    override suspend fun setSlipAutoSave(enabled: Boolean) = prefs.setSlipAutoSave(enabled)
}

@Singleton
class SecurityRepositoryImpl @Inject constructor(
    private val prefs: UserPreferencesDataStore,
    private val pinHasher: PinHasher,
) : SecurityRepository {
    private val sessionLocked = MutableStateFlow<Boolean?>(null)
    private val lastActiveEpoch = MutableStateFlow<Long?>(null)

    override fun observeSecurityState(): Flow<SecurityState> =
        combine(
            prefs.securityDataFlow,
            sessionLocked,
            lastActiveEpoch,
        ) { stored, runtimeLocked, activeAt ->
            val pinActive = stored.isPinEnabled && !stored.pinHash.isNullOrBlank()
            val effectiveLocked = if (!pinActive) false else (runtimeLocked ?: true)
            SecurityState(
                isPinEnabled = pinActive,
                isBiometricsEnabled = stored.isBiometricsEnabled && pinActive,
                isLocked = effectiveLocked,
                lastActiveEpochMillis = activeAt,
            )
        }

    override suspend fun setPin(pin: String) {
        val hashed = pinHasher.hashPin(pin)
        prefs.savePinCredentials(hashed.hashBase64, hashed.saltBase64)
        sessionLocked.value = false
    }

    override suspend fun verifyPin(pin: String): Boolean {
        val stored = prefs.getSecurityData()
        val matched = pinHasher.verifyPin(pin, stored.pinHash, stored.pinSalt)
        if (matched) {
            sessionLocked.value = false
            lastActiveEpoch.value = System.currentTimeMillis()
        }
        return matched
    }

    override suspend fun clearPin() {
        prefs.clearPinCredentials()
        sessionLocked.value = false
    }

    override suspend fun setBiometricsEnabled(enabled: Boolean) {
        prefs.setBiometricsEnabled(enabled)
    }

    override fun lock() {
        sessionLocked.value = true
    }

    override fun unlock() {
        sessionLocked.value = false
        lastActiveEpoch.value = System.currentTimeMillis()
    }

    override fun markActive(epochMillis: Long) {
        lastActiveEpoch.value = epochMillis
    }
}
