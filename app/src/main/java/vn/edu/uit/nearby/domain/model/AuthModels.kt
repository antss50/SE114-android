package vn.edu.uit.nearby.domain.model

data class OtpChallenge(
    val challengeId: String,
    val expiresInSeconds: Long,
    val resendAfterSeconds: Long
)

data class AuthTokens(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)

data class RegistrationResult(
    val userId: String,
    val phone: String,
    val tokens: AuthTokens
)

sealed interface PasswordResetStartResult {
    data class Sms(
        val challengeId: String,
        val expiresInSeconds: Long,
        val resendAfterSeconds: Long
    ) : PasswordResetStartResult

    data object Email : PasswordResetStartResult
}

data class PasswordResetToken(
    val resetToken: String,
    val expiresAt: String
)

data class UserArea(
    val id: String,
    val label: String,
    val localityName: String?,
    val status: String,
    val active: Boolean,
    val expiresAt: String?
)

data class UserReputation(
    val score: Double = 50.0,
    val tier: String = "NEW",
    val reviewCount: Int = 0,
    val completedCount: Int = 0,
    val responseRate: Double? = null
)

data class UserProfile(
    val id: String,
    val phone: String?,
    val email: String?,
    val displayName: String,
    val avatarUrl: String?,
    val role: String,
    val status: String,
    val areas: List<UserArea>,
    val phoneVerified: Boolean,
    val emailVerified: Boolean,
    val createdAt: String,
    val displayNameChangeAllowedAt: String?,
    val reputation: UserReputation? = null
)

sealed interface SessionRestoreResult {
    data class Authenticated(val profile: UserProfile) : SessionRestoreResult
    data object Unauthenticated : SessionRestoreResult
    data class Sanctioned(
        val reason: String?,
        val suspendedUntil: String?,
        val isBanned: Boolean
    ) : SessionRestoreResult

    data object NetworkError : SessionRestoreResult
}

