package com.englishplatform.application.curriculum

import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.domain.curriculum.StudyTrackRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

class ManageStudyTrackUseCase(
    private val studyTrackRepository: StudyTrackRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun create(
        title: String,
        cefrLevel: CefrLevel,
        description: String,
        topics: List<String>,
    ): DomainResult<StudyTrack> {
        if (title.isBlank()) {
            return DomainError.ValidationError("title", "Study track title cannot be blank").asFailure()
        }
        val cleanTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanTopics.isEmpty()) {
            return DomainError.ValidationError("topics", "Study track must include at least one topic").asFailure()
        }
        return transactionRunner.inTransaction {
            val track = StudyTrack(
                id = UUID.randomUUID(),
                title = title.trim(),
                cefrLevel = cefrLevel,
                description = description.trim(),
                topics = cleanTopics,
                createdAt = clock.now(),
            )
            studyTrackRepository.save(track).asSuccess()
        }
    }

    fun list(cefrLevel: CefrLevel?): List<StudyTrack> = studyTrackRepository.findByLevel(cefrLevel)
}
