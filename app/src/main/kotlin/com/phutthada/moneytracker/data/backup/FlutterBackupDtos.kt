package com.phutthada.moneytracker.data.backup

import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import java.time.LocalDateTime
import java.time.OffsetDateTime
import kotlinx.serialization.Serializable

@Serializable
data class FlutterBackupEnvelopeDto(
    val version: String = "2.0.0",
    val exportedAt: String? = null,
    val budgetPlan: BudgetPlanDto? = null,
    val transactions: List<TransactionDto>? = null,
    val scheduledPayments: List<ScheduledPaymentDto>? = null,
)

@Serializable
data class BudgetPlanDto(
    val plannedIncome: Double = 45000.0,
    val targetDailyAllowance: Double = 300.0,
    val targetMonthlySavings: Double = 10000.0,
    val plannedFixedCosts: Double = 12500.0,
    val pendingSalary: Double = 0.0,
    val autoSyncFixedWithSchedules: Boolean = false,
) {
    fun toDomain(): BudgetPlan = BudgetPlan(
        plannedIncome = plannedIncome,
        targetDailyAllowance = targetDailyAllowance,
        targetMonthlySavings = targetMonthlySavings,
        plannedFixedCosts = plannedFixedCosts,
        pendingSalary = pendingSalary,
        autoSyncFixedWithSchedules = autoSyncFixedWithSchedules,
    )

    companion object {
        fun fromDomain(plan: BudgetPlan): BudgetPlanDto = BudgetPlanDto(
            plannedIncome = plan.plannedIncome,
            targetDailyAllowance = plan.targetDailyAllowance,
            targetMonthlySavings = plan.targetMonthlySavings,
            plannedFixedCosts = plan.plannedFixedCosts,
            pendingSalary = plan.pendingSalary,
            autoSyncFixedWithSchedules = plan.autoSyncFixedWithSchedules,
        )
    }
}

@Serializable
data class TransactionDto(
    val id: String? = null,
    val title: String? = null,
    val amount: Double = 0.0,
    val type: String? = null,
    val costNature: String? = null,
    val categoryName: String? = null,
    val date: String? = null,
    val note: String? = null,
    val scheduledPaymentId: String? = null,
    val originalScheduledDueDate: String? = null,
    val imagePath: String? = null,
    val isInstallment: Boolean = false,
    val installmentPlanId: String? = null,
    val currentInstallment: Int? = null,
    val totalInstallments: Int? = null,
    val installmentTotalAmount: Double? = null,
    val lenderName: String? = null,
) {
    fun toDomain(fallbackId: String): Transaction = Transaction(
        id = id?.takeIf { it.isNotBlank() } ?: fallbackId,
        title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
        amount = amount,
        type = TransactionType.fromWireName(type),
        costNature = CostNature.fromWireName(costNature),
        categoryName = categoryName?.takeIf { it.isNotBlank() } ?: "General",
        date = parseFlexibleIsoDateTime(date) ?: LocalDateTime.now(),
        note = note,
        scheduledPaymentId = scheduledPaymentId,
        originalScheduledDueDate = parseFlexibleIsoDateTime(originalScheduledDueDate),
        imagePath = imagePath,
        isInstallment = isInstallment,
        installmentPlanId = installmentPlanId,
        currentInstallment = currentInstallment,
        totalInstallments = totalInstallments,
        installmentTotalAmount = installmentTotalAmount,
        lenderName = lenderName,
    )

    companion object {
        fun fromDomain(item: Transaction): TransactionDto = TransactionDto(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.wireName,
            costNature = item.costNature.wireName,
            categoryName = item.categoryName,
            date = item.date.toString(),
            note = item.note,
            scheduledPaymentId = item.scheduledPaymentId,
            originalScheduledDueDate = item.originalScheduledDueDate?.toString(),
            imagePath = item.imagePath,
            isInstallment = item.isInstallment,
            installmentPlanId = item.installmentPlanId,
            currentInstallment = item.currentInstallment,
            totalInstallments = item.totalInstallments,
            installmentTotalAmount = item.installmentTotalAmount,
            lenderName = item.lenderName,
        )
    }
}

@Serializable
data class ScheduledPaymentDto(
    val id: String? = null,
    val title: String? = null,
    val amount: Double = 0.0,
    val type: String? = null,
    val costNature: String? = null,
    val categoryName: String? = null,
    val frequency: String? = null,
    val startDate: String? = null,
    val nextDueDate: String? = null,
    val endDate: String? = null,
    val autoRecord: Boolean = false,
    val status: String? = null,
    val note: String? = null,
    val lastExecutedDate: String? = null,
    val previousDueDate: String? = null,
    val reminderDaysBefore: Int = 1,
) {
    fun toDomain(fallbackId: String): ScheduledPayment = ScheduledPayment(
        id = id?.takeIf { it.isNotBlank() } ?: fallbackId,
        title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
        amount = amount,
        type = TransactionType.fromWireName(type),
        costNature = CostNature.fromWireName(costNature),
        categoryName = categoryName?.takeIf { it.isNotBlank() } ?: "General",
        frequency = ScheduleFrequency.fromWireName(frequency),
        startDate = parseFlexibleIsoDateTime(startDate) ?: LocalDateTime.now(),
        nextDueDate = parseFlexibleIsoDateTime(nextDueDate) ?: LocalDateTime.now(),
        endDate = parseFlexibleIsoDateTime(endDate),
        autoRecord = autoRecord,
        status = ScheduledPaymentStatus.fromWireName(status),
        note = note,
        lastExecutedDate = parseFlexibleIsoDateTime(lastExecutedDate),
        previousDueDate = parseFlexibleIsoDateTime(previousDueDate),
        reminderDaysBefore = reminderDaysBefore,
    )

    companion object {
        fun fromDomain(item: ScheduledPayment): ScheduledPaymentDto = ScheduledPaymentDto(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.wireName,
            costNature = item.costNature.wireName,
            categoryName = item.categoryName,
            frequency = item.frequency.wireName,
            startDate = item.startDate.toString(),
            nextDueDate = item.nextDueDate.toString(),
            endDate = item.endDate?.toString(),
            autoRecord = item.autoRecord,
            status = item.status.wireName,
            note = item.note,
            lastExecutedDate = item.lastExecutedDate?.toString(),
            previousDueDate = item.previousDueDate?.toString(),
            reminderDaysBefore = item.reminderDaysBefore,
        )
    }
}

private fun parseFlexibleIsoDateTime(raw: String?): LocalDateTime? {
    if (raw.isNullOrBlank()) return null
    return runCatching { LocalDateTime.parse(raw) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(raw).toLocalDateTime() }.getOrNull()
}
