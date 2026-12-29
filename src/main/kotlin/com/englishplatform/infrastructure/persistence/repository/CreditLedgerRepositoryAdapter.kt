package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.infrastructure.persistence.mapper.BillingPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class CreditLedgerRepositoryAdapter(
    private val dao: CreditLedgerPanacheDao,
) : CreditLedgerRepository {
    override fun save(entry: CreditLedgerEntry): CreditLedgerEntry {
        val entity = BillingPersistenceMapper.toEntity(entry)
        dao.persistAndFlush(entity)
        return BillingPersistenceMapper.toDomain(entity)
    }

    override fun findByContractId(contractId: UUID): List<CreditLedgerEntry> =
        dao.list("contractId = ?1", Sort.descending("createdAt"), contractId)
            .map(BillingPersistenceMapper::toDomain)

    override fun findByStudentId(studentId: UUID): List<CreditLedgerEntry> =
        dao.list("studentId = ?1", Sort.descending("createdAt"), studentId)
            .map(BillingPersistenceMapper::toDomain)
}
