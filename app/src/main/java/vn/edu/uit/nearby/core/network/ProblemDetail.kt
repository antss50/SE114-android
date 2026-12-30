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
    val reasons: List<String>? = null,
    val suspendedUntil: String? = null,
    val sanctionId: String? = null,
    val appealDeadline: String? = null,
    val appealToken: String? = null,
    val appealTokenExpiresAt: String? = null,
    val nextAllowedAt: String? = null,
    val blockers: List<String>? = null,
    val violations: List<PasswordViolationDto>? = null,
    val errors: List<FieldErrorDto>? = null,
    val guidance: List<VerificationGuidanceDto>? = null,
    val attemptId: String? = null,
    val areaIds: List<String>? = null,
    val listingIds: List<String>? = null,
    val distanceMeters: Long? = null,
    val currentVersion: Int? = null,
    val transactionId: String? = null,
    val remaining: Int? = null,
    val dailyLimit: Int? = null,
    val maxOpenListings: Int? = null,
    val maxBumps: Int? = null,
    val hiddenReason: String? = null,
    val listPrice: Long? = null,
    val opensAt: String? = null,
    val closesAt: String? = null,
    val reviewId: String? = null,
    val paymentId: String? = null,
    val minVnd: Long? = null,
    val maxVnd: Long? = null,
    val retryAfterSeconds: Long? = null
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

@Serializable
data class VerificationGuidanceDto(
    val reason: String,
    val message: String
)


