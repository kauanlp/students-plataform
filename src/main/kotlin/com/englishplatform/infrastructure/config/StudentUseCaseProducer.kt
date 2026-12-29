package com.englishplatform.infrastructure.config

import com.englishplatform.application.student.AddStudentNoteUseCase
import com.englishplatform.application.student.CreateContractUseCase
import com.englishplatform.application.student.GetStudentDetailsUseCase
import com.englishplatform.application.student.ListStudentContractsUseCase
import com.englishplatform.application.student.ManageClassGroupUseCase
import com.englishplatform.application.student.RegisterStudentUseCase
import com.englishplatform.application.student.UpdateStudentStatusUseCase
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.student.ClassGroupRepository
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.domain.student.StudentRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces

@ApplicationScoped
class StudentUseCaseProducer {
    @Produces
    @ApplicationScoped
    fun registerStudentUseCase(
        studentRepository: StudentRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = RegisterStudentUseCase(studentRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun updateStudentStatusUseCase(
        studentRepository: StudentRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = UpdateStudentStatusUseCase(studentRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun addStudentNoteUseCase(
        studentRepository: StudentRepository,
        noteRepository: StudentNoteRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = AddStudentNoteUseCase(studentRepository, noteRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun getStudentDetailsUseCase(
        studentRepository: StudentRepository,
        noteRepository: StudentNoteRepository,
    ) = GetStudentDetailsUseCase(studentRepository, noteRepository)

    @Produces
    @ApplicationScoped
    fun manageClassGroupUseCase(
        classGroupRepository: ClassGroupRepository,
        studentRepository: StudentRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = ManageClassGroupUseCase(classGroupRepository, studentRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun createContractUseCase(
        studentRepository: StudentRepository,
        contractRepository: ContractRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
    ) = CreateContractUseCase(studentRepository, contractRepository, clock, transactionRunner)

    @Produces
    @ApplicationScoped
    fun listStudentContractsUseCase(
        studentRepository: StudentRepository,
        contractRepository: ContractRepository,
    ) = ListStudentContractsUseCase(studentRepository, contractRepository)
}
