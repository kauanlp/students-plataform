package com.englishplatform.adapters.web.curriculum

import com.englishplatform.domain.curriculum.LessonAssignment

object CurriculumWebMapper {
    fun toResponse(assignment: LessonAssignment): AssignmentResponse = AssignmentResponse(
        id = assignment.id,
        studentId = assignment.studentId,
        lessonSessionId = assignment.lessonSessionId,
        materialId = assignment.materialId,
        title = assignment.title,
        instructions = assignment.instructions,
        dueAt = assignment.dueAt,
        status = assignment.status,
        submissionNotes = assignment.submissionNotes,
        teacherFeedback = assignment.teacherFeedback,
        submittedAt = assignment.submittedAt,
        reviewedAt = assignment.reviewedAt,
    )
}
