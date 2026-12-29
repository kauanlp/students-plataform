package com.englishplatform

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentStatus
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class FixedClock(var current: Instant = Instant.parse("2026-06-01T12:00:00Z")) : ClockPort {
    override fun now(): Instant = current
}

object NoopTransactionRunner : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

class RecordingEventPublisher : DomainEventPublisher {
    val events = mutableListOf<DomainEvent>()
    override fun publish(event: DomainEvent) {
        events += event
    }
}

object TestFixtures {
    val DEFAULT_NOW: Instant = Instant.parse("2026-06-01T12:00:00Z")

    fun student(
        id: UUID = UUID.randomUUID(),
        fullName: String = "Ana Silva",
        email: String = "ana.silva@example.com",
        cefrLevel: CefrLevel = CefrLevel.B1,
        goal: LearningGoal = LearningGoal.BUSINESS,
        timezone: ZoneId = ZoneId.of("America/Sao_Paulo"),
        channel: LessonChannel = LessonChannel.MEET,
        status: StudentStatus = StudentStatus.ACTIVE,
        now: Instant = DEFAULT_NOW,
    ): Student = Student(
        id = id,
        fullName = fullName,
        email = email,
        phone = "+5511999999999",
        cefrLevel = cefrLevel,
        learningGoal = goal,
        timezone = timezone,
        preferredChannel = channel,
        status = status,
        createdAt = now,
        updatedAt = now,
    )

    fun creditContract(
        id: UUID = UUID.randomUUID(),
        studentId: UUID,
        totalCredits: Int = 8,
        remainingCredits: Int = totalCredits,
        priceMinorUnits: Long = 80_000L,
        validFrom: Instant = DEFAULT_NOW.minusSeconds(3600),
        validUntil: Instant? = DEFAULT_NOW.plusSeconds(86_400L * 60),
        status: ContractStatus = ContractStatus.ACTIVE,
        type: ContractType = ContractType.CREDIT_PACKAGE,
        now: Instant = DEFAULT_NOW,
    ): EnrollmentContract = EnrollmentContract(
        id = id,
        studentId = studentId,
        type = type,
        totalCredits = totalCredits,
        remainingCredits = remainingCredits,
        price = Money(priceMinorUnits, "BRL"),
        billingDayOfMonth = null,
        validFrom = validFrom,
        validUntil = validUntil,
        status = status,
        createdAt = now,
        updatedAt = now,
    )
}
