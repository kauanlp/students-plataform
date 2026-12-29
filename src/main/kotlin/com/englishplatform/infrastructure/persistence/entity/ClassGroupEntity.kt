package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LessonChannel
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "class_groups")
class ClassGroupEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "name", nullable = false, length = 160)
    var name: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 32)
    var channel: LessonChannel = LessonChannel.MEET,

    @Column(name = "max_students", nullable = false)
    var maxStudents: Int = 4,

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "class_group_members",
        joinColumns = [JoinColumn(name = "group_id")],
    )
    @Column(name = "student_id", nullable = false)
    var memberStudentIds: MutableSet<UUID> = mutableSetOf(),

    @Column(name = "active", nullable = false)
    var active: Boolean = true,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
