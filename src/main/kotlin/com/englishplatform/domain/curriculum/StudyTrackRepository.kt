package com.englishplatform.domain.curriculum

import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

interface StudyTrackRepository {
    fun save(track: StudyTrack): StudyTrack
    fun findById(id: UUID): StudyTrack?
    fun findByLevel(cefrLevel: CefrLevel? = null): List<StudyTrack>
}
