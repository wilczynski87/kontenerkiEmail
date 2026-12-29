package com.kontenery.data.settlement

import kotlinx.serialization.Serializable

@Serializable
data class SettlementPreviewRequest(
    val currentYear: Int? = null,
    val asOf: String? = null,
    val firstName: String? = null,
    val companyName: String? = null,
    val salutation: String? = null,
    val female: Boolean? = null,
    val operations: List<SettlementOperationDto> = emptyList(),
)

@Serializable
data class SettlementSendRequest(
    val recipient: String? = null,
    val currentYear: Int? = null,
    val asOf: String? = null,
    val firstName: String? = null,
    val companyName: String? = null,
    val salutation: String? = null,
    val female: Boolean? = null,
    val operations: List<SettlementOperationDto> = emptyList(),
) {
    fun toPreviewRequest(): SettlementPreviewRequest = SettlementPreviewRequest(
        currentYear = currentYear,
        asOf = asOf,
        firstName = firstName,
        companyName = companyName,
        salutation = salutation,
        female = female,
        operations = operations,
    )
}

@Serializable
data class SettlementSendResponse(
    val sentAt: String,
    val recipient: String,
)

@Serializable
data class SettlementOperationDto(
    val date: String,
    val kind: String,
    val description: String,
    val invoiceAmount: String? = null,
    val paymentAmount: String? = null,
    val paymentDueDate: String? = null,
)

@Serializable
enum class SettlementKind {
    INVOICE,
    PAYMENT,
}
