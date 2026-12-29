package com.englishplatform.domain.assessment

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.math.BigDecimal
import java.math.RoundingMode

@JvmInline
value class SkillScore private constructor(val value: BigDecimal) {
    companion object {
        private val MIN = BigDecimal.ZERO
        private val MAX = BigDecimal("10.0")

        fun of(raw: BigDecimal): DomainResult<SkillScore> {
            if (raw < MIN || raw > MAX) {
                return DomainError.ValidationError(
                    field = "score",
                    message = "Skill score must be between 0.0 and 10.0, got $raw",
                ).asFailure()
            }
            return SkillScore(raw.setScale(1, RoundingMode.HALF_UP)).asSuccess()
        }

        fun fromPersisted(raw: BigDecimal): SkillScore =
            SkillScore(raw.setScale(1, RoundingMode.HALF_UP))
    }
}
