package com.englishplatform.adapters.web.billing

import com.englishplatform.adapters.web.common.ActorResolver
import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.adapters.web.student.StudentWebMapper
import com.englishplatform.application.billing.AdjustCreditBalanceUseCase
import com.englishplatform.application.billing.GenerateInvoiceCommand
import com.englishplatform.application.billing.GenerateInvoiceUseCase
import com.englishplatform.application.billing.GetMonthlyRevenueReportUseCase
import com.englishplatform.application.billing.ManageInvoiceLifecycleUseCase
import com.englishplatform.application.billing.PayInvoiceCommand
import com.englishplatform.application.billing.SettleInvoiceUseCase
import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.InvoiceStatus
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.time.YearMonth
import java.util.UUID

@Path("/api/v1/billing")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class BillingResource(
    private val generateInvoiceUseCase: GenerateInvoiceUseCase,
    private val settleInvoiceUseCase: SettleInvoiceUseCase,
    private val lifecycleUseCase: ManageInvoiceLifecycleUseCase,
    private val adjustCreditBalanceUseCase: AdjustCreditBalanceUseCase,
    private val revenueReportUseCase: GetMonthlyRevenueReportUseCase,
    private val config: PlatformConfig,
) {
    @GET
    @Path("/invoices")
    fun list(
        @QueryParam("month") month: String?,
        @QueryParam("status") status: InvoiceStatus?,
        @QueryParam("studentId") studentId: UUID?,
    ): Response {
        val yearMonth = if (month.isNullOrBlank()) {
            null
        } else {
            runCatching { YearMonth.parse(month) }.getOrNull()
                ?: return Response.status(Response.Status.BAD_REQUEST)
                    .entity(mapOf("code" to "VALIDATION_ERROR", "message" to "month must follow YYYY-MM"))
                    .build()
        }
        val invoices = lifecycleUseCase.listInvoices(yearMonth, status, studentId)
            .map(BillingWebMapper::toResponse)
        return Response.ok(invoices).build()
    }

    @POST
    @Path("/invoices")
    fun generate(@Valid request: GenerateInvoiceRequest): Response {
        val month = runCatching { YearMonth.parse(request.referenceMonth) }.getOrNull()
            ?: return Response.status(Response.Status.BAD_REQUEST)
                .entity(mapOf("code" to "VALIDATION_ERROR", "message" to "referenceMonth must follow YYYY-MM"))
                .build()
        return generateInvoiceUseCase.execute(
            GenerateInvoiceCommand(
                contractId = request.contractId,
                referenceMonth = month,
                customDueDate = request.customDueDate,
                customDescription = request.customDescription,
            ),
        ).toHttpResponse(Response.Status.CREATED, BillingWebMapper::toResponse)
    }

    @POST
    @Path("/invoices/{id}/pay")
    fun pay(
        @PathParam("id") id: UUID,
        request: PayInvoiceRequest?,
        @HeaderParam("Idempotency-Key") idempotencyKey: String?,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response {
        val body = request ?: PayInvoiceRequest()
        return settleInvoiceUseCase.payManually(
            PayInvoiceCommand(
                invoiceId = id,
                paymentProofUrl = body.paymentProofUrl,
                notes = body.notes,
                idempotencyKey = idempotencyKey,
                actor = ActorResolver.resolve(actorHeader),
            ),
        ).toHttpResponse(Response.Status.OK, BillingWebMapper::toResponse)
    }

    @POST
    @Path("/invoices/{id}/waive")
    fun waive(
        @PathParam("id") id: UUID,
        @Valid request: ReasonRequest,
    ): Response =
        lifecycleUseCase.waive(id, request.reason)
            .toHttpResponse(Response.Status.OK, BillingWebMapper::toResponse)

    @POST
    @Path("/invoices/{id}/refund")
    fun refund(
        @PathParam("id") id: UUID,
        @Valid request: ReasonRequest,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response =
        lifecycleUseCase.refund(id, request.reason, ActorResolver.resolve(actorHeader))
            .toHttpResponse(Response.Status.OK, BillingWebMapper::toResponse)

    @POST
    @Path("/contracts/{contractId}/credits/adjust")
    fun adjustCredits(
        @PathParam("contractId") contractId: UUID,
        @Valid request: AdjustCreditsRequest,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response =
        adjustCreditBalanceUseCase.execute(
            contractId = contractId,
            delta = request.delta,
            reason = request.reason,
            actor = ActorResolver.resolve(actorHeader),
        ).toHttpResponse(Response.Status.OK, StudentWebMapper::toResponse)

    @GET
    @Path("/reports/monthly")
    fun monthlyRevenue(
        @QueryParam("month") month: String?,
        @QueryParam("currency") currency: String?,
    ): Response {
        val yearMonth = if (month.isNullOrBlank()) {
            YearMonth.now()
        } else {
            runCatching { YearMonth.parse(month) }.getOrNull()
                ?: return Response.status(Response.Status.BAD_REQUEST)
                    .entity(mapOf("code" to "VALIDATION_ERROR", "message" to "month must follow YYYY-MM"))
                    .build()
        }
        val summary = revenueReportUseCase.revenueForMonth(
            yearMonth = yearMonth,
            currency = currency?.takeIf { it.isNotBlank() } ?: config.defaultCurrency(),
        )
        return Response.ok(BillingWebMapper.toResponse(summary)).build()
    }

    @GET
    @Path("/students/{studentId}/ledger")
    fun creditLedger(@PathParam("studentId") studentId: UUID): List<CreditLedgerEntry> =
        revenueReportUseCase.creditLedgerForStudent(studentId)
}
