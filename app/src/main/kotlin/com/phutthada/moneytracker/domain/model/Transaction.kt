package com.phutthada.moneytracker.domain.model

import java.time.LocalDateTime

enum class TransactionType(val wireName: String) {
    INCOME("income"),
    EXPENSE("expense"),
    SAVINGS_INVESTMENT("savingsInvestment");

    companion object {
        fun fromWireName(value: String?): TransactionType =
            entries.firstOrNull { it.wireName == value } ?: EXPENSE
    }
}

enum class CostNature(val wireName: String) {
    FIXED("fixed"),
    VARIABLE("variable"),
    NOT_APPLICABLE("notApplicable");

    companion object {
        fun fromWireName(value: String?): CostNature =
            entries.firstOrNull { it.wireName == value } ?: VARIABLE
    }
}

enum class TimeFilterPeriod {
    MONTHLY,
    YEARLY,
    ALL_TIME,
}

data class Transaction(
    val id: String,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val costNature: CostNature = CostNature.VARIABLE,
    val categoryName: String,
    val date: LocalDateTime,
    val note: String? = null,
    val scheduledPaymentId: String? = null,
    val originalScheduledDueDate: LocalDateTime? = null,
    val imagePath: String? = null,
    val isInstallment: Boolean = false,
    val installmentPlanId: String? = null,
    val currentInstallment: Int? = null,
    val totalInstallments: Int? = null,
    val installmentTotalAmount: Double? = null,
    val lenderName: String? = null,
) {
    val isIncome: Boolean get() = type == TransactionType.INCOME
    val isExpense: Boolean get() = type == TransactionType.EXPENSE
    val isSavings: Boolean get() = type == TransactionType.SAVINGS_INVESTMENT
    val isFixedCost: Boolean get() = isExpense && costNature == CostNature.FIXED
    val isVariableCost: Boolean get() = isExpense && costNature == CostNature.VARIABLE

    val hasSlipImage: Boolean get() = !imagePath.isNullOrBlank()

    val hasInstallmentInfo: Boolean
        get() = (isInstallment || currentInstallment != null) &&
            totalInstallments != null &&
            totalInstallments > 0

    val installmentProgress: Double
        get() = if (totalInstallments != null && totalInstallments > 0) {
            ((currentInstallment ?: 1).toDouble() / totalInstallments.toDouble()).coerceIn(0.0, 1.0)
        } else {
            0.0
        }

    val isInstallmentCompleted: Boolean
        get() = hasInstallmentInfo &&
            currentInstallment != null &&
            totalInstallments != null &&
            currentInstallment >= totalInstallments

    val isSavingsWithdrawal: Boolean
        get() = isIncome && (
            savingsWithdrawalCategories.contains(categoryName) ||
                categoryName.startsWith("savings_withdrawal") ||
                categoryName.startsWith("ถอนเงินออม")
            )

    companion object {
        val savingsWithdrawalCategories: Set<String> = setOf(
            "savings_withdrawal",
            "ถอนเงินออม",
            "ถอนสำรองฉุกเฉิน",
            "ถอนใช้จ่ายทั่วไป",
            "ถอนปิดหนี้",
            "ถอนการลงทุน/กำไร",
            "ถอนเงินออมอื่นๆ",
            "Savings Withdrawal",
        )
    }
}
