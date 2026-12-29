package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.AttendanceRecordedEvent
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap

class RecordAttendanceUseCase(
    private val lessonRepository: LessonRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: RecordAttendanceCommand): DomainResult<LessonSession> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val lesson = lessonRepository.findById(command.lessonId)
                ?: return@inTransaction DomainError.NotFound("LessonSession", command.lessonId.toString()).asFailure()
            lesson.recordAttendance(command.attendanceStatus, command.postLessonSummary, now).flatMap { updated ->
                val saved = lessonRepository.save(updated)
                eventPublisher.publish(
                    AttendanceRecordedEvent(
                        lessonId = saved.id,
                        studentId = saved.studentId,
                        attendanceStatus = saved.attendanceStatus.name,
                        summary = saved.postLessonSummary,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
}
