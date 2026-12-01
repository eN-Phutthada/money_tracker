package com.phutthada.moneytracker.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.data.local.storage.SlipFileStorage
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.schedule.DeleteTransactionWithRollbackUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TransactionFilterTab {
    ALL,
    EXPENSE,
    INCOME,
    SAVINGS,
    INSTALLMENTS,
}

data class TransactionsUiState(
    val query: String = "",
    val filter: TransactionFilterTab = TransactionFilterTab.ALL,
    val items: List<Transaction> = emptyList(),
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val deleteTransactionWithRollbackUseCase: DeleteTransactionWithRollbackUseCase,
    private val slipFileStorage: SlipFileStorage,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(TransactionFilterTab.ALL)

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeTransactions(),
        queryFlow,
        filterFlow,
    ) { all, q, tab ->
        val trimmed = q.trim().lowercase()
        val filtered = all.filter { tx ->
            val matchesTab = when (tab) {
                TransactionFilterTab.ALL -> true
                TransactionFilterTab.EXPENSE -> tx.isExpense
                TransactionFilterTab.INCOME -> tx.isIncome
                TransactionFilterTab.SAVINGS -> tx.isSavings
                TransactionFilterTab.INSTALLMENTS -> tx.hasInstallmentInfo || tx.isInstallment
            }
            val matchesQuery = trimmed.isEmpty() ||
                tx.title.lowercase().contains(trimmed) ||
                tx.categoryName.lowercase().contains(trimmed) ||
                (tx.note?.lowercase()?.contains(trimmed) == true)
            matchesTab && matchesQuery
        }.sortedByDescending { it.date }

        TransactionsUiState(
            query = q,
            filter = tab,
            items = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(),
    )

    fun setQuery(query: String) {
        queryFlow.value = query
    }

    fun setFilter(tab: TransactionFilterTab) {
        filterFlow.value = tab
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            deleteTransactionWithRollbackUseCase(id)
        }
    }

    fun advanceInstallment(tx: Transaction) {
        val current = tx.currentInstallment ?: return
        val total = tx.totalInstallments ?: return
        if (current >= total) return

        val nextIdx = current + 1
        val lender = tx.lenderName ?: "SPayLater"
        val nextTx = tx.copy(
            id = "inst_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = "$lender ($nextIdx/$total)",
            date = LocalDateTime.now(),
            currentInstallment = nextIdx,
            imagePath = null,
            scheduledPaymentId = null,
            originalScheduledDueDate = null,
        )
        viewModelScope.launch {
            transactionRepository.upsert(nextTx)
        }
    }

    fun resolveSlipFile(pathOrName: String?): File? = slipFileStorage.resolveFile(pathOrName)
}
