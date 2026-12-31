package com.kontenery.controller

import com.kontenery.data.PriceIncreaseMailRequest
import com.kontenery.service.MailService
import com.kontenery.service.PriceIncreaseMailComposer
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.priceIncreaseMailRoutes(
    mailService: MailService,
    composer: PriceIncreaseMailComposer,
) {
    route("/sendMailWithAttachment") {
        post("/rentIncrease") {
            try {
                val request = call.receive<PriceIncreaseMailRequest>()
                validate(request)
                call.respond(mailService.sendPriceIncrease(request))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            } catch (e: Exception) {
                println("EXCEPTION in rentIncrease: $e")
                call.respond(HttpStatusCode.BadGateway, mapOf("error" to (e.message ?: "Mail send failed")))
            }
        }
    }

    route("/preview") {
        post("/rentIncrease") {
            try {
                val request = call.receive<PriceIncreaseMailRequest>()
                validate(request)
                call.respond(composer.preview(request))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            } catch (e: Exception) {
                println("EXCEPTION in rentIncrease preview: $e")
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Preview failed")))
            }
        }
    }
}

private fun validate(request: PriceIncreaseMailRequest) {
    require(request.contracts.isNotEmpty()) { "Brak umów do podwyżki" }
    require(request.percent.isNotBlank()) { "Brak procentu podwyżki" }
    require(request.inflationUrl.startsWith("http://") || request.inflationUrl.startsWith("https://")) {
        "Link do inflacji musi zaczynać się od http:// albo https://"
    }
    require(request.year in 2000..2100) { "Nieprawidłowy rok" }
}
