package com.phutthada.moneytracker.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import java.time.LocalDateTime

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String,
    val costNature: String,
    val categoryName: String,
    val dateIso: String,
    val note: String?,
    val scheduledPaymentId: String?,
    val originalScheduledDueDateIso: String?,
    val imagePath: String?,
    val isInstallment: Boolean,
    val installmentPlanId: String?,
    val currentInstallment: Int?,
    val totalInstallments: Int?,
    val installmentTotalAmount: Double?,
    val lenderName: String?,
) {
    fun toDomain(): Transaction = Transaction(
        id = id,
        title = title,
        amount = amount,
        type = TransactionType.fromWireName(type),
        costNature = CostNature.fromWireName(costNature),
        categoryName = categoryName,
        date = parseIsoDateTime(dateIso) ?: LocalDateTime.now(),
        note = note,
        scheduledPaymentId = scheduledPaymentId,
        originalScheduledDueDate = parseIsoDateTime(originalScheduledDueDateIso),
        imagePath = imagePath,
        isInstallment = isInstallment,
        installmentPlanId = installmentPlanId,
        currentInstallment = currentInstallment,
        totalInstallments = totalInstallments,
        installmentTotalAmount = installmentTotalAmount,
        lenderName = lenderName,
    )

    companion object {
        fun fromDomain(item: Transaction): TransactionEntity = TransactionEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.wireName,
            costNature = item.costNature.wireName,
            categoryName = item.categoryName,
            dateIso = item.date.toString(),
            note = item.note,
            scheduledPaymentId = item.scheduledPaymentId,
            originalScheduledDueDateIso = item.originalScheduledDueDate?.toString(),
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

@Entity(tableName = "scheduled_payments")
data class ScheduledPaymentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String,
    val costNature: String,
    val categoryName: String,
    val frequency: String,
    val startDateIso: String,
    val nextDueDateIso: String,
    val endDateIso: String?,
    val autoRecord: Boolean,
    val status: String,
    val note: String?,
    val lastExecutedDateIso: String?,
    val previousDueDateIso: String?,
    val reminderDaysBefore: Int,
) {
    fun toDomain(): ScheduledPayment = ScheduledPayment(
        id = id,
        title = title,
        amount = amount,
        type = TransactionType.fromWireName(type),
        costNature = CostNature.fromWireName(costNature),
        categoryName = categoryName,
        frequency = ScheduleFrequency.fromWireName(frequency),
        startDate = parseIsoDateTime(startDateIso) ?: LocalDateTime.now(),
        nextDueDate = parseIsoDateTime(nextDueDateIso) ?: LocalDateTime.now(),
        endDate = parseIsoDateTime(endDateIso),
        autoRecord = autoRecord,
        status = ScheduledPaymentStatus.fromWireName(status),
        note = note,
        lastExecutedDate = parseIsoDateTime(lastExecutedDateIso),
        previousDueDate = parseIsoDateTime(previousDueDateIso),
        reminderDaysBefore = reminderDaysBefore,
    )

    companion object {
        fun fromDomain(item: ScheduledPayment): ScheduledPaymentEntity = ScheduledPaymentEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.wireName,
            costNature = item.costNature.wireName,
            categoryName = item.categoryName,
            frequency = item.frequency.wireName,
            startDateIso = item.startDate.toString(),
            nextDueDateIso = item.nextDueDate.toString(),
            endDateIso = item.endDate?.toString(),
            autoRecord = item.autoRecord,
            status = item.status.wireName,
            note = item.note,
            lastExecutedDateIso = item.lastExecutedDate?.toString(),
            previousDueDateIso = item.previousDueDate?.toString(),
            reminderDaysBefore = item.reminderDaysBefore,
        )
    }
}

private fun parseIsoDateTime(raw: String?): LocalDateTime? {
    if (raw.isNullOrBlank()) return null
    return runCatching { LocalDateTime.parse(raw) }.getOrNull()
}
