package service

import com.kontenery.data.settlement.SettlementKind
import com.kontenery.service.SettlementClosingKind
import com.kontenery.service.SettlementOperation
import com.kontenery.service.SettlementSample
import com.kontenery.service.composeSettlement
import com.kontenery.service.settlementGreeting
import kotlinx.datetime.LocalDate
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettlementComposerTest {

    @Test
    fun `sample mail amount due is 4805,12 with inverted running balance`() {
        val mail = SettlementSample.mail()

        assertEquals(BigDecimal("-4805.12"), mail.closingBalance)
        assertEquals("4 805,12", mail.amountDueLabel)
        assertEquals("grudniem", mail.monthLabel)
        assertEquals("Witam Panie Patryku,", mail.greeting)
        assertEquals(SettlementClosingKind.DUE, mail.closingKind)
        assertTrue(mail.closingText.contains("4 805,12"))
        assertTrue(mail.closingText.contains("łącznie z grudniem"))
    }

    @Test
    fun `current month phrase is omitted when invoice is missing or overdue`() {
        val withoutDecemberInvoice = composeSettlement(
            SettlementSample.operations.filterNot { it.description == "faktura 5/12/2026" },
            currentYear = 2026,
            currentMonth = 12,
            asOf = LocalDate.parse("2026-12-11"),
        )
        assertEquals(
            "Wynika z niej że mamy do uregulowania: 3 178,84 zł brutto",
            withoutDecemberInvoice.closingText,
        )

        val overdue = composeSettlement(
            SettlementSample.operations,
            currentYear = 2026,
            currentMonth = 12,
            asOf = LocalDate.parse("2026-12-17"),
        )
        assertEquals(
            "Wynika z niej że mamy do uregulowania: 4 805,12 zł brutto",
            overdue.closingText,
        )
        assertFalse(overdue.closingText.contains("łącznie z"))
    }

    @Test
    fun `greeting prefers first name then company then fallback`() {
        assertEquals("Witam Panie Patryku,", settlementGreeting("Patryk", "O&O sp. z o.o."))
        assertEquals("Witam, O&O sp. z o.o.,", settlementGreeting("  ", "O&O sp. z o.o."))
        assertEquals("Drogi Kliencie,", settlementGreeting(null, null))
        assertEquals("Drogi Kliencie,", settlementGreeting("", " "))
    }

    @Test
    fun `previous years collapse to one summary and current year stays detailed`() {
        val mail = SettlementSample.mail()

        val summaries = mail.rows.filter { it.yearSummary }
        assertEquals(1, summaries.size)
        assertEquals("rok 2025", summaries.single().description)
        assertEquals("6 273,00", summaries.single().invoiceAmountLabel)
        assertEquals("2 843,00", summaries.single().paymentAmountLabel)
        assertEquals("−3 430,00", summaries.single().balanceLabel)
        assertEquals("#c47a7a", summaries.single().balanceColor)

        assertFalse(mail.rows.any { !it.yearSummary && it.dateLabel.endsWith("2025") })
        assertTrue(mail.rows.any { it.description == "faktura 5/1/2026" })
        assertTrue(mail.rows.any { it.description == "faktura 5/12/2026" && it.balanceLabel == "−4 805,12" })
        assertEquals("−4 998,25", mail.rows.first { it.description == "faktura 5/1/2026" }.balanceLabel)
        assertEquals("#c47a7a", mail.rows.last().balanceColor)
    }

    @Test
    fun `detailed running balance is payments minus invoices`() {
        val mail = composeSettlement(
            SettlementSample.operations,
            currentYear = 2025,
            currentMonth = 12,
        )

        assertEquals("−1 568,25", mail.rows.first().balanceLabel)
        assertEquals("#c47a7a", mail.rows.first().balanceColor)
        assertEquals("−3 430,00", mail.rows.first { it.description == "faktura 5/12/2025" }.balanceLabel)
        val overpay = mail.rows.first { it.description == "przelew" && it.dateLabel == "20.05.2026" }
        assertEquals("650,63", overpay.balanceLabel)
        assertEquals("#5b9a6f", overpay.balanceColor)
        val settled = mail.rows.first { it.dateLabel == "12.08.2026" }
        assertEquals("0,00", settled.balanceLabel)
        assertEquals("#333333", settled.balanceColor)
        assertEquals("−4 805,12", mail.rows.last().balanceLabel)
        assertEquals("#c47a7a", mail.rows.last().balanceColor)
        assertEquals(SettlementSample.operations.size, mail.rows.size)
    }

    @Test
    fun `invoice decreases balance and payment increases it`() {
        val invoiceOnly = composeSettlement(SettlementSample.operations.take(1), currentYear = 2025, currentMonth = 12)
        assertEquals(BigDecimal("-1568.25"), invoiceOnly.closingBalance)
        assertTrue(invoiceOnly.closingBalance < BigDecimal.ZERO)

        val overpaid = composeSettlement(
            listOf(
                SettlementOperation(LocalDate.parse("2026-01-01"), SettlementKind.INVOICE, "faktura", BigDecimal("100.00")),
                SettlementOperation(LocalDate.parse("2026-01-02"), SettlementKind.PAYMENT, "przelew", BigDecimal("150.00")),
            ),
            currentYear = 2026,
            currentMonth = 1,
        )
        assertEquals(SettlementClosingKind.THANKS, overpaid.closingKind)
        assertEquals("Dziękuję, wpłaty przewyższają należności.", overpaid.closingText)
        assertEquals("#5b9a6f", overpaid.rows.last().balanceColor)

        val settled = composeSettlement(
            listOf(
                SettlementOperation(LocalDate.parse("2026-01-01"), SettlementKind.INVOICE, "faktura", BigDecimal("100.00")),
                SettlementOperation(LocalDate.parse("2026-01-02"), SettlementKind.PAYMENT, "przelew", BigDecimal("100.00")),
            ),
            currentYear = 2026,
            currentMonth = 1,
        )
        assertEquals(SettlementClosingKind.SETTLED, settled.closingKind)
        assertEquals("Z rozliczenia wynika, że nic nie zostaje do uregulowania.", settled.closingText)
        assertEquals("#333333", settled.rows.last().balanceColor)
    }

    @Test
    fun `greeting uses Pan or Pani with vocative, company stays gender-neutral`() {
        assertEquals("Witam Panie Patryku,", settlementGreeting("Patryk", "O&O sp. z o.o."))
        assertEquals("Witam Pani Anno,", settlementGreeting("Anna", null))
        assertEquals("Witam Panie Marcinie,", settlementGreeting("Marcin", null, salutation = "Panie Marcinie"))
        assertEquals("Witam Pani Beatrycze,", settlementGreeting("Beatrycze", null, female = true))
        assertEquals("Witam, O&O sp. z o.o.,", settlementGreeting(null, "O&O sp. z o.o."))
        assertEquals("Drogi Kliencie,", settlementGreeting(null, null))
        assertEquals("Drogi Kliencie,", settlementGreeting("  ", "  ", salutation = "Drogi Kliencie"))
    }
}
