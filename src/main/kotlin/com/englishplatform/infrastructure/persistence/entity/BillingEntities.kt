package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.billing.InvoiceStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "invoices")
class InvoiceEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "contract_id")
    var contractId: UUID? = null,

    @Column(name = "description", nullable = false, length = 255)
    var description: String = "",

    @Column(name = "amount_minor_units", nullable = false)
    var amountMinorUnits: Long = 0L,

    @Column(name = "currency", nullable = false, length = 3)
    var currency: String = "BRL",

    @Column(name = "due_date", nullable = false)
    var dueDate: LocalDate = LocalDate.EPOCH,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: InvoiceStatus = InvoiceStatus.PENDING,

    @Column(name = "payment_proof_url", length = 512)
    var paymentProofUrl: String? = null,

    @Column(name = "notes", columnDefinition = "TEXT")
    var notes: String? = null,

    @Column(name = "paid_at")
    var paidAt: Instant? = null,

    @Column(name = "idempotency_key", unique = true, length = 128)
    var idempotencyKey: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "credit_ledger_entries")
class CreditLedgerEntryEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "contract_id", nullable = false)
    var contractId: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "delta", nullable = false)
    var delta: Int = 0,

    @Column(name = "balance_after", nullable = false)
    var balanceAfter: Int = 0,

    @Column(name = "reason", nullable = false, length = 255)
    var reason: String = "",

    @Column(name = "reference_id", length = 128)
    var referenceId: String? = null,

    @Column(name = "actor", nullable = false, length = 120)
    var actor: String = "teacher",

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "idempotency_records")
class IdempotencyRecordEntity(
    @Id
    @Column(name = "idempotency_key", nullable = false, length = 128)
    var idempotencyKey: String = "",

    @Column(name = "operation_type", nullable = false, length = 64)
    var operationType: String = "",

    @Column(name = "resource_id", nullable = false)
    var resourceId: UUID = UUID.randomUUID(),

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
