package com.englishplatform.adapters.web.student

data class StudentDetailResponse(
    val student: StudentResponse,
    val notes: List<StudentNoteResponse>,
)
