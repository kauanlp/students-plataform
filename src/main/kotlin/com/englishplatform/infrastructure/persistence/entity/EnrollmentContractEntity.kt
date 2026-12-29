package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.ContractType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "enrollment_contracts")
class EnrollmentContractEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_type", nullable = false, length = 32)
    var contractType: ContractType = ContractType.CREDIT_PACKAGE,

    @Column(name = "total_credits", nullable = false)
    var totalCredits: Int = 0,

    @Column(name = "remaining_credits", nullable = false)
    var remainingCredits: Int = 0,

    @Column(name = "price_minor_units", nullable = false)
    var priceMinorUnits: Long = 0L,

    @Column(name = "currency", nullable = false, length = 3)
    var currency: String = "BRL",

    @Column(name = "billing_day_of_month")
    var billingDayOfMonth: Int? = null,

    @Column(name = "valid_from", nullable = false)
    var validFrom: Instant = Instant.EPOCH,

    @Column(name = "valid_until")
    var validUntil: Instant? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: ContractStatus = ContractStatus.ACTIVE,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0L,
)
