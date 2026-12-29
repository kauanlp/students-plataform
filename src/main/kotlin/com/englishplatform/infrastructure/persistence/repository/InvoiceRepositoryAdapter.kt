package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.infrastructure.persistence.mapper.BillingPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.time.LocalDate
import java.util.UUID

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
