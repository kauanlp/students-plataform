package com.englishplatform.domain.billing

import com.englishplatform.FixedClock
import com.englishplatform.NoopTransactionRunner
import com.englishplatform.RecordingEventPublisher
import com.englishplatform.TestFixtures
import com.englishplatform.application.billing.AdjustCreditBalanceUseCase
import com.englishplatform.application.billing.PaymentWebhookCommand
import com.englishplatform.application.billing.SettleInvoiceUseCase
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DuplicateWebhookDetectedEvent
import com.englishplatform.domain.shared.InvoicePaidEvent
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.ContractType
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class BillingAndIdempotencyTest {

    private val clock = FixedClock()

    @Test
    fun `payment webhook settles invoice once and safely ignores duplicate idempotency key`() {
        val invoiceId = UUID.randomUUID()
        val studentId = UUID.randomUUID()
        val pendingInvoice = Invoice(
            id = invoiceId,
            studentId = studentId,
            contractId = null,
            description = "June tuition",
            amount = Money.fromMajorUnits(BigDecimal("500.00")),
            dueDate = LocalDate.of(2026, 6, 10),
            status = InvoiceStatus.PENDING,
            paymentProofUrl = null,
            notes = null,
            paidAt = null,
            idempotencyKey = null,
            createdAt = clock.now(),
            updatedAt = clock.now(),
        )

        val storedInvoices = mutableMapOf(invoiceId to pendingInvoice)
        val storedKeys = mutableMapOf<String, IdempotencyRecord>()

        val invoiceRepo = mockk<InvoiceRepository>()
        every { invoiceRepo.findById(invoiceId) } answers { storedInvoices[invoiceId] }
        every { invoiceRepo.save(any()) } answers {
            val inv = firstArg<Invoice>()
            storedInvoices[inv.id] = inv
            inv
        }

        val idempotencyRepo = mockk<IdempotencyRepository>()
        every { idempotencyRepo.findByKey(any()) } answers { storedKeys[firstArg()] }
        every { idempotencyRepo.tryAcquire(any()) } answers {
            val rec = firstArg<IdempotencyRecord>()
            if (storedKeys.containsKey(rec.idempotencyKey)) false
            else {
                storedKeys[rec.idempotencyKey] = rec
                true
            }
        }

        val publisher = RecordingEventPublisher()
        val useCase = SettleInvoiceUseCase(invoiceRepo, idempotencyRepo, clock, NoopTransactionRunner, publisher)

        val command = PaymentWebhookCommand(
            idempotencyKey = "evt_stripe_12345",
            provider = "stripe",
            invoiceId = invoiceId,
            paymentProofUrl = "https://pay.example.com/receipt/12345",
        )

        val first = useCase.processWebhook(command).getOrNull()!!
        assertFalse(first.duplicateIgnored)
        assertEquals(InvoiceStatus.PAID, first.invoice.status)
        assertEquals(1, publisher.events.filterIsInstance<InvoicePaidEvent>().size)

        val duplicate = useCase.processWebhook(command).getOrNull()!!
        assertTrue(duplicate.duplicateIgnored)
        assertEquals(InvoiceStatus.PAID, duplicate.invoice.status)
        assertEquals(1, publisher.events.filterIsInstance<InvoicePaidEvent>().size)
        assertEquals(1, publisher.events.filterIsInstance<DuplicateWebhookDetectedEvent>().size)
        verify(exactly = 1) { invoiceRepo.save(any()) }
    }

    @Test
    fun `invoice state machine allows refund only from PAID and rejects paying waived invoice`() {
        val now = clock.now()
        val invoice = Invoice(
            id = UUID.randomUUID(),
            studentId = UUID.randomUUID(),
            contractId = null,
            description = "Package",
            amount = Money.fromMajorUnits(BigDecimal("800.00")),
            dueDate = LocalDate.of(2026, 6, 15),
            status = InvoiceStatus.PENDING,
            paymentProofUrl = null,
            notes = null,
            paidAt = null,
            idempotencyKey = null,
            createdAt = now,
            updatedAt = now,
        )

        assertInstanceOf(DomainError.InvalidStateTransition::class.java, invoice.refund("Not paid yet", now).errorOrNull())

        val waived = invoice.waive("Scholarship", now).getOrNull()!!
        assertInstanceOf(
            DomainError.InvalidStateTransition::class.java,
            waived.markPaid(null, null, null, now).errorOrNull(),
        )

        val paid = invoice.markPaid(null, "PIX", "key-1", now).getOrNull()!!
        val refunded = paid.refund("Duplicate bank transfer", now).getOrNull()!!
        assertEquals(InvoiceStatus.REFUNDED, refunded.status)
    }

    @Test
    fun `monthly revenue report computes paid, pending, overdue, waived, and delinquency rate`() {
        val now = clock.now()
        val ym = YearMonth.of(2026, 6)
        val today = LocalDate.of(2026, 6, 20)
        fun inv(amount: String, dueDay: Int, status: InvoiceStatus) = Invoice(
            id = UUID.randomUUID(),
            studentId = UUID.randomUUID(),
            contractId = null,
            description = "Tuition",
            amount = Money.fromMajorUnits(BigDecimal(amount), "BRL"),
            dueDate = ym.atDay(dueDay),
            status = status,
            paymentProofUrl = null,
            notes = null,
            paidAt = if (status == InvoiceStatus.PAID) now else null,
            idempotencyKey = null,
            createdAt = now,
            updatedAt = now,
        )

        val summary = MonthlyRevenueSummary.aggregate(
            yearMonth = ym,
            currency = "BRL",
            invoices = listOf(
                inv("600.00", 5, InvoiceStatus.PAID),
                inv("200.00", 10, InvoiceStatus.PENDING), // past due on June 20 -> counted as OVERDUE!
                inv("200.00", 25, InvoiceStatus.PENDING), // still pending
                inv("150.00", 15, InvoiceStatus.WAIVED),
            ),
            today = today,
        )

        assertEquals(BigDecimal("1000.00"), summary.totalBilled.toMajorUnits())
        assertEquals(BigDecimal("600.00"), summary.totalPaid.toMajorUnits())
        assertEquals(BigDecimal("200.00"), summary.totalOverdue.toMajorUnits())
        assertEquals(BigDecimal("200.00"), summary.totalPending.toMajorUnits())
        assertEquals(BigDecimal("150.00"), summary.totalWaived.toMajorUnits())
        assertEquals(1, summary.overdueCount)
        assertEquals(BigDecimal("20.00"), summary.delinquencyRatePercent)
    }

    @Test
    fun `adjust credit balance rejects debit exceeding remaining balance`() {
        val contract = TestFixtures.creditContract(studentId = UUID.randomUUID(), totalCredits = 4, remainingCredits = 2)
        val contractRepo = mockk<ContractRepository>()
        every { contractRepo.findById(contract.id) } returns contract

        val useCase = AdjustCreditBalanceUseCase(contractRepo, clock, NoopTransactionRunner, RecordingEventPublisher())
        val result = useCase.execute(contract.id, delta = -5, reason = "Correction", actor = "teacher")

        assertInstanceOf(DomainError.InsufficientCredits::class.java, result.errorOrNull())
        verify(exactly = 0) { contractRepo.save(any()) }
    }

    @Test
    fun `invoice factory selects strategy by contract type and rejects makeup credits`() {
        val factory = InvoiceFactory(listOf(MonthlyFixedBillingStrategy(), CreditPackageBillingStrategy()))
        val studentId = UUID.randomUUID()
        val makeup = TestFixtures.creditContract(studentId = studentId, type = ContractType.MAKEUP_CREDIT)

        val rejected = factory.createForContract(makeup, YearMonth.of(2026, 6), null, null, clock.now())
        assertInstanceOf(DomainError.RuleViolation::class.java, rejected.errorOrNull())

        val pkg = TestFixtures.creditContract(studentId = studentId, type = ContractType.CREDIT_PACKAGE)
        val generated = factory.createForContract(pkg, YearMonth.of(2026, 6), null, null, clock.now()).getOrNull()!!
        assertEquals(pkg.price, generated.amount)
        assertEquals(InvoiceStatus.PENDING, generated.status)
    }
}
