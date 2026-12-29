package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "students")
class StudentEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "full_name", nullable = false, length = 160)
    var fullName: String = "",

    @Column(name = "email", nullable = false, unique = true, length = 255)
    var email: String = "",

    @Column(name = "phone", length = 40)
    var phone: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Enumerated(EnumType.STRING)
    @Column(name = "learning_goal", nullable = false, length = 32)
    var learningGoal: LearningGoal = LearningGoal.CONVERSATION,

    @Column(name = "timezone", nullable = false, length = 64)
    var timezone: String = "UTC",

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_channel", nullable = false, length = 32)
    var preferredChannel: LessonChannel = LessonChannel.MEET,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: StudentStatus = StudentStatus.ACTIVE,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,
)
