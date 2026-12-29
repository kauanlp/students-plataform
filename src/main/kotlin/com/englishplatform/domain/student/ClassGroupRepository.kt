package com.englishplatform.domain.student

import java.util.UUID

interface ClassGroupRepository {
    fun save(group: ClassGroup): ClassGroup
    fun findById(id: UUID): ClassGroup?
    fun findAllActive(): List<ClassGroup>
}
