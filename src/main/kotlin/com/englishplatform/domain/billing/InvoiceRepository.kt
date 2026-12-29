package com.englishplatform.domain.billing

import java.time.LocalDate
import java.util.UUID

interface InvoiceRepository {
    fun save(invoice: Invoice): Invoice
    fun findById(id: UUID): Invoice?
    fun findByStudentId(studentId: UUID): List<Invoice>
    fun findByDueDateBetween(from: LocalDate, to: LocalDate): List<Invoice>
    fun findByFilters(
        monthStart: LocalDate?,
        monthEnd: LocalDate?,
        status: InvoiceStatus?,
        studentId: UUID?,
    ): List<Invoice>
}
