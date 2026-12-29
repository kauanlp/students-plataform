package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.TimeInterval
import java.time.Instant
import java.util.UUID

interface LessonRepository {
    fun save(lesson: LessonSession): LessonSession
    fun saveAll(lessons: List<LessonSession>): List<LessonSession>
    fun findById(id: UUID): LessonSession?
    fun findByStudentId(studentId: UUID): List<LessonSession>
    fun findUpcomingByStudentId(studentId: UUID, from: Instant): List<LessonSession>
    fun findConflictingActiveLessons(interval: TimeInterval, excludeLessonId: UUID? = null): List<LessonSession>
    fun findBetween(from: Instant, to: Instant): List<LessonSession>
}
