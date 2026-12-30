package vn.edu.uit.nearby.data.mapper

import kotlinx.serialization.json.Json
import retrofit2.HttpException
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.VerificationGuidance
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
        val retryAfter = retryAfterHeader?.trim()?.toLongOrNull() ?: problem?.retryAfterSeconds

        return when (problem?.code) {
            "UNAUTHENTICATED" -> DomainError.Unauthenticated
            "INVALID_CREDENTIALS" -> DomainError.InvalidCredentials
            "INVALID_PHONE" -> DomainError.InvalidPhone
            "OTP_INVALID" -> DomainError.OtpInvalid(problem.remainingAttempts ?: 0)
            "OTP_EXPIRED" -> DomainError.OtpExpired
            "OTP_ATTEMPTS_EXCEEDED" -> DomainError.OtpAttemptsExceeded
            "LOGIN_LOCKED" -> DomainError.LoginLocked(retryAfter)
            "RATE_LIMITED", "OTP_RATE_LIMITED", "AREA_RATE_LIMITED", "CHAT_RATE_LIMITED" ->
                DomainError.RateLimited(retryAfterSeconds = retryAfter, reason = problem.reason)
            "SMS_UNAVAILABLE" -> DomainError.SmsUnavailable
            "CONSENT_REQUIRED" -> DomainError.ConsentRequired
            "POLICY_VERSION_STALE" -> DomainError.PolicyVersionStale
            "PHONE_ALREADY_REGISTERED" -> DomainError.PhoneAlreadyRegistered
            "INVALID_REFRESH_TOKEN" -> DomainError.InvalidRefreshToken
            "REFRESH_TOKEN_REUSED" -> DomainError.RefreshTokenReused
            "RESET_TOKEN_INVALID" -> DomainError.ResetTokenInvalid
            "INVALID_VERIFICATION_TOKEN" -> DomainError.InvalidVerificationToken
            "CURRENT_PASSWORD_INVALID" -> DomainError.CurrentPasswordInvalid
            "PASSWORD_REUSED" -> DomainError.PasswordReused
            "EMAIL_UNAVAILABLE" -> DomainError.EmailUnavailable
            "EMAIL_NOT_SET" -> DomainError.EmailNotSet
            "OUTDATED_TERMS_VERSION" -> DomainError.OutdatedTermsVersion
            "LOCATION_CONSENT_REQUIRED" -> DomainError.LocationConsentRequired
            "CANNOT_BLOCK_SELF" -> DomainError.CannotBlockSelf
            "CONTACT_NOT_ALLOWED" -> DomainError.ContactNotAllowed
            "TRADING_GATE_FAILED" -> DomainError.TradingGateFailed(problem.reasons.orEmpty())
            "ACCOUNT_SUSPENDED" -> DomainError.AccountSuspended(
                reason = problem.reason,
                suspendedUntil = problem.suspendedUntil,
                sanctionId = problem.sanctionId,
                appealDeadline = problem.appealDeadline,
                appealToken = problem.appealToken,
                appealTokenExpiresAt = problem.appealTokenExpiresAt
            )
            "ACCOUNT_BANNED" -> DomainError.AccountBanned(
                reason = problem.reason,
                sanctionId = problem.sanctionId,
                appealDeadline = problem.appealDeadline,
                appealToken = problem.appealToken,
                appealTokenExpiresAt = problem.appealTokenExpiresAt
            )
            "NAME_CHANGE_TOO_SOON" -> DomainError.NameChangeTooSoon(problem.nextAllowedAt)
            "ACCOUNT_DELETION_BLOCKED" -> DomainError.AccountDeletionBlocked(problem.blockers.orEmpty())
            "WEAK_PASSWORD" -> DomainError.WeakPassword(problem.violations.orEmpty().map { it.message })
            "VALIDATION_FAILED" -> DomainError.Validation(
                problem.errors.orEmpty().associate { it.field to it.message }
            )
            "INVALID_IMAGE" -> DomainError.InvalidImage
            "IMAGE_INVALID" -> DomainError.ImageInvalid
            "AVATAR_NOT_UPLOADED" -> DomainError.AvatarNotUploaded
            "INVALID_AVATAR_KEY" -> DomainError.InvalidAvatarKey
            "AREA_VERIFICATION_REJECTED" -> DomainError.AreaVerificationRejected(
                reasons = problem.reasons.orEmpty(),
                guidance = problem.guidance.orEmpty().map { VerificationGuidance(it.reason, it.message) },
                attemptId = problem.attemptId
            )
            "OUT_OF_RENEW_RADIUS" -> DomainError.OutOfRenewRadius(
                distanceMeters = problem.distanceMeters,
                guidance = problem.guidance.orEmpty().map { VerificationGuidance(it.reason, it.message) },
                attemptId = problem.attemptId
            )
            "AREA_LIMIT_REACHED" -> DomainError.AreaLimitReached(problem.areaIds.orEmpty())
            "AREA_HAS_OPEN_TRANSACTIONS" -> DomainError.AreaHasOpenTransactions(problem.listingIds.orEmpty())
            "OUT_OF_RANGE" -> DomainError.OutOfRange
            "PIN_OUTSIDE_AREA" -> DomainError.PinOutsideArea
            "LISTING_AREA_EXPIRED" -> DomainError.ListingAreaExpired
            "CONCURRENT_MODIFICATION", "VERSION_CONFLICT" -> DomainError.ConcurrentModification(problem.currentVersion)
            "LISTING_HAS_OPEN_TRANSACTIONS" -> DomainError.ListingHasOpenTransactions(problem.transactionId)
            "LISTING_DAILY_LIMIT" -> DomainError.ListingDailyLimit(
                remaining = problem.remaining,
                dailyLimit = problem.dailyLimit,
                retryAfterSeconds = retryAfter
            )
            "LISTING_OPEN_LIMIT" -> DomainError.ListingOpenLimit(problem.maxOpenListings)
            "BUMP_TOO_SOON" -> DomainError.BumpTooSoon(
                nextAllowedAt = problem.nextAllowedAt,
                retryAfterSeconds = retryAfter
            )
            "BUMP_LIMIT_REACHED" -> DomainError.BumpLimitReached(problem.maxBumps)
            "INVALID_LISTING_STATE" -> DomainError.InvalidListingState(
                hiddenReason = problem.hiddenReason,
                detail = problem.detail
            )
            "CONVERSATION_CLOSED" -> DomainError.ConversationClosed
            "MESSAGE_TOO_LONG" -> DomainError.MessageTooLong
            "OFFER_ALREADY_OPEN" -> DomainError.OfferAlreadyOpen(problem.transactionId)
            "INVALID_OFFER_PRICE" -> DomainError.InvalidOfferPrice(problem.listPrice)
            "LISTING_ALREADY_RESERVED" -> DomainError.ListingAlreadyReserved
            "DISPUTE_OPEN" -> DomainError.DisputeOpen
            "CHECK_IN_WINDOW_CLOSED" -> DomainError.CheckInWindowClosed(problem.opensAt, problem.closesAt)
            "CHECK_IN_NONCE_INVALID" -> DomainError.CheckInNonceInvalid
            "CHECK_IN_FIX_STALE" -> DomainError.CheckInFixStale
            "REVIEW_WINDOW_CLOSED" -> DomainError.ReviewWindowClosed(problem.closesAt)
            "REVIEW_EXISTS" -> DomainError.ReviewExists(problem.reviewId)
            "SAFE_PAYMENT_LIMIT" -> DomainError.SafePaymentLimit(problem.minVnd, problem.maxVnd)
            "PAYMENT_METHOD_UNAVAILABLE" -> DomainError.PaymentMethodUnavailable(problem.reason)
            "PAYMENT_ALREADY_INITIATED" -> DomainError.PaymentAlreadyInitiated(problem.paymentId)
            "GATEWAY_UNAVAILABLE" -> DomainError.GatewayUnavailable
            "PAYOUT_ACCOUNT_UNAVAILABLE" -> DomainError.PayoutAccountUnavailable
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
