package com.englishplatform.domain.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

enum class CefrLevel(val order: Int) {
    A1(1),
    A2(2),
    B1(3),
    B2(4),
    C1(5),
    C2(6),
}

enum class LearningGoal {
    CONVERSATION,
    BUSINESS,
    EXAMS,
    TRAVEL,
}

enum class LessonChannel {
    MEET,
    ZOOM,
    IN_PERSON,
}

enum class StudentStatus {
    ACTIVE,
    PAUSED,
    ENDED;

    fun canTransitionTo(target: StudentStatus): Boolean = when (this) {
        ACTIVE -> target == PAUSED || target == ENDED
        PAUSED -> target == ACTIVE || target == ENDED
        ENDED -> false
    }
}

enum class ContractType {
    MONTHLY_FIXED,
    CREDIT_PACKAGE,
    MAKEUP_CREDIT,
}

enum class ContractStatus {
    ACTIVE,
    EXHAUSTED,
    EXPIRED,
    CANCELLED;

    fun canTransitionTo(target: ContractStatus): Boolean = when (this) {
        ACTIVE -> target == EXHAUSTED || target == EXPIRED || target == CANCELLED
        EXHAUSTED -> target == ACTIVE || target == EXPIRED || target == CANCELLED
        EXPIRED -> false
        CANCELLED -> false
    }
}

data class Student(
    val id: UUID,
    val fullName: String,
    val email: String,
    val phone: String?,
    val cefrLevel: CefrLevel,
    val learningGoal: LearningGoal,
    val timezone: ZoneId,
    val preferredChannel: LessonChannel,
    val status: StudentStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun isActive(): Boolean = status == StudentStatus.ACTIVE

    fun transitionStatus(target: StudentStatus, now: Instant): DomainResult<Student> {
        if (status == target) return asSuccess()
        if (!status.canTransitionTo(target)) {
            return DomainError.InvalidStateTransition(
                entity = "Student",
                fromState = status.name,
                toState = target.name,
            ).asFailure()
        }
        return copy(status = target, updatedAt = now).asSuccess()
    }

    fun updateProfile(
        fullName: String = this.fullName,
        phone: String? = this.phone,
        cefrLevel: CefrLevel = this.cefrLevel,
        learningGoal: LearningGoal = this.learningGoal,
        timezone: ZoneId = this.timezone,
        preferredChannel: LessonChannel = this.preferredChannel,
        now: Instant,
    ): Student = copy(
        fullName = fullName.trim(),
        phone = phone?.trim()?.takeIf { it.isNotEmpty() },
        cefrLevel = cefrLevel,
        learningGoal = learningGoal,
        timezone = timezone,
        preferredChannel = preferredChannel,
        updatedAt = now,
    )
}

data class StudentNote(
    val id: UUID,
    val studentId: UUID,
    val author: String,
    val content: String,
    val createdAt: Instant,
)

data class ClassGroup(
    val id: UUID,
    val name: String,
    val cefrLevel: CefrLevel,
    val channel: LessonChannel,
    val maxStudents: Int,
    val memberStudentIds: Set<UUID>,
    val active: Boolean,
    val createdAt: Instant,
) {
    fun addMember(studentId: UUID): DomainResult<ClassGroup> {
        if (!active) {
            return DomainError.RuleViolation("GROUP_INACTIVE", "Class group $id is inactive").asFailure()
        }
        if (studentId in memberStudentIds) {
            return asSuccess()
        }
        if (memberStudentIds.size >= maxStudents) {
            return DomainError.RuleViolation(
                "GROUP_CAPACITY_REACHED",
                "Class group $name reached max capacity of $maxStudents students",
            ).asFailure()
        }
        return copy(memberStudentIds = memberStudentIds + studentId).asSuccess()
    }
}

data class EnrollmentContract(
    val id: UUID,
    val studentId: UUID,
    val type: ContractType,
    val totalCredits: Int,
    val remainingCredits: Int,
    val price: Money,
    val billingDayOfMonth: Int?,
    val validFrom: Instant,
    val validUntil: Instant?,
    val status: ContractStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long = 0L,
) {
    fun isWithinValidity(at: Instant): Boolean =
        !at.isBefore(validFrom) && (validUntil == null || !at.isAfter(validUntil))

    fun hasCreditTracking(): Boolean = type != ContractType.MONTHLY_FIXED

    fun canScheduleAt(at: Instant, creditsNeeded: Int = 1): Boolean {
        if (status != ContractStatus.ACTIVE) return false
        if (!isWithinValidity(at)) return false
        return !hasCreditTracking() || remainingCredits >= creditsNeeded
    }

    fun consumeCredits(quantity: Int, now: Instant): DomainResult<EnrollmentContract> {
        if (quantity <= 0) {
            return DomainError.ValidationError("quantity", "Credit consumption quantity must be positive").asFailure()
        }
        if (status != ContractStatus.ACTIVE) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = "CONSUME_CREDIT",
            ).asFailure()
        }
        if (!isWithinValidity(now)) {
            return DomainError.RuleViolation(
                rule = "CONTRACT_EXPIRED",
                message = "Contract $id is outside its validity period",
            ).asFailure()
        }
        if (!hasCreditTracking()) {
            return asSuccess()
        }
        if (remainingCredits < quantity) {
            return DomainError.InsufficientCredits(
                studentId = studentId.toString(),
                required = quantity,
                available = remainingCredits,
            ).asFailure()
        }
        val nextRemaining = remainingCredits - quantity
        val nextStatus = if (nextRemaining == 0) ContractStatus.EXHAUSTED else ContractStatus.ACTIVE
        return copy(
            remainingCredits = nextRemaining,
            status = nextStatus,
            updatedAt = now,
        ).asSuccess()
    }

    fun adjustCredits(delta: Int, now: Instant): DomainResult<EnrollmentContract> {
        if (!hasCreditTracking()) {
            return DomainError.RuleViolation(
                rule = "NON_CREDIT_CONTRACT",
                message = "Monthly fixed contract $id does not track per-lesson credits",
            ).asFailure()
        }
        if (status == ContractStatus.CANCELLED || status == ContractStatus.EXPIRED) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = "ADJUST_CREDITS",
            ).asFailure()
        }
        val nextRemaining = remainingCredits + delta
        if (nextRemaining < 0) {
            return DomainError.InsufficientCredits(
                studentId = studentId.toString(),
                required = -delta,
                available = remainingCredits,
            ).asFailure()
        }
        val nextStatus = when {
            !isWithinValidity(now) -> ContractStatus.EXPIRED
            nextRemaining == 0 -> ContractStatus.EXHAUSTED
            else -> ContractStatus.ACTIVE
        }
        val nextTotal = if (delta > 0 && nextRemaining > totalCredits) nextRemaining else totalCredits
        return copy(
            totalCredits = nextTotal,
            remainingCredits = nextRemaining,
            status = nextStatus,
            updatedAt = now,
        ).asSuccess()
    }

    fun cancel(now: Instant): DomainResult<EnrollmentContract> {
        if (!status.canTransitionTo(ContractStatus.CANCELLED)) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = ContractStatus.CANCELLED.name,
            ).asFailure()
        }
        return copy(status = ContractStatus.CANCELLED, updatedAt = now).asSuccess()
    }
}
