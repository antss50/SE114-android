package vn.edu.uit.nearby.core.storage

import kotlinx.coroutines.flow.StateFlow

interface TokenStorage {
    val accessToken: StateFlow<String?>

    fun currentAccessToken(): String?

    fun currentAccessTokenExpiresAt(): String?

    fun isAccessTokenExpiringSoon(
        thresholdSeconds: Long = 60L,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun saveTokens(
        accessToken: String,
        accessTokenExpiresAt: String,
        refreshToken: String
    )

    suspend fun getRefreshToken(): String?

    suspend fun clear()
}

