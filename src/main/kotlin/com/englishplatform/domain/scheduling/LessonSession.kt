package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.LessonChannel
import java.time.Instant
import java.util.UUID

data class LessonSession(
    val id: UUID,
    val studentId: UUID,
    val classGroupId: UUID?,
    val contractId: UUID?,
    val interval: TimeInterval,
    val channel: LessonChannel,
    val meetingUrl: String?,
    val status: LessonStatus,
    val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String?,
    val recurrenceSeriesId: UUID?,
    val creditConsumed: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun recordAttendance(
        attendance: AttendanceStatus,
        summary: String?,
        now: Instant,
    ): DomainResult<LessonSession> {
        if (attendance == AttendanceStatus.PENDING) {
            return DomainError.ValidationError("attendanceStatus", "Attendance cannot be recorded as PENDING").asFailure()
        }
        val targetStatus = when (attendance) {
            AttendanceStatus.PRESENT, AttendanceStatus.MAKEUP -> LessonStatus.COMPLETED
            AttendanceStatus.ABSENT -> LessonStatus.NO_SHOW
            AttendanceStatus.PENDING -> LessonStatus.SCHEDULED
        }
        if (!status.canTransitionTo(targetStatus)) {
            return DomainError.InvalidStateTransition(
                entity = "LessonSession",
                fromState = status.name,
                toState = targetStatus.name,
            ).asFailure()
        }
        return copy(
            status = targetStatus,
            attendanceStatus = attendance,
            postLessonSummary = summary?.trim()?.takeIf { it.isNotEmpty() },
            updatedAt = now,
        ).asSuccess()
    }

    fun markCancelled(targetStatus: LessonStatus, now: Instant): DomainResult<LessonSession> {
        if (targetStatus != LessonStatus.CANCELLED_ON_TIME && targetStatus != LessonStatus.CANCELLED_LATE) {
            return DomainError.ValidationError("status", "Cancellation target must be a cancelled status").asFailure()
        }
        if (!status.canTransitionTo(targetStatus)) {
            return DomainError.InvalidStateTransition(
                entity = "LessonSession",
                fromState = status.name,
                toState = targetStatus.name,
            ).asFailure()
        }
        return copy(status = targetStatus, updatedAt = now).asSuccess()
    }

    fun markRescheduled(now: Instant): DomainResult<LessonSession> {
        if (!status.canTransitionTo(LessonStatus.RESCHEDULED)) {
            return DomainError.InvalidStateTransition(
                entity = "LessonSession",
                fromState = status.name,
                toState = LessonStatus.RESCHEDULED.name,
            ).asFailure()
        }
        return copy(status = LessonStatus.RESCHEDULED, updatedAt = now).asSuccess()
    }
}
