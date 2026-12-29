package com.englishplatform.domain.billing

import java.util.UUID

interface CreditLedgerRepository {
    fun save(entry: CreditLedgerEntry): CreditLedgerEntry
    fun findByContractId(contractId: UUID): List<CreditLedgerEntry>
    fun findByStudentId(studentId: UUID): List<CreditLedgerEntry>
}
