package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.StateFlow
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AuthTokens
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.model.PasswordResetToken
import vn.edu.uit.nearby.domain.model.RegistrationResult
import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.model.UserProfile

interface AuthRepository {
    suspend fun restoreSession(): SessionRestoreResult

    suspend fun sendRegistrationOtp(phone: String): AppResult<OtpChallenge>

    suspend fun register(
        phone: String,
        challengeId: String,
        otp: String,
        password: String,
        displayName: String,
        termsVersion: String?,
        privacyVersion: String?,
        pushMarketing: Boolean?
    ): AppResult<RegistrationResult>

    suspend fun login(identifier: String, password: String): AppResult<AuthTokens>

    suspend fun refreshSession(): AppResult<AuthTokens>

    suspend fun forgotPassword(identifier: String): AppResult<PasswordResetStartResult>

    suspend fun verifyResetOtp(
        challengeId: String,
        phone: String,
        otp: String
    ): AppResult<PasswordResetToken>

    suspend fun resetPassword(resetToken: String, newPassword: String): AppResult<Unit>

    suspend fun logout()

    fun observeCachedProfile(): StateFlow<UserProfile?>

    suspend fun fetchCurrentProfile(): AppResult<UserProfile>
}

