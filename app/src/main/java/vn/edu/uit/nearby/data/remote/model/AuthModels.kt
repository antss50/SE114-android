package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class SendOtpRequest(
    val phone: String
)

@Serializable
data class OtpChallengeResponse(
    val challengeId: String,
    val expiresInSeconds: Long,
    val resendAfterSeconds: Long
)

@Serializable
data class RegisterRequest(
    val phone: String,
    val challengeId: String,
    val otp: String,
    val password: String,
    val displayName: String,
    val termsVersion: String? = null,
    val privacyVersion: String? = null,
    val pushMarketing: Boolean? = null
)

@Serializable
data class TokenResponse(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)

@Serializable
data class RegistrationResponse(
    val userId: String,
    val phone: String,
    val tokens: TokenResponse
)

@Serializable
data class LoginRequest(
    val identifier: String,
    val password: String
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String
)

@Serializable
data class LogoutRequest(
    val refreshToken: String,
    val fcmToken: String? = null
)

@Serializable
data class ForgotPasswordRequest(
    val identifier: String
)

@Serializable
data class PasswordResetStartedResponse(
    val channel: String,
    val challengeId: String? = null,
    val expiresInSeconds: Long? = null,
    val resendAfterSeconds: Long? = null
)

@Serializable
data class VerifyResetCodeRequest(
    val challengeId: String,
    val phone: String,
    val otp: String
)

@Serializable
data class PasswordResetTokenResponse(
    val resetToken: String,
    val expiresAt: String
)

@Serializable
data class ResetPasswordRequest(
    val resetToken: String,
    val newPassword: String
)

@Serializable
data class ProfileAreaResponse(
    val id: String,
    val label: String,
    val localityName: String? = null,
    val status: String,
    val active: Boolean = false,
    val expiresAt: String? = null
)

@Serializable
data class ProfileReputationResponse(
    val score: Double = 50.0,
    val tier: String = "NEW",
    val reviewCount: Int = 0,
    val completedCount: Int = 0,
    val responseRate: Double? = null
)

@Serializable
data class ProfileResponse(
    val id: String,
    val phone: String? = null,
    val email: String? = null,
    val displayName: String,
    val avatarUrl: String? = null,
    val role: String,
    val status: String,
    val areas: List<ProfileAreaResponse> = emptyList(),
    val phoneVerified: Boolean = false,
    val emailVerified: Boolean = false,
    val createdAt: String,
    val displayNameChangeAllowedAt: String? = null,
    val reputation: ProfileReputationResponse? = null
)

