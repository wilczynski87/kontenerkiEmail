package com.kontenery.service

import com.kontenery.data.invoice.Invoice
import com.kontenery.data.invoice.Subject
import com.kontenery.data.utils.InvoiceType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DocumentServiceTest {

    private val service = DocumentService()

    @Test
    fun `utilities invoice uses the media mail template`() {
        val invoice = utilitiesInvoice()

        assertEquals("mails/invoiceUtilities", service.mailTemplatePath(invoice))

        val html = service.renderMail(invoice)
        assertTrue(html.contains("Panie Marcinie"))
        assertTrue(html.contains("fakturę"))
        assertTrue(html.contains("za media"))
    }

    @Test
    fun `rent invoice keeps the periodic mail`() {
        val invoice = utilitiesInvoice().copy(type = InvoiceType.PERIODIC.name)

        assertEquals("mails/invoicePeriodic", service.mailTemplatePath(invoice))
        val html = service.renderMail(invoice)
        assertTrue(html.contains("Panie Marcinie"))
        assertTrue(!html.contains("za media"))
    }

    private fun utilitiesInvoice() = Invoice(
        invoiceNumber = "32/5/2026",
        type = InvoiceType.UTILITIES.name,
        vatAmountSum = "36.00",
        customer = Subject.Customer(
            name = "THE GREAT",
            email = "rozinski@o2.pl",
            salutation = "Panie Marcinie",
        ),
    )
}
