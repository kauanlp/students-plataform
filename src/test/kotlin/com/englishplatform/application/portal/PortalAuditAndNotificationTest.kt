package com.englishplatform.application.portal

import com.englishplatform.FixedClock
import com.englishplatform.TestFixtures
import com.englishplatform.application.events.AuditTrailEventHandler
import com.englishplatform.application.events.NotificationEventHandler
import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.notification.NotificationGateway
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSessionFactory
import com.englishplatform.domain.shared.InvoiceRefundedEvent
import com.englishplatform.domain.shared.LessonRescheduledEvent
import com.englishplatform.domain.shared.LessonScheduledEvent
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

class PortalAuditAndNotificationTest {

    private val clock = FixedClock(Instant.parse("2026-06-10T12:00:00Z"))

    @Test
    fun `audit trail handler records out-of-policy reschedule and refund but skips normal reschedule`() {
        val auditRepo = mockk<AuditLogRepository>()
        val savedEntries = mutableListOf<AuditLogEntry>()
        every { auditRepo.save(any()) } answers {
            val e = firstArg<AuditLogEntry>()
            savedEntries += e
            e
        }

        val handler = AuditTrailEventHandler(auditRepo)
        handler.handle(
            LessonRescheduledEvent(
                lessonId = UUID.randomUUID(),
                studentId = UUID.randomUUID(),
                previousStart = clock.now(),
                newStart = clock.now().plus(48, ChronoUnit.HOURS),
                outOfPolicy = false,
                reason = "Within policy",
                actor = "teacher",
                occurredAt = clock.now(),
            ),
        )
        assertTrue(savedEntries.isEmpty())

        handler.handle(
            LessonRescheduledEvent(
                lessonId = UUID.randomUUID(),
                studentId = UUID.randomUUID(),
                previousStart = clock.now(),
                newStart = clock.now().plus(48, ChronoUnit.HOURS),
                outOfPolicy = true,
                reason = "Emergency",
                actor = "teacher",
                occurredAt = clock.now(),
            ),
        )
        handler.handle(
            InvoiceRefundedEvent(
                invoiceId = UUID.randomUUID(),
                studentId = UUID.randomUUID(),
                amountMinorUnits = 50000L,
                currency = "BRL",
                reason = "Duplicate payment",
                actor = "teacher",
                occurredAt = clock.now(),
            ),
        )

        assertEquals(listOf(AuditAction.OUT_OF_POLICY_RESCHEDULE, AuditAction.INVOICE_REFUND), savedEntries.map { it.action })
    }

    @Test
    fun `notification handler formats lesson time in student timezone`() {
        val student = TestFixtures.student(timezone = ZoneId.of("Europe/London"), now = clock.now())
        val studentRepo = mockk<StudentRepository>()
        val gateway = mockk<NotificationGateway>()
        val captured = slot<NotificationMessage>()

        every { studentRepo.findById(student.id) } returns student
        every { gateway.dispatch(capture(captured)) } returns emptyList()

        val handler = NotificationEventHandler(studentRepo, gateway)
        handler.handle(
            LessonScheduledEvent(
                lessonId = UUID.randomUUID(),
                studentId = student.id,
                scheduledStart = Instant.parse("2026-06-15T14:00:00Z"),
                scheduledEnd = Instant.parse("2026-06-15T15:00:00Z"),
                channel = "MEET",
                occurredAt = clock.now(),
            ),
        )

        verify(exactly = 1) { gateway.dispatch(any()) }
        // In June, Europe/London is BST (+01:00) -> 14:00Z = 15:00+01:00
        assertTrue(captured.captured.body.contains("2026-06-15T15:00:00+01:00"))
    }

    @Test
    fun `portal view aggregates upcoming lessons, remaining credits, and deduplicated materials`() {
        val student = TestFixtures.student(cefrLevel = CefrLevel.B2, now = clock.now())
        val contract1 = TestFixtures.creditContract(studentId = student.id, remainingCredits = 3, now = clock.now())
        val contract2 = TestFixtures.creditContract(studentId = student.id, remainingCredits = 2, now = clock.now())
        val material = Material(
            id = UUID.randomUUID(),
            title = "Phrasal Verbs Guide",
            type = MaterialType.PDF,
            resourceUrl = "https://cdn.example.com/phrasal.pdf",
            cefrLevel = CefrLevel.B2,
            tags = setOf("verbs"),
            description = null,
            createdAt = clock.now(),
        )
        val lesson = LessonSessionFactory.createSingle(
            studentId = student.id,
            classGroupId = null,
            contractId = contract1.id,
            interval = TimeInterval(clock.now().plus(24, ChronoUnit.HOURS), clock.now().plus(25, ChronoUnit.HOURS)),
            channel = LessonChannel.MEET,
            meetingUrl = null,
            creditConsumed = true,
            now = clock.now(),
        )

        val studentRepo = mockk<StudentRepository>()
        val lessonRepo = mockk<LessonRepository>()
        val assignmentRepo = mockk<LessonAssignmentRepository>()
        val materialRepo = mockk<MaterialRepository>()
        val contractRepo = mockk<ContractRepository>()
        val invoiceRepo = mockk<InvoiceRepository>()

        every { studentRepo.findById(student.id) } returns student
        every { lessonRepo.findUpcomingByStudentId(student.id, clock.now()) } returns listOf(lesson)
        every { assignmentRepo.findByStudentId(student.id) } returns emptyList()
        every { materialRepo.findByIds(emptySet()) } returns emptyList()
        every { materialRepo.findByFilters(CefrLevel.B2, null) } returns listOf(material)
        every { contractRepo.findActiveByStudentId(student.id) } returns listOf(contract1, contract2)
        every { invoiceRepo.findByStudentId(student.id) } returns emptyList()

        val useCase = GetStudentPortalViewUseCase(
            studentRepo, lessonRepo, assignmentRepo, materialRepo, contractRepo, invoiceRepo, clock,
        )
        val view = useCase.execute(student.id).getOrNull()!!

        assertEquals(5, view.totalRemainingCredits)
        assertEquals(1, view.upcomingLessons.size)
        assertEquals(1, view.materials.size)
    }
}
