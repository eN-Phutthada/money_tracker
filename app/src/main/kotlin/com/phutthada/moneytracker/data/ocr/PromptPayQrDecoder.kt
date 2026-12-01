package com.phutthada.moneytracker.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.phutthada.moneytracker.domain.model.BankSlipData
import com.phutthada.moneytracker.domain.model.Transaction
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

@Singleton
class PromptPayQrDecoder @Inject constructor() {

    suspend fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        // 1. Try ML Kit Barcode Scanning first
        val mlKitResult = tryMlKitQr(bitmap)
        if (!mlKitResult.isNullOrBlank()) return mlKitResult

        // 2. Fallback to ZXing Core across scaled bitmap + Thai slip QR crop regions
        return withContext(Dispatchers.Default) {
            decodeWithZxing(bitmap)
        }
    }

    private suspend fun tryMlKitQr(bitmap: Bitmap): String? =
        suspendCancellableCoroutine { cont ->
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            val scanner = BarcodeScanning.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                    scanner.close()
                    if (cont.isActive) cont.resume(raw)
                }
                .addOnFailureListener {
                    scanner.close()
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun decodeWithZxing(original: Bitmap): String? {
        val maxDim = 1200
        val processed = if (original.width > maxDim || original.height > maxDim) {
            val scale = maxDim.toFloat() / maxOf(original.width, original.height).toFloat()
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            original
        }

        tryDecodeZxingBitmap(processed)?.let { return it }
        if (processed !== original) {
            tryDecodeZxingBitmap(original)?.let { return it }
        }

        val w = processed.width
        val h = processed.height
        val crops = listOf(
            // Top-right (Krungthai NEXT & commercial banks)
            CropRegion((w * 0.45f).toInt(), (h * 0.05f).toInt(), w - (w * 0.45f).toInt(), (h * 0.45f).toInt()),
            // Bottom-half
            CropRegion(0, (h * 0.35f).toInt(), w, h - (h * 0.35f).toInt()),
            // Bottom-right (SCB EASY, Bangkok Bank, ttb)
            CropRegion((w * 0.45f).toInt(), (h * 0.45f).toInt(), w - (w * 0.45f).toInt(), h - (h * 0.45f).toInt()),
            // Bottom-center (MyMo, BAAC, KKP)
            CropRegion((w * 0.15f).toInt(), (h * 0.45f).toInt(), (w * 0.70f).toInt(), (h * 0.50f).toInt()),
        )

        for (crop in crops) {
            if (crop.w > 50 && crop.h > 50 && crop.x + crop.w <= w && crop.y + crop.h <= h) {
                val cropped = Bitmap.createBitmap(processed, crop.x, crop.y, crop.w, crop.h)
                try {
                    tryDecodeZxingBitmap(cropped)?.let { return it }
                } finally {
                    cropped.recycle()
                }
            }
        }
        return null
    }

    private fun tryDecodeZxingBitmap(bitmap: Bitmap): String? = runCatching {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)

        runCatching {
            val res = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)))
            if (res.text.isNotEmpty()) return@runCatching res.text
            null
        }.getOrNull()?.let { return it }

        runCatching {
            val res = QRCodeReader().decode(BinaryBitmap(GlobalHistogramBinarizer(source)))
            if (res.text.isNotEmpty()) return@runCatching res.text
            null
        }.getOrNull()?.let { return it }

        runCatching {
            val res = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source.invert())))
            if (res.text.isNotEmpty()) return@runCatching res.text
            null
        }.getOrNull()
    }.getOrNull()

    private data class CropRegion(val x: Int, val y: Int, val w: Int, val h: Int)

    companion object {
        val thaiBankCodes: Map<String, String> = mapOf(
            "002" to "ธนาคารกรุงเทพ (Bualuang mBanking)",
            "004" to "ธนาคารกสิกรไทย (K PLUS)",
            "006" to "ธนาคารกรุงไทย (Krungthai NEXT)",
            "011" to "ทีเอ็มบีธนชาต (ttb touch)",
            "014" to "ธนาคารไทยพาณิชย์ (SCB EASY)",
            "022" to "ธนาคารซีไอเอ็มบี ไทย",
            "024" to "ธนาคารยูโอบี (UOB TMRW)",
            "025" to "ธนาคารกรุงศรีอยุธยา (KMA)",
            "030" to "ธนาคารออมสิน (MyMo)",
            "034" to "ธ.ก.ส. (BAAC Mobile)",
            "067" to "ธนาคารทิสโก้",
            "069" to "ธนาคารเกียรตินาคินภัทร (KKP)",
            "070" to "ธนาคารไอซีบีซี (ไทย)",
            "073" to "ธนาคารแลนด์ แอนด์ เฮ้าส์",
        )

        fun parsePromptPaySlipQr(
            qrText: String,
            userProfileName: String? = null,
            history: List<Transaction> = emptyList(),
            fallbackNow: LocalDateTime = LocalDateTime.now(),
        ): BankSlipData? {
            val trimmed = qrText.trim()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()

            val isUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
            val isPromptPayTlv = Regex("^00\\d{2}").containsMatchIn(trimmed) || trimmed.startsWith("000201")
            if (!isUrl && !isPromptPayTlv) return null

            if (isUrl) {
                return parseUrlQr(trimmed, lower, userProfileName, history, fallbackNow)
            }
            return parseTlvQr(trimmed, lower, userProfileName, history, fallbackNow)
        }

        private fun parseUrlQr(
            trimmed: String,
            lower: String,
            userProfileName: String?,
            history: List<Transaction>,
            fallbackNow: LocalDateTime,
        ): BankSlipData? {
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            val params = parseQueryParams(uri.rawQuery)

            val transRef = params["transRef"] ?: params["ref"] ?: params["id"] ?: params["txnId"]
            val amountStr = params["amount"] ?: params["amt"]
            if (transRef == null && amountStr == null) return null

            val amount = amountStr?.toDoubleOrNull() ?: 0.0
            var date = fallbackNow
            var hasDate = false
            var hasTime = false

            var dateStr = params["date"] ?: params["dateTime"] ?: params["datetime"]
            val timeStr = params["time"]
            if (dateStr == null && timeStr != null && (timeStr.contains("T") || timeStr.contains("-"))) {
                dateStr = timeStr
            }

            if (dateStr != null) {
                val isoParsed = runCatching { LocalDateTime.parse(dateStr) }.getOrNull()
                    ?: runCatching { OffsetDateTime.parse(dateStr).toLocalDateTime() }.getOrNull()
                if (isoParsed != null) {
                    date = isoParsed
                    hasDate = true
                    hasTime = dateStr.contains("T") || dateStr.contains(" ") || dateStr.contains(":")
                } else if (dateStr.length >= 8) {
                    val y = dateStr.substring(0, 4).toIntOrNull() ?: date.year
                    val m = dateStr.substring(4, 6).toIntOrNull() ?: date.monthValue
                    val d = dateStr.substring(6, 8).toIntOrNull() ?: date.dayOfMonth
                    var h = 0
                    var min = 0
                    var s = 0
                    if (dateStr.length >= 14) {
                        h = dateStr.substring(8, 10).toIntOrNull() ?: 0
                        min = dateStr.substring(10, 12).toIntOrNull() ?: 0
                        s = dateStr.substring(12, 14).toIntOrNull() ?: 0
                        hasTime = true
                    } else if (dateStr.length >= 12) {
                        h = dateStr.substring(8, 10).toIntOrNull() ?: 0
                        min = dateStr.substring(10, 12).toIntOrNull() ?: 0
                        hasTime = true
                    }
                    if (timeStr != null) {
                        val cleanTime = timeStr.replace(":", "").replace(".", "")
                        if (cleanTime.length >= 6) {
                            h = cleanTime.substring(0, 2).toIntOrNull() ?: h
                            min = cleanTime.substring(2, 4).toIntOrNull() ?: min
                            s = cleanTime.substring(4, 6).toIntOrNull() ?: s
                            hasTime = true
                        } else if (cleanTime.length >= 4) {
                            h = cleanTime.substring(0, 2).toIntOrNull() ?: h
                            min = cleanTime.substring(2, 4).toIntOrNull() ?: min
                            hasTime = true
                        }
                    }
                    runCatching {
                        date = LocalDateTime.of(y, m, d, h, min, s)
                        hasDate = true
                    }
                }
            }

            val receiverName = params["receiver"] ?: params["receiverName"]
                ?: params["to"] ?: params["merchant"] ?: params["payee"]

            if (!hasDate && transRef != null && transRef.length >= 8 && transRef.startsWith("202")) {
                val y = transRef.substring(0, 4).toIntOrNull()
                val m = transRef.substring(4, 6).toIntOrNull()
                val d = transRef.substring(6, 8).toIntOrNull()
                if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                    runCatching {
                        date = LocalDateTime.of(y, m, d, 0, 0)
                        hasDate = true
                    }
                }
            }

            val bankVariant = when {
                lower.contains("paotang") || lower.contains("เป๋าตัง") -> "ธนาคารกรุงไทย (เป๋าตัง)"
                lower.contains("kplus") || lower.contains("kasikorn") -> "ธนาคารกสิกรไทย (K PLUS)"
                lower.contains("scbeasy") || lower.contains("scb") -> "ธนาคารไทยพาณิชย์ (SCB EASY)"
                lower.contains("bangkokbank") || lower.contains("bbl") -> "ธนาคารกรุงเทพ (Bualuang mBanking)"
                lower.contains("krungsri") -> "ธนาคารกรุงศรีอยุธยา (KMA)"
                lower.contains("ttb") -> "ทีเอ็มบีธนชาต (ttb touch)"
                lower.contains("gsb") || lower.contains("mymo") -> "ธนาคารออมสิน (MyMo)"
                lower.contains("baac") -> "ธ.ก.ส. (BAAC Mobile)"
                lower.contains("kkp") || lower.contains("เกียรตินาคิน") || lower.contains("dime") ->
                    "ธนาคารเกียรตินาคินภัทร (KKP)"
                lower.contains("uob") || lower.contains("tmrw") -> "ธนาคารยูโอบี (UOB TMRW)"
                lower.contains("cimb") -> "ธนาคารซีไอเอ็มบี ไทย"
                lower.contains("tisco") -> "ธนาคารทิสโก้"
                lower.contains("lhb") || lower.contains("lh bank") -> "ธนาคารแลนด์ แอนด์ เฮ้าส์ (LHB You)"
                lower.contains("shopeepay") -> "ช้อปปี้เพย์ (ShopeePay)"
                else -> "ธนาคารกรุงไทย (Krungthai NEXT)"
            }
            val isKtb = bankVariant.contains("กรุงไทย") || bankVariant.contains("เป๋าตัง")

            val prediction = SlipCategoryPredictor.predict(
                receiverName = receiverName,
                userProfileName = userProfileName,
                fullText = "${uri.path} ${receiverName ?: ""}",
                amount = amount,
                transactionDate = date,
                history = history,
            )

            return BankSlipData(
                amount = amount,
                transactionDate = date,
                receiverName = receiverName,
                referenceNo = transRef,
                bankName = bankVariant,
                isKrungthai = isKtb,
                suggestedCategory = prediction.category,
                suggestedType = prediction.type,
                suggestedCostNature = prediction.costNature,
                rawText = trimmed,
                hasParsedDateTime = hasDate,
                hasParsedTime = hasTime,
                predictionConfidence = prediction.confidence,
                predictionReason = prediction.reason.ifBlank { "สแกน QR URL" },
            )
        }

        private fun parseTlvQr(
            trimmed: String,
            lower: String,
            userProfileName: String?,
            history: List<Transaction>,
            fallbackNow: LocalDateTime,
        ): BankSlipData {
            val tlv = parseTlv(trimmed)
            val subTlv = when {
                (tlv["00"]?.length ?: 0) > 10 -> parseTlv(tlv["00"]!!)
                tlv.containsKey("29") -> parseTlv(tlv["29"]!!)
                tlv.containsKey("30") -> parseTlv(tlv["30"]!!)
                tlv.containsKey("31") -> parseTlv(tlv["31"]!!)
                else -> null
            }

            var amount = tlv["54"]?.toDoubleOrNull()
                ?: subTlv?.get("54")?.toDoubleOrNull()
                ?: 0.0
            if (amount <= 0.0) {
                val amtMatch = Regex("54(0[1-9]|1[0-2])([0-9]+(?:\\.[0-9]{2})?)(?=5802|5303|6304|$)")
                    .find(trimmed)
                val v = amtMatch?.groupValues?.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                if (v > 0.0 && v < 10_000_000.0) amount = v
            }

            val receiverName = tlv["59"]?.trim()?.takeIf { it.isNotEmpty() }

            val referenceNo: String? = run {
                val ktbExact = Regex("(202\\d(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])0006\\d{6})").find(trimmed)
                if (ktbExact != null) return@run ktbExact.groupValues[1]

                val sub02 = subTlv?.get("02")
                if (!sub02.isNullOrEmpty()) {
                    val subMatch = Regex("(202\\d(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{4}\\d{6})").find(sub02)
                    return@run subMatch?.groupValues?.getOrNull(1) ?: sub02
                }

                Regex("(KTB[0-9A-Z]{10,24})").find(trimmed)?.groupValues?.getOrNull(1)
                    ?: Regex("(202\\d{13,17})(?=54\\d{2}|58\\d{2}|[A-Za-z]|$)").find(trimmed)?.groupValues?.getOrNull(1)
                    ?: Regex("(202\\d{14,17})").find(trimmed)?.groupValues?.getOrNull(1)
            }

            var date = fallbackNow
            var hasDate = false
            var hasTime = false

            fun tryExtractDateFromRef(ref: String) {
                if (hasDate && hasTime) return
                val botBankRef = Regex(
                    "(?:004|014|002|011|025|030|006|01)?(202\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])(?:0006|0004|0014|0002|0011|0025|0030|0034|00\\d{2})",
                ).find(ref)
                if (botBankRef != null) {
                    val y = botBankRef.groupValues[1].toIntOrNull()
                    val m = botBankRef.groupValues[2].toIntOrNull()
                    val d = botBankRef.groupValues[3].toIntOrNull()
                    if (y != null && m != null && d != null) {
                        runCatching {
                            date = LocalDateTime.of(y, m, d, 0, 0)
                            hasDate = true
                            hasTime = false
                            return
                        }
                    }
                }

                val ceWithTime = Regex(
                    "(?:004|014|002|011|025|030|006|01)?(202\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])(?!0006|0004|0014|0002|0011|0025|0030|0034)([01]\\d|2[0-3])([0-5]\\d)([0-5]\\d)?",
                ).find(ref)
                if (ceWithTime != null) {
                    val y = ceWithTime.groupValues[1].toIntOrNull()
                    val m = ceWithTime.groupValues[2].toIntOrNull()
                    val d = ceWithTime.groupValues[3].toIntOrNull()
                    val h = ceWithTime.groupValues[4].toIntOrNull()
                    val min = ceWithTime.groupValues[5].toIntOrNull()
                    val s = ceWithTime.groupValues[6].toIntOrNull() ?: 0
                    if (y != null && m != null && d != null && h != null && min != null) {
                        runCatching {
                            date = LocalDateTime.of(y, m, d, h, min, s)
                            hasDate = true
                            hasTime = true
                            return
                        }
                    }
                }

                val beWithTime = Regex(
                    "(?:004|014|002|011|025|030|006|01)?(25[6-7]\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])(?!0006|0004|0014|0002|0011|0025|0030|0034)([01]\\d|2[0-3])([0-5]\\d)([0-5]\\d)?",
                ).find(ref)
                if (beWithTime != null) {
                    val rawY = beWithTime.groupValues[1].toIntOrNull()
                    val m = beWithTime.groupValues[2].toIntOrNull()
                    val d = beWithTime.groupValues[3].toIntOrNull()
                    val h = beWithTime.groupValues[4].toIntOrNull()
                    val min = beWithTime.groupValues[5].toIntOrNull()
                    val s = beWithTime.groupValues[6].toIntOrNull() ?: 0
                    if (rawY != null && m != null && d != null && h != null && min != null) {
                        runCatching {
                            date = LocalDateTime.of(rawY - 543, m, d, h, min, s)
                            hasDate = true
                            hasTime = true
                            return
                        }
                    }
                }

                if (!hasDate) {
                    val ceDateOnly = Regex("(?:004|014|002|011|025|030|006|01)?(202\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])").find(ref)
                    if (ceDateOnly != null) {
                        val y = ceDateOnly.groupValues[1].toIntOrNull()
                        val m = ceDateOnly.groupValues[2].toIntOrNull()
                        val d = ceDateOnly.groupValues[3].toIntOrNull()
                        if (y != null && m != null && d != null) {
                            runCatching {
                                date = LocalDateTime.of(y, m, d, 0, 0)
                                hasDate = true
                                hasTime = false
                                return
                            }
                        }
                    }
                    val beDateOnly = Regex("(?:004|014|002|011|025|030|006|01)?(25[6-7]\\d)(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])").find(ref)
                    if (beDateOnly != null) {
                        val rawY = beDateOnly.groupValues[1].toIntOrNull()
                        val m = beDateOnly.groupValues[2].toIntOrNull()
                        val d = beDateOnly.groupValues[3].toIntOrNull()
                        if (rawY != null && m != null && d != null) {
                            runCatching {
                                date = LocalDateTime.of(rawY - 543, m, d, 0, 0)
                                hasDate = true
                                hasTime = false
                                return
                            }
                        }
                    }
                }
            }

            if (subTlv != null) {
                subTlv["04"]?.takeIf { it.isNotEmpty() }?.let(::tryExtractDateFromRef)
                subTlv["02"]?.takeIf { it.isNotEmpty() }?.let(::tryExtractDateFromRef)
            }
            if (!referenceNo.isNullOrEmpty()) {
                tryExtractDateFromRef(referenceNo)
            }

            val val01 = subTlv?.get("01")
            val val02 = subTlv?.get("02")
            val bankName = when {
                lower.contains("paotang") || lower.contains("เป๋าตัง") -> "ธนาคารกรุงไทย (เป๋าตัง)"
                val02?.contains("0006") == true -> "ธนาคารกรุงไทย (Krungthai NEXT)"
                val01 != null && thaiBankCodes.containsKey(val01) -> thaiBankCodes[val01]!!
                val01 != null && val01.length >= 3 && thaiBankCodes.containsKey(val01.substring(0, 3)) ->
                    thaiBankCodes[val01.substring(0, 3)]!!
                val02?.contains("0004") == true -> "ธนาคารกสิกรไทย (K PLUS)"
                val02?.contains("0014") == true -> "ธนาคารไทยพาณิชย์ (SCB EASY)"
                val02?.contains("0002") == true -> "ธนาคารกรุงเทพ (Bualuang mBanking)"
                val02?.contains("0025") == true -> "ธนาคารกรุงศรีอยุธยา (KMA)"
                val02?.contains("0011") == true -> "ทีเอ็มบีธนชาต (ttb touch)"
                val02?.contains("0030") == true -> "ธนาคารออมสิน (MyMo)"
                val02?.contains("0034") == true -> "ธ.ก.ส. (BAAC Mobile)"
                else -> "ธนาคารกรุงไทย (Krungthai NEXT)"
            }
            val isKtb = bankName.contains("กรุงไทย") || bankName.contains("เป๋าตัง")

            val prediction = SlipCategoryPredictor.predict(
                receiverName = receiverName,
                userProfileName = userProfileName,
                fullText = "$trimmed ${receiverName ?: ""}",
                amount = amount,
                transactionDate = date,
                history = history,
            )

            return BankSlipData(
                amount = amount,
                transactionDate = date,
                receiverName = receiverName,
                referenceNo = referenceNo,
                bankName = bankName,
                isKrungthai = isKtb,
                suggestedCategory = prediction.category,
                suggestedType = prediction.type,
                suggestedCostNature = prediction.costNature,
                rawText = trimmed,
                hasParsedDateTime = hasDate,
                hasParsedTime = hasTime,
                predictionConfidence = prediction.confidence,
                predictionReason = prediction.reason.ifBlank { "สแกน QR Code" },
            )
        }

        fun parseTlv(raw: String): Map<String, String> {
            val result = linkedMapOf<String, String>()
            var idx = 0
            while (idx + 4 <= raw.length) {
                val tag = raw.substring(idx, idx + 2)
                val len = raw.substring(idx + 2, idx + 4).toIntOrNull() ?: break
                if (len < 0 || idx + 4 + len > raw.length) break
                result[tag] = raw.substring(idx + 4, idx + 4 + len)
                idx += 4 + len
            }
            return result
        }

        private fun parseQueryParams(rawQuery: String?): Map<String, String> {
            if (rawQuery.isNullOrBlank()) return emptyMap()
            return rawQuery.split("&")
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) return@mapNotNull null
                    val key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name())
                    val value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
                    key to value
                }
                .toMap()
        }
    }
}
