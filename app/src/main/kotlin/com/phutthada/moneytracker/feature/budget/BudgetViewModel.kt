package com.phutthada.moneytracker.feature.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.BudgetPresetType
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.usecase.schedule.SyncFixedCostsWithSchedulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) : ViewModel() {

    val budgetPlan: StateFlow<BudgetPlan> = budgetRepository.observeBudgetPlan().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetPlan(),
    )

    fun updatePlan(transform: (BudgetPlan) -> BudgetPlan) {
        val next = transform(budgetPlan.value)
        viewModelScope.launch {
            budgetRepository.saveBudgetPlan(next)
        }
    }

    fun applyPreset(preset: BudgetPresetType) {
        val curr = budgetPlan.value
        val income = curr.plannedIncome.coerceAtLeast(1000.0)
        val daysInMonth = YearMonth.now().lengthOfMonth().coerceAtLeast(28)

        val (needsRatio, wantsRatio, savingsRatio) = when (preset) {
            BudgetPresetType.RULE_50_30_20 -> Triple(0.50, 0.30, 0.20)
            BudgetPresetType.RULE_60_20_20 -> Triple(0.60, 0.20, 0.20)
            BudgetPresetType.RULE_40_30_30 -> Triple(0.40, 0.30, 0.30)
        }

        val fixed = ((income * needsRatio) / 100.0).roundToInt() * 100.0
        val daily = (((income * wantsRatio) / daysInMonth) / 10.0).roundToInt() * 10.0
        val savings = ((income * savingsRatio) / 100.0).roundToInt() * 100.0

        updatePlan {
            it.copy(
                plannedFixedCosts = fixed,
                targetDailyAllowance = daily,
                targetMonthlySavings = savings,
            )
        }
    }

    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            val curr = budgetPlan.value.copy(autoSyncFixedWithSchedules = enabled)
            budgetRepository.saveBudgetPlan(curr)
            if (enabled) {
                syncFixedCostsWithSchedulesUseCase.syncNow()
            }
        }
    }

    fun syncSchedulesNow() {
        viewModelScope.launch {
            syncFixedCostsWithSchedulesUseCase.syncNow()
        }
    }
}
