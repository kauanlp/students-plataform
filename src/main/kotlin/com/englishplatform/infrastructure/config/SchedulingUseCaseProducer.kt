package com.englishplatform.infrastructure.config

import com.englishplatform.application.scheduling.CancelLessonUseCase
import com.englishplatform.application.scheduling.QueryLessonsUseCase
import com.englishplatform.application.scheduling.RecordAttendanceUseCase
import com.englishplatform.application.scheduling.RescheduleLessonUseCase
import com.englishplatform.application.scheduling.ScheduleLessonUseCase
import com.englishplatform.domain.scheduling.CancellationPolicy
import com.englishplatform.domain.scheduling.ContractBalanceRule
import com.englishplatform.domain.scheduling.DurationBoundsRule
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.MakeupCreditCancellationPolicy
import com.englishplatform.domain.scheduling.MinimumAdvanceNoticeRule
import com.englishplatform.domain.scheduling.SchedulingValidationChain
import com.englishplatform.domain.scheduling.StandardAdvanceNoticePolicy
import com.englishplatform.domain.scheduling.StudentActiveRule
import com.englishplatform.domain.scheduling.TeacherAvailabilityRule
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.StudentRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces

@ApplicationScoped
class SchedulingUseCaseProducer {

    @Produces
    @ApplicationScoped
    fun cancellationPolicy(config: PlatformConfig): CancellationPolicy {
        val scheduling = config.scheduling()
        return when (scheduling.cancellationPolicy().uppercase()) {
            "MAKEUP" -> MakeupCreditCancellationPolicy(
                noticeHours = scheduling.cancellationNoticeHours(),
                makeupExpiryDays = scheduling.makeupExpiryDays(),
            )
            else -> StandardAdvanceNoticePolicy(
                noticeHours = scheduling.cancellationNoticeHours(),
            )
        }
    }

    @Produces
    @ApplicationScoped
    fun schedulingValidationChain(
        lessonRepository: LessonRepository,
        config: PlatformConfig,
    ): SchedulingValidationChain = SchedulingValidationChain(
        rules = listOf(
            StudentActiveRule(),
            DurationBoundsRule(),
            MinimumAdvanceNoticeRule(config.scheduling().minimumAdvanceHours()),
            TeacherAvailabilityRule(lessonRepository),
            ContractBalanceRule(),
        ),
    )

    @Produces
    @ApplicationScoped
    fun scheduleLessonUseCase(
        studentRepository: StudentRepository,
        contractRepository: ContractRepository,
        lessonRepository: LessonRepository,
        validationChain: SchedulingValidationChain,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = ScheduleLessonUseCase(
        studentRepository = studentRepository,
        contractRepository = contractRepository,
        lessonRepository = lessonRepository,
        validationChain = validationChain,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun rescheduleLessonUseCase(
        studentRepository: StudentRepository,
        lessonRepository: LessonRepository,
        validationChain: SchedulingValidationChain,
        cancellationPolicy: CancellationPolicy,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = RescheduleLessonUseCase(
        studentRepository = studentRepository,
        lessonRepository = lessonRepository,
        validationChain = validationChain,
        cancellationPolicy = cancellationPolicy,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun cancelLessonUseCase(
        lessonRepository: LessonRepository,
        contractRepository: ContractRepository,
        cancellationPolicy: CancellationPolicy,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = CancelLessonUseCase(
        lessonRepository = lessonRepository,
        contractRepository = contractRepository,
        cancellationPolicy = cancellationPolicy,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun recordAttendanceUseCase(
        lessonRepository: LessonRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = RecordAttendanceUseCase(lessonRepository, clock, transactionRunner, eventPublisher)

    @Produces
    @ApplicationScoped
    fun queryLessonsUseCase(
        lessonRepository: LessonRepository,
    ) = QueryLessonsUseCase(lessonRepository)
}
