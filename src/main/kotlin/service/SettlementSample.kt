package com.kontenery.service

import com.kontenery.data.settlement.SettlementKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import java.math.BigDecimal

/** Przykład z maila Karola. Saldo = wpłaty minus faktury. Końcowe saldo −4 805,12, do uregulowania 4 805,12. */
object SettlementSample {
    const val CURRENT_YEAR: Int = 2026
    const val CURRENT_MONTH: Int = 12
    val AS_OF: LocalDate = LocalDate.parse("2026-12-11")

    val operations: List<SettlementOperation> = listOf(
        invoice("2025-09-04", "faktura 6/9/2025", "1568.25"),
        invoice("2025-10-01", "faktura 6/10/2025", "1568.25"),
        invoice("2025-11-04", "faktura 6/11/2025", "1568.25"),
        payment("2025-11-05", "przelew", "1275.00"),
        payment("2025-11-24", "przelew", "1568.00"),
        invoice("2025-12-01", "faktura 5/12/2025", "1568.25"),
        invoice("2026-01-01", "faktura 5/1/2026", "1568.25"),
        payment("2026-01-12", "przelew", "2829.00"),
        invoice("2026-02-02", "faktura 5/2/2026", "1626.28"),
        payment("2026-02-09", "przelew", "3075.00"),
        invoice("2026-03-02", "faktura 5/3/2026", "1626.28"),
        invoice("2026-04-01", "faktura 5/4/2026", "1626.28"),
        payment("2026-04-16", "przelew", "750.00"),
        payment("2026-04-16", "przelew", "3000.00"),
        invoice("2026-05-05", "faktura 5/5/2026", "1626.28"),
        payment("2026-05-20", "przelew", "2500.00"),
        invoice("2026-06-03", "faktura 5/6/2026", "1626.28"),
        invoice("2026-07-01", "faktura 5/7/2026", "1626.28"),
        payment("2026-07-05", "gotówka", "2000.00"),
        invoice("2026-08-01", "faktura 5/8/2026", "1626.28"),
        payment("2026-08-12", "przelew", "2228.21"),
        invoice("2026-09-01", "faktura 5/9/2026", "1626.28"),
        invoice("2026-10-01", "faktura 5/10/2026", "1626.28"),
        payment("2026-10-12", "gotówka (czat: 13.10, „Dostałem 1700”)", "1700.00"),
        invoice("2026-11-01", "faktura 5/11/2026", "1626.28"),
        invoice("2026-12-02", "faktura 5/12/2026", "1626.28"),
    )

    fun mail(): SettlementMail = composeSettlement(
        operations = operations,
        currentYear = CURRENT_YEAR,
        firstName = "Patryk",
        companyName = "O&O sp. z o.o.",
        currentMonth = CURRENT_MONTH,
        asOf = AS_OF,
    )

    private fun invoice(date: String, description: String, amount: String): SettlementOperation {
        val invoiceDate = LocalDate.parse(date)
        return SettlementOperation(
            date = invoiceDate,
            kind = SettlementKind.INVOICE,
            description = description,
            amount = BigDecimal(amount),
            paymentDueDate = invoiceDate.plus(14, DateTimeUnit.DAY),
        )
    }

    private fun payment(date: String, description: String, amount: String) = SettlementOperation(
        date = LocalDate.parse(date),
        kind = SettlementKind.PAYMENT,
        description = description,
        amount = BigDecimal(amount),
    )
}
