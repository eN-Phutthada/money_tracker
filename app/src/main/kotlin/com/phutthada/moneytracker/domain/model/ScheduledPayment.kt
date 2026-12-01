package com.phutthada.moneytracker.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class ScheduleFrequency(val wireName: String) {
    ONE_TIME("oneTime"),
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly");

    companion object {
        fun fromWireName(value: String?): ScheduleFrequency =
            entries.firstOrNull { it.wireName == value } ?: MONTHLY
    }
}

enum class ScheduledPaymentStatus(val wireName: String) {
    ACTIVE("active"),
    PAUSED("paused"),
    COMPLETED("completed");

    companion object {
        fun fromWireName(value: String?): ScheduledPaymentStatus =
            entries.firstOrNull { it.wireName == value } ?: ACTIVE
    }
}

data class ScheduledPayment(
    val id: String,
    val title: String,
    val amount: Double,
    val type: TransactionType = TransactionType.EXPENSE,
    val costNature: CostNature = CostNature.FIXED,
    val categoryName: String,
    val frequency: ScheduleFrequency = ScheduleFrequency.MONTHLY,
    val startDate: LocalDateTime,
    val nextDueDate: LocalDateTime,
    val endDate: LocalDateTime? = null,
    val autoRecord: Boolean = false,
    val status: ScheduledPaymentStatus = ScheduledPaymentStatus.ACTIVE,
    val note: String? = null,
    val lastExecutedDate: LocalDateTime? = null,
    val previousDueDate: LocalDateTime? = null,
    val reminderDaysBefore: Int = 1,
) {
    val isActive: Boolean get() = status == ScheduledPaymentStatus.ACTIVE
    val isPaused: Boolean get() = status == ScheduledPaymentStatus.PAUSED
    val isCompleted: Boolean get() = status == ScheduledPaymentStatus.COMPLETED

    val isFixedExpense: Boolean
        get() = isActive && type == TransactionType.EXPENSE && costNature == CostNature.FIXED

    fun monthlyEquivalentAmount(today: LocalDate = LocalDate.now()): Double =
        when (frequency) {
            ScheduleFrequency.MONTHLY -> amount
            ScheduleFrequency.YEARLY -> amount / 12.0
            ScheduleFrequency.WEEKLY -> (amount * 52.0) / 12.0
            ScheduleFrequency.DAILY -> amount * 30.0
            ScheduleFrequency.ONE_TIME ->
                if (nextDueDate.year == today.year && nextDueDate.monthValue == today.monthValue) {
                    amount
                } else {
                    0.0
                }
        }

    fun isDue(today: LocalDate = LocalDate.now()): Boolean =
        !nextDueDate.toLocalDate().isAfter(today)

    fun daysUntilDue(today: LocalDate = LocalDate.now()): Int =
        ChronoUnit.DAYS.between(today, nextDueDate.toLocalDate()).toInt()

    fun isDueSoon(days: Int = 7, today: LocalDate = LocalDate.now()): Boolean {
        val diff = daysUntilDue(today)
        return diff in 0..days
    }

    fun calculateNextDueDate(fromDate: LocalDateTime = nextDueDate): LocalDateTime =
        when (frequency) {
            ScheduleFrequency.ONE_TIME -> fromDate
            ScheduleFrequency.DAILY -> fromDate.plusDays(1)
            ScheduleFrequency.WEEKLY -> fromDate.plusDays(7)
            ScheduleFrequency.MONTHLY -> {
                val nextMonth = YearMonth.from(fromDate).plusMonths(1)
                val targetDay = minOf(startDate.dayOfMonth, nextMonth.lengthOfMonth())
                LocalDateTime.of(
                    nextMonth.year,
                    nextMonth.monthValue,
                    targetDay,
                    fromDate.hour,
                    fromDate.minute,
                    fromDate.second,
                )
            }
            ScheduleFrequency.YEARLY -> {
                val targetYear = fromDate.year + 1
                val ym = YearMonth.of(targetYear, startDate.monthValue)
                val targetDay = minOf(startDate.dayOfMonth, ym.lengthOfMonth())
                LocalDateTime.of(
                    targetYear,
                    startDate.monthValue,
                    targetDay,
                    fromDate.hour,
                    fromDate.minute,
                    fromDate.second,
                )
            }
        }

    fun calculatePreviousDueDate(fromDate: LocalDateTime = nextDueDate): LocalDateTime =
        when (frequency) {
            ScheduleFrequency.ONE_TIME -> startDate
            ScheduleFrequency.DAILY -> fromDate.minusDays(1)
            ScheduleFrequency.WEEKLY -> fromDate.minusDays(7)
            ScheduleFrequency.MONTHLY -> {
                val prevMonth = YearMonth.from(fromDate).minusMonths(1)
                val targetDay = minOf(startDate.dayOfMonth, prevMonth.lengthOfMonth())
                LocalDateTime.of(
                    prevMonth.year,
                    prevMonth.monthValue,
                    targetDay,
                    fromDate.hour,
                    fromDate.minute,
                    fromDate.second,
                )
            }
            ScheduleFrequency.YEARLY -> {
                val targetYear = fromDate.year - 1
                val ym = YearMonth.of(targetYear, startDate.monthValue)
                val targetDay = minOf(startDate.dayOfMonth, ym.lengthOfMonth())
                LocalDateTime.of(
                    targetYear,
                    startDate.monthValue,
                    targetDay,
                    fromDate.hour,
                    fromDate.minute,
                    fromDate.second,
                )
            }
        }
}
