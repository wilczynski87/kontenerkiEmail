package service

import com.kontenery.model.EnvEnum
import com.kontenery.service.resolveSettlementRecipient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SettlementRecipientTest {

    @Test
    fun `dev redirects settlement mail away from the client address`() {
        assertEquals(
            "wilczynski87@gmail.com",
            resolveSettlementRecipient(EnvEnum.DEV, "klient@example.com"),
        )
    }

    @Test
    fun `prod uses the client address`() {
        assertEquals(
            "klient@example.com",
            resolveSettlementRecipient(EnvEnum.PROD, " klient@example.com "),
        )
        assertFailsWith<IllegalStateException> {
            resolveSettlementRecipient(EnvEnum.PROD, " ")
        }
    }
}
