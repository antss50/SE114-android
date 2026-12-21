package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.AuthApiService
import vn.edu.uit.nearby.data.remote.model.RefreshTokenRequest
import vn.edu.uit.nearby.domain.model.AuthTokens
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single-flight F4 refresh coordinator protected by a Mutex.
 * Parallel 401 callers wait on the mutex and reuse the rotated access token
 * so the backend never sees two refreshes with the same refresh token.
 */
@Singleton
class TokenRefresher @Inject constructor(
    private val authApiService: AuthApiService,
    private val tokenStorage: TokenStorage,
    private val errorMapper: ErrorMapper,
    private val sessionEventBus: SessionEventBus
) {
    private val mutex = Mutex()

    suspend fun refresh(
        failedAccessToken: String? = null,
        emitSessionExpiredOnMissingToken: Boolean = true
    ): AppResult<AuthTokens> = mutex.withLock {
        if (failedAccessToken != null) {
            val latestToken = tokenStorage.currentAccessToken()
            if (!latestToken.isNullOrBlank() && latestToken != failedAccessToken) {
                return@withLock AppResult.Success(
                    AuthTokens(
                        tokenType = "Bearer",
                        accessToken = latestToken,
                        accessTokenExpiresAt = tokenStorage.currentAccessTokenExpiresAt().orEmpty(),
                        refreshToken = tokenStorage.getRefreshToken().orEmpty(),
                        refreshTokenExpiresAt = ""
                    )
                )
            }
        }

        val refreshToken = tokenStorage.getRefreshToken()
        if (refreshToken.isNullOrBlank()) {
            tokenStorage.clear()
            if (emitSessionExpiredOnMissingToken) {
                sessionEventBus.emit(
                    SessionEvent.SessionExpired(SESSION_EXPIRED_MESSAGE)
                )
            }
            return@withLock AppResult.Error(DomainError.InvalidRefreshToken)
        }

        val response = try {
            authApiService.refresh(RefreshTokenRequest(refreshToken = refreshToken))
        } catch (_: IOException) {
            return@withLock AppResult.Error(DomainError.Network)
        } catch (t: Throwable) {
            return@withLock AppResult.Error(errorMapper.map(t))
        }

        if (response.isSuccessful) {
            val body = response.body()
                ?: return@withLock AppResult.Error(DomainError.Unknown(detail = "Empty refresh body"))
            tokenStorage.saveTokens(
                accessToken = body.accessToken,
                accessTokenExpiresAt = body.accessTokenExpiresAt,
                refreshToken = body.refreshToken
            )
            return@withLock AppResult.Success(
                AuthTokens(
                    tokenType = body.tokenType,
                    accessToken = body.accessToken,
                    accessTokenExpiresAt = body.accessTokenExpiresAt,
                    refreshToken = body.refreshToken,
                    refreshTokenExpiresAt = body.refreshTokenExpiresAt
                )
            )
        }

        val rawError = response.errorBody()?.string()
        val domainError = errorMapper.mapHttpError(
            statusCode = response.code(),
            rawBody = rawError,
            retryAfterHeader = response.headers()["Retry-After"],
            fallbackMessage = response.message()
        )

        when (domainError) {
            is DomainError.InvalidRefreshToken,
            is DomainError.RefreshTokenReused,
            is DomainError.Unauthenticated -> {
                tokenStorage.clear()
                sessionEventBus.emit(SessionEvent.SessionExpired(SESSION_EXPIRED_MESSAGE))
            }
            is DomainError.AccountSuspended -> {
                tokenStorage.clear()
                sessionEventBus.emit(
                    SessionEvent.AccountSanctioned(
                        reason = domainError.reason,
                        suspendedUntil = domainError.suspendedUntil,
                        isBanned = false
                    )
                )
            }
            is DomainError.AccountBanned -> {
                tokenStorage.clear()
                sessionEventBus.emit(
                    SessionEvent.AccountSanctioned(
                        reason = domainError.reason,
                        suspendedUntil = null,
                        isBanned = true
                    )
                )
            }
            else -> Unit
        }

        return@withLock AppResult.Error(domainError)
    }

    companion object {
        const val SESSION_EXPIRED_MESSAGE = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"
    }
}

