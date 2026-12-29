package com.englishplatform.application.curriculum

import com.englishplatform.domain.curriculum.HomeworkStatus
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.domain.curriculum.StudyTrackRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.StudentRepository
import java.time.Instant
import java.util.UUID

class ManageStudyTrackUseCase(
    private val studyTrackRepository: StudyTrackRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun create(
        title: String,
        cefrLevel: CefrLevel,
        description: String,
        topics: List<String>,
    ): DomainResult<StudyTrack> {
        if (title.isBlank()) {
            return DomainError.ValidationError("title", "Study track title cannot be blank").asFailure()
        }
        val cleanTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanTopics.isEmpty()) {
            return DomainError.ValidationError("topics", "Study track must include at least one topic").asFailure()
        }
        return transactionRunner.inTransaction {
            val track = StudyTrack(
                id = UUID.randomUUID(),
                title = title.trim(),
                cefrLevel = cefrLevel,
                description = description.trim(),
                topics = cleanTopics,
                createdAt = clock.now(),
            )
            studyTrackRepository.save(track).asSuccess()
        }
    }

    fun list(cefrLevel: CefrLevel?): List<StudyTrack> = studyTrackRepository.findByLevel(cefrLevel)
}

class ManageMaterialUseCase(
    private val materialRepository: MaterialRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun register(
        title: String,
        type: MaterialType,
        resourceUrl: String,
        cefrLevel: CefrLevel,
        tags: Set<String>,
        description: String?,
    ): DomainResult<Material> {
        if (title.isBlank()) {
            return DomainError.ValidationError("title", "Material title cannot be blank").asFailure()
        }
        if (resourceUrl.isBlank()) {
            return DomainError.ValidationError("resourceUrl", "Resource URL or storage key cannot be blank").asFailure()
        }
        return transactionRunner.inTransaction {
            val material = Material(
                id = UUID.randomUUID(),
                title = title.trim(),
                type = type,
                resourceUrl = resourceUrl.trim(),
                cefrLevel = cefrLevel,
                tags = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = clock.now(),
            )
            materialRepository.save(material).asSuccess()
        }
    }

    fun list(cefrLevel: CefrLevel?, type: MaterialType?): List<Material> =
        materialRepository.findByFilters(cefrLevel, type)
}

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
