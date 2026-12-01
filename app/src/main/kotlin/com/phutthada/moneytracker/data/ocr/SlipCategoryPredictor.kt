package com.phutthada.moneytracker.data.ocr

import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.SlipPrediction
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import java.time.LocalDateTime

/**
 * Multi-signal Thai/English slip category predictor ported from Flutter SlipCategoryPredictor.
 */
object SlipCategoryPredictor {

    private data class CatDef(
        val category: String,
        val type: TransactionType,
        val costNature: CostNature,
        val keywords: List<String>,
        val amountMin: Double? = null,
        val amountMax: Double? = null,
    )

    private val fallbackExpense = CatDef(
        category = "อื่นๆ",
        type = TransactionType.EXPENSE,
        costNature = CostNature.VARIABLE,
        keywords = emptyList(),
    )

    private val fallbackIncome = CatDef(
        category = "อื่นๆ",
        type = TransactionType.INCOME,
        costNature = CostNature.NOT_APPLICABLE,
        keywords = emptyList(),
    )

    private val categoryDefs = listOf(
        CatDef(
            category = "เงินเดือน",
            type = TransactionType.INCOME,
            costNature = CostNature.NOT_APPLICABLE,
            amountMin = 5000.0,
            amountMax = 1_000_000.0,
            keywords = listOf(
                "เงินเดือน", "payroll", "salary", "ค่าจ้าง", "โบนัส", "bonus",
                "สวัสดิการ", "เบี้ยเลี้ยง", "เงินปันผล", "dividend", "บำนาญ",
            ),
        ),
        CatDef(
            category = "ขายของ/รายได้เสริม",
            type = TransactionType.INCOME,
            costNature = CostNature.NOT_APPLICABLE,
            amountMin = 50.0,
            amountMax = 500_000.0,
            keywords = listOf(
                "ขายของ", "รายได้เสริม", "ค่าสอน", "คอมมิชชั่น", "commission",
                "freelance", "ฟรีแลนซ์", "รับจ้าง", "ค่าบริการ", "ค่าแรง", "ยอดขาย",
            ),
        ),
        CatDef(
            category = "เงินคืน/โอนคืน",
            type = TransactionType.INCOME,
            costNature = CostNature.NOT_APPLICABLE,
            amountMin = 10.0,
            amountMax = 100_000.0,
            keywords = listOf(
                "คืนเงิน", "โอนคืน", "refund", "เงินคืน", "คืนค่า", "cashback", "แคชแบ็ค",
            ),
        ),
        CatDef(
            category = "อาหาร/ของกิน",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 30.0,
            amountMax = 1500.0,
            keywords = listOf(
                "ข้าว", "อาหาร", "กิน", "ก๋วยเตี๋ยว", "ขนม", "ชาบู", "ส้มตำ",
                "lunch", "dinner", "food", "meal", "กะเพรา", "หมูกระทะ",
                "เซเว่น", "7-eleven", "7-11", "breakfast", "ซีพี ออลล์", "ซีพีออลล์",
                "cp all", "cpall", "7-delivery", "ร้านอาหาร", "pizza", "sushi",
                "ข้าวมันไก่", "ยำ", "ต้มยำ", "ผัดไทย", "ลาบ", "line man", "lineman",
                "grabfood", "grab food", "foodpanda", "robinhood", "kfc", "mcdonald",
                "chester", "bar b q", "mk", "bonchon", "yayoi", "hachiban", "swensen",
                "swensens", "dairy queen", "ชาบูชิ", "บุฟเฟ่ต์", "เบเกอรี่", "ขนมปัง",
                "ไอศกรีม", "ไอติม", "delivery",
            ),
        ),
        CatDef(
            category = "กาแฟ/เครื่องดื่ม",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 30.0,
            amountMax = 350.0,
            keywords = listOf(
                "กาแฟ", "ชา", "cafe", "coffee", "starbucks", "amazon", "tea",
                "ชานม", "เต่าบิน", "แบล็คแคนยอน", "คาเฟ่", "bubble", "doi chaang", "inthanin",
            ),
        ),
        CatDef(
            category = "การเดินทาง",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 20.0,
            amountMax = 1200.0,
            keywords = listOf(
                "bts", "mrt", "grab", "bolt", "น้ำมัน", "แท็กซี่", "ค่าทางด่วน",
                "ตั๋ว", "ปตท", "บางจาก", "shell", "caltex", "วิน", "รถไฟ",
                "lyft", "uber", "m-flow", "mflow", "easypass", "easy pass", "ทางด่วน",
                "bems", "srtet", "airport rail link", "ปั๊ม", "esso", "ptg", "susco", "เติมน้ำมัน",
            ),
        ),
        CatDef(
            category = "ที่อยู่อาศัย",
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            amountMin = 1500.0,
            amountMax = 30_000.0,
            keywords = listOf(
                "ค่าห้อง", "ค่าเช่า", "หอ", "คอนโด", "rent", "นิติ", "อาคาร", "หมู่บ้าน", "apartment",
            ),
        ),
        CatDef(
            category = "สาธารณูปโภค",
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            amountMin = 100.0,
            amountMax = 10_000.0,
            keywords = listOf(
                "ค่าน้ำ", "ค่าไฟ", "การไฟฟ้านครหลวง", "การประปา", "pea", "mea",
                "เน็ต", "internet", "โทรศัพท์", "ais", "true", "dtac", "nt broadband",
                "tot", "wifi", "broadband", "กฟน.", "กฟภ.", "กปน.", "กปภ.", "ค่าโทร",
                "ais fibre", "true online", "3bb", "nt",
            ),
        ),
        CatDef(
            category = "สุขภาพ/ยา",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 100.0,
            amountMax = 20_000.0,
            keywords = listOf(
                "ยา", "หมอ", "คลินิก", "โรงพยาบาล", "hospital", "pharmacy",
                "ทันตกรรม", "ฟัน", "แพทย์", "รักษา", "วัคซีน", "clinic",
            ),
        ),
        CatDef(
            category = "การศึกษา",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 200.0,
            amountMax = 50_000.0,
            keywords = listOf(
                "เรียน", "หนังสือ", "คอร์ส", "course", "tuition", "ค่าเทอม",
                "มหาลัย", "university", "school", "สถาบัน", "อบรม", "สอบ",
            ),
        ),
        CatDef(
            category = "เงินออม/DCA",
            type = TransactionType.SAVINGS_INVESTMENT,
            costNature = CostNature.NOT_APPLICABLE,
            amountMin = 500.0,
            amountMax = 500_000.0,
            keywords = listOf(
                "ออม", "dca", "กองทุน", "หุ้น", "savings", "invest", "สลาก", "ทอง",
                "crypto", "binance", "innovestx", "dime", "ลงทุน", "พันธบัตร",
                "ssf", "rmf", "ซื้อกองทุน", "ซื้อหุ้น", "เปิดพอร์ต", "dime!",
                "krungthai xspring", "k-cyber", "scb easy invest",
            ),
        ),
        CatDef(
            category = "ผ่อนชำระ/หนี้สิน",
            type = TransactionType.EXPENSE,
            costNature = CostNature.FIXED,
            amountMin = 100.0,
            amountMax = 50_000.0,
            keywords = listOf(
                "spaylater", "spay later", "s pay later", "seamoney", "ซีมันนี่",
                "ผ่อนชำระ", "ค่างวด", "งวดที่", "ชำระสินเชื่อ", "สินเชื่อ",
                "ชำระบัตร", "บัตรเครดิต", "อิออน", "aeon", "first choice",
                "เฟิร์สช้อยส์", "umay+", "ยูเมะพลัส", "promise", "พรอมิส",
            ),
        ),
        CatDef(
            category = "ช้อปปิ้ง",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 100.0,
            amountMax = 15_000.0,
            keywords = listOf(
                "shopee", "lazada", "tiktok", "เสื้อ", "กางเกง", "รองเท้า", "ของเล่น",
                "uniqlo", "zara", "shop", "หูฟัง", "samsung", "apple", "แว่น",
                "กระเป๋า", "เครื่องสำอาง", "ชุด", "tiktok shop", "line man mart",
                "lotus", "big c", "cj express", "makro", "watson", "watsons", "boots",
                "ikea", "homepro", "mr.diy", "diy", "decathlon", "supermarket",
                "ซูเปอร์มาร์เก็ต", "ตลาด",
            ),
        ),
        CatDef(
            category = "บันเทิง/พักผ่อน",
            type = TransactionType.EXPENSE,
            costNature = CostNature.VARIABLE,
            amountMin = 100.0,
            amountMax = 5000.0,
            keywords = listOf(
                "netflix", "spotify", "youtube", "สตรีมมิ่ง", "streaming", "เอ็นเอฟ",
                "nf", "disney", "prime", "hbo", "apple tv", "ตั๋วหนัง", "major",
                "sf", "เกม", "steam", "game", "concert", "ท่องเที่ยว",
            ),
        ),
        fallbackExpense,
    )

