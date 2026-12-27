package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import vn.edu.uit.nearby.core.storage.TokenStorage
import javax.inject.Inject

/**
 * Attaches the Bearer access token to protected API requests, excluding /api/v1/auth/...
 * and external storage URLs. Proactively refreshes tokens expiring within 60 seconds (F4).
 */
class AuthInterceptor @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val tokenRefresher: TokenRefresher
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        if (!path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")) {
            return chain.proceed(request)
        }

        request.tag(AppealToken::class.java)?.let { appeal ->
            return chain.proceed(request.newBuilder().header("Authorization", "Bearer ${appeal.value}").build())
        }

        val currentToken = tokenStorage.currentAccessToken()
        if (currentToken != null && tokenStorage.isAccessTokenExpiringSoon(PROACTIVE_REFRESH_WINDOW_SECONDS)) {
            runBlocking {
                tokenRefresher.refresh(
                    failedAccessToken = currentToken,
                    emitSessionExpiredOnMissingToken = false
                )
            }
        }

        val token = tokenStorage.currentAccessToken() ?: return chain.proceed(request)
        val authenticatedRequest = request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authenticatedRequest)
    }

    companion object {
        private const val PROACTIVE_REFRESH_WINDOW_SECONDS = 60L
    }
}
