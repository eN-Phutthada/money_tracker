package com.phutthada.moneytracker.feature.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.calculator.EvaluateExpressionUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.SyncFixedCostsWithSchedulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuickAddUiState(
    val editingId: String? = null,
    val amountBuffer: String = "",
    val evaluatedAmount: Double = 0.0,
    val title: String = "",
    val note: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val isWithdrawal: Boolean = false,
    val costNature: CostNature = CostNature.VARIABLE,
    val categoryName: String = "อาหาร/ของกิน",
    val date: LocalDateTime = LocalDateTime.now(),
    val isInstallment: Boolean = false,
    val currentInstallment: String = "1",
    val totalInstallments: String = "3",
    val lenderName: String = "SPayLater",
    val saveAsSchedule: Boolean = false,
    val frequency: ScheduleFrequency = ScheduleFrequency.MONTHLY,
    val autoRecord: Boolean = false,
    val showInvalidAmountError: Boolean = false,
)

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val evaluateExpressionUseCase: EvaluateExpressionUseCase,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickAddUiState())
    val uiState: StateFlow<QuickAddUiState> = _uiState.asStateFlow()

    fun loadForTransaction(tx: Transaction?) {
        if (tx == null) {
            _uiState.value = QuickAddUiState(date = LocalDateTime.now())
            return
        }
        val formatted = EvaluateExpressionUseCase.formatNumber(tx.amount)
        _uiState.value = QuickAddUiState(
            editingId = tx.id,
            amountBuffer = formatted,
            evaluatedAmount = tx.amount,
            title = tx.title,
            note = tx.note ?: "",
            type = tx.type,
            isWithdrawal = tx.isSavingsWithdrawal,
            costNature = tx.costNature,
            categoryName = tx.categoryName,
            date = tx.date,
            isInstallment = tx.isInstallment,
            currentInstallment = (tx.currentInstallment ?: 1).toString(),
            totalInstallments = (tx.totalInstallments ?: 3).toString(),
            lenderName = tx.lenderName ?: "SPayLater",
        )
    }

    fun appendKey(key: String) {
        val curr = _uiState.value
        val nextBuffer = when (key) {
            "C" -> ""
            "⌫" -> if (curr.amountBuffer.isNotEmpty()) curr.amountBuffer.dropLast(1) else ""
            "=" -> {
                val evaluated = evaluateExpressionUseCase(curr.amountBuffer)
                if (evaluated != null) EvaluateExpressionUseCase.formatNumber(evaluated) else curr.amountBuffer
            }
            else -> curr.amountBuffer + key
        }
        val evaluated = evaluateExpressionUseCase(nextBuffer) ?: nextBuffer.toDoubleOrNull() ?: 0.0
        _uiState.value = curr.copy(
            amountBuffer = nextBuffer,
            evaluatedAmount = evaluated,
            showInvalidAmountError = false,
        )
    }

    fun addQuickAmount(delta: Double) {
        val curr = _uiState.value
        val base = evaluateExpressionUseCase(curr.amountBuffer) ?: curr.amountBuffer.toDoubleOrNull() ?: 0.0
        val next = base + delta
        _uiState.value = curr.copy(
            amountBuffer = EvaluateExpressionUseCase.formatNumber(next),
            evaluatedAmount = next,
            showInvalidAmountError = false,
        )
    }

    fun setType(type: TransactionType, withdrawal: Boolean = false) {
        val defaultCat = when {
            withdrawal -> "ถอนเงินออม"
            type == TransactionType.INCOME -> "เงินเดือน"
            type == TransactionType.SAVINGS_INVESTMENT -> "เงินออม/DCA"
            else -> "อาหาร/ของกิน"
        }
        _uiState.value = _uiState.value.copy(
            type = type,
            isWithdrawal = withdrawal,
            categoryName = defaultCat,
            costNature = if (type == TransactionType.EXPENSE) _uiState.value.costNature else CostNature.NOT_APPLICABLE,
        )
    }

    fun setCostNature(nature: CostNature) {
        _uiState.value = _uiState.value.copy(costNature = nature)
    }

    fun setCategory(category: String) {
        _uiState.value = _uiState.value.copy(categoryName = category)
    }

    fun setTitle(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun setNote(note: String) {
        _uiState.value = _uiState.value.copy(note = note)
    }

    fun setInstallmentEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isInstallment = enabled)
    }

    fun setInstallmentCurrent(value: String) {
        _uiState.value = _uiState.value.copy(currentInstallment = value.filter { it.isDigit() })
    }

    fun setInstallmentTotal(value: String) {
        _uiState.value = _uiState.value.copy(totalInstallments = value.filter { it.isDigit() })
    }

    fun setLenderName(value: String) {
        _uiState.value = _uiState.value.copy(lenderName = value)
    }

    fun setSaveAsSchedule(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(saveAsSchedule = enabled)
    }

    fun setFrequency(freq: ScheduleFrequency) {
        _uiState.value = _uiState.value.copy(frequency = freq)
    }

    fun setAutoRecord(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(autoRecord = enabled)
    }

    fun save(onSuccess: () -> Unit) {
        val state = _uiState.value
        val amount = evaluateExpressionUseCase(state.amountBuffer)
            ?: state.amountBuffer.toDoubleOrNull()
            ?: 0.0
        if (amount <= 0.0) {
            _uiState.value = state.copy(showInvalidAmountError = true)
            return
        }

        val finalTitle = state.title.trim().ifEmpty { state.categoryName }
        val finalNote = state.note.trim().ifEmpty { null }
        val effectiveNature = if (state.type == TransactionType.EXPENSE) state.costNature else CostNature.NOT_APPLICABLE

        viewModelScope.launch {
            if (state.saveAsSchedule && state.editingId == null) {
                val schedule = ScheduledPayment(
                    id = "sched_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                    title = finalTitle,
                    amount = amount,
                    type = state.type,
                    costNature = effectiveNature,
                    categoryName = state.categoryName,
                    frequency = state.frequency,
                    startDate = state.date,
                    nextDueDate = state.date,
                    autoRecord = state.autoRecord,
                    status = ScheduledPaymentStatus.ACTIVE,
                    note = finalNote,
                )
                scheduledPaymentRepository.upsert(schedule)
                syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled()
            } else {
                val curInst = state.currentInstallment.toIntOrNull()
                val totInst = state.totalInstallments.toIntOrNull()
                val tx = Transaction(
                    id = state.editingId ?: "tx_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                    title = finalTitle,
                    amount = amount,
                    type = state.type,
                    costNature = effectiveNature,
                    categoryName = state.categoryName,
                    date = state.date,
                    note = finalNote,
                    isInstallment = state.isInstallment,
                    installmentPlanId = if (state.isInstallment) "plan_${System.currentTimeMillis()}" else null,
                    currentInstallment = if (state.isInstallment) (curInst ?: 1) else null,
                    totalInstallments = if (state.isInstallment) (totInst ?: 3) else null,
                    installmentTotalAmount = if (state.isInstallment && totInst != null && totInst > 0) amount * totInst else null,
                    lenderName = if (state.isInstallment) state.lenderName.trim().ifEmpty { "SPayLater" } else null,
                )
                transactionRepository.upsert(tx)
            }
            onSuccess()
        }
    }

    fun deleteEditing(onDeleted: () -> Unit) {
        val id = _uiState.value.editingId ?: return
        viewModelScope.launch {
            transactionRepository.deleteById(id)
            onDeleted()
        }
    }
}
