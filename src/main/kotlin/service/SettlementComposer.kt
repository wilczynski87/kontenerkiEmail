package com.kontenery.service

import com.kontenery.data.settlement.SettlementKind
import com.kontenery.data.settlement.SettlementOperationDto
import com.kontenery.data.settlement.SettlementPreviewRequest
import com.kontenery.data.utils.now
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class SettlementOperation(
    val date: LocalDate,
    val kind: SettlementKind,
    val description: String,
    val amount: BigDecimal,
    val paymentDueDate: LocalDate? = null,
)

data class SettlementRow(
    val dateLabel: String,
    val description: String,
    val invoiceAmountLabel: String,
    val paymentAmountLabel: String,
    val balanceLabel: String,
    val balanceColor: String,
    val yearSummary: Boolean = false,
)

enum class SettlementClosingKind {
    DUE,
    THANKS,
    SETTLED,
}

data class SettlementMail(
    val greeting: String,
    val amountDueLabel: String,
    val monthLabel: String,
    val closingBalance: BigDecimal,
    val closingKind: SettlementClosingKind,
    val closingText: String,
    val rows: List<SettlementRow>,
)

private val polishMonthsInstrumental = listOf(
    "styczniem",
    "lutym",
    "marcem",
    "kwietniem",
    "majem",
    "czerwcem",
    "lipcem",
    "sierpniem",
    "wrześniem",
    "październikiem",
    "listopadem",
    "grudniem",
)

private val maleFirstNamesEndingWithA = setOf(
    "barnaba", "bonawentura", "jarema", "kuba", "kosma", "nikita", "sasza",
)

fun settlementGreeting(
    firstName: String?,
    companyName: String?,
    salutation: String? = null,
    female: Boolean? = null,
): String {
    val name = firstName?.trim()?.takeIf { it.isNotEmpty() }
    val company = companyName?.trim()?.takeIf { it.isNotEmpty() }
    val stored = politeStoredSalutation(salutation)
    return when {
        stored != null -> "Witam $stored,"
        name != null -> "Witam ${politePersonSalutation(name, female)},"
        company != null -> "Witam, $company,"
        else -> "Drogi Kliencie,"
    }
}

fun politeStoredSalutation(salutation: String?): String? {
    val value = salutation?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val lower = value.lowercase()
    if (lower == "drogi kliencie" || lower == "szanowny kliencie") return null
    if (lower.startsWith("panie ") || lower.startsWith("pani ")) return value
    return null
}

fun politePersonSalutation(firstName: String, female: Boolean? = null): String {
    val isFemale = female ?: inferFemaleFromFirstName(firstName)
    val vocative = polishFirstNameVocative(firstName, isFemale)
    return if (isFemale) "Pani $vocative" else "Panie $vocative"
}

fun inferFemaleFromFirstName(firstName: String): Boolean {
    val lower = firstName.trim().lowercase()
    return lower.endsWith("a") && lower !in maleFirstNamesEndingWithA
}

fun polishFirstNameVocative(firstName: String, female: Boolean = inferFemaleFromFirstName(firstName)): String {
    val name = firstName.trim()
    if (name.isEmpty()) return name
    val lower = name.lowercase()
    if (female) {
        return if (lower.endsWith("a")) name.dropLast(1) + "o" else name
    }
    return when {
        lower.endsWith("ek") -> name.dropLast(2) + "ku"
        lower.endsWith("eł") -> name.dropLast(2) + "le"
        lower.endsWith("ał") -> name.dropLast(1) + "e"
        lower.endsWith("sz") || lower.endsWith("cz") || lower.endsWith("rz") ||
            lower.endsWith("ż") || lower.endsWith("c") || lower.endsWith("dz") -> name + "u"
        lower.endsWith("k") || lower.endsWith("g") || lower.endsWith("ch") -> name + "u"
        lower.endsWith("r") -> name.dropLast(1) + "rze"
        lower.endsWith("ł") -> name.dropLast(1) + "le"
        lower.endsWith("a") -> name.dropLast(1) + "o"
        else -> name + "ie"
    }
}

