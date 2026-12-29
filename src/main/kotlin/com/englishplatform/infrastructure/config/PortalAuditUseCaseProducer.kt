package com.englishplatform.infrastructure.config

import com.englishplatform.application.portal.GetStudentPortalViewUseCase
import com.englishplatform.application.portal.QueryAuditLogsUseCase
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.StudentRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces

@ApplicationScoped
class PortalAuditUseCaseProducer {
    @Produces
    @ApplicationScoped
    fun getStudentPortalViewUseCase(
        studentRepository: StudentRepository,
        lessonRepository: LessonRepository,
        assignmentRepository: LessonAssignmentRepository,
        materialRepository: MaterialRepository,
        contractRepository: ContractRepository,
        invoiceRepository: InvoiceRepository,
        clock: ClockPort,
    ) = GetStudentPortalViewUseCase(
        studentRepository = studentRepository,
        lessonRepository = lessonRepository,
        assignmentRepository = assignmentRepository,
        materialRepository = materialRepository,
        contractRepository = contractRepository,
        invoiceRepository = invoiceRepository,
        clock = clock,
    )

    @Produces
    @ApplicationScoped
    fun queryAuditLogsUseCase(auditLogRepository: AuditLogRepository) =
        QueryAuditLogsUseCase(auditLogRepository)
}
