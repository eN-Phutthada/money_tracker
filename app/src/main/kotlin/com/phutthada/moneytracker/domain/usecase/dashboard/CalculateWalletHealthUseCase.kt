package com.phutthada.moneytracker.domain.usecase.dashboard

import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.PeriodMetrics
import com.phutthada.moneytracker.domain.model.WalletHealthDimension
import com.phutthada.moneytracker.domain.model.WalletHealthDimensionKey
import com.phutthada.moneytracker.domain.model.WalletHealthResult
import com.phutthada.moneytracker.domain.model.WalletHealthStatusKey
import com.phutthada.moneytracker.domain.model.WalletHealthTier
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * 0-100 4-pillar Wallet Health diagnostic engine ported from Flutter DashboardController.walletHealth.
 */
class CalculateWalletHealthUseCase @Inject constructor() {
    operator fun invoke(
        metrics: PeriodMetrics,
        budgetPlan: BudgetPlan,
    ): WalletHealthResult {
        val totalDays = metrics.daysInCurrentMonth
        val currentDay = metrics.currentDayInPeriod
        val remainingDays = metrics.remainingDaysInMonth

        // 1. Burn Rate & Pace (30 points)
        val plannedVar = budgetPlan.plannedVariableBudget(totalDays)
        val effectivePlannedVar = if (plannedVar > 0.0) plannedVar else 1.0
        val safeTotalDays = if (totalDays > 0) totalDays.toDouble() else 30.0
        val daysPassedRatio = (currentDay.toDouble() / safeTotalDays).coerceIn(0.01, 1.0)
        val spendingRatio = (metrics.totalVariableExpenses / effectivePlannedVar).coerceIn(0.0, 3.0)

        val burnMultiplier: Double
        val paceScore: Double
        val paceStatus: WalletHealthStatusKey
        val isPaceHealthy: Boolean

        if (metrics.totalVariableExpenses <= 0.0) {
            burnMultiplier = 0.0
            paceScore = 30.0
            paceStatus = WalletHealthStatusKey.PACE_EXCELLENT
            isPaceHealthy = true
        } else {
            burnMultiplier = spendingRatio / daysPassedRatio
            when {
                burnMultiplier <= 1.0 -> {
                    paceScore = 30.0
                    paceStatus = WalletHealthStatusKey.PACE_ON_TRACK
                    isPaceHealthy = true
                }
                burnMultiplier <= 1.25 -> {
                    paceScore = (30.0 - ((burnMultiplier - 1.0) / 0.25) * 8.0).coerceIn(0.0, 30.0)
                    paceStatus = WalletHealthStatusKey.PACE_SLIGHTLY_FAST
                    isPaceHealthy = false
                }
                burnMultiplier <= 1.75 -> {
                    paceScore = (22.0 - ((burnMultiplier - 1.25) / 0.5) * 12.0).coerceIn(0.0, 30.0)
                    paceStatus = WalletHealthStatusKey.PACE_FAST_WARNING
                    isPaceHealthy = false
                }
                else -> {
                    paceScore = (10.0 - ((burnMultiplier - 1.75) / 1.0) * 10.0).coerceIn(0.0, 10.0)
                    paceStatus = WalletHealthStatusKey.PACE_CRITICAL_FAST
                    isPaceHealthy = false
                }
            }
        }

        val paceDimension = WalletHealthDimension(
            key = WalletHealthDimensionKey.BURN_RATE_PACE,
            score = paceScore,
            maxScore = 30.0,
            statusKey = paceStatus,
            isHealthy = isPaceHealthy,
            metricPercent = (spendingRatio * 100.0).toInt(),
            speedMultiplier = burnMultiplier,
        )

        // 2. Fixed Commitment Coverage (30 points)
        val remainingFixed = metrics.remainingMonthlyFixedCosts
        val commitmentScore: Double
        val commitmentStatus: WalletHealthStatusKey
        val isCommitmentHealthy: Boolean
        val commitmentCoveragePct: Int

        if (remainingFixed <= 0.0) {
            commitmentScore = 30.0
            commitmentStatus = WalletHealthStatusKey.COMMITMENT_CLEARED
            isCommitmentHealthy = true
            commitmentCoveragePct = 100
        } else {
            val coverage = if (metrics.totalCurrentBalance > 0.0) {
                (metrics.totalCurrentBalance / remainingFixed).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            commitmentScore = coverage * 30.0
            commitmentCoveragePct = (coverage * 100.0).toInt()
            if (coverage >= 1.0) {
                commitmentStatus = WalletHealthStatusKey.COMMITMENT_SECURED
                isCommitmentHealthy = true
            } else {
                commitmentStatus = WalletHealthStatusKey.COMMITMENT_RISK
                isCommitmentHealthy = false
            }
        }

        val commitmentDimension = WalletHealthDimension(
            key = WalletHealthDimensionKey.FIXED_COVERAGE,
            score = commitmentScore,
            maxScore = 30.0,
            statusKey = commitmentStatus,
            isHealthy = isCommitmentHealthy,
            metricPercent = commitmentCoveragePct,
        )

        // 3. Savings Discipline & Leakage (25 points)
        val targetSavings = budgetPlan.targetMonthlySavings
        var savingsScore: Double
        val savingsStatus: WalletHealthStatusKey
        val isSavingsHealthy: Boolean
        val savingsAchievedPct: Int

        if (targetSavings <= 0.0) {
            savingsScore = 20.0
            savingsStatus = WalletHealthStatusKey.SAVINGS_NO_TARGET
            isSavingsHealthy = true
            savingsAchievedPct = 100
        } else {
            val savingsAchieved = (metrics.actualSavings / targetSavings).coerceIn(0.0, 1.0)
            savingsAchievedPct = (savingsAchieved * 100.0).toInt()
            savingsScore = savingsAchieved * 20.0

            if (metrics.actualSavingsWithdrawals > 0.0) {
                savingsScore = (savingsScore - 8.0).coerceIn(0.0, 25.0)
                savingsStatus = WalletHealthStatusKey.SAVINGS_LEAKAGE_WARNING
                isSavingsHealthy = false
            } else {
                savingsScore = (savingsScore + 5.0).coerceIn(0.0, 25.0)
                if (metrics.actualSavings >= targetSavings) {
                    savingsStatus = WalletHealthStatusKey.SAVINGS_TARGET_HIT
                    isSavingsHealthy = true
                } else {
                    savingsStatus = WalletHealthStatusKey.SAVINGS_ACCUMULATING
                    isSavingsHealthy = savingsAchieved >= 0.5
                }
            }
        }

        val savingsDimension = WalletHealthDimension(
            key = WalletHealthDimensionKey.SAVINGS_DISCIPLINE,
            score = savingsScore,
            maxScore = 25.0,
            statusKey = savingsStatus,
            isHealthy = isSavingsHealthy,
            metricPercent = savingsAchievedPct,
        )

        // 4. Cash Runway Buffer (15 points)
        val averageDailySpend = if (currentDay > 0) {
            metrics.actualExpenses / currentDay.toDouble()
        } else {
            budgetPlan.targetDailyAllowance
        }
        val safeDailySpend = if (averageDailySpend > 1.0) {
            averageDailySpend
        } else if (budgetPlan.targetDailyAllowance > 0.0) {
            budgetPlan.targetDailyAllowance
        } else {
            100.0
        }
        val runwayDays = if (metrics.totalCurrentBalance > 0.0) {
            metrics.totalCurrentBalance / safeDailySpend
        } else {
            0.0
        }
        val requiredDays = if (remainingDays > 0) remainingDays.toDouble() else 1.0

        val runwayScore: Double
        val runwayStatus: WalletHealthStatusKey
        val isRunwayHealthy: Boolean

        if (runwayDays >= requiredDays) {
            runwayScore = 15.0
            runwayStatus = WalletHealthStatusKey.RUNWAY_SUFFICIENT
            isRunwayHealthy = true
        } else {
            runwayScore = ((runwayDays / requiredDays) * 15.0).coerceIn(0.0, 15.0)
            runwayStatus = WalletHealthStatusKey.RUNWAY_SHORT
            isRunwayHealthy = false
        }

        val runwayDimension = WalletHealthDimension(
            key = WalletHealthDimensionKey.RUNWAY_BUFFER,
            score = runwayScore,
            maxScore = 15.0,
            statusKey = runwayStatus,
            isHealthy = isRunwayHealthy,
            runwayDays = runwayDays.toInt(),
            shortDays = (requiredDays - runwayDays).coerceAtLeast(0.0).toInt(),
        )

        val totalScore = (paceScore + commitmentScore + savingsScore + runwayScore)
            .roundToInt()
            .coerceIn(0, 100)

        val tier = when {
            totalScore >= 90 -> WalletHealthTier.OPTIMAL
            totalScore >= 75 -> WalletHealthTier.HEALTHY
            totalScore >= 50 -> WalletHealthTier.FAIR
            else -> WalletHealthTier.CRITICAL
        }

        val suggestedPace = when {
            metrics.dynamicCalculatedDailyQuota > 0.0 -> metrics.dynamicCalculatedDailyQuota
            metrics.remainingDailyAllowance > 0.0 -> metrics.remainingDailyAllowance
            else -> budgetPlan.targetDailyAllowance
        }

        return WalletHealthResult(
            totalScore = totalScore,
            tier = tier,
            runwayDays = runwayDays,
            burnRateMultiplier = burnMultiplier,
            suggestedDailyPace = suggestedPace,
            dimensions = listOf(
                paceDimension,
                commitmentDimension,
                savingsDimension,
                runwayDimension,
            ),
        )
    }
}
