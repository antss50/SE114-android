package vn.edu.uit.nearby.core.common

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface IdempotencyKeyGenerator {
    fun generate(): String
}

@Singleton
class UuidIdempotencyKeyGenerator @Inject constructor() : IdempotencyKeyGenerator {
    override fun generate(): String = UUID.randomUUID().toString()
}

