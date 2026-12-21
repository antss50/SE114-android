package vn.edu.uit.nearby.core.common

sealed interface DomainError {
    data object Network : DomainError
    data object Unauthenticated : DomainError
    data object InvalidCredentials : DomainError
    data object InvalidPhone : DomainError
    data class OtpInvalid(val remainingAttempts: Int) : DomainError
    data object OtpExpired : DomainError
    data object OtpAttemptsExceeded : DomainError
    data class LoginLocked(val retryAfterSeconds: Long?) : DomainError
    data class RateLimited(val retryAfterSeconds: Long?) : DomainError
    data object SmsUnavailable : DomainError
    data object ConsentRequired : DomainError
    data object PolicyVersionStale : DomainError
    data object PhoneAlreadyRegistered : DomainError
    data object InvalidRefreshToken : DomainError
    data object RefreshTokenReused : DomainError
    data object ResetTokenInvalid : DomainError
    data class AccountSuspended(val reason: String?, val suspendedUntil: String?) : DomainError
    data class AccountBanned(val reason: String?) : DomainError
    data class NameChangeTooSoon(val nextAllowedAt: String?) : DomainError
    data class AccountDeletionBlocked(val blockers: List<String>) : DomainError
    data class WeakPassword(val violations: List<String>) : DomainError
    data class Validation(val fieldErrors: Map<String, String>) : DomainError
    data class Conflict(val code: String, val detail: String?) : DomainError
    data class Forbidden(val code: String, val detail: String?) : DomainError
    data class NotFound(val code: String, val detail: String?) : DomainError
    data class Unknown(val code: String? = null, val detail: String? = null) : DomainError
}
