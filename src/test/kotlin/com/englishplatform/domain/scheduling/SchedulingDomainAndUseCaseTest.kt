package com.englishplatform.domain.scheduling

import com.englishplatform.FixedClock
import com.englishplatform.NoopTransactionRunner
import com.englishplatform.RecordingEventPublisher
import com.englishplatform.TestFixtures
import com.englishplatform.application.scheduling.CancelLessonCommand
import com.englishplatform.application.scheduling.CancelLessonUseCase
import com.englishplatform.application.scheduling.RescheduleLessonCommand
import com.englishplatform.application.scheduling.RescheduleLessonUseCase
import com.englishplatform.application.scheduling.ScheduleLessonUseCase
import com.englishplatform.application.scheduling.ScheduleSingleLessonCommand
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.LessonCancelledEvent
import com.englishplatform.domain.shared.LessonRescheduledEvent
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

class SchedulingDomainAndUseCaseTest {

    private val clock = FixedClock(Instant.parse("2026-06-10T12:00:00Z"))

    private fun buildChain(lessonRepo: LessonRepository): SchedulingValidationChain =
        SchedulingValidationChain(
            listOf(
                StudentActiveRule(),
                DurationBoundsRule(),
                MinimumAdvanceNoticeRule(minimumAdvanceHours = 2),
                TeacherAvailabilityRule(lessonRepo),
                ContractBalanceRule(),
            ),
        )

    @Test
    fun `scheduling chain rejects time conflict with existing active lesson`() {
        val student = TestFixtures.student(now = clock.now())
        val contract = TestFixtures.creditContract(studentId = student.id, now = clock.now())
        val existingLesson = LessonSessionFactory.createSingle(
            studentId = UUID.randomUUID(),
            classGroupId = null,
            contractId = null,
            interval = TimeInterval(
                Instant.parse("2026-06-12T14:00:00Z"),
                Instant.parse("2026-06-12T15:00:00Z"),
            ),
            channel = LessonChannel.MEET,
            meetingUrl = null,
            creditConsumed = false,
            now = clock.now(),
        )
        val lessonRepo = mockk<LessonRepository>()
        every { lessonRepo.findConflictingActiveLessons(any(), any()) } returns listOf(existingLesson)

        val result = buildChain(lessonRepo).validate(
            SchedulingValidationContext(
                student = student,
                contract = contract,
                intervals = listOf(
                    TimeInterval(
                        Instant.parse("2026-06-12T14:30:00Z"),
                        Instant.parse("2026-06-12T15:30:00Z"),
                    ),
                ),
                now = clock.now(),
            ),
        )

        val error = assertInstanceOf(DomainError.Conflict::class.java, result.errorOrNull())
        assertEquals("TIME_SLOT_CONFLICT", error.code)
    }

    @Test
    fun `scheduling fails with InsufficientCredits when contract has zero remaining credits`() {
        val student = TestFixtures.student(now = clock.now())
        val emptyContract = TestFixtures.creditContract(
            studentId = student.id,
            totalCredits = 4,
            remainingCredits = 0,
            now = clock.now(),
        )
        val studentRepo = mockk<StudentRepository>()
        val contractRepo = mockk<ContractRepository>()
        val lessonRepo = mockk<LessonRepository>()
        val publisher = RecordingEventPublisher()

        every { studentRepo.findById(student.id) } returns student
        every { contractRepo.findById(emptyContract.id) } returns emptyContract
        every { lessonRepo.findConflictingActiveLessons(any(), any()) } returns emptyList()

        val useCase = ScheduleLessonUseCase(
            studentRepository = studentRepo,
            contractRepository = contractRepo,
            lessonRepository = lessonRepo,
            validationChain = buildChain(lessonRepo),
            clock = clock,
            transactionRunner = NoopTransactionRunner,
            eventPublisher = publisher,
        )

        val result = useCase.scheduleSingle(
            ScheduleSingleLessonCommand(
                studentId = student.id,
                contractId = emptyContract.id,
                startUtc = clock.now().plus(48, ChronoUnit.HOURS),
                durationMinutes = 60,
            ),
        )

        val err = assertInstanceOf(DomainError.InsufficientCredits::class.java, result.errorOrNull())
        assertEquals(1, err.required)
        assertEquals(0, err.available)
        verify(exactly = 0) { lessonRepo.saveAll(any()) }
    }

