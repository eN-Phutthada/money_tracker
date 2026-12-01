package com.phutthada.moneytracker.feature.datamanagement

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.backup.ExportCsvUseCase
import com.phutthada.moneytracker.domain.usecase.backup.ExportJsonBackupUseCase
import com.phutthada.moneytracker.domain.usecase.backup.ImportJsonBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DataActionStatus {
    data object Idle : DataActionStatus
    data object Exported : DataActionStatus
    data class Restored(val txCount: Int, val scheduleCount: Int) : DataActionStatus
    data object Cleared : DataActionStatus
    data object Failed : DataActionStatus
}

@HiltViewModel
class DataManagementViewModel @Inject constructor(
    private val exportJsonBackupUseCase: ExportJsonBackupUseCase,
    private val importJsonBackupUseCase: ImportJsonBackupUseCase,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
) : ViewModel() {

    private val _status = MutableStateFlow<DataActionStatus>(DataActionStatus.Idle)
    val status: StateFlow<DataActionStatus> = _status.asStateFlow()

    fun exportJsonToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val payload = exportJsonBackupUseCase()
                writeText(context, uri, payload)
            }.getOrDefault(false)
            _status.value = if (ok) DataActionStatus.Exported else DataActionStatus.Failed
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val payload = exportCsvUseCase()
                writeText(context, uri, payload)
            }.getOrDefault(false)
            _status.value = if (ok) DataActionStatus.Exported else DataActionStatus.Failed
        }
    }

    fun importJsonFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val raw = readText(context, uri) ?: return@runCatching null
                importJsonBackupUseCase(raw)
            }.getOrNull()

            _status.value = if (result != null) {
                DataActionStatus.Restored(
                    txCount = result.transactions?.size ?: 0,
                    scheduleCount = result.scheduledPayments?.size ?: 0,
                )
            } else {
                DataActionStatus.Failed
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            transactionRepository.clearAll()
            scheduledPaymentRepository.clearAll()
            _status.value = DataActionStatus.Cleared
        }
    }

    private suspend fun writeText(context: Context, uri: Uri, content: String): Boolean =
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(content)
                }
                true
            } ?: false
        }

    private suspend fun readText(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            }
        }
}
