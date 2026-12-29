package com.englishplatform.infrastructure.persistence.mapper

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.IdempotencyRecord
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.shared.Money
import com.englishplatform.infrastructure.persistence.entity.CreditLedgerEntryEntity
import com.englishplatform.infrastructure.persistence.entity.IdempotencyRecordEntity
import com.englishplatform.infrastructure.persistence.entity.InvoiceEntity

object BillingPersistenceMapper {
    fun toDomain(entity: InvoiceEntity): Invoice = Invoice(
        id = entity.id,
        studentId = entity.studentId,
        contractId = entity.contractId,
        description = entity.description,
        amount = Money(entity.amountMinorUnits, entity.currency),
        dueDate = entity.dueDate,
        status = entity.status,
        paymentProofUrl = entity.paymentProofUrl,
        notes = entity.notes,
        paidAt = entity.paidAt,
        idempotencyKey = entity.idempotencyKey,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
    )

    fun toEntity(domain: Invoice): InvoiceEntity = InvoiceEntity(
        id = domain.id,
        studentId = domain.studentId,
        contractId = domain.contractId,
        description = domain.description,
        amountMinorUnits = domain.amount.amountMinorUnits,
        currency = domain.amount.currency,
        dueDate = domain.dueDate,
        status = domain.status,
        paymentProofUrl = domain.paymentProofUrl,
        notes = domain.notes,
        paidAt = domain.paidAt,
        idempotencyKey = domain.idempotencyKey,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
    )

    fun toDomain(entity: CreditLedgerEntryEntity): CreditLedgerEntry = CreditLedgerEntry(
        id = entity.id,
        contractId = entity.contractId,
        studentId = entity.studentId,
        delta = entity.delta,
        balanceAfter = entity.balanceAfter,
        reason = entity.reason,
        referenceId = entity.referenceId,
        actor = entity.actor,
        createdAt = entity.createdAt,
    )

    fun toEntity(domain: CreditLedgerEntry): CreditLedgerEntryEntity = CreditLedgerEntryEntity(
        id = domain.id,
        contractId = domain.contractId,
        studentId = domain.studentId,
        delta = domain.delta,
        balanceAfter = domain.balanceAfter,
        reason = domain.reason,
        referenceId = domain.referenceId,
        actor = domain.actor,
        createdAt = domain.createdAt,
    )

    fun toDomain(entity: IdempotencyRecordEntity): IdempotencyRecord = IdempotencyRecord(
        idempotencyKey = entity.idempotencyKey,
        operationType = entity.operationType,
        resourceId = entity.resourceId,
        createdAt = entity.createdAt,
    )
}
