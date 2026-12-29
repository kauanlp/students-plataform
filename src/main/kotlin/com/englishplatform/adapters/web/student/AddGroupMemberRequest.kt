package com.englishplatform.adapters.web.student

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class AddGroupMemberRequest(
    @field:NotNull val studentId: UUID,
)
