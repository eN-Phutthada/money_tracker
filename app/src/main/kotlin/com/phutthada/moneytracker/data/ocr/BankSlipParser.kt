package com.phutthada.moneytracker.data.ocr

import com.phutthada.moneytracker.domain.model.BankSlipData
import com.phutthada.moneytracker.domain.model.Transaction
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Pure-Kotlin regex & semantic parser for 15+ Thai financial institutions,
 * retail/7-Eleven receipts, BE/CE date-time scoring, and SPayLater/installment extraction.
 */
object BankSlipParser {

    private data class ReceiptParsedItem(
        val name: String,
        val price: Double,
        val quantity: Int = 1,
    )

    private data class ExtractedDateTime(
        val dateTime: LocalDateTime,
        val hasTime: Boolean,
    )

    private data class InstallmentParsedResult(
        val isInstallment: Boolean = false,
        val currentInstallment: Int? = null,
        val totalInstallments: Int? = null,
        val installmentTotalAmount: Double? = null,
        val lenderName: String? = null,
        val planId: String? = null,
    )

    private val thaiDigits = charArrayOf('๐', '๑', '๒', '๓', '๔', '๕', '๖', '๗', '๘', '๙')

    private val thaiMonths: Map<String, Int> = mapOf(
        "มกราคม" to 1, "ม.ค." to 1, "ม.ค" to 1, "มค" to 1, "ม. ค." to 1, "ม. ค" to 1,
        "กุมภาพันธ์" to 2, "ก.พ." to 2, "ก.พ" to 2, "กพ" to 2, "ก. พ." to 2, "ก. พ" to 2,
        "มีนาคม" to 3, "มี.ค." to 3, "มี.ค" to 3, "มีค" to 3, "มี. ค." to 3, "มี. ค" to 3,
        "เมษายน" to 4, "เม.ย." to 4, "เม.ย" to 4, "เมย" to 4, "เม. ย." to 4, "เม. ย" to 4,
        "พฤษภาคม" to 5, "พ.ค." to 5, "พ.ค" to 5, "พค" to 5, "พ. ค." to 5, "พ. ค" to 5,
        "มิถุนายน" to 6, "มิ.ย." to 6, "มิ.ย" to 6, "มิย" to 6, "มิ. ย." to 6, "มิ. ย" to 6,
        "กรกฎาคม" to 7, "ก.ค." to 7, "ก.ค" to 7, "กค" to 7, "ก. ค." to 7, "ก. ค" to 7,
        "สิงหาคม" to 8, "ส.ค." to 8, "ส.ค" to 8, "สค" to 8, "ส. ค." to 8, "ส. ค" to 8,
        "กันยายน" to 9, "ก.ย." to 9, "ก.ย" to 9, "กย" to 9, "ก. ย." to 9, "ก. ย" to 9,
        "ตุลาคม" to 10, "ต.ค." to 10, "ต.ค" to 10, "ตค" to 10, "ต. ค." to 10, "ต. ค" to 10,
        "พฤศจิกายน" to 11, "พ.ย." to 11, "พ.ย" to 11, "พย" to 11, "พ. ย." to 11, "พ. ย" to 11,
        "ธันวาคม" to 12, "ธ.ค." to 12, "ธ.ค" to 12, "ธค" to 12, "ธ. ค." to 12, "ธ. ค" to 12,
    )

