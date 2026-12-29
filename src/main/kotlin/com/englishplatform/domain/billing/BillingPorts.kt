package com.englishplatform.domain.billing

import java.time.LocalDate
import java.util.UUID

interface InvoiceRepository {
    fun save(invoice: Invoice): Invoice
    fun findById(id: UUID): Invoice?
    fun findByStudentId(studentId: UUID): List<Invoice>
    fun findByDueDateBetween(from: LocalDate, to: LocalDate): List<Invoice>
}

interface CreditLedgerRepository {
    fun save(entry: CreditLedgerEntry): CreditLedgerEntry
    fun findByContractId(contractId: UUID): List<CreditLedgerEntry>
    fun findByStudentId(studentId: UUID): List<CreditLedgerEntry>
}

interface IdempotencyRepository {
    fun findByKey(idempotencyKey: String): IdempotencyRecord?
    fun tryAcquire(record: IdempotencyRecord): Boolean
}
