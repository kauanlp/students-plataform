package com.englishplatform.application.assessment

import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillAssessmentRepository
import com.englishplatform.domain.assessment.SkillScore
import com.englishplatform.domain.assessment.StudentProgressTimeline
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.StudentRepository
import java.math.BigDecimal
import java.util.UUID

class RecordSkillAssessmentUseCase(
    private val studentRepository: StudentRepository,
    private val assessmentRepository: SkillAssessmentRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(
        studentId: UUID,
        lessonSessionId: UUID?,
        skill: LanguageSkill,
        rawScore: BigDecimal,
        targetCefrLevel: CefrLevel?,
        rubricNotes: String,
    ): DomainResult<SkillAssessment> =
        SkillScore.of(rawScore).flatMap { validatedScore ->
            transactionRunner.inTransaction {
                val student = studentRepository.findById(studentId)
                    ?: return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
                val assessment = SkillAssessment(
                    id = UUID.randomUUID(),
                    studentId = studentId,
                    lessonSessionId = lessonSessionId,
                    skill = skill,
                    score = validatedScore,
                    targetCefrLevel = targetCefrLevel ?: student.cefrLevel,
                    rubricNotes = rubricNotes.trim(),
                    assessedAt = clock.now(),
                )
                assessmentRepository.save(assessment).asSuccess()
            }
        }
}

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
