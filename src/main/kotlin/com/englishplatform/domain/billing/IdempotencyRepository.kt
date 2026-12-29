package com.englishplatform.domain.billing

interface IdempotencyRepository {
    fun findByKey(idempotencyKey: String): IdempotencyRecord?
    fun tryAcquire(record: IdempotencyRecord): Boolean
}
