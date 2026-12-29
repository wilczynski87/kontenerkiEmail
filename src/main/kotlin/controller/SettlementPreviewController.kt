package com.kontenery.controller

import com.kontenery.data.settlement.SettlementPreviewRequest
import com.kontenery.data.utils.now
import com.kontenery.model.Path
import com.kontenery.service.SettlementSample
import com.kontenery.service.TemplateEngine
import com.kontenery.service.composeSettlement
import com.kontenery.service.renderTemplateToHtml
import com.kontenery.service.settlementTemplateVariables
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.datetime.LocalDate

/**
 * Podgląd maila z rozliczeniem. Żaden z tych endpointów nie wysyła poczty.
 */
fun Route.settlementPreview() {
    route("/preview/settlement") {
        get("/sample") {
            val html = renderTemplateToHtml(
                TemplateEngine.engine,
                settlementTemplateVariables(SettlementSample.mail()),
                Path.SETTLEMENT_MAIL.path,
            )
            call.respondText(html, ContentType.Text.Html)
        }

        post {
            try {
                val request = call.receive<SettlementPreviewRequest>()
                val now = LocalDate.now()
                val mail = composeSettlement(request, now.year, now.monthNumber)
                val html = renderTemplateToHtml(
                    TemplateEngine.engine,
                    settlementTemplateVariables(mail),
                    Path.SETTLEMENT_MAIL.path,
                )
                call.respondText(html, ContentType.Text.Html)
            } catch (e: Exception) {
                println("EXCEPTION in settlement preview: $e")
                call.respond(HttpStatusCode.BadRequest, e.message ?: "Invalid settlement preview")
            }
        }
    }
}
