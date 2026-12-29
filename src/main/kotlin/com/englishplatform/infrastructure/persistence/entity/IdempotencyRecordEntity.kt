package com.englishplatform.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "idempotency_records")
class IdempotencyRecordEntity(
    @Id
    @Column(name = "idempotency_key", nullable = false, length = 128)
    var idempotencyKey: String = "",

    @Column(name = "operation_type", nullable = false, length = 64)
    var operationType: String = "",

    @Column(name = "resource_id", nullable = false)
    var resourceId: UUID = UUID.randomUUID(),

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
