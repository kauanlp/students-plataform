package com.englishplatform.adapters.web.common

object ActorResolver {
    const val DEFAULT_ACTOR = "teacher"
    fun resolve(actorHeader: String?): String =
        actorHeader?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_ACTOR
}
