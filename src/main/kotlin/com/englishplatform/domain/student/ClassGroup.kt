package com.englishplatform.domain.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.util.UUID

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
