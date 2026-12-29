package com.englishplatform.domain.audit

import java.time.Instant
import java.util.UUID

data class AuditLogEntry(
    val id: UUID,
    val action: AuditAction,
    val entityType: String,
    val entityId: String,
    val actor: String,
    val reason: String,
    val metadata: Map<String, String>,
    val occurredAt: Instant,
)
