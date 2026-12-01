package com.phutthada.moneytracker.domain.usecase.dashboard

import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.CategoryShare
import com.phutthada.moneytracker.domain.model.MonthlyTrendPoint
import com.phutthada.moneytracker.domain.model.PeriodMetrics
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.TimeFilterPeriod
import com.phutthada.moneytracker.domain.model.Transaction
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Single Source of Truth financial metrics engine ported 1:1 from Flutter DashboardController.
 */
class CalculatePeriodMetricsUseCase @Inject constructor() {
    operator fun invoke(
        transactions: List<Transaction>,
        scheduledPayments: List<ScheduledPayment>,
        budgetPlan: BudgetPlan,
        period: TimeFilterPeriod,
        selectedDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now(),
    ): PeriodMetrics {
        val today = now.toLocalDate()
        val filtered = transactions
            .filter { item ->
                when (period) {
                    TimeFilterPeriod.MONTHLY ->
                        item.date.year == selectedDate.year &&
                            item.date.monthValue == selectedDate.monthValue
                    TimeFilterPeriod.YEARLY ->
                        item.date.year == selectedDate.year
                    TimeFilterPeriod.ALL_TIME -> true
                }
            }
            .sortedByDescending { it.date }

        val actualIncome = filtered.filter { it.isIncome }.sumOf { it.amount }
        val actualExpenses = filtered.filter { it.isExpense }.sumOf { it.amount }
        val actualSavings = filtered.filter { it.isSavings }.sumOf { it.amount }
        val actualSavingsWithdrawals = filtered
            .filter { it.isSavingsWithdrawal }
            .sumOf { it.amount }
        val netSavings = actualSavings - actualSavingsWithdrawals

        var allSaved = 0.0
        var allWithdrawn = 0.0
        var allIncome = 0.0
        var allExpense = 0.0
        var allSavings = 0.0
        for (t in transactions) {
            if (t.isIncome) allIncome += t.amount
            else if (t.isExpense) allExpense += t.amount
            else if (t.isSavings) allSavings += t.amount

            if (t.isSavings) allSaved += t.amount
            else if (t.isSavingsWithdrawal) allWithdrawn += t.amount
        }

        val totalNetSavings = allSaved - allWithdrawn
        val totalCurrentBalance = allIncome - allExpense - allSavings

        val totalFixedExpenses = filtered.filter { it.isFixedCost }.sumOf { it.amount }
        val totalVariableExpenses = filtered.filter { it.isVariableCost }.sumOf { it.amount }
        val actualBalance = actualIncome - actualExpenses - actualSavings

        val selectedYearMonth = YearMonth.from(selectedDate)
        val daysInCurrentMonth = selectedYearMonth.lengthOfMonth()

        val isCurrentMonthSelected =
            selectedDate.year == today.year && selectedDate.monthValue == today.monthValue
        val firstOfCurrentMonth = today.withDayOfMonth(1)

        val currentDayInPeriod = when {
            isCurrentMonthSelected -> today.dayOfMonth
            selectedDate.isBefore(firstOfCurrentMonth) -> daysInCurrentMonth
            else -> 1
        }

        val monthElapsedRatio = if (daysInCurrentMonth > 0) {
            (currentDayInPeriod.toDouble() / daysInCurrentMonth.toDouble()).coerceIn(0.0, 1.0)
        } else {
            0.0
        }

        val expectedBalance = when (period) {
            TimeFilterPeriod.YEARLY -> {
                val isCurrentYear = selectedDate.year == today.year
                val monthsCount = when {
                    isCurrentYear -> today.monthValue
                    selectedDate.isBefore(today) -> 12
                    else -> 1
                }
                val daysCount = when {
                    isCurrentYear ->
                        ChronoUnit.DAYS.between(LocalDate.of(today.year, 1, 1), today).toInt() + 1
                    selectedDate.isBefore(today) ->
                        YearMonth.of(selectedDate.year, 1).let {
                            if (LocalDate.of(selectedDate.year, 1, 1).isLeapYear) 366 else 365
                        }
                    else -> 1
                }
                (budgetPlan.plannedIncome * monthsCount) -
                    (budgetPlan.plannedFixedCosts * monthsCount) -
                    (daysCount * budgetPlan.targetDailyAllowance) -
                    (budgetPlan.targetMonthlySavings * monthsCount)
            }
            TimeFilterPeriod.ALL_TIME -> {
                if (transactions.isEmpty()) {
                    0.0
                } else {
                    val earliest = transactions.minOf { it.date.toLocalDate() }
                    val monthsDiff = ((today.year - earliest.year) * 12 +
                        (today.monthValue - earliest.monthValue) + 1).coerceIn(1, 120)
                    (budgetPlan.plannedIncome * monthsDiff) -
                        (budgetPlan.plannedFixedCosts * monthsDiff) -
                        (budgetPlan.targetDailyAllowance * 30.0 * monthsDiff) -
                        (budgetPlan.targetMonthlySavings * monthsDiff)
                }
            }
            TimeFilterPeriod.MONTHLY -> {
                val currentDay = when {
                    isCurrentMonthSelected -> today.dayOfMonth
                    selectedDate.isBefore(today) -> daysInCurrentMonth
                    else -> 1
                }
                budgetPlan.plannedIncome -
                    budgetPlan.plannedFixedCosts -
                    (currentDay * budgetPlan.targetDailyAllowance) -
                    budgetPlan.targetMonthlySavings
            }
        }

        val remainingDaysInMonth = when {
            !isCurrentMonthSelected ->
                if (selectedDate.isBefore(firstOfCurrentMonth)) 0 else daysInCurrentMonth
            else -> (daysInCurrentMonth - today.dayOfMonth).coerceIn(0, daysInCurrentMonth)
        }

        val totalMonthlyFixedScheduledCommitments = scheduledPayments
            .filter { it.isFixedExpense }
            .sumOf { it.monthlyEquivalentAmount(today) }

        val upcomingUnpaidFixedScheduledCommitmentsThisMonth = scheduledPayments
            .filter {
                it.isFixedExpense &&
                    it.nextDueDate.year == selectedDate.year &&
                    it.nextDueDate.monthValue == selectedDate.monthValue
            }
            .sumOf { it.amount }

        val remainingFromPlan = (budgetPlan.plannedFixedCosts - totalFixedExpenses).coerceAtLeast(0.0)
        val remainingMonthlyFixedCosts = maxOf(
            remainingFromPlan,
            upcomingUnpaidFixedScheduledCommitmentsThisMonth,
        )

        val plannedVariableBudgetToDate =
            currentDayInPeriod * budgetPlan.targetDailyAllowance
        val variableSpendingVarianceToDate =
            plannedVariableBudgetToDate - totalVariableExpenses
        val isVariableSpendingOnTrack = variableSpendingVarianceToDate >= 0.0

        val monthlyTotalPlannedExpenses =
            budgetPlan.plannedFixedCosts +
                (daysInCurrentMonth * budgetPlan.targetDailyAllowance) +
                budgetPlan.targetMonthlySavings
        val monthlyRemainingCommitments =
            remainingMonthlyFixedCosts +
                (remainingDaysInMonth * budgetPlan.targetDailyAllowance)

        val periodHeroBalance = when (period) {
            TimeFilterPeriod.MONTHLY, TimeFilterPeriod.ALL_TIME -> totalCurrentBalance
            TimeFilterPeriod.YEARLY -> actualBalance
        }

        val surplusOrDeficit = if (period == TimeFilterPeriod.MONTHLY && actualIncome <= 0.0) {
            totalCurrentBalance - monthlyRemainingCommitments
        } else {
            actualBalance - expectedBalance
        }

        val isSurplus = if (period == TimeFilterPeriod.MONTHLY) {
            (actualBalance >= expectedBalance && actualBalance >= 0.0) ||
                totalCurrentBalance >= monthlyRemainingCommitments
        } else {
            surplusOrDeficit >= 0.0
        }

        val todayVariableExpenses = transactions
            .filter {
                it.isVariableCost &&
                    it.date.year == today.year &&
                    it.date.monthValue == today.monthValue &&
                    it.date.dayOfMonth == today.dayOfMonth
            }
            .sumOf { it.amount }

        val todayRemainingAllowance = budgetPlan.targetDailyAllowance - todayVariableExpenses
        val todayUsageProgress = if (budgetPlan.targetDailyAllowance > 0.0) {
            (todayVariableExpenses / budgetPlan.targetDailyAllowance).coerceIn(0.0, 2.0)
        } else {
            0.0
        }

        val remainingDailyAllowance = if (remainingDaysInMonth <= 0) {
            0.0
        } else {
            val totalPlannedVariable = budgetPlan.plannedVariableBudget(daysInCurrentMonth)
            val reservedForToday = todayRemainingAllowance.coerceAtLeast(0.0)
            val futureBudget = totalPlannedVariable - totalVariableExpenses - reservedForToday
            if (futureBudget <= 0.0) {
                0.0
            } else {
                (futureBudget / remainingDaysInMonth.toDouble()).coerceIn(0.0, 999_999.0)
            }
        }

        val dynamicAvailableMonthlyBudget =
            (totalCurrentBalance + budgetPlan.pendingSalary) -
                budgetPlan.targetMonthlySavings -
                remainingMonthlyFixedCosts

        val dynamicCalculatedDailyQuota = if (dynamicAvailableMonthlyBudget <= 0.0) {
            0.0
        } else {
            val safeDays = if (remainingDaysInMonth > 0) remainingDaysInMonth else 1
            val rawQuota = dynamicAvailableMonthlyBudget / safeDays.toDouble()
            (rawQuota / 10.0).roundToInt() * 10.0
        }

        return PeriodMetrics(
            filteredTransactions = filtered,
            actualIncome = actualIncome,
            actualExpenses = actualExpenses,
            actualSavings = actualSavings,
            actualSavingsWithdrawals = actualSavingsWithdrawals,
            netSavings = netSavings,
            totalNetSavings = totalNetSavings,
            totalFixedExpenses = totalFixedExpenses,
            totalVariableExpenses = totalVariableExpenses,
            actualBalance = actualBalance,
            totalCurrentBalance = totalCurrentBalance,
            daysInCurrentMonth = daysInCurrentMonth,
            currentDayInPeriod = currentDayInPeriod,
            monthElapsedRatio = monthElapsedRatio,
            expectedBalance = expectedBalance,
            plannedVariableBudgetToDate = plannedVariableBudgetToDate,
            variableSpendingVarianceToDate = variableSpendingVarianceToDate,
            isVariableSpendingOnTrack = isVariableSpendingOnTrack,
            monthlyTotalPlannedExpenses = monthlyTotalPlannedExpenses,
            monthlyRemainingCommitments = monthlyRemainingCommitments,
            periodHeroBalance = periodHeroBalance,
            surplusOrDeficit = surplusOrDeficit,
            isSurplus = isSurplus,
            remainingDaysInMonth = remainingDaysInMonth,
            todayVariableExpenses = todayVariableExpenses,
            todayRemainingAllowance = todayRemainingAllowance,
            todayUsageProgress = todayUsageProgress,
            remainingDailyAllowance = remainingDailyAllowance,
            remainingMonthlyFixedCosts = remainingMonthlyFixedCosts,
            dynamicAvailableMonthlyBudget = dynamicAvailableMonthlyBudget,
            dynamicCalculatedDailyQuota = dynamicCalculatedDailyQuota,
            totalMonthlyFixedScheduledCommitments = totalMonthlyFixedScheduledCommitments,
            upcomingUnpaidFixedScheduledCommitmentsThisMonth = upcomingUnpaidFixedScheduledCommitmentsThisMonth,
        )
    }

    fun trailing6Months(
        transactions: List<Transaction>,
        anchorDate: LocalDate = LocalDate.now(),
    ): List<MonthlyTrendPoint> {
        val anchorMonth = YearMonth.from(anchorDate)
        return (5 downTo 0).map { offset ->
            val ym = anchorMonth.minusMonths(offset.toLong())
            val monthTx = transactions.filter {
                it.date.year == ym.year && it.date.monthValue == ym.monthValue
            }
            MonthlyTrendPoint(
                year = ym.year,
                month = ym.monthValue,
                income = monthTx.filter { it.isIncome }.sumOf { it.amount },
                expenses = monthTx.filter { it.isExpense }.sumOf { it.amount },
                savings = monthTx.filter { it.isSavings }.sumOf { it.amount },
            )
        }
    }

    fun categoryBreakdown(filteredTransactions: List<Transaction>): List<CategoryShare> {
        val expenses = filteredTransactions.filter { it.isExpense }
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return expenses
            .groupBy { it.categoryName }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryShare(
                    categoryName = cat,
                    amount = sum,
                    percentage = ((sum / total) * 100.0).coerceIn(0.0, 100.0),
                )
            }
            .sortedByDescending { it.amount }
    }
}
