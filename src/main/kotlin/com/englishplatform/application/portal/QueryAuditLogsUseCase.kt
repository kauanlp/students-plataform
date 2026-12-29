package com.englishplatform.application.portal

import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import com.englishplatform.domain.audit.AuditLogRepository

class QueryAuditLogsUseCase(
    private val auditLogRepository: AuditLogRepository,
) {
    fun recent(action: AuditAction?, limit: Int): List<AuditLogEntry> =
        auditLogRepository.findRecent(action, limit)

    fun byEntity(entityId: String): List<AuditLogEntry> =
        auditLogRepository.findByEntityId(entityId)
}
