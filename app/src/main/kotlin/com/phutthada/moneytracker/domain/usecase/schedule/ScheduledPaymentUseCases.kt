package com.phutthada.moneytracker.domain.usecase.schedule

import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

class ExecuteScheduledPaymentUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) {
    suspend operator fun invoke(
        item: ScheduledPayment,
        executionDate: LocalDateTime? = null,
        now: LocalDateTime = LocalDateTime.now(),
    ): Transaction {
        val execDate = executionDate ?: if (item.isDue(now.toLocalDate())) now else item.nextDueDate
        val createdTx = Transaction(
            id = "tx_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = item.title,
            amount = item.amount,
            type = item.type,
            costNature = item.costNature,
            categoryName = item.categoryName,
            date = execDate,
            note = item.note,
            scheduledPaymentId = item.id,
            originalScheduledDueDate = item.nextDueDate,
        )
        transactionRepository.upsert(createdTx)

        val updatedSchedule = if (item.frequency == ScheduleFrequency.ONE_TIME) {
            item.copy(
                status = ScheduledPaymentStatus.COMPLETED,
                lastExecutedDate = now,
                previousDueDate = item.nextDueDate,
            )
        } else {
            item.copy(
                nextDueDate = item.calculateNextDueDate(execDate),
                lastExecutedDate = now,
                previousDueDate = item.nextDueDate,
            )
        }
        scheduledPaymentRepository.upsert(updatedSchedule)
        syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled(now.toLocalDate())
        return createdTx
    }
}

class DeleteTransactionWithRollbackUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) {
    /**
     * Deletes a transaction and rolls back its linked scheduled payment (if any).
     * Returns the reverted ScheduledPayment if rollback occurred, or null otherwise.
     */
    suspend operator fun invoke(
        transactionId: String,
        today: LocalDate = LocalDate.now(),
    ): ScheduledPayment? {
        val allTransactions = transactionRepository.getAllTransactions()
        val tx = allTransactions.firstOrNull { it.id == transactionId } ?: return null

        transactionRepository.deleteById(transactionId)

        val allSchedules = scheduledPaymentRepository.getAllScheduledPayments()
        val linkedSchedule = if (tx.scheduledPaymentId != null) {
            allSchedules.firstOrNull { it.id == tx.scheduledPaymentId }
        } else {
            allSchedules.firstOrNull { p ->
                p.title == tx.title &&
                    p.amount == tx.amount &&
                    p.type == tx.type &&
                    p.lastExecutedDate != null &&
                    abs(ChronoUnit.DAYS.between(p.lastExecutedDate, tx.date)) <= 2L
            }
        } ?: return null

        val restoredDueDate = tx.originalScheduledDueDate
            ?: linkedSchedule.previousDueDate
            ?: linkedSchedule.calculatePreviousDueDate()

        val reverted = linkedSchedule.copy(
            nextDueDate = restoredDueDate,
            status = ScheduledPaymentStatus.ACTIVE,
        )
        scheduledPaymentRepository.upsert(reverted)
        syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled(today)
        return reverted
    }
}

class SkipScheduledPaymentUseCase @Inject constructor(
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) {
    suspend operator fun invoke(
        scheduleId: String,
        today: LocalDate = LocalDate.now(),
    ): ScheduledPayment? {
        val item = scheduledPaymentRepository.getById(scheduleId) ?: return null
        val updated = if (item.frequency == ScheduleFrequency.ONE_TIME) {
            item.copy(
                status = ScheduledPaymentStatus.COMPLETED,
                previousDueDate = item.nextDueDate,
            )
        } else {
            item.copy(
                nextDueDate = item.calculateNextDueDate(),
                previousDueDate = item.nextDueDate,
            )
        }
        scheduledPaymentRepository.upsert(updated)
        syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled(today)
        return updated
    }
}

class ProcessDueAutoPaymentsUseCase @Inject constructor(
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val executeScheduledPaymentUseCase: ExecuteScheduledPaymentUseCase,
) {
    suspend operator fun invoke(now: LocalDateTime = LocalDateTime.now()): Int {
        val today = now.toLocalDate()
        val dueItems = scheduledPaymentRepository.getAllScheduledPayments()
            .filter { it.isActive && it.autoRecord && it.isDue(today) }
        var executedCount = 0
        for (item in dueItems) {
            executeScheduledPaymentUseCase(
                item = item,
                executionDate = item.nextDueDate,
                now = now,
            )
            executedCount++
        }
        return executedCount
    }
}

class SyncFixedCostsWithSchedulesUseCase @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
) {
    suspend fun syncIfAutoEnabled(today: LocalDate = LocalDate.now()) {
        val plan = budgetRepository.getBudgetPlan()
        if (!plan.autoSyncFixedWithSchedules) return
        val total = scheduledPaymentRepository.getAllScheduledPayments()
            .filter { it.isFixedExpense }
            .sumOf { it.monthlyEquivalentAmount(today) }
        if (abs(plan.plannedFixedCosts - total) >= 0.01) {
            budgetRepository.saveBudgetPlan(plan.copy(plannedFixedCosts = total))
        }
    }

    suspend fun syncNow(today: LocalDate = LocalDate.now()): Double {
        val total = scheduledPaymentRepository.getAllScheduledPayments()
            .filter { it.isFixedExpense }
            .sumOf { it.monthlyEquivalentAmount(today) }
        val plan = budgetRepository.getBudgetPlan()
        budgetRepository.saveBudgetPlan(plan.copy(plannedFixedCosts = total))
        return total
    }
}
