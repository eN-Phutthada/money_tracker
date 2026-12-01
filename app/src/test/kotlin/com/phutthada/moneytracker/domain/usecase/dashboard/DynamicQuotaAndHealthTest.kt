package com.phutthada.moneytracker.domain.usecase.dashboard

import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.TimeFilterPeriod
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.model.WalletHealthStatusKey
import com.phutthada.moneytracker.domain.model.WalletHealthTier
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicQuotaAndHealthTest {
    private val metricsUseCase = CalculatePeriodMetricsUseCase()
    private val healthUseCase = CalculateWalletHealthUseCase()

    @Test
    fun calculatesDynamicQuotaRoundedToNearestTenAndRespectsPendingSalary() {
        // Month has 30 days (Nov 2026); now = Nov 15 -> remainingDaysInMonth = 15
        val now = LocalDateTime.of(2026, 11, 15, 10, 0)
        val transactions = listOf(
            Transaction(
                id = "t1",
                title = "Salary",
                amount = 30000.0,
                type = TransactionType.INCOME,
                costNature = CostNature.NOT_APPLICABLE,
                categoryName = "Salary",
                date = LocalDateTime.of(2026, 11, 1, 9, 0),
            ),
            Transaction(
                id = "t2",
                title = "Rent",
                amount = 8000.0,
                type = TransactionType.EXPENSE,
                costNature = CostNature.FIXED,
                categoryName = "Housing",
                date = LocalDateTime.of(2026, 11, 5, 12, 0),
            ),
        )
        val plan = BudgetPlan(
            plannedIncome = 30000.0,
            targetDailyAllowance = 300.0,
            targetMonthlySavings = 5000.0,
            plannedFixedCosts = 10000.0,
            pendingSalary = 2000.0,
        )
        // totalCurrentBalance = 22000; + pendingSalary = 24000
        // remainingMonthlyFixedCosts = 10000 - 8000 = 2000
        // dynamicAvailableMonthlyBudget = 24000 - 5000 - 2000 = 17000
        // 17000 / 15 = 1133.33 -> rounded to nearest 10 = 1130.0
        val metrics = metricsUseCase(
            transactions = transactions,
            scheduledPayments = emptyList(),
            budgetPlan = plan,
            period = TimeFilterPeriod.MONTHLY,
            selectedDate = LocalDate.of(2026, 11, 15),
            now = now,
        )

        assertEquals(22000.0, metrics.totalCurrentBalance, 0.001)
        assertEquals(15, metrics.remainingDaysInMonth)
        assertEquals(2000.0, metrics.remainingMonthlyFixedCosts, 0.001)
        assertEquals(17000.0, metrics.dynamicAvailableMonthlyBudget, 0.001)
        assertEquals(1130.0, metrics.dynamicCalculatedDailyQuota, 0.001)
    }

    @Test
    fun unpaidFixedScheduleOverridesRemainingPlanWhenLarger() {
        val now = LocalDateTime.of(2026, 11, 10, 9, 0)
        val unpaidBill = ScheduledPayment(
            id = "s1",
            title = "Condo Rent",
            amount = 9000.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "Housing",
            frequency = ScheduleFrequency.MONTHLY,
            startDate = LocalDateTime.of(2026, 10, 25, 9, 0),
            nextDueDate = LocalDateTime.of(2026, 11, 25, 9, 0),
            status = ScheduledPaymentStatus.ACTIVE,
        )
        val plan = BudgetPlan(
            plannedIncome = 30000.0,
            targetDailyAllowance = 300.0,
            targetMonthlySavings = 5000.0,
            plannedFixedCosts = 4000.0,
        )

        val metrics = metricsUseCase(
            transactions = emptyList(),
            scheduledPayments = listOf(unpaidBill),
            budgetPlan = plan,
            period = TimeFilterPeriod.MONTHLY,
            selectedDate = LocalDate.of(2026, 11, 10),
            now = now,
        )

        assertEquals(9000.0, metrics.remainingMonthlyFixedCosts, 0.001)
        assertEquals(0.0, metrics.dynamicCalculatedDailyQuota, 0.001)
    }

    @Test
    fun walletHealthScoresOptimalVsSavingsLeakageCritical() {
        val now = LocalDateTime.of(2026, 11, 15, 12, 0)
        val plan = BudgetPlan(
            plannedIncome = 50000.0,
            targetDailyAllowance = 400.0,
            targetMonthlySavings = 10000.0,
            plannedFixedCosts = 10000.0,
        )

        val healthyTx = listOf(
            Transaction(
                id = "inc",
                title = "Salary",
                amount = 50000.0,
                type = TransactionType.INCOME,
                costNature = CostNature.NOT_APPLICABLE,
                categoryName = "Salary",
                date = LocalDateTime.of(2026, 11, 1, 9, 0),
            ),
            Transaction(
                id = "fix",
                title = "Rent",
                amount = 10000.0,
                type = TransactionType.EXPENSE,
                costNature = CostNature.FIXED,
                categoryName = "Housing",
                date = LocalDateTime.of(2026, 11, 2, 9, 0),
            ),
            Transaction(
                id = "sav",
                title = "Index Fund",
                amount = 10000.0,
                type = TransactionType.SAVINGS_INVESTMENT,
                costNature = CostNature.NOT_APPLICABLE,
                categoryName = "Savings",
                date = LocalDateTime.of(2026, 11, 3, 9, 0),
            ),
            Transaction(
                id = "var",
                title = "Food",
                amount = 3000.0,
                type = TransactionType.EXPENSE,
                costNature = CostNature.VARIABLE,
                categoryName = "Food",
                date = LocalDateTime.of(2026, 11, 10, 12, 0),
            ),
        )
        val healthyMetrics = metricsUseCase(
            transactions = healthyTx,
            scheduledPayments = emptyList(),
            budgetPlan = plan,
            period = TimeFilterPeriod.MONTHLY,
            selectedDate = LocalDate.of(2026, 11, 15),
            now = now,
        )
        val healthyResult = healthUseCase(healthyMetrics, plan)
        assertEquals(100, healthyResult.totalScore)
        assertEquals(WalletHealthTier.OPTIMAL, healthyResult.tier)

        val leakyTx = listOf(
            Transaction(
                id = "wd",
                title = "Emergency Pull",
                amount = 2000.0,
                type = TransactionType.INCOME,
                costNature = CostNature.NOT_APPLICABLE,
                categoryName = "savings_withdrawal",
                date = LocalDateTime.of(2026, 11, 5, 10, 0),
            ),
            Transaction(
                id = "burn",
                title = "Splurge",
                amount = 25000.0,
                type = TransactionType.EXPENSE,
                costNature = CostNature.VARIABLE,
                categoryName = "Shopping",
                date = LocalDateTime.of(2026, 11, 6, 10, 0),
            ),
        )
        val criticalMetrics = metricsUseCase(
            transactions = leakyTx,
            scheduledPayments = emptyList(),
            budgetPlan = plan,
            period = TimeFilterPeriod.MONTHLY,
            selectedDate = LocalDate.of(2026, 11, 15),
            now = now,
        )
        val criticalResult = healthUseCase(criticalMetrics, plan)
        assertEquals(WalletHealthTier.CRITICAL, criticalResult.tier)
        assertTrue(criticalResult.totalScore < 50)
        val savingsDim = criticalResult.dimensions[2]
        assertEquals(WalletHealthStatusKey.SAVINGS_LEAKAGE_WARNING, savingsDim.statusKey)
        assertFalse(savingsDim.isHealthy)
    }
}
