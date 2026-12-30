package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import vn.edu.uit.nearby.core.common.AppResult
import javax.inject.Inject

/**
 * Handles 401 responses via single-flight refresh (F4) and retries the original call once.
 */
class TokenAuthenticator @Inject constructor(
    private val tokenRefresher: TokenRefresher
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (!path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")) {
            return null
        }

        if (response.request.tag(AppealToken::class.java) != null) return null

        if (response.request.header(RETRY_HEADER) != null || responseCount(response) >= 2) {
            return null
        }

        val failedToken = response.request.header("Authorization")
            ?.removePrefix("Bearer ")
            ?.trim()

        val refreshResult = runBlocking {
            tokenRefresher.refresh(failedAccessToken = failedToken)
        }

        return when (refreshResult) {
            is AppResult.Success -> response.request.newBuilder()
                .header("Authorization", "Bearer ${refreshResult.data.accessToken}")
                .header(RETRY_HEADER, "1")
                .build()
            is AppResult.Error -> null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        private const val RETRY_HEADER = "X-Auth-Retry"
    }
}