    private val explicitIncomeRegex = Regex("(^|\\n)\\s*เงินเข้า\\s*($|\\n|:)")
    private val personPrefixRegex = Regex(
        "(นาย|นาง|นางสาว|น\\.ส\\.|ด\\.ช\\.|ด\\.ญ\\.|mr\\.?|ms\\.?|mrs\\.?|dr\\.?)\\s*",
        RegexOption.IGNORE_CASE,
    )
    private val asciiKeywordRegex = Regex("^[a-zA-Z0-9\\-.]+$")

    fun predict(
        memo: String? = null,
        receiverName: String? = null,
        senderName: String? = null,
        userProfileName: String? = null,
        fullText: String,
        amount: Double,
        transactionDate: LocalDateTime,
        history: List<Transaction> = emptyList(),
    ): SlipPrediction {
        val lowerFull = fullText.lowercase()

        val isExplicitIncomeHeader =
            lowerFull.contains("เงินเข้าสำเร็จ") ||
                lowerFull.contains("เงินโอนเข้าสำเร็จ") ||
                lowerFull.contains("แจ้งเตือนเงินเข้า") ||
                lowerFull.contains("มีเงินโอนเข้า") ||
                lowerFull.contains("รับเงินสำเร็จ") ||
                lowerFull.contains("รับโอนเงินสำเร็จ") ||
                lowerFull.contains("ได้รับเงินแล้ว") ||
                lowerFull.contains("คุณได้รับเงิน") ||
                lowerFull.contains("ท่านได้รับเงิน") ||
                lowerFull.contains("โอนเข้าบัญชีคุณ") ||
                lowerFull.contains("โอนเข้าบัญชีท่าน") ||
                lowerFull.contains("incoming transfer") ||
                lowerFull.contains("money received") ||
                lowerFull.contains("payment received from") ||
                explicitIncomeRegex.containsMatchIn(lowerFull)

        val resolvedType = resolveTransactionType(
            senderName = senderName,
            receiverName = receiverName,
            userProfileName = userProfileName,
            memo = memo,
            fullText = fullText,
            hasExplicitIncomeSignal = isExplicitIncomeHeader,
        )

        val combined = "${memo ?: ""} ${receiverName ?: ""} $fullText".lowercase()
        val scores = categoryDefs.associate { it.category to 0 }.toMutableMap()
        val hints = mutableMapOf<String, String>()

        if (resolvedType == TransactionType.INCOME) {
            scores["ขายของ/รายได้เสริม"] = (scores["ขายของ/รายได้เสริม"] ?: 0) + 12
            scores["เงินเดือน"] = (scores["เงินเดือน"] ?: 0) + 8
            scores["เงินคืน/โอนคืน"] = (scores["เงินคืน/โอนคืน"] ?: 0) + 8
        }

        for (def in categoryDefs) {
            val hits = def.keywords.filter { matchKeyword(combined, it) }
            if (hits.isNotEmpty()) {
                scores[def.category] = (scores[def.category] ?: 0) + hits.size * 10
                if (!hints.containsKey(def.category)) {
                    hints[def.category] = "คีย์เวิร์ด: ${hits.take(2).joinToString(", ")}"
                }
            }
        }

        for (def in categoryDefs) {
            if (def.amountMin != null && def.amountMax != null && amount in def.amountMin..def.amountMax) {
                scores[def.category] = (scores[def.category] ?: 0) + 5
            }
        }

        timeBoosts(transactionDate.hour).forEach { (cat, pts) ->
            scores[cat] = (scores[cat] ?: 0) + pts
        }

        var historyCategory: String? = null
        var historyCount = 0
        if (history.isNotEmpty()) {
            val match = matchHistory(receiverName, memo, history)
            if (match != null) {
                historyCategory = match.first
                historyCount = match.second
                val bonus = if (historyCount >= 3) 50 else 30
                scores[historyCategory] = (scores[historyCategory] ?: 0) + bonus
                hints[historyCategory] = "ประวัติ $historyCount รายการก่อนหน้า"
            }
        }

        var best = "อื่นๆ"
        var bestScore = -1
        for ((cat, score) in scores) {
            val catDef = categoryDefs.firstOrNull { it.category == cat } ?: fallbackExpense
            if (resolvedType == TransactionType.INCOME && catDef.type == TransactionType.EXPENSE) continue
            if (resolvedType == TransactionType.EXPENSE && catDef.type == TransactionType.INCOME) continue
            if (score > bestScore) {
                bestScore = score
                best = cat
            }
        }

        val fallback = if (resolvedType == TransactionType.INCOME) fallbackIncome else fallbackExpense
        val winnerDef = categoryDefs.firstOrNull { it.category == best } ?: fallback

        val finalType = when {
            resolvedType == TransactionType.INCOME -> TransactionType.INCOME
            winnerDef.type == TransactionType.SAVINGS_INVESTMENT -> TransactionType.SAVINGS_INVESTMENT
            else -> TransactionType.EXPENSE
        }

        val confidence = toConfidence(
            score = bestScore.coerceAtLeast(0),
            isHistory = historyCategory == best,
            historyCount = historyCount,
        )

        val defaultReason = when {
            finalType == TransactionType.INCOME -> "ตรวจพบสัญญาณเงินโอนเข้า"
            !receiverName.isNullOrBlank() && isMerchantOrBusiness(receiverName) -> "ชำระเงินให้ร้านค้า/บริการ"
            amount > 0.0 -> "ประมาณจากยอดเงิน ฿${amount.toInt()}"
            else -> "ค่าเริ่มต้น"
        }

        return SlipPrediction(
            category = best,
            type = finalType,
            costNature = if (finalType == TransactionType.INCOME) CostNature.NOT_APPLICABLE else winnerDef.costNature,
            confidence = confidence,
            reason = hints[best] ?: defaultReason,
        )
    }

