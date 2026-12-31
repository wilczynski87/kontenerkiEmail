package service

import com.kontenery.service.ClientGreeting
import kotlin.test.Test
import kotlin.test.assertEquals

class ClientGreetingTest {

    @Test
    fun `male first name uses panie and vocative`() {
        assertEquals(
            "Witam Panie Patryku,",
            ClientGreeting.greeting("Patryk", "90010112315", null, null),
        )
    }

    @Test
    fun `female pesel uses pani and vocative`() {
        assertEquals(
            "Witam Pani Anno,",
            ClientGreeting.greeting("Anna", "90010112324", null, null),
        )
    }

    @Test
    fun `stored panie salutation wins`() {
        assertEquals(
            "Witam Panie Marcinie,",
            ClientGreeting.greeting("Marcin", null, "Panie Marcinie", "Firma"),
        )
    }

    @Test
    fun `company only uses company name`() {
        assertEquals(
            "Witam, Magazynki Sp. z o.o.,",
            ClientGreeting.greeting(null, null, null, "Magazynki Sp. z o.o."),
        )
    }

    @Test
    fun `missing name and company falls back`() {
        assertEquals(
            "Drogi Kliencie,",
            ClientGreeting.greeting(null, null, "Drogi Kliencie", null),
        )
    }

    @Test
    fun `kuba is male despite ending with a`() {
        assertEquals("Witam Panie Kubo,", ClientGreeting.greeting("Kuba", null, null, null))
    }
}
