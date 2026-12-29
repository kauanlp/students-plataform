package com.englishplatform.domain.curriculum

import java.util.UUID

interface LessonAssignmentRepository {
    fun save(assignment: LessonAssignment): LessonAssignment
    fun findById(id: UUID): LessonAssignment?
    fun findByStudentId(studentId: UUID): List<LessonAssignment>
}