    private fun resolveTransactionType(
        senderName: String?,
        receiverName: String?,
        userProfileName: String?,
        memo: String?,
        fullText: String,
        hasExplicitIncomeSignal: Boolean,
    ): TransactionType {
        val lowerFull = fullText.lowercase()
        val lowerMemo = (memo ?: "").lowercase()

        if (!userProfileName.isNullOrBlank()) {
            val userClean = cleanPersonName(userProfileName)
            if (userClean.isNotEmpty()) {
                val senderClean = senderName?.let(::cleanPersonName).orEmpty()
                val receiverClean = receiverName?.let(::cleanPersonName).orEmpty()
                if (senderClean.isNotEmpty() && nameMatches(senderClean, userClean)) {
                    return TransactionType.EXPENSE
                }
                if (receiverClean.isNotEmpty() &&
                    nameMatches(receiverClean, userClean) &&
                    !nameMatches(senderClean, userClean)
                ) {
                    return TransactionType.INCOME
                }
            }
        }

        if (!receiverName.isNullOrBlank() && isMerchantOrBusiness(receiverName)) {
            return TransactionType.EXPENSE
        }

        if (!senderName.isNullOrBlank()) {
            val senderIsOrg = isMerchantOrBusiness(senderName)
            val receiverIsPerson = receiverName == null || !isMerchantOrBusiness(receiverName)
            val hasSalaryKeyword =
                lowerMemo.contains("เงินเดือน") || lowerMemo.contains("salary") ||
                    lowerMemo.contains("payroll") || lowerMemo.contains("ค่าจ้าง") ||
                    lowerMemo.contains("ค่าแรง") || lowerMemo.contains("โบนัส") ||
                    lowerMemo.contains("bonus") || lowerMemo.contains("รายได้") ||
                    lowerFull.contains("เงินเดือน") || lowerFull.contains("payroll")

            if (senderIsOrg && receiverIsPerson && (hasSalaryKeyword || hasExplicitIncomeSignal)) {
                return TransactionType.INCOME
            }
        }

        return if (hasExplicitIncomeSignal) TransactionType.INCOME else TransactionType.EXPENSE
    }

