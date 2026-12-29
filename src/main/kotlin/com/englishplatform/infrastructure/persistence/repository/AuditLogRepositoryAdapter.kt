package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.infrastructure.persistence.entity.AuditLogEntity
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import io.quarkus.panache.common.Page
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class AuditLogPanacheDao : PanacheRepositoryBase<AuditLogEntity, UUID>

@ApplicationScoped
class AuditLogRepositoryAdapter(
    private val dao: AuditLogPanacheDao,
    private val objectMapper: ObjectMapper,
) : AuditLogRepository {

    private val mapType = object : TypeReference<Map<String, String>>() {}

    override fun save(entry: AuditLogEntry): AuditLogEntry {
        val entity = AuditLogEntity(
            id = entry.id,
            action = entry.action,
            entityType = entry.entityType,
            entityId = entry.entityId,
            actor = entry.actor,
            reason = entry.reason,
            metadataJson = objectMapper.writeValueAsString(entry.metadata),
            occurredAt = entry.occurredAt,
        )
        dao.persistAndFlush(entity)
        return toDomain(entity)
    }

    override fun findRecent(action: AuditAction?, limit: Int): List<AuditLogEntry> {
        val safeLimit = limit.coerceIn(1, 200)
        val query = if (action == null) {
            dao.findAll(Sort.descending("occurredAt"))
        } else {
            dao.find("action = ?1", Sort.descending("occurredAt"), action)
        }
        return query.page(Page.ofSize(safeLimit)).list().map(::toDomain)
    }

    override fun findByEntityId(entityId: String): List<AuditLogEntry> =
        dao.list("entityId = ?1", Sort.descending("occurredAt"), entityId).map(::toDomain)

    private fun toDomain(entity: AuditLogEntity): AuditLogEntry = AuditLogEntry(
        id = entity.id,
        action = entity.action,
        entityType = entity.entityType,
        entityId = entity.entityId,
        actor = entity.actor,
        reason = entity.reason,
        metadata = runCatching { objectMapper.readValue(entity.metadataJson, mapType) }.getOrDefault(emptyMap()),
        occurredAt = entity.occurredAt,
    )
}
