package com.englishplatform.domain.student

import com.englishplatform.FixedClock
import com.englishplatform.NoopTransactionRunner
import com.englishplatform.TestFixtures
import com.englishplatform.application.student.CreateContractUseCase
import com.englishplatform.application.student.RegisterStudentCommand
import com.englishplatform.application.student.RegisterStudentUseCase
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.Money
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.temporal.ChronoUnit
import java.util.UUID

class StudentAndContractTest {

    private val clock = FixedClock()

    @Test
    fun `student status enforces valid transitions and rejects reactivation from ENDED`() {
        val active = TestFixtures.student(status = StudentStatus.ACTIVE)

        val paused = active.transitionStatus(StudentStatus.PAUSED, clock.now()).getOrNull()!!
        assertEquals(StudentStatus.PAUSED, paused.status)

        val ended = paused.transitionStatus(StudentStatus.ENDED, clock.now()).getOrNull()!!
        assertEquals(StudentStatus.ENDED, ended.status)

        val illegal = ended.transitionStatus(StudentStatus.ACTIVE, clock.now())
        assertInstanceOf(DomainError.InvalidStateTransition::class.java, illegal.errorOrNull())
    }

    @Test
    fun `contract factory validates monthly, credit package, and makeup expiry invariants`() {
        val studentId = UUID.randomUUID()
        val now = clock.now()

        val monthly = ContractFactory.create(
            ContractCreationSpec.MonthlyFixed(
                studentId = studentId,
                monthlyFee = Money.fromMajorUnits(BigDecimal("600.00")),
                billingDayOfMonth = 10,
                validFrom = now,
            ),
            now,
        )
        assertTrue(monthly.isSuccess)

        val invalidBillingDay = ContractFactory.create(
            ContractCreationSpec.MonthlyFixed(
                studentId = studentId,
                monthlyFee = Money.fromMajorUnits(BigDecimal("600.00")),
                billingDayOfMonth = 31,
                validFrom = now,
            ),
            now,
        )
        assertInstanceOf(DomainError.ValidationError::class.java, invalidBillingDay.errorOrNull())

        val makeup = ContractFactory.create(
            ContractCreationSpec.MakeupCredit(
                studentId = studentId,
                credits = 1,
                validFrom = now,
                validUntil = now.plus(30, ChronoUnit.DAYS),
            ),
            now,
        )
        assertTrue(makeup.isSuccess)
        assertEquals(1, makeup.getOrNull()!!.remainingCredits)
    }

    @Test
    fun `consuming last credit transitions contract to EXHAUSTED and refund reactivates it`() {
        val studentId = UUID.randomUUID()
        val contract = TestFixtures.creditContract(studentId = studentId, totalCredits = 1, remainingCredits = 1)

        val consumed = contract.consumeCredits(1, clock.now()).getOrNull()!!
        assertEquals(0, consumed.remainingCredits)
        assertEquals(ContractStatus.EXHAUSTED, consumed.status)

        val secondConsume = consumed.consumeCredits(1, clock.now())
        assertInstanceOf(DomainError.InvalidStateTransition::class.java, secondConsume.errorOrNull())

        val refunded = consumed.adjustCredits(+1, clock.now()).getOrNull()!!
        assertEquals(1, refunded.remainingCredits)
        assertEquals(ContractStatus.ACTIVE, refunded.status)
    }

    @Test
    fun `register student use case prevents duplicate email and validates timezone`() {
        val repo = mockk<StudentRepository>()
        every { repo.findByEmail("ana@example.com") } returns TestFixtures.student(email = "ana@example.com")

        val useCase = RegisterStudentUseCase(repo, clock, NoopTransactionRunner)
        val duplicate = useCase.execute(
            RegisterStudentCommand(
                fullName = "Ana",
                email = "ANA@example.com",
                phone = null,
                cefrLevel = CefrLevel.B1,
                learningGoal = LearningGoal.CONVERSATION,
                timezone = "America/Sao_Paulo",
                preferredChannel = LessonChannel.ZOOM,
            ),
        )
        assertInstanceOf(DomainError.Conflict::class.java, duplicate.errorOrNull())

        val badTz = useCase.execute(
            RegisterStudentCommand(
                fullName = "Bob",
                email = "bob@example.com",
                phone = null,
                cefrLevel = CefrLevel.A2,
                learningGoal = LearningGoal.TRAVEL,
                timezone = "Invalid/Zone",
                preferredChannel = LessonChannel.MEET,
            ),
        )
        assertInstanceOf(DomainError.ValidationError::class.java, badTz.errorOrNull())
    }

    @Test
    fun `create contract use case rejects paused student`() {
        val studentId = UUID.randomUUID()
        val studentRepo = mockk<StudentRepository>()
        val contractRepo = mockk<ContractRepository>()
        every { studentRepo.findById(studentId) } returns TestFixtures.student(id = studentId, status = StudentStatus.PAUSED)

        val useCase = CreateContractUseCase(studentRepo, contractRepo, clock, NoopTransactionRunner)
        val result = useCase.execute(
            ContractCreationSpec.CreditPackage(
                studentId = studentId,
                totalCredits = 4,
                packagePrice = Money.fromMajorUnits(BigDecimal("400.00")),
                validFrom = clock.now(),
            ),
        )
        assertInstanceOf(DomainError.RuleViolation::class.java, result.errorOrNull())
        verify(exactly = 0) { contractRepo.save(any()) }
    }
}