    private fun cleanPersonName(name: String): String =
        name.lowercase()
            .replace(personPrefixRegex, "")
            .replace(Regex("[*.\\-_\\s]"), "")
            .trim()

    private fun nameMatches(nameA: String, nameB: String): Boolean {
        val a = cleanPersonName(nameA)
        val b = cleanPersonName(nameB)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        return a.length >= 3 && b.length >= 3 && (a.contains(b) || b.contains(a))
    }

    private fun isMerchantOrBusiness(name: String): Boolean {
        val lower = name.lowercase().trim()
        val prefixes = listOf(
            "ร้าน", "บจก.", "บริษัท", "หจก.", "บมจ.", "โรงพยาบาล", "รพ.",
            "คลินิก", "การไฟฟ้า", "การประปา", "เทศบาล", "มหาวิทยาลัย",
            "โรงเรียน", "สำนักงาน", "สหกรณ์", "ห้างหุ้นส่วน", "ห้างสรรพสินค้า",
            "ซุปเปอร์", "มินิมาร์ท", "บลจ.", "บมจ", "บจ.",
        )
        if (prefixes.any { name.startsWith(it) || lower.startsWith(it) }) return true

        val keywords = listOf(
            "co.,", "ltd", "limited", "inc", "corp", "store", "shop", "market",
            "cafe", "coffee", "restaurant", "express", "shopee", "lazada", "grab",
            "lineman", "foodpanda", "netflix", "spotify", "apple", "google",
            "7-eleven", "เซเว่น", "โลตัส", "บิ๊กซี", "ท็อปส์", "amazon",
            "station", "service", "clinic", "hospital", "delivery", "kfc",
            "mcdonald", "starbucks", "ptt", "ปตท", "bbl", "ktb", "scb", "kbank",
            "ktam", "dime", "uob", "ttb", "cimb", "tisco", "shopeepay",
            "truemoney", "spaylater", "seamoney", "ซีมันนี่",
        )
        return keywords.any { lower.contains(it) }
    }

