package com.phutthada.moneytracker.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.CategoryShare
import com.phutthada.moneytracker.domain.model.MonthlyTrendPoint
import com.phutthada.moneytracker.domain.model.PeriodMetrics
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.TimeFilterPeriod
import com.phutthada.moneytracker.domain.model.UserSettings
import com.phutthada.moneytracker.domain.model.WalletHealthResult
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.dashboard.CalculatePeriodMetricsUseCase
import com.phutthada.moneytracker.domain.usecase.dashboard.CalculateWalletHealthUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.DeleteTransactionWithRollbackUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.ExecuteScheduledPaymentUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.ProcessDueAutoPaymentsUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.SkipScheduledPaymentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val metrics: PeriodMetrics,
    val walletHealth: WalletHealthResult,
    val trailing6Months: List<MonthlyTrendPoint>,
    val categoryBreakdown: List<CategoryShare>,
    val upcomingSchedules: List<ScheduledPayment>,
    val budgetPlan: BudgetPlan,
    val settings: UserSettings,
    val period: TimeFilterPeriod,
    val selectedDate: LocalDate,
    val isBalanceHidden: Boolean,
    val selectedChartIndex: Int,
)

private data class DashboardUiControls(
    val period: TimeFilterPeriod = TimeFilterPeriod.MONTHLY,
    val selectedDate: LocalDate = LocalDate.now(),
    val isBalanceHidden: Boolean = false,
    val selectedChartIndex: Int = 0,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    scheduledPaymentRepository: ScheduledPaymentRepository,
    private val budgetRepository: BudgetRepository,
    settingsRepository: SettingsRepository,
    private val calculatePeriodMetricsUseCase: CalculatePeriodMetricsUseCase,
    private val calculateWalletHealthUseCase: CalculateWalletHealthUseCase,
    private val executeScheduledPaymentUseCase: ExecuteScheduledPaymentUseCase,
    private val skipScheduledPaymentUseCase: SkipScheduledPaymentUseCase,
    private val deleteTransactionWithRollbackUseCase: DeleteTransactionWithRollbackUseCase,
    private val processDueAutoPaymentsUseCase: ProcessDueAutoPaymentsUseCase,
) : ViewModel() {

    private val controls = MutableStateFlow(DashboardUiControls())

    val uiState: StateFlow<DashboardUiState> = combine(
        transactionRepository.observeTransactions(),
        scheduledPaymentRepository.observeScheduledPayments(),
        budgetRepository.observeBudgetPlan(),
        settingsRepository.observeSettings(),
        controls,
    ) { transactions, schedules, plan, settings, ctrl ->
        val metrics = calculatePeriodMetricsUseCase(
            transactions = transactions,
            scheduledPayments = schedules,
            budgetPlan = plan,
            period = ctrl.period,
            selectedDate = ctrl.selectedDate,
        )
        val health = calculateWalletHealthUseCase(metrics, plan)
        val trend = calculatePeriodMetricsUseCase.trailing6Months(
            transactions = transactions,
            anchorDate = ctrl.selectedDate,
        )
        val categories = calculatePeriodMetricsUseCase.categoryBreakdown(metrics.filteredTransactions)
        val upcoming = schedules
            .filter { it.isActive }
            .sortedBy { it.nextDueDate }

        DashboardUiState(
            metrics = metrics,
            walletHealth = health,
            trailing6Months = trend,
            categoryBreakdown = categories,
            upcomingSchedules = upcoming,
            budgetPlan = plan,
            settings = settings,
            period = ctrl.period,
            selectedDate = ctrl.selectedDate,
            isBalanceHidden = ctrl.isBalanceHidden,
            selectedChartIndex = ctrl.selectedChartIndex,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val emptyPlan = BudgetPlan()
            val emptyMetrics = calculatePeriodMetricsUseCase(
                transactions = emptyList(),
                scheduledPayments = emptyList(),
                budgetPlan = emptyPlan,
                period = TimeFilterPeriod.MONTHLY,
                selectedDate = LocalDate.now(),
            )
            DashboardUiState(
                metrics = emptyMetrics,
                walletHealth = calculateWalletHealthUseCase(emptyMetrics, emptyPlan),
                trailing6Months = emptyList(),
                categoryBreakdown = emptyList(),
                upcomingSchedules = emptyList(),
                budgetPlan = emptyPlan,
                settings = UserSettings(),
                period = TimeFilterPeriod.MONTHLY,
                selectedDate = LocalDate.now(),
                isBalanceHidden = false,
                selectedChartIndex = 0,
            )
        },
    )

    init {
        viewModelScope.launch {
            processDueAutoPaymentsUseCase()
        }
    }

    fun setPeriod(period: TimeFilterPeriod) {
        controls.value = controls.value.copy(period = period)
    }

    fun previousPeriod() {
        val curr = controls.value
        val nextDate = when (curr.period) {
            TimeFilterPeriod.MONTHLY -> curr.selectedDate.minusMonths(1)
            TimeFilterPeriod.YEARLY -> curr.selectedDate.minusYears(1)
            TimeFilterPeriod.ALL_TIME -> curr.selectedDate
        }
        controls.value = curr.copy(selectedDate = nextDate)
    }

    fun nextPeriod() {
        val curr = controls.value
        val nextDate = when (curr.period) {
            TimeFilterPeriod.MONTHLY -> curr.selectedDate.plusMonths(1)
            TimeFilterPeriod.YEARLY -> curr.selectedDate.plusYears(1)
            TimeFilterPeriod.ALL_TIME -> curr.selectedDate
        }
        controls.value = curr.copy(selectedDate = nextDate)
    }

    fun resetToCurrentPeriod() {
        controls.value = controls.value.copy(selectedDate = LocalDate.now())
    }

    fun toggleBalanceHidden() {
        val curr = controls.value
        controls.value = curr.copy(isBalanceHidden = !curr.isBalanceHidden)
    }

    fun setChartTab(index: Int) {
        controls.value = controls.value.copy(selectedChartIndex = index.coerceIn(0, 1))
    }

    fun applyDynamicQuota() {
        val state = uiState.value
        val quota = state.metrics.dynamicCalculatedDailyQuota
        if (quota <= 0.0) return
        viewModelScope.launch {
            budgetRepository.saveBudgetPlan(state.budgetPlan.copy(targetDailyAllowance = quota))
        }
    }

    fun executeSchedule(item: ScheduledPayment) {
        viewModelScope.launch {
            executeScheduledPaymentUseCase(item)
        }
    }

    fun skipSchedule(id: String) {
        viewModelScope.launch {
            skipScheduledPaymentUseCase(id)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            deleteTransactionWithRollbackUseCase(id)
        }
    }
}
