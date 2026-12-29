package com.englishplatform.domain.audit

import java.time.Instant
import java.util.UUID

enum class AuditAction {
    OUT_OF_POLICY_RESCHEDULE,
    OUT_OF_POLICY_CANCEL,
    INVOICE_REFUND,
    CREDIT_BALANCE_ADJUSTMENT,
    PAYMENT_CONFIRMED,
    WEBHOOK_DUPLICATE_IGNORED,
}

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

interface AuditLogRepository {
    fun save(entry: AuditLogEntry): AuditLogEntry
    fun findRecent(action: AuditAction? = null, limit: Int = 50): List<AuditLogEntry>
    fun findByEntityId(entityId: String): List<AuditLogEntry>
}
