package vn.edu.uit.nearby.data.mapper

import kotlinx.serialization.json.Json
import retrofit2.HttpException
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.ProblemDetailDto
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Maps RFC 9457 application/problem+json responses into DomainError by branching on `code`.
 */
@Singleton
class ErrorMapper @Inject constructor(
    private val json: Json
) {
    fun map(throwable: Throwable): DomainError = when (throwable) {
        is IOException -> DomainError.Network
        is HttpException -> mapHttpError(
            statusCode = throwable.code(),
            rawBody = throwable.response()?.errorBody()?.string(),
            retryAfterHeader = throwable.response()?.headers()?.get("Retry-After"),
            fallbackMessage = throwable.message()
        )
        else -> DomainError.Unknown(detail = throwable.localizedMessage)
    }

    fun mapHttpError(
        statusCode: Int,
        rawBody: String?,
        retryAfterHeader: String?,
        fallbackMessage: String? = null
    ): DomainError {
        val problem = rawBody
            ?.takeIf { it.isNotBlank() }
            ?.let { body -> runCatching { json.decodeFromString<ProblemDetailDto>(body) }.getOrNull() }
        val retryAfter = retryAfterHeader?.trim()?.toLongOrNull()

        return when (problem?.code) {
            "UNAUTHENTICATED" -> DomainError.Unauthenticated
            "INVALID_CREDENTIALS" -> DomainError.InvalidCredentials
            "INVALID_PHONE" -> DomainError.InvalidPhone
            "OTP_INVALID" -> DomainError.OtpInvalid(problem.remainingAttempts ?: 0)
            "OTP_EXPIRED" -> DomainError.OtpExpired
            "OTP_ATTEMPTS_EXCEEDED" -> DomainError.OtpAttemptsExceeded
            "LOGIN_LOCKED" -> DomainError.LoginLocked(retryAfter)
            "RATE_LIMITED", "OTP_RATE_LIMITED", "AREA_RATE_LIMITED", "CHAT_RATE_LIMITED" ->
                DomainError.RateLimited(retryAfter)
            "SMS_UNAVAILABLE" -> DomainError.SmsUnavailable
            "CONSENT_REQUIRED" -> DomainError.ConsentRequired
            "POLICY_VERSION_STALE" -> DomainError.PolicyVersionStale
            "PHONE_ALREADY_REGISTERED" -> DomainError.PhoneAlreadyRegistered
            "INVALID_REFRESH_TOKEN" -> DomainError.InvalidRefreshToken
            "REFRESH_TOKEN_REUSED" -> DomainError.RefreshTokenReused
            "RESET_TOKEN_INVALID" -> DomainError.ResetTokenInvalid
            "ACCOUNT_SUSPENDED" -> DomainError.AccountSuspended(problem.reason, problem.suspendedUntil)
            "ACCOUNT_BANNED" -> DomainError.AccountBanned(problem.reason)
            "NAME_CHANGE_TOO_SOON" -> DomainError.NameChangeTooSoon(problem.nextAllowedAt)
            "ACCOUNT_DELETION_BLOCKED" -> DomainError.AccountDeletionBlocked(problem.blockers.orEmpty())
            "WEAK_PASSWORD" -> DomainError.WeakPassword(problem.violations.orEmpty().map { it.message })
            "VALIDATION_FAILED" -> DomainError.Validation(
                problem.errors.orEmpty().associate { it.field to it.message }
            )
            else -> when (statusCode) {
                401 -> DomainError.Unauthenticated
                403 -> DomainError.Forbidden(problem?.code ?: "FORBIDDEN", problem?.detail)
                404 -> DomainError.NotFound(problem?.code ?: "NOT_FOUND", problem?.detail)
                409 -> DomainError.Conflict(problem?.code ?: "CONFLICT", problem?.detail)
                429 -> DomainError.RateLimited(retryAfter)
                else -> DomainError.Unknown(problem?.code, problem?.detail ?: fallbackMessage)
            }
        }
    }
}
