package service

import com.kontenery.data.PriceIncreaseMailContract
import com.kontenery.data.PriceIncreaseMailRequest
import com.kontenery.model.ConfigApp
import com.kontenery.model.EnvEnum
import com.kontenery.service.PriceIncreaseMailComposer
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceIncreaseMailComposerTest {

    @Test
    fun `dev preview redirects recipient and lists every contract`() {
        val composer = PriceIncreaseMailComposer(devConfig())
        val preview = composer.preview(
            PriceIncreaseMailRequest(
                clientEmail = "klient@example.com",
                firstName = "Patryk",
                pesel = "90010112315",
                percent = "3,5",
                inflationUrl = "https://stat.gov.pl/inflacja",
                year = 2026,
                contracts = listOf(
                    PriceIncreaseMailContract("Kontener A1", "100,00", "103,50"),
                    PriceIncreaseMailContract("Plac 12", "200,00", "207,00"),
                ),
            ),
        )

        assertEquals("Witam Panie Patryku,", preview.greeting)
        assertEquals("wilczynski87@gmail.com", preview.recipient)
        assertTrue(preview.html.contains("Witam Panie Patryku,"))
        assertTrue(preview.html.contains("1 stycznia"))
        assertTrue(preview.html.contains("2026"))
        assertTrue(preview.html.contains("3,5"))
        assertTrue(preview.html.contains("https://stat.gov.pl/inflacja"))
        assertTrue(preview.html.contains("Kontener A1"))
        assertTrue(preview.html.contains("100,00"))
        assertTrue(preview.html.contains("103,50"))
        assertTrue(preview.html.contains("Plac 12"))
        assertTrue(preview.html.contains("200,00"))
        assertTrue(preview.html.contains("207,00"))
        assertTrue(preview.html.contains("stawka netto"))
    }

    @Test
    fun `prod preview sends to the client email`() {
        val composer = PriceIncreaseMailComposer(config(EnvEnum.PROD))
        val preview = composer.preview(sampleRequest(year = 2026, clientEmail = "klient@example.com"))

        assertEquals("klient@example.com", preview.recipient)
        assertTrue(preview.recipient != PriceIncreaseMailComposer.DEV_RECIPIENT)
    }

    @Test
    fun `preview uses the requested year instead of a hardcoded 2026`() {
        val composer = PriceIncreaseMailComposer(devConfig())
        val currentYear = java.time.Year.now().value
        val preview = composer.preview(sampleRequest(year = currentYear))
        val nextYearPreview = composer.preview(sampleRequest(year = currentYear + 1))

        assertTrue(preview.subject.contains(currentYear.toString()))
        assertTrue(preview.html.contains(currentYear.toString()))
        assertTrue(preview.html.contains("1 stycznia"))
        assertTrue(nextYearPreview.subject.contains((currentYear + 1).toString()))
        assertTrue(nextYearPreview.html.contains((currentYear + 1).toString()))
        if (currentYear != 2026) {
            assertTrue(!preview.subject.contains("2026"))
        }
    }

    private fun sampleRequest(
        year: Int,
        clientEmail: String = "klient@example.com",
    ) = PriceIncreaseMailRequest(
        clientEmail = clientEmail,
        firstName = "Patryk",
        pesel = "90010112315",
        percent = "3,5",
        inflationUrl = "https://stat.gov.pl/inflacja",
        year = year,
        contracts = listOf(
            PriceIncreaseMailContract("Kontener A1", "100,00", "103,50"),
        ),
    )

    private fun devConfig() = config(EnvEnum.DEV)

    private fun config(env: EnvEnum) = ConfigApp(
        env = env,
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
