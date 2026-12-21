package vn.edu.uit.nearby.core.common

data class VerificationGuidance(
    val reason: String,
    val message: String
)

sealed interface DomainError {
    data object Network : DomainError
    data object Unauthenticated : DomainError
    data object InvalidCredentials : DomainError
    data object InvalidPhone : DomainError
    data class OtpInvalid(val remainingAttempts: Int) : DomainError
    data object OtpExpired : DomainError
    data object OtpAttemptsExceeded : DomainError
    data class LoginLocked(val retryAfterSeconds: Long?) : DomainError
    data class RateLimited(
        val retryAfterSeconds: Long?,
        val reason: String? = null
    ) : DomainError
    data object SmsUnavailable : DomainError
    data object ConsentRequired : DomainError
    data object PolicyVersionStale : DomainError
    data object PhoneAlreadyRegistered : DomainError
    data object InvalidRefreshToken : DomainError
    data object RefreshTokenReused : DomainError
    data object ResetTokenInvalid : DomainError
    data object InvalidVerificationToken : DomainError
    data object CurrentPasswordInvalid : DomainError
    data object PasswordReused : DomainError
    data object EmailUnavailable : DomainError
    data object EmailNotSet : DomainError
    data object OutdatedTermsVersion : DomainError
    data object LocationConsentRequired : DomainError
    data object CannotBlockSelf : DomainError
    data object ContactNotAllowed : DomainError
    data class TradingGateFailed(val reasons: List<String>) : DomainError
    data class AccountSuspended(
        val reason: String?,
        val suspendedUntil: String?,
        val sanctionId: String? = null,
        val appealDeadline: String? = null,
        val appealToken: String? = null,
        val appealTokenExpiresAt: String? = null
    ) : DomainError
    data class AccountBanned(
        val reason: String?,
        val sanctionId: String? = null,
        val appealDeadline: String? = null,
        val appealToken: String? = null,
        val appealTokenExpiresAt: String? = null
    ) : DomainError
    data class NameChangeTooSoon(val nextAllowedAt: String?) : DomainError
    data class AccountDeletionBlocked(val blockers: List<String>) : DomainError
    data class WeakPassword(val violations: List<String>) : DomainError
    data class Validation(val fieldErrors: Map<String, String>) : DomainError
    data object InvalidImage : DomainError
    data object ImageInvalid : DomainError
    data object AvatarNotUploaded : DomainError
    data object InvalidAvatarKey : DomainError
    data class AreaVerificationRejected(
        val reasons: List<String>,
        val guidance: List<VerificationGuidance>,
        val attemptId: String?
    ) : DomainError
    data class OutOfRenewRadius(
        val distanceMeters: Long?,
        val guidance: List<VerificationGuidance>,
        val attemptId: String?
    ) : DomainError
    data class AreaLimitReached(val areaIds: List<String>) : DomainError
    data class AreaHasOpenTransactions(val listingIds: List<String>) : DomainError
    data object OutOfRange : DomainError
    data object PinOutsideArea : DomainError
    data object ListingAreaExpired : DomainError
    data class ConcurrentModification(val currentVersion: Int?) : DomainError
    data class ListingHasOpenTransactions(val transactionId: String?) : DomainError
    data class ListingDailyLimit(
        val remaining: Int?,
        val dailyLimit: Int?,
        val retryAfterSeconds: Long?
    ) : DomainError
    data class ListingOpenLimit(val maxOpenListings: Int?) : DomainError
    data class BumpTooSoon(
        val nextAllowedAt: String?,
        val retryAfterSeconds: Long?
    ) : DomainError
    data class BumpLimitReached(val maxBumps: Int?) : DomainError
    data class InvalidListingState(val hiddenReason: String?, val detail: String?) : DomainError
    data object ConversationClosed : DomainError
    data object MessageTooLong : DomainError
    data class OfferAlreadyOpen(val transactionId: String?) : DomainError
    data class InvalidOfferPrice(val listPrice: Long?) : DomainError
    data object ListingAlreadyReserved : DomainError
    data object DisputeOpen : DomainError
    data class CheckInWindowClosed(val opensAt: String?, val closesAt: String?) : DomainError
    data object CheckInNonceInvalid : DomainError
    data object CheckInFixStale : DomainError
    data class ReviewWindowClosed(val closesAt: String?) : DomainError
    data class ReviewExists(val reviewId: String?) : DomainError
    data class SafePaymentLimit(val minVnd: Long?, val maxVnd: Long?) : DomainError
    data class PaymentMethodUnavailable(val reason: String?) : DomainError
    data class PaymentAlreadyInitiated(val paymentId: String?) : DomainError
    data object GatewayUnavailable : DomainError
    data object PayoutAccountUnavailable : DomainError
    data class Conflict(val code: String, val detail: String?) : DomainError
    data class Forbidden(val code: String, val detail: String?) : DomainError
    data class NotFound(val code: String, val detail: String?) : DomainError
    data class Unknown(val code: String? = null, val detail: String? = null) : DomainError
}
