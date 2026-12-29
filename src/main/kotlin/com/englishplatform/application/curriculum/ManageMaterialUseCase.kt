package com.englishplatform.application.curriculum

import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

class ManageMaterialUseCase(
    private val materialRepository: MaterialRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun register(
        title: String,
        type: MaterialType,
        resourceUrl: String,
        cefrLevel: CefrLevel,
        tags: Set<String>,
        description: String?,
    ): DomainResult<Material> {
        if (title.isBlank()) {
            return DomainError.ValidationError("title", "Material title cannot be blank").asFailure()
        }
        if (resourceUrl.isBlank()) {
            return DomainError.ValidationError("resourceUrl", "Resource URL or storage key cannot be blank").asFailure()
        }
        return transactionRunner.inTransaction {
            val material = Material(
                id = UUID.randomUUID(),
                title = title.trim(),
                type = type,
                resourceUrl = resourceUrl.trim(),
                cefrLevel = cefrLevel,
                tags = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = clock.now(),
            )
            materialRepository.save(material).asSuccess()
        }
    }

    fun list(cefrLevel: CefrLevel?, type: MaterialType?): List<Material> =
        materialRepository.findByFilters(cefrLevel, type)
}
