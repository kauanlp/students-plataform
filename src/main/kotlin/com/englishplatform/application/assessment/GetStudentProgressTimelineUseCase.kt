package com.englishplatform.application.assessment

import com.englishplatform.domain.assessment.SkillAssessmentRepository
import com.englishplatform.domain.assessment.StudentProgressTimeline
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

class GetStudentProgressTimelineUseCase(
    private val studentRepository: StudentRepository,
    private val assessmentRepository: SkillAssessmentRepository,
) {
    fun execute(studentId: UUID): DomainResult<StudentProgressTimeline> {
        val student = studentRepository.findById(studentId)
            ?: return DomainError.NotFound("Student", studentId.toString()).asFailure()
        val entries = assessmentRepository.findByStudentId(studentId)
        return StudentProgressTimeline.build(
            studentId = student.id,
            currentCefrLevel = student.cefrLevel,
            assessments = entries,
        ).asSuccess()
    }
}
