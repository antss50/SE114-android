package vn.edu.uit.nearby.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ProblemDetailDto(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val code: String? = null,
    val remainingAttempts: Int? = null,
    val reason: String? = null,
    val suspendedUntil: String? = null,
    val nextAllowedAt: String? = null,
    val blockers: List<String>? = null,
    val violations: List<PasswordViolationDto>? = null,
    val errors: List<FieldErrorDto>? = null
)

@Serializable
data class PasswordViolationDto(
    val rule: String,
    val message: String
)

@Serializable
data class FieldErrorDto(
    val field: String,
    val message: String
)

