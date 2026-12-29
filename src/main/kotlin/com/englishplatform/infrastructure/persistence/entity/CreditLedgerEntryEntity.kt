package com.englishplatform.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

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
