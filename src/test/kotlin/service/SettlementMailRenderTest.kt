package service

import com.kontenery.data.settlement.SettlementKind
import com.kontenery.service.DocumentService
import com.kontenery.service.SettlementOperation
import com.kontenery.service.SettlementSample
import com.kontenery.service.composeSettlement
import kotlinx.datetime.LocalDate
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettlementMailRenderTest {

    @Test
    fun `rendered sample keeps the requested wording and absolute amount due`() {
        val html = DocumentService().renderSettlementMail(SettlementSample.mail())

        assertTrue(html.contains("Witam Panie Patryku,"))
        assertFalse(html.contains("Witam Patryk,"))
        assertFalse(html.contains("Witam O&amp;O"))
        assertFalse(html.contains("Drogi Kliencie,"))
        assertTrue(html.contains("Poniżej przesyłam tabelę z rozliczeniem."))
        assertTrue(html.contains("Wynika z niej że mamy do uregulowania:"))
        assertTrue(html.contains("4 805,12"))
        assertTrue(html.contains("zł brutto łącznie z grudniem"))
        assertTrue(html.contains("Pozdrawiam"))
        assertTrue(html.contains("Data"))
        assertTrue(html.contains("Co"))
        assertTrue(html.contains("Faktura"))
        assertTrue(html.contains("Wpłata"))
        assertTrue(html.contains("Saldo"))
        assertTrue(html.contains("rok 2025"))
        assertTrue(html.contains("faktura 5/12/2026"))
        assertTrue(html.contains("−4 805,12"))
        assertFalse(html.contains("łacznie"))
        assertFalse(html.contains("faktura 6/9/2025"))
        assertTrue(html.contains("color: #c47a7a"))
        assertFalse(html.contains("Dziękuję, wpłaty przewyższają należności."))
    }

    @Test
    fun `positive balance thanks the client and omits the amount due sentence`() {
        val html = DocumentService().renderSettlementMail(
            composeSettlement(
                listOf(
                    SettlementOperation(LocalDate.parse("2026-01-01"), SettlementKind.INVOICE, "faktura", BigDecimal("100.00")),
                    SettlementOperation(LocalDate.parse("2026-01-02"), SettlementKind.PAYMENT, "przelew", BigDecimal("150.00")),
                ),
                currentYear = 2026,
                currentMonth = 1,
            ),
        )

        assertTrue(html.contains("Dziękuję, wpłaty przewyższają należności."))
        assertFalse(html.contains("mamy do uregulowania"))
        assertTrue(html.contains("color: #5b9a6f"))
    }

    @Test
    fun `zero balance says nothing remains to settle`() {
        val html = DocumentService().renderSettlementMail(
            composeSettlement(
                listOf(
                    SettlementOperation(LocalDate.parse("2026-01-01"), SettlementKind.INVOICE, "faktura", BigDecimal("100.00")),
                    SettlementOperation(LocalDate.parse("2026-01-02"), SettlementKind.PAYMENT, "przelew", BigDecimal("100.00")),
                ),
                currentYear = 2026,
                currentMonth = 1,
            ),
        )

        assertTrue(html.contains("Z rozliczenia wynika, że nic nie zostaje do uregulowania."))
        assertFalse(html.contains("mamy do uregulowania"))
        assertTrue(html.contains("color: #333333"))
    }
}
