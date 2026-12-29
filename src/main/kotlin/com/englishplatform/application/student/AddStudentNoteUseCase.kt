package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

class AddStudentNoteUseCase(
    private val studentRepository: StudentRepository,
    private val noteRepository: StudentNoteRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(studentId: UUID, author: String, content: String): DomainResult<StudentNote> {
        if (content.isBlank()) {
            return DomainError.ValidationError("content", "Note content cannot be blank").asFailure()
        }
        return transactionRunner.inTransaction {
            if (studentRepository.findById(studentId) == null) {
                return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
            }
            val note = StudentNote(
                id = UUID.randomUUID(),
                studentId = studentId,
                author = author.ifBlank { "teacher" },
                content = content.trim(),
                createdAt = clock.now(),
            )
            noteRepository.save(note).asSuccess()
        }
    }
}
