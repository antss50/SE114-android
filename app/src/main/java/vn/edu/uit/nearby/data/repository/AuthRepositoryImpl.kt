package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.TokenRefresher
import vn.edu.uit.nearby.core.storage.AppealAccessStore
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.AuthApiService
import vn.edu.uit.nearby.data.remote.api.UserApiService
import vn.edu.uit.nearby.data.remote.model.ForgotPasswordRequest
import vn.edu.uit.nearby.data.remote.model.LoginRequest
import vn.edu.uit.nearby.data.remote.model.LogoutRequest
import vn.edu.uit.nearby.data.remote.model.OtpChallengeResponse
import vn.edu.uit.nearby.data.remote.model.PasswordResetTokenResponse
import vn.edu.uit.nearby.data.remote.model.ProfileResponse
import vn.edu.uit.nearby.data.remote.model.RegisterRequest
import vn.edu.uit.nearby.data.remote.model.ResetPasswordRequest
import vn.edu.uit.nearby.data.remote.model.SendOtpRequest
import vn.edu.uit.nearby.data.remote.model.TokenResponse
import vn.edu.uit.nearby.data.remote.model.VerifyResetCodeRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.AuthTokens
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.model.PasswordResetToken
import vn.edu.uit.nearby.domain.model.RegistrationResult
import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.model.UserReputation
import vn.edu.uit.nearby.domain.repository.AuthRepository
import vn.edu.uit.nearby.fcm.FcmTokenProvider
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApiService: AuthApiService,
    private val userApiService: UserApiService,
    private val tokenStorage: TokenStorage,
    private val tokenRefresher: TokenRefresher,
    private val errorMapper: ErrorMapper,
    private val fcmTokenProvider: FcmTokenProvider,
    private val appealAccessStore: AppealAccessStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AuthRepository {

    private val _cachedProfile = MutableStateFlow<UserProfile?>(null)

    override fun observeCachedProfile(): StateFlow<UserProfile?> = _cachedProfile.asStateFlow()

    override suspend fun restoreSession(): SessionRestoreResult = withContext(ioDispatcher) {
        val storedRefresh = tokenStorage.getRefreshToken()
        if (storedRefresh.isNullOrBlank()) {
            _cachedProfile.value = null
            return@withContext SessionRestoreResult.Unauthenticated
        }

        when (val refreshResult = tokenRefresher.refresh(emitSessionExpiredOnMissingToken = false)) {
            is AppResult.Error -> return@withContext mapRestoreError(refreshResult.error)
            is AppResult.Success -> Unit
        }

        when (val profileResult = fetchCurrentProfile()) {
            is AppResult.Success -> SessionRestoreResult.Authenticated(profileResult.data)
            is AppResult.Error -> {
                if (profileResult.error is DomainError.Unauthenticated) {
                    when (val retryRefresh = tokenRefresher.refresh(emitSessionExpiredOnMissingToken = false)) {
                        is AppResult.Error -> mapRestoreError(retryRefresh.error)
                        is AppResult.Success -> when (val retryProfile = fetchCurrentProfile()) {
                            is AppResult.Success -> SessionRestoreResult.Authenticated(retryProfile.data)
                            is AppResult.Error -> mapRestoreError(retryProfile.error)
                        }
                    }
                } else {
                    mapRestoreError(profileResult.error)
                }
            }
        }
    }

    override suspend fun sendRegistrationOtp(phone: String): AppResult<OtpChallenge> =
        safeCall {
            authApiService.sendRegistrationCode(SendOtpRequest(phone = phone.trim())).toDomain()
        }

    override suspend fun register(
        phone: String,
        challengeId: String,
        otp: String,
        password: String,
        displayName: String,
        termsVersion: String?,
        privacyVersion: String?,
        pushMarketing: Boolean?
    ): AppResult<RegistrationResult> = safeCall {
        val response = authApiService.register(
            RegisterRequest(
                phone = phone.trim(),
                challengeId = challengeId,
                otp = otp.trim(),
                password = password,
                displayName = displayName.trim(),
                termsVersion = termsVersion,
                privacyVersion = privacyVersion,
                pushMarketing = pushMarketing
            )
        )
        tokenStorage.saveTokens(
            accessToken = response.tokens.accessToken,
            accessTokenExpiresAt = response.tokens.accessTokenExpiresAt,
            refreshToken = response.tokens.refreshToken
        )
        RegistrationResult(
            userId = response.userId,
            phone = response.phone,
            tokens = response.tokens.toDomain()
        )
    }

    override suspend fun login(identifier: String, password: String): AppResult<AuthTokens> =
        safeCall {
            val response = authApiService.login(
                LoginRequest(identifier = identifier.trim(), password = password)
            )
            tokenStorage.saveTokens(
                accessToken = response.accessToken,
                accessTokenExpiresAt = response.accessTokenExpiresAt,
                refreshToken = response.refreshToken
            )
            response.toDomain()
        }.also { result ->
            when (result) {
                is AppResult.Success -> appealAccessStore.clear()
                is AppResult.Error -> appealAccessStore.remember(result.error)
            }
        }

    override suspend fun refreshSession(): AppResult<AuthTokens> = withContext(ioDispatcher) {
        tokenRefresher.refresh()
    }

    override suspend fun forgotPassword(identifier: String): AppResult<PasswordResetStartResult> =
        safeCall {
            val response = authApiService.forgotPassword(
                ForgotPasswordRequest(identifier = identifier.trim())
            )
            if (response.channel.equals("EMAIL", ignoreCase = true)) {
                PasswordResetStartResult.Email
            } else {
                PasswordResetStartResult.Sms(
                    challengeId = response.challengeId.orEmpty(),
                    expiresInSeconds = response.expiresInSeconds ?: 300L,
                    resendAfterSeconds = response.resendAfterSeconds ?: 60L
                )
            }
        }

    override suspend fun verifyResetOtp(
        challengeId: String,
        phone: String,
        otp: String
    ): AppResult<PasswordResetToken> = safeCall {
        authApiService.verifyResetCode(
            VerifyResetCodeRequest(
                challengeId = challengeId,
                phone = phone.trim(),
                otp = otp.trim()
            )
        ).toDomain()
    }

    override suspend fun resetPassword(resetToken: String, newPassword: String): AppResult<Unit> =
        withContext(ioDispatcher) {
            try {
                val response = authApiService.resetPassword(
                    ResetPasswordRequest(
                        resetToken = resetToken.trim(),
                        newPassword = newPassword
                    )
                )
                if (response.isSuccessful) {
                    tokenStorage.clear()
                    _cachedProfile.value = null
                    AppResult.Success(Unit)
                } else {
                    AppResult.Error(
                        errorMapper.mapHttpError(
                            statusCode = response.code(),
                            rawBody = response.errorBody()?.string(),
                            retryAfterHeader = response.headers()["Retry-After"],
                            fallbackMessage = response.message()
                        )
                    )
                }
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }

    override suspend fun logout() {
        withContext(ioDispatcher) {
            try {
                val refreshToken = tokenStorage.getRefreshToken()
                if (!refreshToken.isNullOrBlank()) {
                    val fcmToken = fcmTokenProvider.getCurrentToken()
                    runCatching {
                        authApiService.logout(
                            LogoutRequest(
                                refreshToken = refreshToken,
                                fcmToken = fcmToken
                            )
                        )
                    }
                }
            } finally {
                tokenStorage.clear()
                _cachedProfile.value = null
            }
        }
    }

    override suspend fun fetchCurrentProfile(): AppResult<UserProfile> = safeCall {
        val profile = userApiService.getProfile().toDomain()
        _cachedProfile.value = profile
        profile
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(ioDispatcher) {
            try {
                AppResult.Success(block())
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }

    private fun mapRestoreError(error: DomainError): SessionRestoreResult = when (error) {
        is DomainError.InvalidRefreshToken,
        is DomainError.RefreshTokenReused,
        is DomainError.Unauthenticated -> {
            _cachedProfile.value = null
            SessionRestoreResult.Unauthenticated
        }
        is DomainError.AccountSuspended -> {
            _cachedProfile.value = null
            SessionRestoreResult.Sanctioned(
                reason = error.reason,
                suspendedUntil = error.suspendedUntil,
                isBanned = false
            )
        }
        is DomainError.AccountBanned -> {
            _cachedProfile.value = null
            SessionRestoreResult.Sanctioned(
                reason = error.reason,
                suspendedUntil = null,
                isBanned = true
            )
        }
        is DomainError.Network -> SessionRestoreResult.NetworkError
        else -> {
            if (error is DomainError.Unknown && error.detail?.contains("IOException") == true) {
                SessionRestoreResult.NetworkError
            } else {
                SessionRestoreResult.NetworkError
            }
        }
    }
}

private fun OtpChallengeResponse.toDomain() = OtpChallenge(
    challengeId = challengeId,
    expiresInSeconds = expiresInSeconds,
    resendAfterSeconds = resendAfterSeconds
)

private fun TokenResponse.toDomain() = AuthTokens(
    tokenType = tokenType,
    accessToken = accessToken,
    accessTokenExpiresAt = accessTokenExpiresAt,
    refreshToken = refreshToken,
    refreshTokenExpiresAt = refreshTokenExpiresAt
)

private fun PasswordResetTokenResponse.toDomain() = PasswordResetToken(
    resetToken = resetToken,
    expiresAt = expiresAt
)

private fun ProfileResponse.toDomain() = UserProfile(
    id = id,
    phone = phone,
    email = email,
    displayName = displayName,
    avatarUrl = avatarUrl,
    role = role,
    status = status,
    areas = areas.map { area ->
        UserArea(
            id = area.id,
            label = area.label,
            localityName = area.localityName,
            status = area.status,
            active = area.active,
            expiresAt = area.expiresAt
        )
    },
    phoneVerified = phoneVerified,
    emailVerified = emailVerified,
    createdAt = createdAt,
    displayNameChangeAllowedAt = displayNameChangeAllowedAt,
    reputation = reputation?.let {
        UserReputation(
            score = it.score,
            tier = it.tier,
            reviewCount = it.reviewCount,
            completedCount = it.completedCount,
            responseRate = it.responseRate
        )
    }
)

