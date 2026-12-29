package com.englishplatform.domain.student

import java.util.UUID

interface StudentNoteRepository {
    fun save(note: StudentNote): StudentNote
    fun findByStudentId(studentId: UUID): List<StudentNote>
}
