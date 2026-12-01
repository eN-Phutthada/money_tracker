package com.phutthada.moneytracker.domain.usecase.schedule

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
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduledPaymentAndRollbackTest {
    @Test
    fun monthEndClampingHandlesNonLeapAndLeapFebruaryAndRestoresOnRollback() {
        val nonLeapJan31 = ScheduledPayment(
            id = "m1",
            title = "Month End Bill",
            amount = 1500.0,
            categoryName = "Bills",
            frequency = ScheduleFrequency.MONTHLY,
            startDate = LocalDateTime.of(2025, 1, 31, 9, 0),
            nextDueDate = LocalDateTime.of(2025, 1, 31, 9, 0),
        )
        val febNonLeap = nonLeapJan31.calculateNextDueDate()
        assertEquals(LocalDateTime.of(2025, 2, 28, 9, 0), febNonLeap)
        val marNonLeap = nonLeapJan31.calculateNextDueDate(febNonLeap)
        assertEquals(LocalDateTime.of(2025, 3, 31, 9, 0), marNonLeap)
        assertEquals(
            LocalDateTime.of(2025, 2, 28, 9, 0),
            nonLeapJan31.calculatePreviousDueDate(marNonLeap),
        )

        val leapJan31 = nonLeapJan31.copy(
            startDate = LocalDateTime.of(2024, 1, 31, 9, 0),
            nextDueDate = LocalDateTime.of(2024, 1, 31, 9, 0),
        )
        assertEquals(LocalDateTime.of(2024, 2, 29, 9, 0), leapJan31.calculateNextDueDate())
    }

    @Test
    fun executeAndDeleteTransactionRollsBackRecurringAndOneTimeSchedules() = runTest {
        val txRepo = FakeTransactionRepository()
        val schedRepo = FakeScheduledPaymentRepository()
        val budgetRepo = FakeBudgetRepository()
        val syncUseCase = SyncFixedCostsWithSchedulesUseCase(budgetRepo, schedRepo)
        val executeUseCase = ExecuteScheduledPaymentUseCase(txRepo, schedRepo, syncUseCase)
        val rollbackUseCase = DeleteTransactionWithRollbackUseCase(txRepo, schedRepo, syncUseCase)

        val janDue = LocalDateTime.of(2026, 1, 31, 8, 30)
        val recurring = ScheduledPayment(
            id = "sched_rec",
            title = "Internet",
            amount = 699.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "Utilities",
            frequency = ScheduleFrequency.MONTHLY,
            startDate = janDue,
            nextDueDate = janDue,
        )
        schedRepo.upsert(recurring)

        val createdTx = executeUseCase(
            item = recurring,
            executionDate = janDue,
            now = janDue,
        )
        assertEquals("sched_rec", createdTx.scheduledPaymentId)
        assertEquals(janDue, createdTx.originalScheduledDueDate)

        val advanced = schedRepo.getById("sched_rec")!!
        assertEquals(LocalDateTime.of(2026, 2, 28, 8, 30), advanced.nextDueDate)
        assertEquals(janDue, advanced.previousDueDate)

        val reverted = rollbackUseCase(createdTx.id, today = janDue.toLocalDate())
        assertNotNull(reverted)
        assertEquals(janDue, reverted!!.nextDueDate)
        assertEquals(ScheduledPaymentStatus.ACTIVE, reverted.status)
        assertTrue(txRepo.getAllTransactions().isEmpty())

        // One-time schedule completes on execute and returns to ACTIVE on delete
        val oneTimeDue = LocalDateTime.of(2026, 3, 15, 10, 0)
        val oneTime = ScheduledPayment(
            id = "sched_once",
            title = "Tax Payment",
            amount = 4500.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "Tax",
            frequency = ScheduleFrequency.ONE_TIME,
            startDate = oneTimeDue,
            nextDueDate = oneTimeDue,
        )
        schedRepo.upsert(oneTime)

        val oneTimeTx = executeUseCase(oneTime, executionDate = oneTimeDue, now = oneTimeDue)
        assertEquals(ScheduledPaymentStatus.COMPLETED, schedRepo.getById("sched_once")!!.status)

        val revertedOneTime = rollbackUseCase(oneTimeTx.id, today = oneTimeDue.toLocalDate())
        assertEquals(ScheduledPaymentStatus.ACTIVE, revertedOneTime!!.status)
        assertEquals(oneTimeDue, revertedOneTime.nextDueDate)
    }

    private class FakeTransactionRepository : TransactionRepository {
        private val items = MutableStateFlow<List<Transaction>>(emptyList())
        override fun observeTransactions(): Flow<List<Transaction>> = items
        override suspend fun getAllTransactions(): List<Transaction> = items.value
        override suspend fun upsert(item: Transaction) {
            items.value = items.value.filterNot { it.id == item.id } + item
        }
        override suspend fun upsertAll(items: List<Transaction>) {
            items.forEach { upsert(it) }
        }
        override suspend fun deleteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun replaceAll(items: List<Transaction>) {
            this.items.value = items
        }
        override suspend fun clearAll() {
            items.value = emptyList()
        }
    }

    private class FakeScheduledPaymentRepository : ScheduledPaymentRepository {
        private val items = MutableStateFlow<List<ScheduledPayment>>(emptyList())
        override fun observeScheduledPayments(): Flow<List<ScheduledPayment>> = items
        override suspend fun getAllScheduledPayments(): List<ScheduledPayment> = items.value
        override suspend fun getById(id: String): ScheduledPayment? =
            items.value.firstOrNull { it.id == id }
        override suspend fun upsert(item: ScheduledPayment) {
            items.value = items.value.filterNot { it.id == item.id } + item
        }
        override suspend fun upsertAll(items: List<ScheduledPayment>) {
            items.forEach { upsert(it) }
        }
        override suspend fun deleteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun replaceAll(items: List<ScheduledPayment>) {
            this.items.value = items
        }
        override suspend fun clearAll() {
            items.value = emptyList()
        }
    }

    private class FakeBudgetRepository : BudgetRepository {
        private val plan = MutableStateFlow(BudgetPlan())
        override fun observeBudgetPlan(): Flow<BudgetPlan> = plan
        override suspend fun getBudgetPlan(): BudgetPlan = plan.value
        override suspend fun saveBudgetPlan(plan: BudgetPlan) {
            this.plan.value = plan
        }
    }
}
