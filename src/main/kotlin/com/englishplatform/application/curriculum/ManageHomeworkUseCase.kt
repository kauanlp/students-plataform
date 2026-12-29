package com.englishplatform.application.curriculum

import com.englishplatform.domain.curriculum.HomeworkStatus
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.StudentRepository
import java.time.Instant
import java.util.UUID

class ManageHomeworkUseCase(
    private val studentRepository: StudentRepository,
    private val materialRepository: MaterialRepository,
    private val assignmentRepository: LessonAssignmentRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun assign(
        studentId: UUID,
        lessonSessionId: UUID?,
        materialId: UUID?,
        title: String,
        instructions: String,
        dueAt: Instant?,
    ): DomainResult<LessonAssignment> {
        if (title.isBlank()) {
            return DomainError.ValidationError("title", "Assignment title cannot be blank").asFailure()
        }
        return transactionRunner.inTransaction {
            if (studentRepository.findById(studentId) == null) {
                return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
            }
            if (materialId != null && materialRepository.findById(materialId) == null) {
                return@inTransaction DomainError.NotFound("Material", materialId.toString()).asFailure()
            }
            val now = clock.now()
            val assignment = LessonAssignment(
                id = UUID.randomUUID(),
                studentId = studentId,
                lessonSessionId = lessonSessionId,
                materialId = materialId,
                title = title.trim(),
                instructions = instructions.trim(),
                dueAt = dueAt,
                status = HomeworkStatus.PENDING,
                submissionNotes = null,
                teacherFeedback = null,
                submittedAt = null,
                reviewedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            assignmentRepository.save(assignment).asSuccess()
        }
    }

    fun submit(assignmentId: UUID, submissionNotes: String): DomainResult<LessonAssignment> =
        transactionRunner.inTransaction {
            val assignment = assignmentRepository.findById(assignmentId)
                ?: return@inTransaction DomainError.NotFound("LessonAssignment", assignmentId.toString()).asFailure()
            assignment.submit(submissionNotes, clock.now()).flatMap { updated ->
                assignmentRepository.save(updated).asSuccess()
            }
        }

    fun review(assignmentId: UUID, teacherFeedback: String): DomainResult<LessonAssignment> =
        transactionRunner.inTransaction {
            val assignment = assignmentRepository.findById(assignmentId)
                ?: return@inTransaction DomainError.NotFound("LessonAssignment", assignmentId.toString()).asFailure()
            assignment.review(teacherFeedback, clock.now()).flatMap { updated ->
                assignmentRepository.save(updated).asSuccess()
            }
        }

    fun listByStudent(studentId: UUID): List<LessonAssignment> =
        assignmentRepository.findByStudentId(studentId)
}