    private fun matchKeyword(text: String, keyword: String): Boolean {
        return if (asciiKeywordRegex.matches(keyword)) {
            Regex("\\b${Regex.escape(keyword)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
        } else {
            text.contains(keyword)
        }
    }

    private fun timeBoosts(hour: Int): Map<String, Int> =
        when (hour) {
            in 6..9 -> mapOf("กาแฟ/เครื่องดื่ม" to 3, "อาหาร/ของกิน" to 1, "การเดินทาง" to 1)
            in 10..13 -> mapOf("อาหาร/ของกิน" to 3, "กาแฟ/เครื่องดื่ม" to 1)
            in 14..17 -> mapOf("ช้อปปิ้ง" to 2, "กาแฟ/เครื่องดื่ม" to 1)
            in 18..21 -> mapOf("อาหาร/ของกิน" to 2, "บันเทิง/พักผ่อน" to 2, "ช้อปปิ้ง" to 1)
            else -> mapOf("บันเทิง/พักผ่อน" to 2)
        }

    private fun matchHistory(
        receiverName: String?,
        memo: String?,
        history: List<Transaction>,
    ): Pair<String, Int>? {
        if (receiverName == null && memo == null) return null
        val normReceiver = receiverName?.let(::normalize)
        val normMemo = memo?.let(::normalize)
        val counts = mutableMapOf<String, Int>()
        val receiverRegex = Regex("ผู้รับ:\\s*(.+?)(?:\\s*\\||\\s*$)")

        for (tx in history.take(120)) {
            val txReceiver = tx.note?.let { receiverRegex.find(it)?.groupValues?.getOrNull(1)?.let(::normalize) }
            val txTitle = normalize(tx.title)

            var matched = false
            if (!normReceiver.isNullOrEmpty() && normReceiver.length >= 3) {
                if (txReceiver != null && (txReceiver.contains(normReceiver) || normReceiver.contains(txReceiver))) {
                    matched = true
                } else if (txTitle.contains(normReceiver) || normReceiver.contains(txTitle)) {
                    matched = true
                }
            }
            if (!matched && !normMemo.isNullOrEmpty() && normMemo.length >= 4) {
                if (txTitle.contains(normMemo) || normMemo.contains(txTitle)) {
                    matched = true
                }
            }
            if (matched) {
                counts[tx.categoryName] = (counts[tx.categoryName] ?: 0) + 1
            }
        }

        val best = counts.maxByOrNull { it.value } ?: return null
        return best.key to best.value
    }

    private fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("(นาย|นาง|นางสาว|บจก\\.?|หจก\\.?|บริษัท|ร้าน|mr\\.?|ms\\.?|mrs\\.?|dr\\.?)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun toConfidence(
        score: Int,
        isHistory: Boolean = false,
        historyCount: Int = 0,
    ): Double = when {
        isHistory && historyCount >= 3 -> 0.93
        isHistory && historyCount >= 1 -> 0.86
        score >= 30 -> 0.78
        score >= 20 -> 0.67
        score >= 10 -> 0.55
        score >= 5 -> 0.38
        else -> 0.25
    }
}
