package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.domain.billing.IdempotencyRecord
import com.englishplatform.domain.billing.IdempotencyRepository
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.infrastructure.persistence.entity.CreditLedgerEntryEntity
import com.englishplatform.infrastructure.persistence.entity.IdempotencyRecordEntity
import com.englishplatform.infrastructure.persistence.entity.InvoiceEntity
import com.englishplatform.infrastructure.persistence.mapper.BillingPersistenceMapper
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.sql.Timestamp
import java.time.LocalDate
import java.util.UUID

@ApplicationScoped
class InvoicePanacheDao : PanacheRepositoryBase<InvoiceEntity, UUID>

@ApplicationScoped
class CreditLedgerPanacheDao : PanacheRepositoryBase<CreditLedgerEntryEntity, UUID>

@ApplicationScoped
class IdempotencyPanacheDao : PanacheRepositoryBase<IdempotencyRecordEntity, String>

@ApplicationScoped
class InvoiceRepositoryAdapter(
    private val dao: InvoicePanacheDao,
) : InvoiceRepository {
    override fun save(invoice: Invoice): Invoice {
        val merged = dao.getEntityManager().merge(BillingPersistenceMapper.toEntity(invoice))
        dao.flush()
        return BillingPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): Invoice? =
        dao.findById(id)?.let(BillingPersistenceMapper::toDomain)

    override fun findByStudentId(studentId: UUID): List<Invoice> =
        dao.list("studentId = ?1", Sort.descending("dueDate"), studentId)
            .map(BillingPersistenceMapper::toDomain)

    override fun findByDueDateBetween(from: LocalDate, to: LocalDate): List<Invoice> =
        dao.list("dueDate >= ?1 and dueDate <= ?2", Sort.ascending("dueDate"), from, to)
            .map(BillingPersistenceMapper::toDomain)
}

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

@ApplicationScoped
class IdempotencyRepositoryAdapter(
    private val dao: IdempotencyPanacheDao,
) : IdempotencyRepository {
    override fun findByKey(idempotencyKey: String): IdempotencyRecord? =
        dao.findById(idempotencyKey)?.let(BillingPersistenceMapper::toDomain)

    override fun tryAcquire(record: IdempotencyRecord): Boolean {
        val insertedRows = dao.getEntityManager()
            .createNativeQuery(
                """
                INSERT INTO idempotency_records (idempotency_key, operation_type, resource_id, created_at)
                VALUES (?1, ?2, ?3, ?4)
                ON CONFLICT (idempotency_key) DO NOTHING
                """.trimIndent(),
            )
            .setParameter(1, record.idempotencyKey)
            .setParameter(2, record.operationType)
            .setParameter(3, record.resourceId)
            .setParameter(4, Timestamp.from(record.createdAt))
            .executeUpdate()
        return insertedRows == 1
    }
}
