package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.billing.IdempotencyRecord
import com.englishplatform.domain.billing.IdempotencyRepository
import com.englishplatform.infrastructure.persistence.mapper.BillingPersistenceMapper
import jakarta.enterprise.context.ApplicationScoped
import java.sql.Timestamp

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
