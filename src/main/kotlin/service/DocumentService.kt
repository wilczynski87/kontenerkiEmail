package com.kontenery.service

import com.kontenery.data.invoice.Invoice
import com.kontenery.data.utils.InvoiceType
import com.kontenery.model.Path

class DocumentService {

    fun renderMail(invoice: Invoice): String {
        val props = mapInvoiceToVariablesMapForMailTemplate(invoice)
        return renderTemplateToHtml(TemplateEngine.engine, props, mailTemplatePath(invoice))
    }

    fun mailTemplatePath(invoice: Invoice): String =
        if (invoice.type == InvoiceType.UTILITIES.name) Path.UTILITIES_MAIL.path
        else Path.PERIODIC_MAIL.path

    fun renderSettlementMail(mail: SettlementMail): String {
        return renderTemplateToHtml(
            TemplateEngine.engine,
            settlementTemplateVariables(mail),
            Path.SETTLEMENT_MAIL.path,
        )
    }

    fun renderPdf(invoice: Invoice): ByteArray {
        val props = mapInvoiceToVariablesMapForInvoiceTemplate(invoice)
        val html = renderTemplateToHtml(TemplateEngine.engine, props, Path.PERIODIC_INVOICE_PDF.path)
        return htmlToPdfByteArray(html)
    }
}