fun composeSettlement(
    operations: List<SettlementOperation>,
    currentYear: Int,
    firstName: String? = null,
    companyName: String? = null,
    currentMonth: Int = LocalDate.now().monthNumber,
    asOf: LocalDate = LocalDate.now(),
    salutation: String? = null,
    female: Boolean? = null,
): SettlementMail {
    val sorted = operations.sortedWith(
        compareBy<SettlementOperation> { it.date }
            .thenBy { if (it.kind == SettlementKind.INVOICE) 0 else 1 }
            .thenBy { it.description },
    )

    val rows = mutableListOf<SettlementRow>()
    var balance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    val previousYears = sorted
        .filter { it.date.year < currentYear }
        .groupBy { it.date.year }
        .toSortedMap()

    previousYears.forEach { (year, yearOps) ->
        val invoiceSum = yearOps
            .filter { it.kind == SettlementKind.INVOICE }
            .fold(BigDecimal.ZERO) { acc, op -> acc + op.amount }
        val paymentSum = yearOps
            .filter { it.kind == SettlementKind.PAYMENT }
            .fold(BigDecimal.ZERO) { acc, op -> acc + op.amount }
        balance = balance + paymentSum - invoiceSum
        rows += SettlementRow(
            dateLabel = formatDate(LocalDate(year, 12, 31)),
            description = "rok $year",
            invoiceAmountLabel = formatPln(invoiceSum),
            paymentAmountLabel = formatPln(paymentSum),
            balanceLabel = formatPln(balance),
            balanceColor = balanceColor(balance),
            yearSummary = true,
        )
    }

    sorted.filter { it.date.year >= currentYear }.forEach { op ->
        balance = when (op.kind) {
            SettlementKind.INVOICE -> balance - op.amount
            SettlementKind.PAYMENT -> balance + op.amount
        }
        rows += SettlementRow(
            dateLabel = formatDate(op.date),
            description = op.description,
            invoiceAmountLabel = if (op.kind == SettlementKind.INVOICE) formatPln(op.amount) else "",
            paymentAmountLabel = if (op.kind == SettlementKind.PAYMENT) formatPln(op.amount) else "",
            balanceLabel = formatPln(balance),
            balanceColor = balanceColor(balance),
        )
    }

    val monthLabel = polishMonthsInstrumental.getOrElse(currentMonth - 1) { "" }
    val scaledBalance = balance.setScale(2, RoundingMode.HALF_UP)
    val closingKind = when (scaledBalance.signum()) {
        -1 -> SettlementClosingKind.DUE
        1 -> SettlementClosingKind.THANKS
        else -> SettlementClosingKind.SETTLED
    }
    val amountDueLabel = formatPln(scaledBalance.abs())
    val includeCurrentMonth = shouldMentionCurrentMonth(sorted, currentYear, currentMonth, asOf)
    val closingText = when (closingKind) {
        SettlementClosingKind.DUE -> buildString {
            append("Wynika z niej że mamy do uregulowania: $amountDueLabel zł brutto")
            if (includeCurrentMonth) append(" łącznie z $monthLabel")
        }
        SettlementClosingKind.THANKS ->
            "Dziękuję, wpłaty przewyższają należności."
        SettlementClosingKind.SETTLED ->
            "Z rozliczenia wynika, że nic nie zostaje do uregulowania."
    }

    return SettlementMail(
        greeting = settlementGreeting(firstName, companyName, salutation, female),
        amountDueLabel = amountDueLabel,
        monthLabel = monthLabel,
        closingBalance = scaledBalance,
        closingKind = closingKind,
        closingText = closingText,
        rows = rows,
    )
}

fun composeSettlement(
    request: SettlementPreviewRequest,
    defaultYear: Int,
    currentMonth: Int = LocalDate.now().monthNumber,
): SettlementMail {
    val operations = request.operations.map { it.toOperation() }
    return composeSettlement(
        operations = operations,
        currentYear = request.currentYear ?: defaultYear,
        firstName = request.firstName,
        companyName = request.companyName,
        currentMonth = currentMonth,
        asOf = request.asOf?.let { LocalDate.parse(it) } ?: LocalDate.now(),
        salutation = request.salutation,
        female = request.female,
    )
}

fun shouldMentionCurrentMonth(
    operations: List<SettlementOperation>,
    currentYear: Int,
    currentMonth: Int,
    asOf: LocalDate,
): Boolean {
    val currentMonthInvoice = operations
        .filter { it.kind == SettlementKind.INVOICE && it.date.year == currentYear && it.date.monthNumber == currentMonth }
        .maxByOrNull { it.date }
        ?: return false
    val dueDate = currentMonthInvoice.paymentDueDate
        ?: currentMonthInvoice.date.plus(14, DateTimeUnit.DAY)
    return asOf <= dueDate
}

fun SettlementOperationDto.toOperation(): SettlementOperation {
    val kind = when (kind.trim().uppercase()) {
        "INVOICE", "FAKTURA", "RACHUNEK" -> SettlementKind.INVOICE
        "PAYMENT", "WPLATA", "WPŁATA" -> SettlementKind.PAYMENT
        else -> error("Unknown settlement kind: $kind")
    }
    val amountRaw = when (kind) {
        SettlementKind.INVOICE -> invoiceAmount
        SettlementKind.PAYMENT -> paymentAmount
    } ?: error("Missing amount for $description")
    return SettlementOperation(
        date = LocalDate.parse(date),
        kind = kind,
        description = description,
        amount = parseAmount(amountRaw),
        paymentDueDate = paymentDueDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
    )
}

fun parseAmount(raw: String): BigDecimal {
    val normalized = raw.trim()
        .replace(" ", "")
        .replace("\u00a0", "")
        .replace("−", "-")
        .replace(",", ".")
    return BigDecimal(normalized).setScale(2, RoundingMode.HALF_UP)
}

fun formatPln(value: BigDecimal): String {
    val scaled = value.setScale(2, RoundingMode.HALF_UP)
    val symbols = DecimalFormatSymbols(Locale.forLanguageTag("pl-PL")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    val format = DecimalFormat("#,##0.00", symbols)
    val formatted = format.format(scaled.abs())
    return if (scaled.signum() < 0) "−$formatted" else formatted
}

fun balanceColor(balance: BigDecimal): String = when (balance.setScale(2, RoundingMode.HALF_UP).signum()) {
    -1 -> "#c47a7a"
    1 -> "#5b9a6f"
    else -> "#333333"
}

fun formatDate(date: LocalDate): String {
    val day = date.dayOfMonth.toString().padStart(2, '0')
    val month = date.monthNumber.toString().padStart(2, '0')
    return "$day.$month.${date.year}"
}

fun settlementTemplateVariables(mail: SettlementMail): Map<String, Any> = mapOf(
    "greeting" to mail.greeting,
    "amount" to mail.amountDueLabel,
    "month" to mail.monthLabel,
    "closingKind" to mail.closingKind.name,
    "closingText" to mail.closingText,
    "rows" to mail.rows,
)
