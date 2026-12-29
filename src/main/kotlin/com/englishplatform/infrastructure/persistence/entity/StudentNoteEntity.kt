package com.englishplatform.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "student_notes")
class StudentNoteEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "author", nullable = false, length = 120)
    var author: String = "",

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String = "",

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
