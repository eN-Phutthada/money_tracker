package com.phutthada.moneytracker.feature.scheduled

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.usecase.schedule.ExecuteScheduledPaymentUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.SkipScheduledPaymentUseCase
import com.phutthada.moneytracker.domain.usecase.schedule.SyncFixedCostsWithSchedulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScheduledPresetOption(
    val titleResId: Int,
    val defaultAmount: Double,
    val type: TransactionType,
    val costNature: CostNature,
    val categoryName: String,
    val frequency: ScheduleFrequency,
)

@HiltViewModel
class ScheduledPaymentsViewModel @Inject constructor(
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val executeScheduledPaymentUseCase: ExecuteScheduledPaymentUseCase,
    private val skipScheduledPaymentUseCase: SkipScheduledPaymentUseCase,
    private val syncFixedCostsWithSchedulesUseCase: SyncFixedCostsWithSchedulesUseCase,
) : ViewModel() {

    val schedules: StateFlow<List<ScheduledPayment>> =
        scheduledPaymentRepository.observeScheduledPayments().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val presets: List<ScheduledPresetOption> = listOf(
        ScheduledPresetOption(
            titleResId = R.string.preset_rent,
            defaultAmount = 6500.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "ที่อยู่อาศัย",
            frequency = ScheduleFrequency.MONTHLY,
        ),
        ScheduledPresetOption(
            titleResId = R.string.preset_internet,
            defaultAmount = 599.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "สาธารณูปโภค",
            frequency = ScheduleFrequency.MONTHLY,
        ),
        ScheduledPresetOption(
            titleResId = R.string.preset_phone,
            defaultAmount = 399.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "สาธารณูปโภค",
            frequency = ScheduleFrequency.MONTHLY,
        ),
        ScheduledPresetOption(
            titleResId = R.string.preset_streaming,
            defaultAmount = 169.0,
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            categoryName = "บันเทิง/พักผ่อน",
            frequency = ScheduleFrequency.MONTHLY,
        ),
        ScheduledPresetOption(
            titleResId = R.string.preset_salary,
            defaultAmount = 30000.0,
            type = TransactionType.INCOME,
            costNature = CostNature.NOT_APPLICABLE,
            categoryName = "เงินเดือน",
            frequency = ScheduleFrequency.MONTHLY,
        ),
    )

    fun createFromPreset(preset: ScheduledPresetOption, localizedTitle: String) {
        val now = LocalDateTime.now()
        val item = ScheduledPayment(
            id = "preset_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = localizedTitle,
            amount = preset.defaultAmount,
            type = preset.type,
            costNature = preset.costNature,
            categoryName = preset.categoryName,
            frequency = preset.frequency,
            startDate = now,
            nextDueDate = now,
            autoRecord = false,
            status = ScheduledPaymentStatus.ACTIVE,
        )
        viewModelScope.launch {
            scheduledPaymentRepository.upsert(item)
            syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled()
        }
    }

    fun executeNow(item: ScheduledPayment) {
        viewModelScope.launch {
            executeScheduledPaymentUseCase(item)
        }
    }

    fun skip(id: String) {
        viewModelScope.launch {
            skipScheduledPaymentUseCase(id)
        }
    }

    fun togglePause(item: ScheduledPayment) {
        val nextStatus = if (item.isPaused) {
            ScheduledPaymentStatus.ACTIVE
        } else {
            ScheduledPaymentStatus.PAUSED
        }
        viewModelScope.launch {
            scheduledPaymentRepository.upsert(item.copy(status = nextStatus))
            syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled()
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            scheduledPaymentRepository.deleteById(id)
            syncFixedCostsWithSchedulesUseCase.syncIfAutoEnabled()
        }
    }
}
