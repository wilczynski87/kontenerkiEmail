package controller

import com.kontenery.configureSerialization
import com.kontenery.controller.priceIncreaseMailRoutes
import com.kontenery.data.PriceIncreaseMailSendResponse
import com.kontenery.model.ConfigApp
import com.kontenery.model.EnvEnum
import com.kontenery.service.MailService
import com.kontenery.service.PriceIncreaseMailComposer
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceIncreaseMailControllerTest {

    @Test
    fun `POST preview rentIncrease returns composed mail`() = testApplication {
        val composer = PriceIncreaseMailComposer(devConfig())
        val mailService = mockk<MailService>()
        environment { config = MapApplicationConfig() }
        application {
            configureSerialization()
            routing { priceIncreaseMailRoutes(mailService, composer) }
        }

        val year = java.time.Year.now().value
        val response = client.post("/preview/rentIncrease") {
            contentType(ContentType.Application.Json)
            setBody(requestJson(year))
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("Witam Panie Patryku,"))
        assertTrue(body.contains("wilczynski87@gmail.com"))
        assertTrue(body.contains(year.toString()))
        assertTrue(body.contains("1 stycznia"))
        coVerify(exactly = 0) { mailService.sendPriceIncrease(any()) }
    }

    @Test
    fun `POST sendMailWithAttachment rentIncrease sends through mail service`() = testApplication {
        val composer = PriceIncreaseMailComposer(devConfig())
        val mailService = mockk<MailService>()
        coEvery { mailService.sendPriceIncrease(any()) } returns PriceIncreaseMailSendResponse(
            sentAt = "now",
            recipient = "wilczynski87@gmail.com",
            greeting = "Witam Panie Patryku,",
        )
        environment { config = MapApplicationConfig() }
        application {
            configureSerialization()
            routing { priceIncreaseMailRoutes(mailService, composer) }
        }

        val response = client.post("/sendMailWithAttachment/rentIncrease") {
            contentType(ContentType.Application.Json)
            setBody(requestJson(java.time.Year.now().value))
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("wilczynski87@gmail.com"))
        coVerify(exactly = 1) { mailService.sendPriceIncrease(any()) }
    }

    @Test
    fun `POST preview rentIncrease returns 400 when contracts are missing`() = testApplication {
        val composer = PriceIncreaseMailComposer(devConfig())
        val mailService = mockk<MailService>()
        environment { config = MapApplicationConfig() }
        application {
            configureSerialization()
            routing { priceIncreaseMailRoutes(mailService, composer) }
        }

        val response = client.post("/preview/rentIncrease") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "clientEmail": "klient@example.com",
                  "percent": "3,5",
                  "inflationUrl": "https://stat.gov.pl/inflacja",
                  "year": 2026,
                  "contracts": []
                }
                """.trimIndent(),
            )
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Brak umów do podwyżki"))
    }

    private fun requestJson(year: Int) = """
        {
          "clientEmail": "klient@example.com",
          "firstName": "Patryk",
          "pesel": "90010112315",
          "percent": "3,5",
          "inflationUrl": "https://stat.gov.pl/inflacja",
          "year": $year,
          "contracts": [
            { "label": "Kontener A1", "oldNet": "100,00", "newNet": "103,50" }
          ]
        }
    """.trimIndent()

    private fun devConfig() = ConfigApp(
        env = EnvEnum.DEV,
        clientId = "id.apps.googleusercontent.com",
        clientSecret = "secret",
        refreshToken = "token",
        refreshTokenFile = Path.of("data/google-refresh.token"),
        apiName = "api",
        apiPort = "8100",
        apiToken = "token",
        emailUser = "from@example.com",
        printRecipient = "print@example.com",
    )
}
