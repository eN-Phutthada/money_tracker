package com.phutthada.moneytracker.data.ocr

import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.TransactionType
import com.phutthada.moneytracker.domain.usecase.slip.ScanBankSlipUseCase
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallmentAndQrParserTest {
    @Test
    fun parsesSpayLaterAndInstallmentMetadata() {
        val rawText = """
            บจก. ซีมันนี่ (แคปปิตอล)
            ชำระบิล SPayLater
            งวดที่ 1/3
            จำนวนเงิน 850.50 บาท
            วันที่ทำรายการ 12 ต.ค. 2569 20:15:00 น.
            รหัสอ้างอิง: 202610120006771122
        """.trimIndent()

        assertTrue(BankSlipParser.isValidBankSlip(rawText))
        assertEquals("ShopeePay (SPayLater)", BankSlipParser.detectBankName(rawText))

        val slip = BankSlipParser.parse(rawText)
        assertEquals(850.50, slip.amount, 0.001)
        assertTrue(slip.isInstallment)
        assertEquals(1, slip.currentInstallment)
        assertEquals(3, slip.totalInstallments)
        assertEquals("SPayLater", slip.lenderName)
        assertEquals("ผ่อนชำระ/หนี้สิน", slip.suggestedCategory)
        assertEquals(CostNature.FIXED, slip.suggestedCostNature)
        assertEquals(TransactionType.EXPENSE, slip.suggestedType)
        assertTrue(slip.getPredictedTitle("th").contains("SPayLater"))
        assertTrue(slip.getPredictedTitle("th").contains("1/3"))

        val tx = slip.toTransaction(idOverride = "tx_inst_1")
        assertTrue(tx.isInstallment)
        assertEquals(1, tx.currentInstallment)
        assertEquals(3, tx.totalInstallments)
        assertEquals("SPayLater", tx.lenderName)
    }

    @Test
    fun parsesTenorInstallmentFormat() {
        val rawText = """
            SPayLater
            ชำระสินเชื่อ SeaMoney
            ผ่อน 6 เดือน
            งวด 2 จาก 6
            ยอดชำระ: 420.00 บาท
            10 ต.ค. 2569
        """.trimIndent()

        val slip = BankSlipParser.parse(rawText)
        assertEquals(420.00, slip.amount, 0.001)
        assertTrue(slip.isInstallment)
        assertEquals(2, slip.currentInstallment)
        assertEquals(6, slip.totalInstallments)
        assertEquals("SPayLater", slip.lenderName)
    }

    @Test
    fun decodesBotPromptPayTlvAndSlipVerificationUrl() {
        // Build valid TLV: Tag 00 -> (SubTag 01 = "006", SubTag 02 = "202609110006992211"), Tag 54 -> "350.00", Tag 59 -> "CAFE TEST"
        val sub01 = "0103006"
        val sub02 = "0218202609110006992211"
        val subContainer = sub01 + sub02
        val tag00 = "00${subContainer.length.toString().padStart(2, '0')}$subContainer"
        val tag54 = "5406350.00"
        val tag59 = "5909CAFE TEST"
        val tlvQr = tag00 + tag54 + tag59

        val tlvSlip = PromptPayQrDecoder.parsePromptPaySlipQr(tlvQr)
        assertNotNull(tlvSlip)
        assertEquals(350.00, tlvSlip!!.amount, 0.001)
        assertEquals("202609110006992211", tlvSlip.referenceNo)
        assertEquals("ธนาคารกรุงไทย (Krungthai NEXT)", tlvSlip.bankName)
        assertTrue(tlvSlip.isKrungthai)
        assertEquals("CAFE TEST", tlvSlip.receiverName)
        assertEquals(2026, tlvSlip.transactionDate.year)
        assertEquals(9, tlvSlip.transactionDate.monthValue)
        assertEquals(11, tlvSlip.transactionDate.dayOfMonth)

        val urlQr = "https://slip.kplus.example/verify?transRef=202611150004112233&amount=199.50&date=20261115143000&receiver=GrabFood"
        val urlSlip = PromptPayQrDecoder.parsePromptPaySlipQr(urlQr)
        assertNotNull(urlSlip)
        assertEquals(199.50, urlSlip!!.amount, 0.001)
        assertEquals("ธนาคารกสิกรไทย (K PLUS)", urlSlip.bankName)
        assertEquals(LocalDateTime.of(2026, 11, 15, 14, 30, 0), urlSlip.transactionDate)

        // Merge QR (authoritative amount/ref) + OCR (exact time & receipt items)
        val merged = ScanBankSlipUseCase.mergeQrAndOcr(
            qrSlip = tlvSlip.copy(hasParsedTime = false),
            ocrSlip = BankSlipParser.parse(
                """
                Krungthai NEXT
                11 ก.ย. 2569 12:35:10 น.
                ไปยัง ร้านกาแฟ
                จำนวนเงิน 350.00 บาท
                """.trimIndent(),
            ),
        )!!
        assertEquals("202609110006992211", merged.referenceNo)
        assertEquals(LocalDateTime.of(2026, 9, 11, 12, 35, 10), merged.transactionDate)
    }
}
