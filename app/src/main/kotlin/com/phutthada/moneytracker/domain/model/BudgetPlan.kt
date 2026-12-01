package com.phutthada.moneytracker.domain.model

enum class BudgetPresetType {
    RULE_50_30_20,
    RULE_60_20_20,
    RULE_40_30_30,
}

data class BudgetPlan(
    val plannedIncome: Double = 45000.0,
    val targetDailyAllowance: Double = 350.0,
    val targetMonthlySavings: Double = 10000.0,
    val plannedFixedCosts: Double = 12500.0,
    val pendingSalary: Double = 0.0,
    val autoSyncFixedWithSchedules: Boolean = false,
) {
    fun plannedVariableBudget(daysInMonth: Int): Double =
        targetDailyAllowance * daysInMonth.coerceAtLeast(0)

    fun expectedEndingBalance(daysInMonth: Int): Double =
        plannedIncome -
            plannedFixedCosts -
            plannedVariableBudget(daysInMonth) -
            targetMonthlySavings
}
