package com.phutthada.moneytracker.domain.usecase.slip

import android.graphics.Bitmap
import com.phutthada.moneytracker.data.local.storage.SlipFileStorage
import com.phutthada.moneytracker.data.ocr.BankOcrEngine
import com.phutthada.moneytracker.data.ocr.BankSlipParser
import com.phutthada.moneytracker.data.ocr.PromptPayQrDecoder
import com.phutthada.moneytracker.data.ocr.SlipCategoryPredictor
import com.phutthada.moneytracker.domain.model.BankSlipData
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

enum class SlipScanSource {
    QR_AND_OCR,
    QR_ONLY,
    OCR_ONLY,
}

sealed interface SlipScanOutcome {
    data class Success(
        val slipData: BankSlipData,
        val duplicateTransaction: Transaction?,
        val source: SlipScanSource,
    ) : SlipScanOutcome

    data object Unrecognized : SlipScanOutcome
    data class Error(val message: String) : SlipScanOutcome
}

class ScanBankSlipUseCase @Inject constructor(
    private val qrDecoder: PromptPayQrDecoder,
    private val ocrEngine: BankOcrEngine,
    private val slipFileStorage: SlipFileStorage,
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(
        bitmap: Bitmap,
        saveImage: Boolean = true,
    ): SlipScanOutcome = runCatching {
        val history = transactionRepository.getAllTransactions()
        val settings = settingsRepository.observeSettings().first()
        val userName = settings.userName.takeIf { it.isNotBlank() }

        val (qrSlip, ocrSlip) = coroutineScope {
            val qrDeferred = async(Dispatchers.Default) {
                val rawQr = qrDecoder.decodeQrFromBitmap(bitmap) ?: return@async null
                PromptPayQrDecoder.parsePromptPaySlipQr(
                    qrText = rawQr,
                    userProfileName = userName,
                    history = history,
                )
            }
            val ocrDeferred = async(Dispatchers.Default) {
                val rawOcr = ocrEngine.recognizeText(bitmap) ?: return@async null
                if (!BankSlipParser.isValidBankSlip(rawOcr) && !BankSlipParser.isStoreReceipt(rawOcr)) {
                    return@async null
                }
                BankSlipParser.parse(
                    rawText = rawOcr,
                    userProfileName = userName,
                    history = history,
                )
            }
            qrDeferred.await() to ocrDeferred.await()
        }

        val merged = mergeQrAndOcr(qrSlip, ocrSlip, userName, history)
            ?: return@runCatching SlipScanOutcome.Unrecognized

        val savedPath = if (saveImage) {
            withContext(Dispatchers.IO) {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                slipFileStorage.saveBytes(baos.toByteArray(), extension = "jpg")
            }
        } else {
            null
        }

        val finalSlip = merged.copy(imagePath = savedPath)
        val duplicate = BankSlipParser.findDuplicateTransaction(finalSlip, history)
        val source = when {
            qrSlip != null && ocrSlip != null -> SlipScanSource.QR_AND_OCR
            qrSlip != null -> SlipScanSource.QR_ONLY
            else -> SlipScanSource.OCR_ONLY
        }

        SlipScanOutcome.Success(
            slipData = finalSlip,
            duplicateTransaction = duplicate,
            source = source,
        )
    }.getOrElse { err ->
        SlipScanOutcome.Error(err.message ?: "Slip scan failed")
    }

    companion object {
        fun mergeQrAndOcr(
            qrSlip: BankSlipData?,
            ocrSlip: BankSlipData?,
            userProfileName: String? = null,
            history: List<Transaction> = emptyList(),
        ): BankSlipData? {
            if (qrSlip == null && ocrSlip == null) return null
            if (qrSlip == null) return ocrSlip
            if (ocrSlip == null) return qrSlip

            val amount = if (qrSlip.amount > 0.0) qrSlip.amount else ocrSlip.amount
            val refNo = qrSlip.referenceNo ?: ocrSlip.referenceNo
            val bankName = if (ocrSlip.is7Eleven) ocrSlip.bankName else qrSlip.bankName
            val isKtb = qrSlip.isKrungthai || ocrSlip.isKrungthai
            val date = when {
                ocrSlip.hasParsedDateTime && ocrSlip.hasParsedTime -> ocrSlip.transactionDate
                qrSlip.hasParsedDateTime && qrSlip.hasParsedTime -> qrSlip.transactionDate
                ocrSlip.hasParsedDateTime -> ocrSlip.transactionDate
                else -> qrSlip.transactionDate
            }
            val receiver = ocrSlip.receiverName ?: qrSlip.receiverName
            val sender = ocrSlip.senderName ?: qrSlip.senderName
            val memo = ocrSlip.memo ?: qrSlip.memo

            val prediction = SlipCategoryPredictor.predict(
                memo = memo,
                receiverName = receiver,
                senderName = sender,
                userProfileName = userProfileName,
                fullText = "${ocrSlip.rawText}\n${qrSlip.rawText}",
                amount = amount,
                transactionDate = date,
                history = history,
            )

            return ocrSlip.copy(
                amount = amount,
                transactionDate = date,
                senderName = sender,
                receiverName = receiver,
                referenceNo = refNo,
                memo = memo,
                bankName = bankName,
                isKrungthai = isKtb,
                hasParsedDateTime = ocrSlip.hasParsedDateTime || qrSlip.hasParsedDateTime,
                hasParsedTime = ocrSlip.hasParsedTime || qrSlip.hasParsedTime,
                suggestedCategory = prediction.category,
                suggestedType = prediction.type,
                suggestedCostNature = prediction.costNature,
                predictionConfidence = prediction.confidence,
                predictionReason = prediction.reason,
            )
        }
    }
}
