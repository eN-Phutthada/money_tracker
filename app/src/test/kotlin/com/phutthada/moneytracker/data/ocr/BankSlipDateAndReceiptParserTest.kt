package com.phutthada.moneytracker.data.ocr

import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankSlipDateAndReceiptParserTest {
    @Test
    fun parsesKrungthaiNextThaiDateAndTimeIgnoringBotBankCode() {
        val rawText = """
            ธนาคารกรุงไทย
            Krungthai NEXT
            โอนเงินสำเร็จ
            11 ก.ย. 2569 12:35:10 น.
            รหัสอ้างอิง: 202609110006992211

            จาก: นาย ธนากร มั่งคั่ง
            ธ.กรุงไทย xxx-x-xx123-x

            ไปยัง: ร้านก๋วยเตี๋ยวเรือป้าเล็ก
            พร้อมเพย์ 089-xxx-4567

            จำนวนเงิน: 350.00 บาท
            ค่าธรรมเนียม: 0.00 บาท
        """.trimIndent()

        val result = BankSlipParser.parse(rawText)

        assertEquals(350.00, result.amount, 0.001)
        assertTrue(result.hasParsedDateTime)
        assertTrue(result.hasParsedTime)
        assertTrue(result.isKrungthai)
        assertEquals(LocalDateTime.of(2026, 9, 11, 12, 35, 10), result.transactionDate)
        assertEquals("202609110006992211", result.referenceNo)
    }

    @Test
    fun parsesKrungthaiMultiLineDateAndSeparateTimeLine() {
        val rawText = """
            Krungthai
            กรุงไทย
            โอนเงินสำเร็จ
            วันที่ทำรายการ 02 ส.ค. 2569
            รหัสอ้างอิง: 202608020006123456
            เวลา 22:02 น.

            จาก
            นายพุทธดา ห * * *
            กรุงไทย
            XXX-X-XX167-8

            ไปยัง
            บจก. เอ็นเอฟ สตรีมมิ่ง
            จำนวนเงิน 139.00 บาท
        """.trimIndent()

        val result = BankSlipParser.parse(rawText)

        assertEquals(139.00, result.amount, 0.001)
        assertTrue(result.hasParsedDateTime)
        assertTrue(result.hasParsedTime)
        assertEquals(LocalDateTime.of(2026, 8, 2, 22, 2, 0), result.transactionDate)
    }

    @Test
    fun parsesPaotangKPlusTwoDigitBeAndScbEasySlips() {
        val paotang = """
            ธนาคารกรุงไทย
            เป๋าตัง Pay
            โอนเงินสำเร็จ
            01 ก.ย. 2569 09:15:00 น.
            เลขที่รายการ 202609010006778899
            จาก นาย ธนากร มั่งคั่ง
            ไปยัง นิติบุคคล อาคารชุดสุขสบาย
            จำนวนเงิน 4,500.00 บาท
        """.trimIndent()
        val r1 = BankSlipParser.parse(paotang)
        assertEquals(4500.00, r1.amount, 0.001)
        assertEquals(LocalDateTime.of(2026, 9, 1, 9, 15, 0), r1.transactionDate)

        val kplus = """
            โอนเงินสำเร็จ
            11 ต.ค. 67 14:35 น.
            นาย สมชาย สายเปย์
            ธ.กสิกรไทย xxx-2-12345-x
            นาย สมศักดิ์ มีสุข
            จำนวนเงิน 500.00 บาท
        """.trimIndent()
        val r2 = BankSlipParser.parse(kplus)
        assertEquals(500.00, r2.amount, 0.001)
        assertEquals(LocalDateTime.of(2024, 10, 11, 14, 35, 0), r2.transactionDate)
        assertEquals("ธนาคารกสิกรไทย (K PLUS)", r2.bankName)

        val scb = """
            SCB EASY
            โอนเงินสำเร็จ
            11 ต.ค. 2567 - 14:35:10
            รหัสอ้างอิง: 20241011143510SCB123
            จาก นาย วัฒนา
            ไปยัง บจก. ดีดีดี
            จำนวนเงิน 1,200.00 บาท
        """.trimIndent()
        val r3 = BankSlipParser.parse(scb)
        assertEquals(1200.00, r3.amount, 0.001)
        assertEquals(LocalDateTime.of(2024, 10, 11, 14, 35, 10), r3.transactionDate)
        assertEquals("ธนาคารไทยพาณิชย์ (SCB EASY)", r3.bankName)
    }

    @Test
    fun parsesSevenElevenReceiptWithOcrTyposAndItems() {
        val rawText = """
            ซี            สาขา 7-Eleven ศูนย์อาหาร มมส.
            รหัสร้าน : 08116

            รายการสินค้า

            1 #ฝอิชิตินต้นท๊ําริบ 420              20.00
            1 บราวบวนี่เก คมผะ                   18.00
            1 ขบิตแตอร์เค้กเ5                   14.00
            ยอดสูทธิ    3 ชั้น         52.00

            ทรวอลเล็ท7๒00           52.00

            TID#2026090500000005200279973
            R#QQ00079278P3 :7608289    05/09/69 00:49

            * ศูนย์บริการสมาชิก All Member 0-2826-7777 *
        """.trimIndent()

        val result = BankSlipParser.parse(rawText)

        assertEquals(52.00, result.amount, 0.001)
        assertEquals(3, result.receiptItemCount)
        assertEquals(
            listOf("1 Hอิชิตันต้นตำรับ 420", "1 บราวนี่LP_RNE", "1 บัตเตอร์เค้กLP"),
            result.receiptItems,
        )
        assertEquals("7-Eleven: Hอิชิตันต้นตำรับ 420 และอื่นๆ (3 รายการ)", result.getPredictedTitle("th"))
        assertEquals("7-Eleven สาขา ศูนย์อาหาร มมส (08116)", result.receiverName)
        assertEquals(LocalDateTime.of(2026, 9, 5, 0, 49, 0), result.transactionDate)
    }

    @Test
    fun detectsDuplicateTransactionsByRefOrAmountAndTimeWindow() {
        val slip = BankSlipParser.parse(
            """
            Krungthai NEXT
            โอนเงินสำเร็จ
            11 ก.ย. 2569 12:35:00 น.
            รหัสอ้างอิง: 202609110006992211
            จำนวนเงิน 250.00 บาท
            """.trimIndent(),
        )

        val byRef = Transaction(
            id = "tx_1",
            title = "Lunch",
            amount = 250.0,
            type = TransactionType.EXPENSE,
            categoryName = "อาหาร/ของกิน",
            date = LocalDateTime.of(2026, 9, 10, 8, 0),
            note = "อ้างอิง: 202609110006992211",
        )
        assertNotNull(BankSlipParser.findDuplicateTransaction(slip, listOf(byRef)))

        val byAmountAndTime = Transaction(
            id = "tx_2",
            title = "Lunch",
            amount = 250.0,
            type = TransactionType.EXPENSE,
            categoryName = "อาหาร/ของกิน",
            date = LocalDateTime.of(2026, 9, 11, 12, 36, 0),
        )
        assertTrue(BankSlipParser.isDuplicate(slip, listOf(byAmountAndTime)))

        val outsideWindow = byAmountAndTime.copy(date = LocalDateTime.of(2026, 9, 11, 12, 40, 0))
        assertNull(BankSlipParser.findDuplicateTransaction(slip, listOf(outsideWindow)))
        assertFalse(BankSlipParser.isDuplicate(slip, listOf(outsideWindow)))
    }
}
