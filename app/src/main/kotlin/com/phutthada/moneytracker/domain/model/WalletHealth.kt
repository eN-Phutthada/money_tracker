package com.phutthada.moneytracker.domain.model

enum class WalletHealthTier {
    OPTIMAL, // 90 - 100
    HEALTHY, // 75 - 89
    FAIR,    // 50 - 74
    CRITICAL // < 50
}

enum class WalletHealthDimensionKey {
    BURN_RATE_PACE,
    FIXED_COVERAGE,
    SAVINGS_DISCIPLINE,
    RUNWAY_BUFFER,
}

enum class WalletHealthStatusKey {
    PACE_EXCELLENT,
    PACE_ON_TRACK,
    PACE_SLIGHTLY_FAST,
    PACE_FAST_WARNING,
    PACE_CRITICAL_FAST,
    COMMITMENT_CLEARED,
    COMMITMENT_SECURED,
    COMMITMENT_RISK,
    SAVINGS_NO_TARGET,
    SAVINGS_LEAKAGE_WARNING,
    SAVINGS_TARGET_HIT,
    SAVINGS_ACCUMULATING,
    RUNWAY_SUFFICIENT,
    RUNWAY_SHORT,
}

data class WalletHealthDimension(
    val key: WalletHealthDimensionKey,
    val score: Double,
    val maxScore: Double,
    val statusKey: WalletHealthStatusKey,
    val isHealthy: Boolean,
    val metricPercent: Int = 0,
    val speedMultiplier: Double = 0.0,
    val runwayDays: Int = 0,
    val shortDays: Int = 0,
) {
    val ratio: Double
        get() = if (maxScore > 0.0) (score / maxScore).coerceIn(0.0, 1.0) else 0.0
}

data class WalletHealthResult(
    val totalScore: Int,
    val tier: WalletHealthTier,
    val runwayDays: Double,
    val burnRateMultiplier: Double,
    val suggestedDailyPace: Double,
    val dimensions: List<WalletHealthDimension>,
)

data class PeriodMetrics(
    val filteredTransactions: List<Transaction>,
    val actualIncome: Double,
    val actualExpenses: Double,
    val actualSavings: Double,
    val actualSavingsWithdrawals: Double,
    val netSavings: Double,
    val totalNetSavings: Double,
    val totalFixedExpenses: Double,
    val totalVariableExpenses: Double,
    val actualBalance: Double,
    val totalCurrentBalance: Double,
    val daysInCurrentMonth: Int,
    val currentDayInPeriod: Int,
    val monthElapsedRatio: Double,
    val expectedBalance: Double,
    val plannedVariableBudgetToDate: Double,
    val variableSpendingVarianceToDate: Double,
    val isVariableSpendingOnTrack: Boolean,
    val monthlyTotalPlannedExpenses: Double,
    val monthlyRemainingCommitments: Double,
    val periodHeroBalance: Double,
    val surplusOrDeficit: Double,
    val isSurplus: Boolean,
    val remainingDaysInMonth: Int,
    val todayVariableExpenses: Double,
    val todayRemainingAllowance: Double,
    val todayUsageProgress: Double,
    val remainingDailyAllowance: Double,
    val remainingMonthlyFixedCosts: Double,
    val dynamicAvailableMonthlyBudget: Double,
    val dynamicCalculatedDailyQuota: Double,
    val totalMonthlyFixedScheduledCommitments: Double,
    val upcomingUnpaidFixedScheduledCommitmentsThisMonth: Double,
)

data class MonthlyTrendPoint(
    val year: Int,
    val month: Int,
    val income: Double,
    val expenses: Double,
    val savings: Double,
)

data class CategoryShare(
    val categoryName: String,
    val amount: Double,
    val percentage: Double,
)
