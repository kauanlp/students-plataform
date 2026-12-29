package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.audit.AuditAction
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "audit_logs")
class AuditLogEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 64)
    var action: AuditAction = AuditAction.PAYMENT_CONFIRMED,

    @Column(name = "entity_type", nullable = false, length = 64)
    var entityType: String = "",

    @Column(name = "entity_id", nullable = false, length = 128)
    var entityId: String = "",

    @Column(name = "actor", nullable = false, length = 120)
    var actor: String = "system",

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    var reason: String = "",

    @Column(name = "metadata_json", nullable = false, columnDefinition = "TEXT")
    var metadataJson: String = "{}",

    @Column(name = "occurred_at", nullable = false)
    var occurredAt: Instant = Instant.EPOCH,
)