    @Test
    fun `scheduling rejects paused student via StudentActiveRule`() {
        val pausedStudent = TestFixtures.student(status = StudentStatus.PAUSED, now = clock.now())
        val lessonRepo = mockk<LessonRepository>()

        val result = buildChain(lessonRepo).validate(
            SchedulingValidationContext(
                student = pausedStudent,
                contract = null,
                intervals = listOf(
                    TimeInterval(
                        clock.now().plus(24, ChronoUnit.HOURS),
                        clock.now().plus(25, ChronoUnit.HOURS),
                    ),
                ),
                now = clock.now(),
            ),
        )

        val err = assertInstanceOf(DomainError.RuleViolation::class.java, result.errorOrNull())
        assertEquals("STUDENT_BLOCKED", err.rule)
    }

    @Test
    fun `late cancellation forfeits credit while on-time cancellation refunds credit`() {
        val studentId = UUID.randomUUID()
        val contract = TestFixtures.creditContract(studentId = studentId, totalCredits = 4, remainingCredits = 3, now = clock.now())
        val lateLesson = LessonSessionFactory.createSingle(
            studentId = studentId,
            classGroupId = null,
            contractId = contract.id,
            interval = TimeInterval(
                clock.now().plus(6, ChronoUnit.HOURS),
                clock.now().plus(7, ChronoUnit.HOURS),
            ),
            channel = LessonChannel.ZOOM,
            meetingUrl = null,
            creditConsumed = true,
            now = clock.now(),
        )
        val onTimeLesson = lateLesson.copy(
            id = UUID.randomUUID(),
            interval = TimeInterval(
                clock.now().plus(30, ChronoUnit.HOURS),
                clock.now().plus(31, ChronoUnit.HOURS),
            ),
        )

        val lessonRepo = mockk<LessonRepository>()
        val contractRepo = mockk<ContractRepository>()
        val publisher = RecordingEventPublisher()

        every { lessonRepo.findById(lateLesson.id) } returns lateLesson
        every { lessonRepo.findById(onTimeLesson.id) } returns onTimeLesson
        every { lessonRepo.save(any()) } answers { firstArg() }
        every { contractRepo.findById(contract.id) } returns contract
        every { contractRepo.save(any()) } answers { firstArg() }

        val cancelUseCase = CancelLessonUseCase(
            lessonRepository = lessonRepo,
            contractRepository = contractRepo,
            cancellationPolicy = StandardAdvanceNoticePolicy(noticeHours = 24),
            clock = clock,
            transactionRunner = NoopTransactionRunner,
            eventPublisher = publisher,
        )

        val lateResult = cancelUseCase.execute(CancelLessonCommand(lateLesson.id, reason = "Traffic")).getOrNull()!!
        assertEquals(LessonStatus.CANCELLED_LATE, lateResult.status)
        verify(exactly = 0) { contractRepo.save(any()) }

        val onTimeResult = cancelUseCase.execute(CancelLessonCommand(onTimeLesson.id, reason = "Work trip")).getOrNull()!!
        assertEquals(LessonStatus.CANCELLED_ON_TIME, onTimeResult.status)
        verify(exactly = 1) { contractRepo.save(match { it.remainingCredits == 4 }) }
        assertTrue(publisher.events.any { it is CreditBalanceAdjustedEvent && it.delta == 1 })
        assertTrue(publisher.events.any { it is LessonCancelledEvent && !it.lateCancellation && it.creditRefunded })
    }

    @Test
    fun `makeup cancellation policy grants expiring makeup credit contract`() {
        val studentId = UUID.randomUUID()
        val lesson = LessonSessionFactory.createSingle(
            studentId = studentId,
            classGroupId = null,
            contractId = UUID.randomUUID(),
            interval = TimeInterval(
                clock.now().plus(48, ChronoUnit.HOURS),
                clock.now().plus(49, ChronoUnit.HOURS),
            ),
            channel = LessonChannel.MEET,
            meetingUrl = null,
            creditConsumed = true,
            now = clock.now(),
        )
        val lessonRepo = mockk<LessonRepository>()
        val contractRepo = mockk<ContractRepository>()
        val savedMakeup = slot<EnrollmentContract>()

        every { lessonRepo.findById(lesson.id) } returns lesson
        every { lessonRepo.save(any()) } answers { firstArg() }
        every { contractRepo.save(capture(savedMakeup)) } answers { firstArg() }

        val cancelUseCase = CancelLessonUseCase(
            lessonRepository = lessonRepo,
            contractRepository = contractRepo,
            cancellationPolicy = MakeupCreditCancellationPolicy(noticeHours = 24, makeupExpiryDays = 30),
            clock = clock,
            transactionRunner = NoopTransactionRunner,
            eventPublisher = RecordingEventPublisher(),
        )

        val cancelled = cancelUseCase.execute(CancelLessonCommand(lesson.id)).getOrNull()!!
        assertEquals(LessonStatus.CANCELLED_ON_TIME, cancelled.status)
        assertEquals(ContractType.MAKEUP_CREDIT, savedMakeup.captured.type)
        assertEquals(1, savedMakeup.captured.remainingCredits)
        assertEquals(clock.now().plus(30, ChronoUnit.DAYS), savedMakeup.captured.validUntil)
    }