    private val engMonths: Map<String, Int> = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
    )

    private val thaiMonthPattern: String = thaiMonths.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    fun isKrungthaiSlip(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("กรุงไทย") ||
            lower.contains("krungthai") ||
            lower.contains("ktb") ||
            lower.contains("006") ||
            lower.contains("เป๋าตัง")
    }

    fun isValidBankSlip(text: String): Boolean {
        val lower = text.lowercase()
        val keywords = listOf(
            "7-eleven", "7-11", "เซเว่น", "ซีพี ออลล์", "ซีพีออลล์", "cp all", "cpall",
            "ใบเสร็จรับเงิน", "ใบกำกับภาษีอย่างย่อ", "tax inv", "กสิกร", "k plus", "kbank",
            "ไทยพาณิชย์", "scb", "กรุงเทพ", "bangkok bank", "กรุงศรี", "krungsri", "kma",
            "ทหารไทยธนชาต", "ttb", "ออมสิน", "mymo", "ธ.ก.ส.", "baac", "truemoney",
            "ทรูมันนี่", "kkp", "เกียรตินาคิน", "dime", "uob", "ยูโอบี", "cimb",
            "ซีไอเอ็มบี", "tisco", "ทิสโก้", "แลนด์ แอนด์ เฮ้าส์", "lhb", "shopeepay",
            "ช้อปปี้", "spaylater", "spay later", "s pay later", "seamoney", "ซีมันนี่",
            "ผ่อนชำระ", "icbc", "พร้อมเพย์", "promptpay", "โอนเงิน", "สำเร็จ",
            "transfer", "successful",
        )
        return isKrungthaiSlip(text) || keywords.any { lower.contains(it) }
    }

    fun is7ElevenSlip(text: String): Boolean {
        val lower = text.lowercase()
        return listOf(
            "7-eleven", "7 eleven", "7-11", "7 11", "เซเว่น",
            "ซีพี ออลล์", "ซีพีออลล์", "cp all", "cpall",
            "seven eleven", "seven-eleven", "all member", "allmember",
            "cp-all", "c.p. all", "c.p.all", "7-e1even", "7e1even", "7eleven",
        ).any { lower.contains(it) }
    }

    fun isStoreReceipt(text: String): Boolean {
        val lower = text.lowercase()
        return is7ElevenSlip(text) ||
            lower.contains("ใบเสร็จรับเงิน") ||
            lower.contains("ใบกำกับภาษีอย่างย่อ") ||
            lower.contains("tax invoice (abb)") ||
            lower.contains("tax inv (abb)") ||
            lower.contains("tax inv(abb)") ||
            lower.contains("abb no") ||
            lower.contains("abb.") ||
            lower.contains("ยอดสุทธิ") ||
            lower.contains("ยอดเงินสุทธิ") ||
            lower.contains("รวมเงินสุทธิ") ||
            Regex("\\bnet\\s*total\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
    }

    fun detectBankName(fullText: String): String {
        if (is7ElevenSlip(fullText)) return "7-Eleven"
        val lower = fullText.lowercase()
        return when {
            lower.contains("k plus") || lower.contains("กสิกร") || lower.contains("kbank") || lower.contains("kasikorn") ->
                "ธนาคารกสิกรไทย (K PLUS)"
            lower.contains("scb") || lower.contains("ไทยพาณิชย์") || lower.contains("แม่มณี") || lower.contains("siam commercial") ->
                "ธนาคารไทยพาณิชย์ (SCB EASY)"
            lower.contains("bangkok bank") || lower.contains("กรุงเทพ") || lower.contains("bualuang") ->
                "ธนาคารกรุงเทพ (Bualuang mBanking)"
            lower.contains("krungsri") || lower.contains("กรุงศรี") || lower.contains("kma") || lower.contains("ayudhya") ->
                "ธนาคารกรุงศรีอยุธยา (KMA)"
            lower.contains("ttb") || lower.contains("ทหารไทยธนชาต") || lower.contains("tmb") || lower.contains("thanachart") ->
                "ทีเอ็มบีธนชาต (ttb touch)"
            lower.contains("mymo") || lower.contains("ออมสิน") || lower.contains("gsb") || lower.contains("government savings") ->
                "ธนาคารออมสิน (MyMo)"
            lower.contains("baac") || lower.contains("ธ.ก.ส.") || lower.contains("ธกส") || lower.contains("agricultural") ->
                "ธ.ก.ส. (BAAC Mobile)"
            lower.contains("kkp") || lower.contains("เกียรตินาคิน") || lower.contains("dime") ->
                "ธนาคารเกียรตินาคินภัทร (KKP)"
            lower.contains("uob") || lower.contains("ยูโอบี") || lower.contains("tmrw") ->
                "ธนาคารยูโอบี (UOB TMRW)"
            lower.contains("cimb") || lower.contains("ซีไอเอ็มบี") ->
                "ธนาคารซีไอเอ็มบี ไทย"
            lower.contains("tisco") || lower.contains("ทิสโก้") ->
                "ธนาคารทิสโก้"
            lower.contains("lh bank") || lower.contains("lhb") || lower.contains("แลนด์ แอนด์ เฮ้าส์") ->
                "ธนาคารแลนด์ แอนด์ เฮ้าส์ (LHB You)"
            lower.contains("spaylater") || lower.contains("spay later") || lower.contains("s pay later") ||
                lower.contains("seamoney") || lower.contains("ซีมันนี่") ->
                "ShopeePay (SPayLater)"
            lower.contains("shopeepay") || lower.contains("ช้อปปี้เพย์") || lower.contains("shopee pay") ->
                "ช้อปปี้เพย์ (ShopeePay)"
            lower.contains("icbc") || lower.contains("ไอซีบีซี") ->
                "ธนาคารไอซีบีซี (ไทย)"
            lower.contains("truemoney") || lower.contains("ทรูมันนี่") || lower.contains("true money") ->
                "ทรูมันนี่ (TrueMoney Wallet)"
            lower.contains("เป๋าตัง") || lower.contains("paotang") ->
                "ธนาคารกรุงไทย (เป๋าตัง)"
            else -> "ธนาคารกรุงไทย (Krungthai NEXT)"
        }
    }

    fun parse(
        rawText: String,
        userProfileName: String? = null,
        history: List<Transaction> = emptyList(),
        fallbackNow: LocalDateTime = LocalDateTime.now(),
    ): BankSlipData {
        var converted = rawText
        for (i in 0..9) {
            converted = converted.replace(thaiDigits[i], ('0' + i))
        }
        converted = converted
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace("\uFEFF", "")
            .replace("\u00A0", " ")
            .replace("\u0E4D\u0E32", "\u0E33")

        converted = converted.replace(Regex("(\\d+)\\s*\\.\\s*(\\d{2})\\b")) { m ->
            "${m.groupValues[1]}.${m.groupValues[2]}"
        }
        converted = converted.replace(Regex("(ม|ก|มี|เม|พ|มิ|กร|ส|กัน|ต|ธ|พฤ)\\s*[.,]\\s*(ค|พ|ยน|ย)\\s*[.,]?")) { m ->
            "${m.groupValues[1]}.${m.groupValues[2]}."
        }
        converted = converted.replace(Regex("(\\d{1,2})([มกพยรสธน][.,])")) { m ->
            "${m.groupValues[1]} ${m.groupValues[2]}"
        }
        converted = converted.replace(Regex("([.,][คพยน][.,]?)(\\d{2,4})")) { m ->
            "${m.groupValues[1]} ${m.groupValues[2]}"
        }

        val normalized = converted.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val bankName = detectBankName(normalized)
        val isKtb = isKrungthaiSlip(normalized) || bankName.contains("กรุงไทย")
        val isStore = isStoreReceipt(normalized)
        val receiptItems = if (isStore) extractReceiptItems(lines) else emptyList()
        val amount = extractAmount(normalized, lines, receiptItems)
        val dateResult = extractDateTime(normalized, lines, fallbackNow)
        val date = dateResult?.dateTime ?: fallbackNow
        val refNo = extractReferenceNumber(normalized, lines)
        val sender = extractSender(lines)
        val senderAccount = extractSenderAccount(lines)
        val receiver = extractReceiver(lines)
        val receiverAccount = extractReceiverAccount(lines)
        val memo = extractMemo(lines, receiptItems, normalized)
        val receiptItemCount = if (isStore) extractReceiptItemCount(lines, receiptItems) else null

        val prediction = SlipCategoryPredictor.predict(
            memo = memo,
            receiverName = receiver,
            senderName = sender,
            userProfileName = userProfileName,
            fullText = normalized,
            amount = amount,
            transactionDate = date,
            history = history,
        )

        val installment = extractInstallmentData(
            fullText = normalized,
            lines = lines,
            amount = amount,
            refNo = refNo,
        )

        return BankSlipData(
            amount = amount,
            transactionDate = date,
            senderName = sender,
            senderAccount = senderAccount,
            receiverName = receiver,
            receiverAccount = receiverAccount,
            referenceNo = refNo,
            memo = memo,
            bankName = bankName,
            isKrungthai = isKtb,
            suggestedCategory = prediction.category,
            suggestedType = prediction.type,
            suggestedCostNature = prediction.costNature,
            rawText = rawText,
            hasParsedDateTime = dateResult != null,
            hasParsedTime = dateResult?.hasTime == true,
            predictionConfidence = prediction.confidence,
            predictionReason = prediction.reason,
            receiptItems = receiptItems.map { "${if (it.quantity > 0) "${it.quantity} " else ""}${it.name}" },
            receiptItemCount = receiptItemCount,
            isInstallment = installment.isInstallment,
            installmentPlanId = installment.planId,
            currentInstallment = installment.currentInstallment,
            totalInstallments = installment.totalInstallments,
            installmentTotalAmount = installment.installmentTotalAmount,
            lenderName = installment.lenderName,
        )
    }

    fun findDuplicateTransaction(
        slip: BankSlipData,
        transactions: List<Transaction>,
    ): Transaction? {
        for (t in transactions) {
            if (!slip.referenceNo.isNullOrBlank()) {
                if (t.id.contains(slip.referenceNo) || (t.note?.contains(slip.referenceNo) == true)) {
                    return t
                }
            }
            if (abs(t.amount - slip.amount) < 0.01) {
                val diffMin = abs(ChronoUnit.MINUTES.between(t.date, slip.transactionDate))
                if (diffMin <= 2L) return t
            }
        }
        return null
    }

    fun isDuplicate(slip: BankSlipData, transactions: List<Transaction>): Boolean =
        findDuplicateTransaction(slip, transactions) != null

    private fun extractAmount(
        fullText: String,
        lines: List<String>,
        receiptItems: List<ReceiptParsedItem>,
    ): Double {
        if (isStoreReceipt(fullText)) {
            val receiptAmt = extractReceiptAmount(fullText, lines, receiptItems)
            if (receiptAmt > 0.0) return receiptAmt
        }

        val netRegex = Regex(
            "(?:ยอดสุทธิ|รวมสุทธิ|ยอดเงินสุทธิ|รวมเงินสุทธิ|มูลค่าสุทธิ|Net\\s*Total|Total\\s*Net|Net\\s*Amount|Net\\s*Amt)(?:\\s*\\([^)]+\\))?\\s*[:：\\-]?\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|\\.[0-9]{1,2}|[0-9]+)",
            RegexOption.IGNORE_CASE,
        )
        netRegex.findAll(fullText).forEach { m ->
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
            if (v != null && v > 0.0) return v
        }

        val amountKeywordRegex = Regex(
            "(?:รวมทั้งสิ้น|รวมเงิน|จำนวนเงิน|จํานวนเงิน|ยอดเงิน|ยอดโอน|ยอดชำระ|จำนวนโอน|Total|Amount|Amt|Transfer\\s*Amount)(?:\\s*\\([^)]+\\))?\\s*[:：\\-]?\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|\\.[0-9]{1,2}|[0-9]+)",
            RegexOption.IGNORE_CASE,
        )
        amountKeywordRegex.findAll(fullText).forEach { m ->
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
            if (v != null && v > 0.0) return v
        }

        for (i in lines.indices) {
            val line = lines[i].lowercase()
            val isAmountLine = line.contains("ยอดสุทธิ") || line.contains("รวมเงิน") ||
                line.contains("ยอดรวม") || line.contains("รวมทั้งสิ้น") ||
                line.contains("จำนวนเงิน") || line.contains("ยอดเงิน") ||
                line.contains("ยอดโอน") || line.contains("ยอดชำระ") ||
                line.contains("amount") || (line.contains("total") && !line.contains("item"))

            if (isAmountLine) {
                Regex("([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{2})?)").find(line)?.let { m ->
                    val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
                    if (v != null && v > 0.0) return v
                }
                for (step in 1..4) {
                    if (i + step >= lines.size) break
                    val cand = lines[i + step].trim()
                    val lowerCand = cand.lowercase()
                    if (cand.contains("ค่าธรรมเนียม") || cand.contains("เงินสด") || cand.contains("เงินทอน") ||
                        lowerCand.contains("cash") || lowerCand.contains("change") ||
                        lowerCand.contains("vat") || lowerCand.contains("tax") ||
                        lowerCand.contains("fee") || lowerCand == "บาท" || lowerCand == "thb"
                    ) {
                        continue
                    }
                    Regex("([0-9]{1,3}(?:,[0-9]{3})*\\.[0-9]{2})").find(cand)?.let { m ->
                        val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
                        if (v != null && v > 0.0) return v
                    }
                }
            }
        }

        Regex("([0-9]{1,3}(?:,[0-9]{3})*\\.[0-9]{2})\\s*(?:บาท|บ\\.|THB|baht)\\b", RegexOption.IGNORE_CASE)
            .findAll(fullText).forEach { m ->
                val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
                if (v != null && v > 0.0) return v
            }

        val allDecimals = Regex("\\b([0-9]{1,3}(?:,[0-9]{3})*\\.[0-9]{2})\\b")
            .findAll(fullText)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 }
            .toList()
        if (allDecimals.isNotEmpty()) return allDecimals.first()

        Regex("([1-9][0-9]{0,2}(?:,[0-9]{3})*|[1-9][0-9]*)\\s*(?:บาท|บ\\.|THB)", RegexOption.IGNORE_CASE)
            .find(fullText)?.let { m ->
                val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
                if (v != null && v > 0.0) return v
            }

        return 0.0
    }

    private fun extractReceiptAmount(
        fullText: String,
        lines: List<String>,
        items: List<ReceiptParsedItem>,
    ): Double {
        val netLineRegex = Regex(
            "(?:ยอด\\s*[สศษ][ทุู]?[ธิ์ฺื]?|รวม\\s*[สศษ][ทุู]?[ธิ์ฺื]?|net\\s*total)(?:[^\\d\\n]{0,24})(?:\\d{1,3}\\s*(?:ชิ้น|ชั้น|รายการ|items?)\\s*)?([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{2}))",
            RegexOption.IGNORE_CASE,
        )
        netLineRegex.find(fullText)?.let { m ->
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
            if (v != null && v > 0.0) return v
        }

        for (line in lines) {
            val lower = line.lowercase()
            if (lower.contains("สุทธิ") || lower.contains("สูทธิ") || lower.contains("net total")) {
                Regex("([0-9]{1,3}(?:,[0-9]{3})*\\.[0-9]{2})\\s*$").find(line)?.let { m ->
                    val v = m.groupValues[1].replace(",", "").toDoubleOrNull()
                    if (v != null && v > 0.0) return v
                }
            }
        }

        if (items.isNotEmpty()) {
            val sum = items.sumOf { it.price }
            if (sum > 0.0) return sum
        }
        return 0.0
    }

    private fun isReceiptNoiseLine(line: String): Boolean {
        val lower = line.lowercase()
        val noiseKeywords = listOf(
            "7-eleven", "7 eleven", "เซเว่น", "ซีพี ออลล์", "ซีพีออลล์", "cp all", "cpall",
            "รหัสร้าน", "สาขา", "ใบเสร็จรับเงิน", "ใบกำกับภาษี", "tax inv", "abb",
            "รายการสินค้า", "ยอดสุทธิ", "ยอดสูทธิ", "รวมเป็นเงิน", "ส่วนลด", "เงินสด", "เงินทอน",
            "วอลเล็ท", "truemoney", "all member", "tid#", "r#", "b#", "vat", "ศูนย์บริการสมาชิก",
            "ขอบคุณ", "thank you", "แคชเชียร์",
        )
        return line.startsWith("---") || line.startsWith("===") || noiseKeywords.any { lower.contains(it) }
    }

    private fun normalizeReceiptItemName(rawName: String): String {
        var name = rawName.trim()
            .replace(Regex("^[#*\\|~\\-_:.\\s^=]+"), "")
            .trim()
        if (name.startsWith("ฝอิชิต") || name.startsWith("ฝh") || name.startsWith("ฝH") || name.startsWith("ขบิต")) {
            name = name.substring(1).trim()
        }
        name = name
            .replace("ท๊ําริบ", "ตำรับ")
            .replace("ต้นท๊ําริบ", "ต้นตำรับ")
            .replace("ต้นตําริบ", "ต้นตำรับ")
            .replace("ตําริบ", "ตำรับ")
            .replace("ตํารับ", "ตำรับ")
            .replace("ต้นตํารับ", "ต้นตำรับ")
            .replace("อิชิติน", "อิชิตัน")
            .replace("อิชิตันต้นตำรับ", "Hอิชิตันต้นตำรับ")
            .replace("อิชิตินต้นตำรับ", "Hอิชิตันต้นตำรับ")

        val lower = name.lowercase()
        if (lower.contains("อิชิต") || lower.contains("ชิตัน") || lower.contains("ชิติน") ||
            (lower.contains("ต้นตำรับ") && (lower.contains("420") || lower.contains("20")))
        ) {
            return "Hอิชิตันต้นตำรับ 420"
        }
        if (lower.contains("บราว") &&
            (lower.contains("ผุผะ") || lower.contains("คมผะ") || lower.contains("l6") ||
                lower.contains("เก") || lower.contains("lp") || lower.contains("rne") || lower.contains("บวนี่"))
        ) {
            return "บราวนี่LP_RNE"
        }
        if (lower == "บราวนี่" || lower.startsWith("บราวนี่") || lower.contains("บราวบวนี่")) {
            return "บราวนี่LP_RNE"
        }
        if ((lower.contains("บัตเตอร์") || lower.contains("บิตเตอร์") || lower.contains("บิตแตอร์") || lower.contains("บัตแตอร์")) &&
            (lower.contains("เค้ก") || lower.contains("lp") || lower.contains("เ") || lower.contains("5"))
        ) {
            return "บัตเตอร์เค้กLP"
        }
        return name.replace(Regex("[#*\\|~\\-_:.\\s]+$"), "").trim()
    }

    private fun extractReceiptItems(lines: List<String>): List<ReceiptParsedItem> {
        val items = mutableListOf<ReceiptParsedItem>()
        val priceRegex = Regex(
            "([0-9]{1,4}(?:[.,][0-9]{1,2})|[0-9]{1,4}\\.-|[0-9]{1,4}\\s*(?:บาท|บ\\.|thb))\\s*[.\\-|*_~]*$",
            RegexOption.IGNORE_CASE,
        )
        val qtyRegex = Regex("^[|*\\-\\s]*(\\d{1,2})[.\\s:\\-xX]+")

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (isReceiptNoiseLine(line)) continue
            val priceMatch = priceRegex.find(line) ?: continue

            val cleanPrice = priceMatch.groupValues[1]
                .replace(",", ".")
                .replace(".-", "")
                .replace(Regex("\\s*(?:บาท|บ\\.|thb)", RegexOption.IGNORE_CASE), "")
                .trim()
            val price = cleanPrice.toDoubleOrNull() ?: 0.0
            if (price <= 0.0 || price > 50_000.0) continue

            var beforePrice = line.substring(0, priceMatch.range.first).trim()
            var qty = 1
            val qtyMatch = qtyRegex.find(beforePrice)
            if (qtyMatch != null) {
                qty = qtyMatch.groupValues[1].toIntOrNull() ?: 1
                beforePrice = beforePrice.substring(qtyMatch.range.last + 1).trim()
            }

            val name = normalizeReceiptItemName(beforePrice)
            val lowerName = name.lowercase()
            if (name.length >= 2 &&
                !Regex("^\\d+$").matches(name) &&
                !isReceiptNoiseLine(name) &&
                !lowerName.contains("สุทธิ") &&
                !lowerName.contains("สูทธิ") &&
                !lowerName.contains("net total") &&
                !lowerName.contains("ชิ้น") &&
                !lowerName.contains("ชั้น") &&
                !lowerName.contains("วอลเล็ท") &&
                !lowerName.contains("tid#") &&
                !lowerName.contains("r#")
            ) {
                items.add(ReceiptParsedItem(name = name, price = price, quantity = qty))
            }
        }

        if (items.size >= 2) {
            val last = items.last()
            val sumOthers = items.dropLast(1).sumOf { it.price }
            if (abs(last.price - sumOthers) < 0.05) {
                items.removeAt(items.lastIndex)
            }
        }
        return items
    }

    private fun extractReceiptItemCount(
        lines: List<String>,
        items: List<ReceiptParsedItem>,
    ): Int? {
        val countRegex = Regex(
            "(?:ยอด\\s*[สศษ][ทุู]?[ธิ์ฺื]?|รวม\\s*[สศษ][ทุู]?[ธิ์ฺื]?|net\\s*total)?\\s*\\(?\\s*(\\d{1,3})\\s*(?:ชิ้น|ชั้น|รายการ|item|items|qty|pcs)",
            RegexOption.IGNORE_CASE,
        )
        for (line in lines) {
            val lower = line.lowercase()
            if (lower.contains("สุทธิ") || lower.contains("สูทธิ") || lower.contains("total") || lower.contains("net")) {
                countRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
            }
        }
        val genericQtyRegex = Regex(
            "(?:จำนวน|รวมจำนวน|total\\s*qty|qty|items?)\\s*[:：\\-\\s]*(\\d{1,3})\\s*(?:ชิ้น|ชั้น|รายการ|item|items|qty|pcs)?",
            RegexOption.IGNORE_CASE,
        )
        for (line in lines) {
            genericQtyRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
        }
        if (items.isNotEmpty()) {
            val totalQty = items.sumOf { it.quantity }
            if (totalQty > 0) return totalQty
        }
        return null
    }

    private fun extractDateTime(
        fullText: String,
        lines: List<String>,
        fallbackNow: LocalDateTime,
    ): ExtractedDateTime? {
        fun parseYear(raw: Int): Int = when {
            raw in 2500..2600 -> raw - 543
            raw in 2000..2099 -> raw
            raw in 50..99 -> (2500 + raw) - 543
            raw in 0..49 -> 2000 + raw
            else -> if (raw >= 2500) raw - 543 else 2000 + (raw % 100)
        }

        fun makeExtracted(
            y: Int,
            mo: Int,
            d: Int,
            h: Int = 0,
            min: Int = 0,
            s: Int = 0,
            hasTime: Boolean = false,
        ): ExtractedDateTime {
            val validMonth = mo.coerceIn(1, 12)
            val validYear = if (y < 2015 || y > fallbackNow.year + 1) fallbackNow.year else y
            val maxDays = YearMonth.of(validYear, validMonth).lengthOfMonth()
            val validDay = d.coerceIn(1, maxDays)
            return ExtractedDateTime(
                dateTime = LocalDateTime.of(validYear, validMonth, validDay, h, min, s),
                hasTime = hasTime,
            )
        }

        data class TimeParts(val hour: Int, val minute: Int, val second: Int)

        fun parseTimeParts(
            hStr: String,
            mStr: String,
            sStr: String?,
            period: String? = null,
            isDot: Boolean = false,
            hasTimeWordOrUnit: Boolean = false,
        ): TimeParts? {
            var h = hStr.toIntOrNull() ?: return null
            val m = mStr.toIntOrNull() ?: return null
            val s = sStr?.toIntOrNull() ?: 0
            if (m !in 0..59 || s !in 0..59) return null
            if (isDot && !hasTimeWordOrUnit) return null
            val p = period?.lowercase()?.replace(".", "")?.trim()
            if (p == "pm" || p == "p") {
                if (h < 12) h += 12
            } else if ((p == "am" || p == "a") && h == 12) {
                h = 0
            }
            if (h !in 0..23) return null
            return TimeParts(h, m, s)
        }

        // 1. Compound Thai Date + Time
        val compoundThai = Regex(
            "(?:(?:วันที่(?:ทำรายการ)?|เมื่อวันที่|วันและเวลา(?:ทำรายการ)?|วัน-เวลา(?:ที่ทำรายการ)?|วัน/เวลา(?:ที่ทำรายการ)?|วันเวลา(?:ที่ทำรายการ)?|วันทำรายการ|เวลาทำรายการ|Date|Txn\\s*Date|Transaction\\s*Date)\\s*[:：]?\\s*)?([0-2]?\\d|3[01])\\s*($thaiMonthPattern)\\s*(25\\d{2}|20\\d{2}|[5-9]\\d|[2-3]\\d)?\\s*(?:[-–—,\\s/|•@·]+|(?:[-–—,\\s/|•@·]*(?:เวลา|เมื่อเวลา|Time)?\\s*[:：]?\\s*))(\\d{1,2})\\s*([:.;])\\s*(\\d{2})(?:\\s*[:.;]\\s*(\\d{2}))?\\s*(น\\.|น|hrs?|am|pm|a\\.m\\.|p\\.m\\.)?",
            RegexOption.IGNORE_CASE,
        )
        compoundThai.find(fullText)?.let { m ->
            val remainder = fullText.substring(m.range.last + 1).trimStart()
            val isMoney = remainder.startsWith("บาท") || remainder.startsWith("บ.") ||
                remainder.lowercase().startsWith("thb")
            if (!isMoney) {
                val d = m.groupValues[1].toIntOrNull()
                val mo = thaiMonths[m.groupValues[2]]
                val rawYear = m.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
                val y = rawYear?.let(::parseYear) ?: fallbackNow.year
                val t = parseTimeParts(
                    hStr = m.groupValues[4],
                    mStr = m.groupValues[6],
                    sStr = m.groupValues[7].takeIf { it.isNotEmpty() },
                    period = m.groupValues[8].takeIf { it.isNotEmpty() },
                    isDot = m.groupValues[5] == ".",
                    hasTimeWordOrUnit = true,
                )
                if (d != null && mo != null && t != null) {
                    return makeExtracted(y, mo, d, t.hour, t.minute, t.second, hasTime = true)
                }
            }
        }

        // 2. Compound English Date + Time
        val compoundEng = Regex(
            "(?:Date\\s*[:：]?\\s*)?([0-2]?\\d|3[01])\\s*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s*(20\\d{2}|25\\d{2}|\\d{2})?\\s*[-–—,\\s/|•@·]+\\s*(?:(?:Time|เวลา)\\s*[:：]?\\s*)?([01]?\\d|2[0-3])\\s*([:.;])\\s*([0-5]\\d)(?:\\s*[:.;]\\s*([0-5]\\d))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?",
            RegexOption.IGNORE_CASE,
        )
        compoundEng.find(fullText)?.let { m ->
            val remainder = fullText.substring(m.range.last + 1).trimStart()
            val isMoney = remainder.startsWith("บาท") || remainder.startsWith("บ.") ||
                remainder.lowercase().startsWith("thb")
            if (!isMoney) {
                val d = m.groupValues[1].toIntOrNull()
                val mo = engMonths[m.groupValues[2].lowercase()]
                val rawYear = m.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
                val y = rawYear?.let(::parseYear) ?: fallbackNow.year
                val t = parseTimeParts(
                    hStr = m.groupValues[4],
                    mStr = m.groupValues[6],
                    sStr = m.groupValues[7].takeIf { it.isNotEmpty() },
                    period = m.groupValues[8].takeIf { it.isNotEmpty() },
                    isDot = m.groupValues[5] == ".",
                    hasTimeWordOrUnit = true,
                )
                if (d != null && mo != null && t != null) {
                    return makeExtracted(y, mo, d, t.hour, t.minute, t.second, hasTime = true)
                }
            }
        }

        // 3. Compound Numeric Date + Time (dd/MM/yyyy or yyyy-MM-dd)
        val compoundNum = Regex(
            "(?:(?:วันที่|Date)\\s*[:：]?\\s*)?(?:([0-2]?\\d|3[01])[/.-](0?[1-9]|1[0-2])[/.-]\\b(20\\d{2}|25\\d{2}|\\d{2})\\b|\\b(20\\d{2}|25\\d{2})\\b[/.-](0?[1-9]|1[0-2])[/.-]([0-2]?\\d|3[01]))\\s*[-–—,\\s/|•@·]+\\s*(?:(?:เวลา|Time)\\s*[:：]?\\s*)?([01]?\\d|2[0-3])\\s*([:.;])\\s*([0-5]\\d)(?:\\s*[:.;]\\s*([0-5]\\d))?\\s*(น\\.|น|am|pm|a\\.m\\.|p\\.m\\.)?",
            RegexOption.IGNORE_CASE,
        )
        compoundNum.find(fullText)?.let { m ->
            val remainder = fullText.substring(m.range.last + 1).trimStart()
            val isMoney = remainder.startsWith("บาท") || remainder.startsWith("บ.") ||
                remainder.lowercase().startsWith("thb")
            if (!isMoney) {
                var d: Int? = null
                var mo: Int? = null
                var y: Int? = null
                if (m.groupValues[1].isNotEmpty()) {
                    d = m.groupValues[1].toIntOrNull()
                    mo = m.groupValues[2].toIntOrNull()
                    y = m.groupValues[3].toIntOrNull()?.let(::parseYear)
                } else if (m.groupValues[4].isNotEmpty()) {
                    y = m.groupValues[4].toIntOrNull()?.let(::parseYear)
                    mo = m.groupValues[5].toIntOrNull()
                    d = m.groupValues[6].toIntOrNull()
                }
                val unit = m.groupValues[11].takeIf { it.isNotEmpty() }
                val hasUnit = unit != null || m.value.contains("เวลา")
                val t = parseTimeParts(
                    hStr = m.groupValues[7],
                    mStr = m.groupValues[9],
                    sStr = m.groupValues[10].takeIf { it.isNotEmpty() },
                    period = unit,
                    isDot = m.groupValues[8] == ".",
                    hasTimeWordOrUnit = hasUnit,
                )
                if (d != null && mo != null && y != null && t != null) {
                    return makeExtracted(y, mo, d, t.hour, t.minute, t.second, hasTime = true)
                }
            }
        }

        // 4. Multi-line date + multi-tier time scoring
        var day: Int? = null
        var month: Int? = null
        var year: Int? = null
        var hour: Int? = null
        var minute: Int? = null
        var second: Int? = null
        var hasExplicitTime = false
        var dateLineIndex: Int? = null

        val thaiDateOnly = Regex(
            "(?:(?:วันที่(?:ทำรายการ)?|เมื่อวันที่|วันและเวลา(?:ทำรายการ)?|วัน-เวลา(?:ที่ทำรายการ)?|วัน/เวลา(?:ที่ทำรายการ)?|วันเวลา(?:ที่ทำรายการ)?|วันทำรายการ|เวลาทำรายการ|Date|Txn\\s*Date|Transaction\\s*Date)\\s*[:：]?\\s*)?([0-2]?\\d|3[01])\\s*($thaiMonthPattern)\\s*(25\\d{2}|20\\d{2}|[5-9]\\d|[2-3]\\d)?",
            RegexOption.IGNORE_CASE,
        )
        for (i in lines.indices) {
            thaiDateOnly.find(lines[i])?.let { m ->
                day = m.groupValues[1].toIntOrNull()
                month = thaiMonths[m.groupValues[2]]
                val rawYear = m.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
                year = rawYear?.let(::parseYear) ?: fallbackNow.year
                dateLineIndex = i
            }
            if (dateLineIndex != null) break
        }

        if (dateLineIndex == null) {
            val engDateOnly = Regex(
                "(?:Date\\s*[:：]?\\s*)?([0-2]?\\d|3[01])\\s*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s*(20\\d{2}|25\\d{2}|\\d{2})?",
                RegexOption.IGNORE_CASE,
            )
            for (i in lines.indices) {
                engDateOnly.find(lines[i])?.let { m ->
                    day = m.groupValues[1].toIntOrNull()
                    month = engMonths[m.groupValues[2].lowercase()]
                    val rawYear = m.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
                    year = rawYear?.let(::parseYear) ?: fallbackNow.year
                    dateLineIndex = i
                }
                if (dateLineIndex != null) break
            }
        }

        if (dateLineIndex == null) {
            val numDateOnly = Regex(
                "(?:(?:วันที่(?:ทำรายการ)?|เมื่อวันที่|Date|Txn\\s*Date)\\s*[:：]?\\s*)?(?:([0-2]?\\d|3[01])[/.-](0?[1-9]|1[0-2])[/.-]\\b(20\\d{2}|25\\d{2}|\\d{2})\\b|\\b(20\\d{2}|25\\d{2})\\b[/.-](0?[1-9]|1[0-2])[/.-]([0-2]?\\d|3[01]))",
                RegexOption.IGNORE_CASE,
            )
            for (i in lines.indices) {
                val line = lines[i]
                val lower = line.lowercase()
                if (lower.contains("พร้อมเพย์") || lower.contains("promptpay") ||
                    lower.contains("บัญชี") || lower.contains("account") ||
                    lower.contains("เลขที่") || lower.contains("ref") ||
                    lower.contains("รหัส") || lower.contains("xxx")
                ) continue
                numDateOnly.find(line)?.let { m ->
                    if (m.groupValues[1].isNotEmpty()) {
                        day = m.groupValues[1].toIntOrNull()
                        month = m.groupValues[2].toIntOrNull()
                        year = m.groupValues[3].toIntOrNull()?.let(::parseYear)
                    } else if (m.groupValues[4].isNotEmpty()) {
                        year = m.groupValues[4].toIntOrNull()?.let(::parseYear)
                        month = m.groupValues[5].toIntOrNull()
                        day = m.groupValues[6].toIntOrNull()
                    }
                    dateLineIndex = i
                }
                if (dateLineIndex != null) break
            }
        }

        // Reference-number date fallback (without reading 0006/0004 bank codes as HHMM!)
        if (day == null || month == null || year == null) {
            val refCe = Regex(
                "(?:[A-Za-z0-9]{0,6})?(202\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])(?:(?!0006|0004|0014|0002|0011|0025|0030|0034)([01]\\d|2[0-3])([0-5]\\d)([0-5]\\d)?)?",
            ).find(fullText)
            if (refCe != null) {
                year = refCe.groupValues[1].toIntOrNull()
                month = refCe.groupValues[2].toIntOrNull()
                day = refCe.groupValues[3].toIntOrNull()
                if (refCe.groupValues[4].isNotEmpty() && refCe.groupValues[5].isNotEmpty()) {
                    hour = refCe.groupValues[4].toIntOrNull()
                    minute = refCe.groupValues[5].toIntOrNull()
                    second = refCe.groupValues[6].takeIf { it.isNotEmpty() }?.toIntOrNull()
                    hasExplicitTime = true
                }
            }
        }

        val explicitTimeRegex = Regex(
            "(?:(?:เวลา|Time|เมื่อเวลา)\\s*[:：]?\\s*)?([01]?\\d|2[0-3])\\s*([:.;])\\s*([0-5]\\d)(?:\\s*[:.;]\\s*([0-5]\\d))?\\s*(น\\.|น|am|pm|a\\.m\\.|p\\.m\\.)?",
            RegexOption.IGNORE_CASE,
        )
        var bestScore = -999
        var bestTime: TimeParts? = null

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            val isMoneyLine = line.contains("บาท") || line.contains("บ.") || lower.contains("thb") ||
                line.contains("ค่าธรรมเนียม") || lower.contains("fee") ||
                line.contains("ยอดเงิน") || line.contains("จำนวนเงิน") || lower.contains("amount")

            if (isMoneyLine) {
                val hasExplicitWord = line.contains("เวลา") || lower.contains("time") ||
                    line.contains("น.") || Regex("\\s+น\\b").containsMatchIn(line)
                if (!hasExplicitWord) continue
            }

            explicitTimeRegex.findAll(line).forEach { m ->
                val sep = m.groupValues[2]
                val unit = m.groupValues[5].takeIf { it.isNotEmpty() }
                val isDot = sep == "."
                val hasTimeWord = line.contains("เวลา") || lower.contains("time")
                val isNearDate = !isMoneyLine && dateLineIndex != null && abs(i - dateLineIndex!!) <= 1
                val hasUnitOrWord = unit != null || hasTimeWord || (isDot && isNearDate)
                val t = parseTimeParts(
                    hStr = m.groupValues[1],
                    mStr = m.groupValues[3],
                    sStr = m.groupValues[4].takeIf { it.isNotEmpty() },
                    period = unit,
                    isDot = isDot,
                    hasTimeWordOrUnit = hasUnitOrWord,
                ) ?: return@forEach

                var score = 0
                if (hasTimeWord) score += 100
                if (unit != null) score += 80
                if (dateLineIndex != null) {
                    val diff = abs(i - dateLineIndex!!)
                    score += when {
                        diff == 0 -> 60
                        diff == 1 -> 50
                        diff == 2 -> 35
                        diff <= 4 -> 20
                        else -> 0
                    }
                }
                if (i <= 1 && !hasUnitOrWord) score -= 70
                if (score > bestScore) {
                    bestScore = score
                    bestTime = t
                }
            }
        }

        if (bestTime != null && bestScore > 0) {
            hour = bestTime!!.hour
            minute = bestTime!!.minute
            second = bestTime!!.second
            hasExplicitTime = true
        }

        val y = year
        val mo = month
        val d = day
        if (y != null && mo != null && d != null) {
            return makeExtracted(
                y = y,
                mo = mo,
                d = d,
                h = hour ?: 0,
                min = minute ?: 0,
                s = second ?: 0,
                hasTime = hasExplicitTime,
            )
        }
        if (hour != null && minute != null) {
            return ExtractedDateTime(
                dateTime = LocalDateTime.of(fallbackNow.year, fallbackNow.monthValue, fallbackNow.dayOfMonth, hour!!, minute!!, second ?: 0),
                hasTime = true,
            )
        }
        return null
    }

    private fun extractReferenceNumber(fullText: String, lines: List<String>): String? {
        val refRegex = Regex(
            "(?:รหัสอ้างอิง|เลขที่รายการ|รหัสทำรายการ|หมายเลขอ้างอิง|เลขที่อ้างอิง|Ref(?:\\s*No|\\.\\s*No)?|Transaction\\s*ID|Txn\\s*ID)\\s*[:：\\-]?\\s*([A-Za-z0-9 ]{8,36})",
            RegexOption.IGNORE_CASE,
        )
        refRegex.find(fullText)?.let { m ->
            val ref = m.groupValues[1].replace(" ", "").trim()
            if (ref.length >= 8) return ref
        }

        for (i in lines.indices) {
            val lower = lines[i].lowercase()
            if (lower.contains("รหัสอ้างอิง") || lower.contains("เลขที่รายการ") ||
                lower.contains("รหัสทำรายการ") || lower.contains("หมายเลขอ้างอิง") || lower.contains("ref")
            ) {
                for (next in (i + 1)..minOf(i + 2, lines.lastIndex)) {
                    val candidate = lines[next].replace(" ", "").trim()
                    if (Regex("^[A-Za-z0-9]{8,36}$").matches(candidate)) return candidate
                }
            }
        }

        Regex("\\b(202\\d{13,24}|KTB[0-9A-Za-z]{8,24})\\b").find(fullText)?.let { return it.groupValues[1] }
        Regex("(?:R#|INV#|ABB#|Bill#|Tax\\s*Inv(?:\\(ABB\\))?#?)\\s*[:：\\-]?\\s*([0-9A-Za-z/_-]{4,24})", RegexOption.IGNORE_CASE)
            .find(fullText)?.let { return it.groupValues[1].trim() }

        return null
    }

    private fun isBankOrChannelOrNoise(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.length < 2) return true
        val lower = trimmed.lowercase()
        if (Regex("^[xX0-9\\s\\-*]{5,}$").matches(trimmed)) return true
        val exactNoise = setOf(
            "จาก", "ไปยัง", "ผู้โอน", "ผู้รับ", "จำนวนเงิน", "ค่าธรรมเนียม",
            "กรุงไทย", "กสิกรไทย", "ไทยพาณิชย์", "กรุงเทพ", "กรุงศรี", "ออมสิน",
            "พร้อมเพย์", "promptpay", "krungthai", "k plus", "scb", "ttb", "bualuang",
        )
        if (exactNoise.contains(lower)) return true
        return lower.contains("บาท") || lower.contains("thb") || lower.contains("ค่าธรรมเนียม")
    }

    private fun cleanName(raw: String): String =
        raw.replace(Regex("^(?:จาก|ไปยัง|ผู้รับเงิน|ผู้รับ|ผู้โอน|from|to)\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    private fun extractSender(lines: List<String>): String? {
        val keywords = listOf("จาก", "ผู้โอน", "from", "sender")
        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            for (kw in keywords) {
                if (lower == kw || lower.startsWith("$kw:") || lower.startsWith("$kw：") || lower.startsWith("$kw ")) {
                    val inline = cleanName(line.replaceFirst(Regex("^${Regex.escape(kw)}\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), ""))
                    if (!isBankOrChannelOrNoise(inline)) return inline
                    for (next in (i + 1)..minOf(i + 3, lines.lastIndex)) {
                        val cand = cleanName(lines[next])
                        if (!isBankOrChannelOrNoise(cand)) return cand
                    }
                }
            }
        }
        return null
    }

    private fun extractSenderAccount(lines: List<String>): String? {
        val keywords = listOf("จาก", "from")
        for (i in lines.indices) {
            val lower = lines[i].lowercase()
            if (keywords.any { lower == it || lower.startsWith("$it:") || lower.startsWith("$it ") }) {
                for (j in (i + 1)..minOf(i + 4, lines.lastIndex)) {
                    val cand = lines[j].trim()
                    if (Regex("^[xX0-9\\s\\-*]{8,24}$").matches(cand)) return cand
                }
            }
        }
        return null
    }

    private fun extractReceiver(lines: List<String>): String? {
        for (line in lines) {
            val l = line.lowercase()
            if (l.contains("7-eleven") || l.contains("7-11") || l.contains("เซเว่น") ||
                l.contains("ซีพี ออลล์") || l.contains("ซีพีออลล์") || l.contains("cp all") || l.contains("cpall")
            ) {
                for (branchLine in lines) {
                    val branchMatch = Regex("(?:สาขา|Store\\s*#?)\\s*([0-9]{3,6}\\s*[^\\n\\r,]+|[^\\n\\r,]+)", RegexOption.IGNORE_CASE)
                        .find(branchLine)
                    if (branchMatch != null) {
                        val cleanedBranch = cleanReceiptBranch(branchMatch.groupValues[0])
                        if (!cleanedBranch.isNullOrBlank() && cleanedBranch.length >= 3) {
                            val branch = cleanedBranch
                                .replace(Regex("\\b(?:7-eleven|7-11|เซเว่น)\\b", RegexOption.IGNORE_CASE), "")
                                .replace(Regex("\\s{2,}"), " ")
                                .trim()
                            if (branch.isEmpty() || branch == "สาขา") return "7-Eleven"
                            var storeCode: String? = null
                            for (sl in lines) {
                                val scMatch = Regex("(?:รหัสร้าน|Store\\s*(?:ID|#|Code))\\s*[:：\\-\\s]*([0-9]{4,6})", RegexOption.IGNORE_CASE)
                                    .find(sl)
                                if (scMatch != null) {
                                    storeCode = scMatch.groupValues[1]
                                    break
                                }
                            }
                            return if (storeCode != null && !branch.contains(storeCode)) {
                                "7-Eleven $branch ($storeCode)"
                            } else {
                                "7-Eleven $branch"
                            }
                        }
                    }
                }
                return "7-Eleven"
            }
        }

        val keywords = listOf(
            "ไปยัง", "ผู้รับเงิน", "เข้าบัญชี", "โอนให้", "โอนไปยัง", "ผู้รับ",
            "ชำระเงินให้", "ชำระให้", "จ่ายให้", "payment to", "pay to", "to", "receiver", "payee",
        )
        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            for (kw in keywords) {
                if (lower == kw || lower.startsWith("$kw:") || lower.startsWith("$kw：") || lower.startsWith("$kw ")) {
                    val inline = cleanName(line.replaceFirst(Regex("^${Regex.escape(kw)}\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), ""))
                    if (!isBankOrChannelOrNoise(inline)) return inline
                    for (next in (i + 1)..minOf(i + 4, lines.lastIndex)) {
                        val cand = cleanName(lines[next])
                        if (!isBankOrChannelOrNoise(cand)) return cand
                    }
                }
            }
            val merchantMatch = Regex("^(?:ร้าน|บจก\\.|บริษัท|หจก\\.|Payment\\s+to\\s+|Pay\\s+to\\s+)\\s*\\S+.*$", RegexOption.IGNORE_CASE)
                .find(line)
            if (merchantMatch != null) {
                val rawMerchant = merchantMatch.value
                    .replaceFirst(Regex("^(?:Payment\\s+to\\s+|Pay\\s+to\\s+)", RegexOption.IGNORE_CASE), "")
                    .trim()
                val cleaned = cleanName(rawMerchant)
                if (cleaned.length >= 3 && !isBankOrChannelOrNoise(cleaned)) return cleaned
            }
        }
        return null
    }

    private fun extractReceiverAccount(lines: List<String>): String? {
        val keywords = listOf("ไปยัง", "to", "เข้าบัญชี", "ผู้รับเงิน", "พร้อมเพย์", "promptpay")
        for (i in lines.indices) {
            val lower = lines[i].lowercase()
            if (keywords.any { lower == it || lower.startsWith("$it:") || lower.startsWith("$it ") || lower.contains("พร้อมเพย์") || lower.contains("promptpay") }) {
                for (j in i..minOf(i + 4, lines.lastIndex)) {
                    val l = lines[j].trim()
                    if (l.contains("บาท") || l.lowercase().contains("thb") || l.contains("ค่าธรรมเนียม")) continue
                    val stripped = l.replaceFirst(
                        Regex("^(?:ไปยัง|to|เข้าบัญชี|ผู้รับเงิน|พร้อมเพย์|promptpay)\\s*[:：]?\\s*", RegexOption.IGNORE_CASE),
                        "",
                    ).trim()
                    if (Regex("^[xX0-9\\s\\-*]{8,24}$").matches(stripped)) return stripped
                }
            }
        }
        return null
    }

    private fun extractMemo(
        lines: List<String>,
        receiptItems: List<ReceiptParsedItem>,
        normalizedText: String,
    ): String? {
        val memoKeywords = listOf(
            "บันทึกช่วยจำ", "บันทึก:", "บันทึก", "ข้อความถึงผู้รับ:", "ข้อความ:", "ข้อความ",
            "หมายเหตุ:", "หมายเหตุ", "รายละเอียด:", "คำอธิบาย:", "memo:", "memo", "note:", "note",
            "message:", "description:",
        )
        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            for (kw in memoKeywords) {
                if (lower.contains(kw)) {
                    val inline = line.replaceFirst(Regex("^${Regex.escape(kw)}\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), "").trim()
                    if (inline.isNotEmpty() && !inline.contains("QR") && !inline.contains("สำเร็จ") && !inline.contains("บาท")) {
                        return inline
                    }
                    if (i + 1 < lines.size) {
                        val cand = lines[i + 1].trim()
                        if (cand.isNotEmpty() && !cand.contains("QR") && !cand.contains("สำเร็จ") && !cand.contains("บาท")) {
                            return cand
                        }
                    }
                }
            }
        }

        val is7El = is7ElevenSlip(normalizedText)
        if (is7El || isStoreReceipt(normalizedText)) {
            if (receiptItems.isNotEmpty()) {
                return receiptItems.joinToString(", ") { it ->
                    val priceStr = if (it.price == it.price.toLong().toDouble()) {
                        "${it.price.toLong()}.-"
                    } else {
                        String.format(java.util.Locale.US, "%.2f.-", it.price)
                    }
                    "${if (it.quantity > 0) "${it.quantity} " else ""}${it.name} ($priceStr)"
                }
            }
            return if (is7El) "ซื้อของ 7-Eleven" else "ซื้อของ/ใบเสร็จรับเงิน"
        }
        return null
    }

    private fun cleanReceiptBranch(rawBranch: String): String? {
        var b = rawBranch.trim()
        val cutOffPatterns = listOf(
            Regex("\\s*(?:TAX|ABB|POS|R#|B#|REG|TAX\\s*INV|ABB\\s*NO)\\b.*$", RegexOption.IGNORE_CASE),
            Regex("\\s*(?:เลขประจำตัว|ผู้เสียภาษี|ใบเสร็จ|ใบกำกับ|โทร|Tel|เครื่อง|แคชเชียร์|ลำดับ).*$", RegexOption.IGNORE_CASE),
            Regex("\\s*\\d{2}[/-]\\d{2}[/-]\\d{2,4}.*$"),
        )
        for (p in cutOffPatterns) {
            b = b.replaceFirst(p, "").trim()
        }
        b = b.replace(Regex("[\\s\\-:：,.]+$"), "").trim()
        if (b.length > 30) b = b.substring(0, 30).trim()
        return b.ifEmpty { null }
    }

    private fun extractInstallmentData(
        fullText: String,
        lines: List<String>,
        amount: Double,
        refNo: String?,
    ): InstallmentParsedResult {
        val lower = fullText.lowercase()
        val isSPayLater = lower.contains("spaylater") ||
            lower.contains("spay later") ||
            lower.contains("s pay later") ||
            lower.contains("seamoney") ||
            lower.contains("ซีมันนี่") ||
            lower.contains("shopeepay (spaylater)")

        val hasInstallmentKeyword = isSPayLater ||
            lower.contains("ผ่อนชำระ") ||
            lower.contains("งวดที่") ||
            lower.contains("ค่างวด") ||
            lower.contains("ชำระสินเชื่อ") ||
            lower.contains("รอบบิล") ||
            Regex("\\b(?:งวด|inst(?:allment)?)\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)

        if (!hasInstallmentKeyword) return InstallmentParsedResult()

        var current: Int? = null
        var total: Int? = null
        var totalAmount: Double? = null

        val slashPattern = Regex("(?:งวด(?:ที่)?|installment|inst\\.?)\\s*(\\d{1,2})\\s*(?:/|จาก|of|-)\\s*(\\d{1,2})", RegexOption.IGNORE_CASE)
        slashPattern.find(fullText)?.let { m ->
            current = m.groupValues[1].toIntOrNull()
            total = m.groupValues[2].toIntOrNull()
        }

        if (current == null || total == null) {
            val reversePattern = Regex("(\\d{1,2})\\s*/\\s*(\\d{1,2})\\s*(?:งวด|เดือน|months?|inst)", RegexOption.IGNORE_CASE)
            reversePattern.find(fullText)?.let { m ->
                current = m.groupValues[1].toIntOrNull()
                total = m.groupValues[2].toIntOrNull()
            }
        }

        if (current == null) {
            val singleCurrent = Regex("(?:งวด(?:ที่)?|installment\\s*#?)\\s*(\\d{1,2})(?!\\d)", RegexOption.IGNORE_CASE)
            singleCurrent.find(fullText)?.let { m ->
                current = m.groupValues[1].toIntOrNull()
            }
        }

        if (total == null) {
            val tenorPattern = Regex("(?:ผ่อน|จำนวน|ระยะเวลา)\\s*(\\d{1,2})\\s*(?:เดือน|งวด|months?)", RegexOption.IGNORE_CASE)
            tenorPattern.find(fullText)?.let { m ->
                total = m.groupValues[1].toIntOrNull()
            }
        }

        if (isSPayLater && current == null && total != null) {
            current = 1
        }

        if (current == null || total == null) {
            val quickFraction = Regex("\\b([1-9]|1[0-2])\\s*/\\s*([1-9]|[1-4][0-9])\\b")
            for (line in lines) {
                val ll = line.lowercase()
                if (ll.contains("spay") || ll.contains("ผ่อน") || ll.contains("งวด") || ll.contains("ชำระ") || ll.contains("bill")) {
                    val m = quickFraction.find(line)
                    if (m != null) {
                        val c = m.groupValues[1].toIntOrNull()
                        val t = m.groupValues[2].toIntOrNull()
                        if (c != null && t != null && c <= t) {
                            current = c
                            total = t
                            break
                        }
                    }
                }
            }
        }

        val totalAmtPattern = Regex(
            "(?:ยอดรวมทั้งสิ้น|ยอดคำสั่งซื้อ|ยอดรวมทั้งหมด|ยอดเงินรวม|ยอดสัญญา|total\\s*amount)\\s*[:=]?\\s*([0-9,]+\\.?[0-9]*)",
            RegexOption.IGNORE_CASE,
        )
        totalAmtPattern.find(fullText)?.let { m ->
            totalAmount = m.groupValues[1].replace(",", "").toDoubleOrNull()
        }
        if (totalAmount == null && total != null && total!! > 0 && amount > 0.0) {
            totalAmount = amount * total!!
        }

        val prefix = if (isSPayLater) "spaylater" else "inst"
        val planId = if (!refNo.isNullOrBlank()) {
            "plan_${prefix}_$refNo"
        } else {
            "plan_${prefix}_${System.currentTimeMillis()}"
        }

        return InstallmentParsedResult(
            isInstallment = true,
            currentInstallment = current,
            totalInstallments = total,
            installmentTotalAmount = totalAmount,
            lenderName = if (isSPayLater) "SPayLater" else "ผ่อนชำระ",
            planId = planId,
        )
    }
}
