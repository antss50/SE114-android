package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AuthTokens
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.model.PasswordResetToken
import vn.edu.uit.nearby.domain.model.RegistrationResult
import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.AuthRepository

class FakeAuthRepository : AuthRepository {

    val cachedProfileFlow = MutableStateFlow<UserProfile?>(null)

    var restoreResult: SessionRestoreResult = SessionRestoreResult.Unauthenticated
    var sendOtpResult: AppResult<OtpChallenge> = AppResult.Success(
        OtpChallenge("challenge-1", 300L, 60L)
    )
    var registerResult: AppResult<RegistrationResult> = AppResult.Success(
        RegistrationResult("user-1", "+84912345678", defaultTokens())
    )
    var loginResult: AppResult<AuthTokens> = AppResult.Success(defaultTokens())
    var refreshResult: AppResult<AuthTokens> = AppResult.Success(defaultTokens())
    var forgotResult: AppResult<PasswordResetStartResult> = AppResult.Success(
        PasswordResetStartResult.Sms("reset-challenge-1", 300L, 60L)
    )
    var verifyResetOtpResult: AppResult<PasswordResetToken> = AppResult.Success(
        PasswordResetToken("reset-token-1", "2026-12-10T00:00:00Z")
    )
    var resetPasswordResult: AppResult<Unit> = AppResult.Success(Unit)
    var fetchProfileResult: AppResult<UserProfile> = AppResult.Success(defaultProfile())

    var logoutCalledCount = 0
    var lastRegisterCall: RegisterCall? = null
    var lastLoginCall: Pair<String, String>? = null
    var lastForgotIdentifier: String? = null
    var lastResetCall: Pair<String, String>? = null

    override suspend fun restoreSession(): SessionRestoreResult = restoreResult

    override suspend fun sendRegistrationOtp(phone: String): AppResult<OtpChallenge> = sendOtpResult

    override suspend fun register(
        phone: String,
        challengeId: String,
        otp: String,
        password: String,
        displayName: String,
        termsVersion: String?,
        privacyVersion: String?,
        pushMarketing: Boolean?
    ): AppResult<RegistrationResult> {
        lastRegisterCall = RegisterCall(
            phone, challengeId, otp, password, displayName, termsVersion, privacyVersion, pushMarketing
        )
        return registerResult
    }

    override suspend fun login(identifier: String, password: String): AppResult<AuthTokens> {
        lastLoginCall = identifier to password
        return loginResult
    }

    override suspend fun refreshSession(): AppResult<AuthTokens> = refreshResult

    override suspend fun forgotPassword(identifier: String): AppResult<PasswordResetStartResult> {
        lastForgotIdentifier = identifier
        return forgotResult
    }

    override suspend fun verifyResetOtp(
        challengeId: String,
        phone: String,
        otp: String
    ): AppResult<PasswordResetToken> = verifyResetOtpResult

    override suspend fun resetPassword(resetToken: String, newPassword: String): AppResult<Unit> {
        lastResetCall = resetToken to newPassword
        return resetPasswordResult
    }

    override suspend fun logout() {
        logoutCalledCount++
        cachedProfileFlow.value = null
    }

    override fun observeCachedProfile(): StateFlow<UserProfile?> = cachedProfileFlow.asStateFlow()

    override suspend fun fetchCurrentProfile(): AppResult<UserProfile> {
        if (fetchProfileResult is AppResult.Success) {
            cachedProfileFlow.value = (fetchProfileResult as AppResult.Success).data
        }
        return fetchProfileResult
    }

    data class RegisterCall(
        val phone: String,
        val challengeId: String,
        val otp: String,
        val password: String,
        val displayName: String,
        val termsVersion: String?,
        val privacyVersion: String?,
        val pushMarketing: Boolean?
    )

    companion object {
        fun defaultTokens() = AuthTokens(
            tokenType = "Bearer",
            accessToken = "access-1",
            accessTokenExpiresAt = "2026-12-09T09:00:00Z",
            refreshToken = "refresh-1",
            refreshTokenExpiresAt = "2027-01-08T09:00:00Z"
        )

        fun defaultProfile() = UserProfile(
            id = "user-1",
            phone = "+84912345678",
            email = "an@example.com",
            displayName = "An Nguyễn",
            avatarUrl = null,
            role = "USER",
            status = "ACTIVE",
            areas = emptyList(),
            phoneVerified = true,
            emailVerified = true,
            createdAt = "2026-10-18T03:00:00Z",
            displayNameChangeAllowedAt = null
        )
    }
}

