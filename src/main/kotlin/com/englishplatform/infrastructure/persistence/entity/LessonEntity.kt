package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.scheduling.AttendanceStatus
import com.englishplatform.domain.scheduling.LessonStatus
import com.englishplatform.domain.student.LessonChannel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "lesson_sessions")
class LessonSessionEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "class_group_id")
    var classGroupId: UUID? = null,

    @Column(name = "contract_id")
    var contractId: UUID? = null,

    @Column(name = "scheduled_start", nullable = false)
    var scheduledStart: Instant = Instant.EPOCH,

    @Column(name = "scheduled_end", nullable = false)
    var scheduledEnd: Instant = Instant.EPOCH,

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 32)
    var channel: LessonChannel = LessonChannel.MEET,

    @Column(name = "meeting_url", length = 512)
    var meetingUrl: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    var status: LessonStatus = LessonStatus.SCHEDULED,

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_status", nullable = false, length = 16)
    var attendanceStatus: AttendanceStatus = AttendanceStatus.PENDING,

    @Column(name = "post_lesson_summary", columnDefinition = "TEXT")
    var postLessonSummary: String? = null,

    @Column(name = "recurrence_series_id")
    var recurrenceSeriesId: UUID? = null,

    @Column(name = "credit_consumed", nullable = false)
    var creditConsumed: Boolean = false,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,
)
