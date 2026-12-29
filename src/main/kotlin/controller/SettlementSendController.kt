package com.kontenery.controller

import com.kontenery.data.settlement.SettlementSendRequest
import com.kontenery.data.settlement.SettlementSendResponse
import com.kontenery.data.utils.now
import com.kontenery.service.DocumentService
import com.kontenery.service.MailService
import com.kontenery.service.composeSettlement
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

/**
 * Wysyłka maila z rozliczeniem. W ENV=DEV odbiorca jest przekierowany na adres testowy.
 */
fun Route.settlementSend(mailService: MailService) {
    route("/send/settlement") {
        post {
            try {
                val request = call.receive<SettlementSendRequest>()
                val now = LocalDate.now()
                val mail = composeSettlement(request.toPreviewRequest(), now.year, now.monthNumber)
                val html = DocumentService().renderSettlementMail(mail)
                val recipient = mailService.sendSettlement(html, request.recipient)
                call.respond(
                    SettlementSendResponse(
                        sentAt = Clock.System.now().toString(),
                        recipient = recipient,
                    ),
                )
            } catch (e: Exception) {
                println("EXCEPTION in settlement send: $e")
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid settlement send")
            }
        }
    }
}
