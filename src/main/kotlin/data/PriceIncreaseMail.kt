package com.kontenery.data

import kotlinx.serialization.Serializable

@Serializable
data class PriceIncreaseMailRequest(
    val clientEmail: String,
    val firstName: String? = null,
    val pesel: String? = null,
    val salutation: String? = null,
    val companyName: String? = null,
    val percent: String,
    val inflationUrl: String,
    val year: Int,
    val contracts: List<PriceIncreaseMailContract>,
)

@Serializable
data class PriceIncreaseMailContract(
    val label: String,
    val oldNet: String,
    val newNet: String,
)

@Serializable
data class PriceIncreaseMailPreview(
    val greeting: String,
    val recipient: String,
    val subject: String,
    val html: String,
)

@Serializable
data class PriceIncreaseMailSendResponse(
    val sentAt: String,
    val recipient: String,
    val greeting: String,
)
