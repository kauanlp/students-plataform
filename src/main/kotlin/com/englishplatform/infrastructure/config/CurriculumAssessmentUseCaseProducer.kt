package com.englishplatform.infrastructure.config

import com.englishplatform.application.assessment.GetStudentProgressTimelineUseCase
import com.englishplatform.application.assessment.RecordSkillAssessmentUseCase
import com.englishplatform.application.curriculum.ManageHomeworkUseCase
import com.englishplatform.application.curriculum.ManageMaterialUseCase
import com.englishplatform.application.curriculum.ManageStudyTrackUseCase
import com.englishplatform.domain.assessment.SkillAssessmentRepository
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.StudyTrackRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.student.StudentRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces

@ApplicationScoped
class CurriculumAssessmentUseCaseProducer {
    @Produces
    @ApplicationScoped
    fun manageStudyTrackUseCase(
        studyTrackRepository: StudyTrackRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = ManageStudyTrackUseCase(studyTrackRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun manageMaterialUseCase(
        materialRepository: MaterialRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = ManageMaterialUseCase(materialRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun manageHomeworkUseCase(
        studentRepository: StudentRepository,
        materialRepository: MaterialRepository,
        assignmentRepository: LessonAssignmentRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = ManageHomeworkUseCase(studentRepository, materialRepository, assignmentRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun recordSkillAssessmentUseCase(
        studentRepository: StudentRepository,
        assessmentRepository: SkillAssessmentRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = RecordSkillAssessmentUseCase(studentRepository, assessmentRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun getStudentProgressTimelineUseCase(
        studentRepository: StudentRepository,
        assessmentRepository: SkillAssessmentRepository,
    ) = GetStudentProgressTimelineUseCase(studentRepository, assessmentRepository)
}
