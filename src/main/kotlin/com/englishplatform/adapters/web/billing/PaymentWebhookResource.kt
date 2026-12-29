package com.englishplatform.adapters.web.billing

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.billing.PaymentWebhookCommand
import com.englishplatform.application.billing.SettleInvoiceUseCase
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response

@Path("/api/v1/webhooks/payments")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class PaymentWebhookResource(
    private val settleInvoiceUseCase: SettleInvoiceUseCase,
) {
    @POST
    fun handleWebhook(@Valid request: PaymentWebhookRequest): Response =
        settleInvoiceUseCase.processWebhook(
            PaymentWebhookCommand(
                idempotencyKey = request.idempotencyKey,
                provider = request.provider,
                invoiceId = request.invoiceId,
                paymentProofUrl = request.paymentProofUrl,
                notes = request.notes,
            ),
        ).toHttpResponse(Response.Status.OK, BillingWebMapper::toResponse)
}