    @Test
    fun `out-of-policy reschedule requires override flag and reason and emits audit event`() {
        val student = TestFixtures.student(now = clock.now())
        val imminentLesson = LessonSessionFactory.createSingle(
            studentId = student.id,
            classGroupId = null,
            contractId = null,
            interval = TimeInterval(
                clock.now().plus(4, ChronoUnit.HOURS),
                clock.now().plus(5, ChronoUnit.HOURS),
            ),
            channel = LessonChannel.MEET,
            meetingUrl = null,
            creditConsumed = true,
            now = clock.now(),
        )
        val studentRepo = mockk<StudentRepository>()
        val lessonRepo = mockk<LessonRepository>()
        val publisher = RecordingEventPublisher()

        every { studentRepo.findById(student.id) } returns student
        every { lessonRepo.findById(imminentLesson.id) } returns imminentLesson
        every { lessonRepo.findConflictingActiveLessons(any(), any()) } returns emptyList()
        every { lessonRepo.save(any()) } answers { firstArg() }

        val useCase = RescheduleLessonUseCase(
            studentRepository = studentRepo,
            lessonRepository = lessonRepo,
            validationChain = buildChain(lessonRepo),
            cancellationPolicy = StandardAdvanceNoticePolicy(noticeHours = 24),
            clock = clock,
            transactionRunner = NoopTransactionRunner,
            eventPublisher = publisher,
        )

        val rejected = useCase.execute(
            RescheduleLessonCommand(
                lessonId = imminentLesson.id,
                newStartUtc = clock.now().plus(72, ChronoUnit.HOURS),
            ),
        )
        assertInstanceOf(DomainError.RuleViolation::class.java, rejected.errorOrNull())

        val missingReason = useCase.execute(
            RescheduleLessonCommand(
                lessonId = imminentLesson.id,
                newStartUtc = clock.now().plus(72, ChronoUnit.HOURS),
                forceOutOfPolicyOverride = true,
                reason = "   ",
            ),
        )
        assertInstanceOf(DomainError.ValidationError::class.java, missingReason.errorOrNull())

        val approved = useCase.execute(
            RescheduleLessonCommand(
                lessonId = imminentLesson.id,
                newStartUtc = clock.now().plus(72, ChronoUnit.HOURS),
                forceOutOfPolicyOverride = true,
                reason = "Medical emergency approved by teacher",
            ),
        )
        assertTrue(approved.isSuccess)
        val rescheduleEvent = publisher.events.filterIsInstance<LessonRescheduledEvent>().single()
        assertTrue(rescheduleEvent.outOfPolicy)
        assertEquals("Medical emergency approved by teacher", rescheduleEvent.reason)
    }

    @Test
    fun `recurring factory expands weekly sessions cleanly in UTC from local timezone`() {
        val rule = RecurrenceRule(
            startDate = LocalDate.of(2026, 6, 15),
            dayOfWeek = DayOfWeek.MONDAY,
            localTime = LocalTime.of(19, 0),
            timezone = ZoneId.of("America/Sao_Paulo"),
            durationMinutes = 60,
            occurrences = 3,
        )
        val lessons = LessonSessionFactory.expandRecurring(
            studentId = UUID.randomUUID(),
            classGroupId = null,
            contractId = null,
            channel = LessonChannel.MEET,
            meetingUrl = "https://meet.google.com/abc",
            rule = rule,
            creditConsumed = false,
            now = clock.now(),
        ).getOrNull()!!

        assertEquals(3, lessons.size)
        assertEquals(Instant.parse("2026-06-15T22:00:00Z"), lessons[0].interval.start)
        assertEquals(Instant.parse("2026-06-22T22:00:00Z"), lessons[1].interval.start)
        assertEquals(Instant.parse("2026-06-29T22:00:00Z"), lessons[2].interval.start)
        assertFalse(lessons[0].recurrenceSeriesId == null)
        assertEquals(lessons[0].recurrenceSeriesId, lessons[2].recurrenceSeriesId)
    }
}
