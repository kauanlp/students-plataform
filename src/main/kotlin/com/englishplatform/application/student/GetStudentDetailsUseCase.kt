package com.englishplatform.application.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import java.util.UUID

class GetStudentDetailsUseCase(
    private val studentRepository: StudentRepository,
    private val noteRepository: StudentNoteRepository,
) {
    data class StudentWithNotes(
        val student: Student,
        val notes: List<StudentNote>,
    )

    fun getById(studentId: UUID): DomainResult<StudentWithNotes> {
        val student = studentRepository.findById(studentId)
            ?: return DomainError.NotFound("Student", studentId.toString()).asFailure()
        return StudentWithNotes(student, noteRepository.findByStudentId(studentId)).asSuccess()
    }

    fun list(status: StudentStatus?): List<Student> = studentRepository.findAll(status)
}
