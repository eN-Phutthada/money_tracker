package com.phutthada.moneytracker.data.backup

import com.phutthada.moneytracker.core.security.PinHasher
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.backup.ExportCsvUseCase
import com.phutthada.moneytracker.domain.usecase.backup.ExportJsonBackupUseCase
import com.phutthada.moneytracker.domain.usecase.backup.ImportJsonBackupUseCase
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlutterBackupCompatibilityTest {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    @Test
    fun parsesFlutterV2JsonBackupAndRoundTrips() = runTest {
        val flutterJson = """
            {
              "version": "2.0.0",
              "exportedAt": "2026-11-30T14:00:00.000",
              "budgetPlan": {
                "plannedIncome": 60000.0,
                "targetDailyAllowance": 420.0,
                "targetMonthlySavings": 15000.0,
                "plannedFixedCosts": 12000.0,
                "pendingSalary": 5000.0,
                "autoSyncFixedWithSchedules": true
              },
              "transactions": [
                {
                  "id": "tx_100",
                  "title": "SPayLater Phone",
                  "amount": 1250.5,
                  "type": "expense",
                  "costNature": "variable",
                  "categoryName": "Shopping",
                  "date": "2026-11-15T18:30:00.000",
                  "note": "Ref 1234",
                  "isInstallment": true,
                  "installmentPlanId": "plan_1",
                  "currentInstallment": 2,
                  "totalInstallments": 6,
                  "installmentTotalAmount": 7503.0,
                  "lenderName": "ShopeePay"
                },
                {
                  "id": "tx_101",
                  "title": "ETF Buy",
                  "amount": 5000.0,
                  "type": "savingsInvestment",
                  "costNature": "notApplicable",
                  "categoryName": "Investment",
                  "date": "2026-11-01T09:00:00Z"
                }
              ],
              "scheduledPayments": [
                {
                  "id": "sch_1",
                  "title": "Fiber Net",
                  "amount": 599.0,
                  "type": "expense",
                  "costNature": "fixed",
                  "categoryName": "Utilities",
                  "frequency": "oneTime",
                  "startDate": "2026-11-01T09:00:00",
                  "nextDueDate": "2026-11-28T09:00:00",
                  "autoRecord": true,
                  "status": "active",
                  "reminderDaysBefore": 2
                }
              ]
            }
        """.trimIndent()

        val txRepo = InMemoryTxRepo()
        val schedRepo = InMemorySchedRepo()
        val budgetRepo = InMemoryBudgetRepo()
        val importUseCase = ImportJsonBackupUseCase(txRepo, budgetRepo, schedRepo, json)
        val exportUseCase = ExportJsonBackupUseCase(txRepo, budgetRepo, schedRepo, json)
        val csvUseCase = ExportCsvUseCase(txRepo)

        val restored = importUseCase(flutterJson)
        assertNotNull(restored)
        assertEquals(60000.0, budgetRepo.getBudgetPlan().plannedIncome, 0.001)
        assertTrue(budgetRepo.getBudgetPlan().autoSyncFixedWithSchedules)

        val txList = txRepo.getAllTransactions()
        assertEquals(2, txList.size)
        assertTrue(txList[0].isInstallment)
        assertEquals(2, txList[0].currentInstallment)
        assertEquals(TransactionType.SAVINGS_INVESTMENT, txList[1].type)
        assertEquals(CostNature.NOT_APPLICABLE, txList[1].costNature)

        val schedList = schedRepo.getAllScheduledPayments()
        assertEquals(1, schedList.size)
        assertEquals(ScheduleFrequency.ONE_TIME, schedList[0].frequency)
        assertEquals(ScheduledPaymentStatus.ACTIVE, schedList[0].status)

        val reEncoded = exportUseCase(LocalDateTime.of(2026, 12, 1, 10, 0))
        val reDecoded = importUseCase.decode(reEncoded)!!
        assertEquals(2, reDecoded.transactions!!.size)
        assertEquals(1, reDecoded.scheduledPayments!!.size)

        val csv = csvUseCase()
        assertTrue(csv.contains("savingsInvestment"))
        assertTrue(csv.contains("SPayLater Phone"))
    }

    @Test
    fun pinHasherVerifiesValidPinAndRejectsWrongPin() {
        val hasher = PinHasher()
        val hashed = hasher.hashPin("246810")
        assertTrue(hasher.verifyPin("246810", hashed.hashBase64, hashed.saltBase64))
        assertFalse(hasher.verifyPin("000000", hashed.hashBase64, hashed.saltBase64))
        assertFalse(hasher.verifyPin("246810", null, hashed.saltBase64))
    }

    private class InMemoryTxRepo : TransactionRepository {
        private val data = MutableStateFlow<List<Transaction>>(emptyList())
        override fun observeTransactions(): Flow<List<Transaction>> = data
        override suspend fun getAllTransactions(): List<Transaction> = data.value
        override suspend fun upsert(item: Transaction) {
            data.value = data.value.filterNot { it.id == item.id } + item
        }
        override suspend fun upsertAll(items: List<Transaction>) = items.forEach { upsert(it) }
        override suspend fun deleteById(id: String) {
            data.value = data.value.filterNot { it.id == id }
        }
        override suspend fun replaceAll(items: List<Transaction>) {
            data.value = items
        }
        override suspend fun clearAll() {
            data.value = emptyList()
        }
    }

    private class InMemorySchedRepo : ScheduledPaymentRepository {
        private val data = MutableStateFlow<List<ScheduledPayment>>(emptyList())
        override fun observeScheduledPayments(): Flow<List<ScheduledPayment>> = data
        override suspend fun getAllScheduledPayments(): List<ScheduledPayment> = data.value
        override suspend fun getById(id: String): ScheduledPayment? = data.value.firstOrNull { it.id == id }
        override suspend fun upsert(item: ScheduledPayment) {
            data.value = data.value.filterNot { it.id == item.id } + item
        }
        override suspend fun upsertAll(items: List<ScheduledPayment>) = items.forEach { upsert(it) }
        override suspend fun deleteById(id: String) {
            data.value = data.value.filterNot { it.id == id }
        }
        override suspend fun replaceAll(items: List<ScheduledPayment>) {
            data.value = items
        }
        override suspend fun clearAll() {
            data.value = emptyList()
        }
    }

    private class InMemoryBudgetRepo : BudgetRepository {
        private val data = MutableStateFlow(BudgetPlan())
        override fun observeBudgetPlan(): Flow<BudgetPlan> = data
        override suspend fun getBudgetPlan(): BudgetPlan = data.value
        override suspend fun saveBudgetPlan(plan: BudgetPlan) {
            data.value = plan
        }
    }
}
