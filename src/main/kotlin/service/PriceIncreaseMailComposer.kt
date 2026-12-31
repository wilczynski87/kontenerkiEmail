package com.kontenery.service

import com.kontenery.data.PriceIncreaseMailPreview
import com.kontenery.data.PriceIncreaseMailRequest
import com.kontenery.data.utils.Path
import com.kontenery.model.ConfigApp
import com.kontenery.model.EnvEnum

class PriceIncreaseMailComposer(
    private val config: ConfigApp,
) {
    fun preview(request: PriceIncreaseMailRequest): PriceIncreaseMailPreview {
        val greeting = ClientGreeting.greeting(
            firstName = request.firstName,
            pesel = request.pesel,
            salutation = request.salutation,
            companyName = request.companyName,
        )
        val html = renderTemplateToHtml(
            TemplateEngine.engine,
            mapOf(
                "greeting" to greeting,
                "percent" to request.percent,
                "inflationUrl" to request.inflationUrl,
                "year" to request.year,
                "contracts" to request.contracts,
                "multipleContracts" to (request.contracts.size > 1),
            ),
            Path.ANNUAL_REVALUATION_MAIL.path,
        )
        return PriceIncreaseMailPreview(
            greeting = greeting,
            recipient = resolveRecipient(request.clientEmail),
            subject = subject(request.year),
            html = html,
        )
    }

    fun resolveRecipient(clientEmail: String): String {
        return if (config.env == EnvEnum.DEV) {
            DEV_RECIPIENT
        } else {
            clientEmail.trim().takeIf { it.isNotBlank() } ?: error("Invalid email")
        }
    }

    fun subject(year: Int): String =
        "Podwyżka stawki netto od 1 stycznia $year - magazynki przy Ostrowskiego 102"

    companion object {
        const val DEV_RECIPIENT = "wilczynski87@gmail.com"
    }
}
