package com.phutthada.moneytracker.domain.usecase.backup

import com.phutthada.moneytracker.data.backup.BudgetPlanDto
import com.phutthada.moneytracker.data.backup.FlutterBackupEnvelopeDto
import com.phutthada.moneytracker.data.backup.ScheduledPaymentDto
import com.phutthada.moneytracker.data.backup.TransactionDto
import com.phutthada.moneytracker.domain.model.BudgetPlan
import com.phutthada.moneytracker.domain.model.ScheduledPayment
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import java.time.LocalDateTime
import java.util.Locale
import javax.inject.Inject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class BackupRestoreResult(
    val budgetPlan: BudgetPlan?,
    val transactions: List<Transaction>?,
    val scheduledPayments: List<ScheduledPayment>?,
)

class ExportJsonBackupUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val json: Json,
) {
    suspend operator fun invoke(exportedAt: LocalDateTime = LocalDateTime.now()): String {
        val transactions = transactionRepository.getAllTransactions()
        val plan = budgetRepository.getBudgetPlan()
        val schedules = scheduledPaymentRepository.getAllScheduledPayments()
        return encode(transactions, plan, schedules, exportedAt)
    }

    fun encode(
        transactions: List<Transaction>,
        plan: BudgetPlan,
        scheduledPayments: List<ScheduledPayment>,
        exportedAt: LocalDateTime = LocalDateTime.now(),
    ): String {
        val envelope = FlutterBackupEnvelopeDto(
            version = "2.0.0",
            exportedAt = exportedAt.toString(),
            budgetPlan = BudgetPlanDto.fromDomain(plan),
            transactions = transactions.map { TransactionDto.fromDomain(it) },
            scheduledPayments = scheduledPayments.map { ScheduledPaymentDto.fromDomain(it) },
        )
        return json.encodeToString(envelope)
    }
}

class ImportJsonBackupUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val json: Json,
) {
    suspend operator fun invoke(rawJson: String): BackupRestoreResult? {
        val decoded = decode(rawJson) ?: return null
        decoded.budgetPlan?.let { budgetRepository.saveBudgetPlan(it) }
        decoded.transactions?.let { transactionRepository.replaceAll(it) }
        decoded.scheduledPayments?.let { scheduledPaymentRepository.replaceAll(it) }
        return decoded
    }

    fun decode(rawJson: String): BackupRestoreResult? =
        runCatching {
            val envelope = json.decodeFromString<FlutterBackupEnvelopeDto>(rawJson)
            val plan = envelope.budgetPlan?.toDomain()
            val transactions = envelope.transactions?.mapIndexed { idx, dto ->
                dto.toDomain(fallbackId = "restored_tx_${System.currentTimeMillis()}_$idx")
            }
            val schedules = envelope.scheduledPayments?.mapIndexed { idx, dto ->
                dto.toDomain(fallbackId = "restored_sched_${System.currentTimeMillis()}_$idx")
            }
            BackupRestoreResult(
                budgetPlan = plan,
                transactions = transactions,
                scheduledPayments = schedules,
            )
        }.getOrNull()
}

class ExportCsvUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
) {
    suspend operator fun invoke(): String = formatCsv(transactionRepository.getAllTransactions())

    fun formatCsv(transactions: List<Transaction>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Date,Title,Category,Type,CostNature,Amount,Note")
        for (tx in transactions) {
            val row = listOf(
                escapeCsv(tx.id),
                escapeCsv(tx.date.toString()),
                escapeCsv(tx.title),
                escapeCsv(tx.categoryName),
                escapeCsv(tx.type.wireName),
                escapeCsv(tx.costNature.wireName),
                String.format(Locale.US, "%.2f", tx.amount),
                escapeCsv(tx.note ?: ""),
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        return if (needsQuotes) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }
}
