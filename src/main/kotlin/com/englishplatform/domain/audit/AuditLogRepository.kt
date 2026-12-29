package com.englishplatform.domain.audit

interface AuditLogRepository {
    fun save(entry: AuditLogEntry): AuditLogEntry
    fun findRecent(action: AuditAction? = null, limit: Int = 50): List<AuditLogEntry>
    fun findByEntityId(entityId: String): List<AuditLogEntry>
}
