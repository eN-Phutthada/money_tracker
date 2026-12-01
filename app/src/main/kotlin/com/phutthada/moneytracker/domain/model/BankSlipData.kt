package com.phutthada.moneytracker.domain.model

import java.time.LocalDateTime
import java.util.UUID

data class SlipPrediction(
    val category: String,
    val type: TransactionType,
    val costNature: CostNature,
    val confidence: Double,
    val reason: String,
) {
    val isHighConfidence: Boolean get() = confidence >= 0.70
    val isMediumConfidence: Boolean get() = confidence >= 0.40 && confidence < 0.70
}

data class BankSlipData(
    val amount: Double,
    val transactionDate: LocalDateTime,
    val senderName: String? = null,
    val senderAccount: String? = null,
    val receiverName: String? = null,
    val receiverAccount: String? = null,
    val referenceNo: String? = null,
    val memo: String? = null,
    val bankName: String,
    val isKrungthai: Boolean,
    val suggestedCategory: String,
    val suggestedType: TransactionType,
    val suggestedCostNature: CostNature,
    val rawText: String,
    val hasParsedDateTime: Boolean,
    val hasParsedTime: Boolean,
    val predictionConfidence: Double,
    val predictionReason: String,
    val receiptItems: List<String> = emptyList(),
    val receiptItemCount: Int? = null,
    val imagePath: String? = null,
    val isInstallment: Boolean = false,
    val installmentPlanId: String? = null,
    val currentInstallment: Int? = null,
    val totalInstallments: Int? = null,
    val installmentTotalAmount: Double? = null,
    val lenderName: String? = null,
) {
    val hasInstallmentInfo: Boolean
        get() = (isInstallment || currentInstallment != null) &&
            totalInstallments != null &&
            totalInstallments > 0

    val totalItemCount: Int
        get() = receiptItemCount ?: if (receiptItems.isNotEmpty()) receiptItems.size else 1

    val is7Eleven: Boolean
        get() {
            val lowerBank = bankName.lowercase()
            val lowerRaw = rawText.lowercase()
            val lowerReceiver = (receiverName ?: "").lowercase()
            return lowerBank.contains("7-eleven") ||
                lowerBank.contains("7-11") ||
                lowerBank.contains("เซเว่น") ||
                lowerBank.contains("ซีพี ออลล์") ||
                lowerBank.contains("ซีพีออลล์") ||
                lowerReceiver.contains("7-eleven") ||
                lowerReceiver.contains("ซีพี ออลล์") ||
                lowerRaw.contains("7-eleven") ||
                lowerRaw.contains("7-11") ||
                lowerRaw.contains("เซเว่น") ||
                lowerRaw.contains("ซีพี ออลล์") ||
                lowerRaw.contains("cp all") ||
                lowerRaw.contains("cpall")
        }

    val isReceipt: Boolean
        get() {
            val lowerBank = bankName.lowercase()
            val lowerRaw = rawText.lowercase()
            return is7Eleven ||
                lowerBank.contains("ใบเสร็จ") ||
                lowerBank.contains("receipt") ||
                lowerRaw.contains("ใบเสร็จรับเงิน") ||
                lowerRaw.contains("ใบกำกับภาษีอย่างย่อ") ||
                receiptItems.isNotEmpty()
        }

    fun getPredictedTitle(
        langCode: String = "th",
        typeOverride: TransactionType? = null,
    ): String {
        val isEnglish = langCode.trim().equals("en", ignoreCase = true)
        val activeType = typeOverride ?: suggestedType

        if (isInstallment || hasInstallmentInfo) {
            val lender = lenderName ?: "SPayLater"
            return when {
                currentInstallment != null && totalInstallments != null ->
                    if (isEnglish) {
                        "$lender Payment (Inst. $currentInstallment/$totalInstallments)"
                    } else {
                        "ชำระ $lender (งวด $currentInstallment/$totalInstallments)"
                    }
                totalInstallments != null ->
                    if (isEnglish) {
                        "$lender Payment ($totalInstallments installments)"
                    } else {
                        "ผ่อนชำระ $lender ($totalInstallments เดือน)"
                    }
                else -> if (isEnglish) "$lender Payment" else "ชำระบิล $lender"
            }
        }

        if (is7Eleven) {
            val cleanItems = receiptItems
                .map(::cleanReceiptItemName)
                .filter { it.isNotEmpty() }
            if (cleanItems.isNotEmpty()) {
                return when (cleanItems.size) {
                    1 -> "7-Eleven: ${cleanItems.first()}"
                    2 -> "7-Eleven: ${cleanItems[0]}, ${cleanItems[1]}"
                    else -> if (isEnglish) {
                        "7-Eleven: ${cleanItems.first()} & others (${cleanItems.size} items)"
                    } else {
                        "7-Eleven: ${cleanItems.first()} และอื่นๆ (${cleanItems.size} รายการ)"
                    }
                }
            }
            return if (isEnglish) "7-Eleven" else "ซื้อของ 7-Eleven"
        }

        if (isReceipt && receiptItems.isNotEmpty()) {
            val cleanItems = receiptItems
                .map(::cleanReceiptItemName)
                .filter { it.isNotEmpty() }
            val storeName = (receiverName?.takeIf { it.isNotBlank() && !it.contains("ซีพี") }
                ?: if (bankName.contains("7-Eleven")) "7-Eleven" else bankName)
                .replace(Regex("\\s*\\([^)]*\\)"), "")
                .trim()
            if (cleanItems.isNotEmpty()) {
                return when (cleanItems.size) {
                    1 -> "$storeName: ${cleanItems.first()}"
                    2 -> "$storeName: ${cleanItems[0]}, ${cleanItems[1]}"
                    else -> if (isEnglish) {
                        "$storeName: ${cleanItems.first()} & others (${cleanItems.size} items)"
                    } else {
                        "$storeName: ${cleanItems.first()} และอื่นๆ (${cleanItems.size} รายการ)"
                    }
                }
            }
        }

        if (activeType == TransactionType.INCOME) {
            if (!senderName.isNullOrBlank()) {
                val clean = senderName.trim()
                    .removePrefix("รับเงินจาก ")
                    .removePrefix("รับจาก ")
                    .removePrefix("รายได้จาก ")
                    .trim()
                return if (isEnglish) "Income: $clean" else "รับเงินจาก $clean"
            }
            return if (isEnglish) "Incoming Transfer" else "เงินโอนเข้า"
        }

        if (!receiverName.isNullOrBlank()) {
            val clean = receiverName.trim()
                .removePrefix("โอนให้ ")
                .removePrefix("โอนไปยัง ")
                .removePrefix("จ่าย ")
                .trim()
            return if (isEnglish) "Pay $clean" else "โอนให้ $clean"
        }

        if (!memo.isNullOrBlank()) return memo.trim()
        return bankName
    }

    fun toTransaction(
        idOverride: String? = null,
        titleOverride: String? = null,
        categoryOverride: String? = null,
        typeOverride: TransactionType? = null,
        costNatureOverride: CostNature? = null,
        noteOverride: String? = null,
        langCode: String = "th",
    ): Transaction {
        val resolvedType = typeOverride ?: suggestedType
        val resolvedCostNature = if (resolvedType == TransactionType.EXPENSE) {
            costNatureOverride ?: suggestedCostNature
        } else {
            CostNature.NOT_APPLICABLE
        }
        val resolvedNote = noteOverride ?: buildList {
            if (!receiverName.isNullOrBlank()) add("ผู้รับ: $receiverName")
            if (!memo.isNullOrBlank()) add("บันทึก: $memo")
            if (!referenceNo.isNullOrBlank()) add("อ้างอิง: $referenceNo")
        }.joinToString(" | ").ifBlank { null }

        return Transaction(
            id = idOverride ?: "slip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = titleOverride ?: getPredictedTitle(langCode = langCode, typeOverride = resolvedType),
            amount = amount,
            type = resolvedType,
            costNature = resolvedCostNature,
            categoryName = categoryOverride ?: suggestedCategory,
            date = transactionDate,
            note = resolvedNote,
            imagePath = imagePath,
            isInstallment = isInstallment || hasInstallmentInfo,
            installmentPlanId = installmentPlanId,
            currentInstallment = currentInstallment,
            totalInstallments = totalInstallments,
            installmentTotalAmount = installmentTotalAmount,
            lenderName = lenderName,
        )
    }

    private fun cleanReceiptItemName(raw: String): String {
        var s = raw.trim()
        s = s.replaceFirst(Regex("^(?:\\d{1,2}[.\\s:\\-xX]+)+"), "").trim()
        s = s.replace(
            Regex(
                "\\s*(?:\\(\\s*\\d+(?:\\.\\d{1,2})?\\s*(?:บาท|บ\\.|THB|\\.-|-)?\\s*\\)|\\d{1,5}\\.\\d{2}\\s*(?:บาท|บ\\.|THB|\\.-)?|\\d{1,5}\\s*(?:บาท|บ\\.|THB|\\.-))\\s*$",
                RegexOption.IGNORE_CASE,
            ),
            "",
        ).trim()
        return s.replace(Regex("^[.\\-:\\s,]+|[.\\-:\\s,]+$"), "").trim()
    }
}
