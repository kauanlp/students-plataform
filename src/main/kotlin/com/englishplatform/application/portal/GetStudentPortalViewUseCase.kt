package com.englishplatform.application.portal

import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

data class StudentPortalView(
    val student: Student,
    val upcomingLessons: List<LessonSession>,
    val assignments: List<LessonAssignment>,
    val materials: List<Material>,
    val activeContracts: List<EnrollmentContract>,
    val totalRemainingCredits: Int,
    val financialHistory: List<Invoice>,
)

class GetStudentPortalViewUseCase(
    private val studentRepository: StudentRepository,
    private val lessonRepository: LessonRepository,
    private val assignmentRepository: LessonAssignmentRepository,
    private val materialRepository: MaterialRepository,
    private val contractRepository: ContractRepository,
    private val invoiceRepository: InvoiceRepository,
    private val clock: ClockPort,
) {
    fun execute(studentId: UUID): DomainResult<StudentPortalView> {
        val student = studentRepository.findById(studentId)
            ?: return DomainError.NotFound("Student", studentId.toString()).asFailure()
        val now = clock.now()
        val upcomingLessons = lessonRepository.findUpcomingByStudentId(studentId, now)
        val assignments = assignmentRepository.findByStudentId(studentId)
        val assignedMaterialIds = assignments.mapNotNull { it.materialId }.toSet()
        val materials = (materialRepository.findByIds(assignedMaterialIds) +
            materialRepository.findByFilters(cefrLevel = student.cefrLevel, type = null))
            .distinctBy { it.id }
        val activeContracts = contractRepository.findActiveByStudentId(studentId)
            .filter { it.isWithinValidity(now) }
        val totalRemainingCredits = activeContracts
            .filter { it.hasCreditTracking() }
            .sumOf { it.remainingCredits }
        val invoices = invoiceRepository.findByStudentId(studentId)

        return StudentPortalView(
            student = student,
            upcomingLessons = upcomingLessons,
            assignments = assignments,
            materials = materials,
            activeContracts = activeContracts,
            totalRemainingCredits = totalRemainingCredits,
            financialHistory = invoices,
        ).asSuccess()
    }
}

class QueryAuditLogsUseCase(
    private val auditLogRepository: AuditLogRepository,
) {
    fun recent(action: AuditAction?, limit: Int): List<AuditLogEntry> =
        auditLogRepository.findRecent(action, limit)

    fun byEntity(entityId: String): List<AuditLogEntry> =
        auditLogRepository.findByEntityId(entityId)
}
