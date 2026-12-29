package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import java.time.Instant
import java.util.UUID

class QueryLessonsUseCase(
    private val lessonRepository: LessonRepository,
) {
    fun byStudent(studentId: UUID): List<LessonSession> = lessonRepository.findByStudentId(studentId)
    fun agenda(from: Instant, to: Instant): List<LessonSession> = lessonRepository.findBetween(from, to)
}
