package vn.edu.uit.nearby.data.mapper

import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import vn.edu.uit.nearby.core.common.DomainError
import java.io.IOException

class ErrorMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mapper = ErrorMapper(json)

    @Test
    fun `maps IOException to Network`() {
        assertEquals(DomainError.Network, mapper.map(IOException("timeout")))
    }

    @Test
    fun `maps every auth problem code and extra fields`() {
        assertEquals(
            DomainError.Unauthenticated,
            mapper.map(httpException(401, """{"code":"UNAUTHENTICATED","status":401}"""))
        )
        assertEquals(
            DomainError.InvalidCredentials,
            mapper.map(httpException(401, """{"code":"INVALID_CREDENTIALS","status":401}"""))
        )
        assertEquals(
            DomainError.InvalidPhone,
            mapper.map(httpException(400, """{"code":"INVALID_PHONE","status":400}"""))
        )
        assertEquals(
            DomainError.OtpInvalid(remainingAttempts = 3),
            mapper.map(httpException(422, """{"code":"OTP_INVALID","status":422,"remainingAttempts":3}"""))
        )
        assertEquals(
            DomainError.OtpExpired,
            mapper.map(httpException(422, """{"code":"OTP_EXPIRED","status":422}"""))
        )
        assertEquals(
            DomainError.OtpAttemptsExceeded,
            mapper.map(httpException(422, """{"code":"OTP_ATTEMPTS_EXCEEDED","status":422}"""))
        )
        assertEquals(
            DomainError.LoginLocked(retryAfterSeconds = 420L),
            mapper.map(httpException(429, """{"code":"LOGIN_LOCKED","status":429}""", retryAfter = "420"))
        )
        assertEquals(
            DomainError.RateLimited(retryAfterSeconds = 60L),
            mapper.map(httpException(429, """{"code":"OTP_RATE_LIMITED","status":429}""", retryAfter = "60"))
        )
        assertEquals(
            DomainError.RateLimited(retryAfterSeconds = 30L),
            mapper.map(httpException(429, """{"code":"RATE_LIMITED","status":429}""", retryAfter = "30"))
        )
        assertEquals(
            DomainError.SmsUnavailable,
            mapper.map(httpException(503, """{"code":"SMS_UNAVAILABLE","status":503}"""))
        )
        assertEquals(
            DomainError.ConsentRequired,
            mapper.map(httpException(422, """{"code":"CONSENT_REQUIRED","status":422}"""))
        )
        assertEquals(
            DomainError.PolicyVersionStale,
            mapper.map(httpException(409, """{"code":"POLICY_VERSION_STALE","status":409}"""))
        )
        assertEquals(
            DomainError.PhoneAlreadyRegistered,
            mapper.map(httpException(409, """{"code":"PHONE_ALREADY_REGISTERED","status":409}"""))
        )
        assertEquals(
            DomainError.InvalidRefreshToken,
            mapper.map(httpException(401, """{"code":"INVALID_REFRESH_TOKEN","status":401}"""))
        )
        assertEquals(
            DomainError.RefreshTokenReused,
            mapper.map(httpException(401, """{"code":"REFRESH_TOKEN_REUSED","status":401}"""))
        )
        assertEquals(
            DomainError.ResetTokenInvalid,
            mapper.map(httpException(422, """{"code":"RESET_TOKEN_INVALID","status":422}"""))
        )
        assertEquals(
            DomainError.AccountSuspended(reason = "Spam", suspendedUntil = "2026-12-20T03:00:00Z"),
            mapper.map(
                httpException(
                    403,
                    """{"code":"ACCOUNT_SUSPENDED","status":403,"reason":"Spam","suspendedUntil":"2026-12-20T03:00:00Z"}"""
                )
            )
        )
        assertEquals(
            DomainError.AccountBanned(reason = "Fraud"),
            mapper.map(httpException(403, """{"code":"ACCOUNT_BANNED","status":403,"reason":"Fraud"}"""))
        )
        assertEquals(
            DomainError.WeakPassword(listOf("Ít nhất 8 ký tự", "Gồm chữ và số")),
            mapper.map(
                httpException(
                    400,
                    """{"code":"WEAK_PASSWORD","status":400,"violations":[{"rule":"MIN_LENGTH","message":"Ít nhất 8 ký tự"},{"rule":"LETTER_AND_DIGIT","message":"Gồm chữ và số"}]}"""
                )
            )
        )
        assertEquals(
            DomainError.Validation(mapOf("displayName" to "Quá ngắn")),
            mapper.map(
                httpException(
                    400,
                    """{"code":"VALIDATION_FAILED","status":400,"errors":[{"field":"displayName","message":"Quá ngắn"}]}"""
                )
            )
        )
    }

    @Test
    fun `maps additional domain problem codes and HTTP fallbacks`() {
        assertEquals(
            DomainError.NameChangeTooSoon("2026-12-30T00:00:00Z"),
            mapper.mapHttpError(422, """{"code":"NAME_CHANGE_TOO_SOON","nextAllowedAt":"2026-12-30T00:00:00Z"}""", null)
        )
        assertEquals(
            DomainError.AccountDeletionBlocked(listOf("tx-1")),
            mapper.mapHttpError(409, """{"code":"ACCOUNT_DELETION_BLOCKED","blockers":["tx-1"]}""", null)
        )
        assertTrue(mapper.mapHttpError(404, """{"code":"USER_NOT_FOUND","detail":"missing"}""", null) is DomainError.NotFound)
        assertTrue(mapper.mapHttpError(409, """{"code":"SOME_CONFLICT","detail":"conflict"}""", null) is DomainError.Conflict)
        assertTrue(mapper.mapHttpError(403, null, null) is DomainError.Forbidden)
        assertEquals(DomainError.RateLimited(15L), mapper.mapHttpError(429, null, "15"))
        assertTrue(mapper.mapHttpError(500, "not-json", null, "Server Error") is DomainError.Unknown)
    }

    @Test
    fun `maps expanded R1 module problem codes and extra fields`() {
        assertEquals(
            DomainError.AccountSuspended(
                reason = "Spam",
                suspendedUntil = "2026-12-25T00:00:00Z",
                sanctionId = "sanc-1",
                appealDeadline = "2027-01-01T00:00:00Z",
                appealToken = "tok-appeal",
                appealTokenExpiresAt = "2026-12-21T15:30:00Z"
            ),
            mapper.mapHttpError(
                403,
                """{"code":"ACCOUNT_SUSPENDED","reason":"Spam","suspendedUntil":"2026-12-25T00:00:00Z","sanctionId":"sanc-1","appealDeadline":"2027-01-01T00:00:00Z","appealToken":"tok-appeal","appealTokenExpiresAt":"2026-12-21T15:30:00Z"}""",
                null
            )
        )
        assertEquals(
            DomainError.TradingGateFailed(listOf("AREA_EXPIRED", "CONSENT_MISSING")),
            mapper.mapHttpError(
                403,
                """{"code":"TRADING_GATE_FAILED","reasons":["AREA_EXPIRED","CONSENT_MISSING"]}""",
                null
            )
        )
        assertEquals(
            DomainError.AreaVerificationRejected(
                reasons = listOf("LOW_ACCURACY"),
                guidance = listOf(vn.edu.uit.nearby.core.common.VerificationGuidance("LOW_ACCURACY", "Ra ngoài trời")),
                attemptId = "att-1"
            ),
            mapper.mapHttpError(
                422,
                """{"code":"AREA_VERIFICATION_REJECTED","reasons":["LOW_ACCURACY"],"guidance":[{"reason":"LOW_ACCURACY","message":"Ra ngoài trời"}],"attemptId":"att-1"}""",
                null
            )
        )
        assertEquals(
            DomainError.OutOfRenewRadius(
                distanceMeters = 2300L,
                guidance = emptyList(),
                attemptId = "att-2"
            ),
            mapper.mapHttpError(
                422,
                """{"code":"OUT_OF_RENEW_RADIUS","distanceMeters":2300,"attemptId":"att-2"}""",
                null
            )
        )
        assertEquals(
            DomainError.AreaLimitReached(listOf("a1", "a2")),
            mapper.mapHttpError(409, """{"code":"AREA_LIMIT_REACHED","areaIds":["a1","a2"]}""", null)
        )
        assertEquals(
            DomainError.ConcurrentModification(currentVersion = 4),
            mapper.mapHttpError(409, """{"code":"VERSION_CONFLICT","currentVersion":4}""", null)
        )
        assertEquals(
            DomainError.ListingDailyLimit(remaining = 0, dailyLimit = 3, retryAfterSeconds = 3600L),
            mapper.mapHttpError(429, """{"code":"LISTING_DAILY_LIMIT","remaining":0,"dailyLimit":3}""", "3600")
        )
        assertEquals(
            DomainError.CheckInWindowClosed(opensAt = "2026-12-21T09:30:00Z", closesAt = "2026-12-21T10:30:00Z"),
            mapper.mapHttpError(
                409,
                """{"code":"CHECK_IN_WINDOW_CLOSED","opensAt":"2026-12-21T09:30:00Z","closesAt":"2026-12-21T10:30:00Z"}""",
                null
            )
        )
        assertEquals(
            DomainError.ReviewWindowClosed("2026-12-30T00:00:00Z"),
            mapper.mapHttpError(422, """{"code":"REVIEW_WINDOW_CLOSED","closesAt":"2026-12-30T00:00:00Z"}""", null)
        )
        assertEquals(
            DomainError.SafePaymentLimit(minVnd = 10_000L, maxVnd = 50_000_000L),
            mapper.mapHttpError(422, """{"code":"SAFE_PAYMENT_LIMIT","minVnd":10000,"maxVnd":50000000}""", null)
        )
        assertEquals(
            DomainError.RateLimited(retryAfterSeconds = 45L, reason = "DAILY_ATTEMPTS"),
            mapper.mapHttpError(429, """{"code":"AREA_RATE_LIMITED","reason":"DAILY_ATTEMPTS"}""", "45")
        )
    }

    private fun httpException(status: Int, body: String, retryAfter: String? = null): HttpException {
        val headers = if (retryAfter != null) {
            Headers.headersOf("Retry-After", retryAfter)
        } else {
            Headers.headersOf()
        }
        val rawResponse = okhttp3.Response.Builder()
            .request(okhttp3.Request.Builder().url("http://localhost/test").build())
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(status)
            .message("Error")
            .headers(headers)
            .build()
        val errorBody = body.toResponseBody("application/problem+json".toMediaType())
        return HttpException(Response.error<Unit>(errorBody, rawResponse))
    }
}

