package com.englishplatform.domain.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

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
