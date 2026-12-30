package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.AuthApiService
import java.util.concurrent.atomic.AtomicInteger

class TokenAuthenticatorTest {

    private lateinit var server: MockWebServer
    private lateinit var tokenStorage: InMemoryTokenStorage
    private lateinit var sessionEventBus: SessionEventBus
    private lateinit var tokenRefresher: TokenRefresher
    private lateinit var client: OkHttpClient

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()

        tokenStorage = InMemoryTokenStorage()
        sessionEventBus = SessionEventBus()

        val authClient = OkHttpClient.Builder().build()
        val authRetrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(authClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        val authApi = authRetrofit.create(AuthApiService::class.java)

        tokenRefresher = TokenRefresher(
            authApiService = authApi,
            tokenStorage = tokenStorage,
            errorMapper = ErrorMapper(json),
            sessionEventBus = sessionEventBus
        )

        client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage, tokenRefresher))
            .authenticator(TokenAuthenticator(tokenRefresher))
            .build()
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `three parallel 401 responses trigger exactly one refresh and save rotated tokens`() = runTest {
        tokenStorage.saveTokens(
            accessToken = "expired-access",
            accessTokenExpiresAt = "2099-01-01T00:00:00Z",
            refreshToken = "refresh-v1"
        )

        val refreshCalls = AtomicInteger(0)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/refresh" -> {
                        refreshCalls.incrementAndGet()
                        Thread.sleep(60)
                        MockResponse()
                            .setResponseCode(200)
                            .addHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "tokenType": "Bearer",
                                  "accessToken": "fresh-access",
                                  "accessTokenExpiresAt": "2099-01-01T01:00:00Z",
                                  "refreshToken": "refresh-v2",
                                  "refreshTokenExpiresAt": "2099-02-01T00:00:00Z"
                                }
                                """.trimIndent()
                            )
                    }
                    "/api/v1/users/me" -> {
                        if (request.getHeader("Authorization") == "Bearer fresh-access") {
                            MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                        } else {
                            MockResponse()
                                .setResponseCode(401)
                                .setBody("""{"code":"UNAUTHENTICATED","status":401}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val codes = listOf(1, 2, 3).map {
            async(kotlinx.coroutines.Dispatchers.IO) {
                val req = Request.Builder()
                    .url(server.url("/api/v1/users/me"))
                    .get()
                    .build()
                client.newCall(req).execute().use { it.code }
            }
        }.awaitAll()

        assertEquals(listOf(200, 200, 200), codes)
        assertEquals(1, refreshCalls.get())
        assertEquals("fresh-access", tokenStorage.currentAccessToken())
        assertEquals("refresh-v2", tokenStorage.getRefreshToken())
    }

    @Test
    fun `REFRESH_TOKEN_REUSED clears tokens and emits SessionExpired`() = runTest {
        tokenStorage.saveTokens(
            accessToken = "old-access",
            accessTokenExpiresAt = "2099-01-01T00:00:00Z",
            refreshToken = "stolen-refresh"
        )

        val events = mutableListOf<SessionEvent>()
        val collectJob = launch {
            sessionEventBus.events.collect { events.add(it) }
        }
        testScheduler.advanceUntilIdle()

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/refresh" -> MockResponse()
                        .setResponseCode(401)
                        .addHeader("Content-Type", "application/problem+json")
                        .setBody("""{"code":"REFRESH_TOKEN_REUSED","status":401}""")
                    "/api/v1/users/me" -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"code":"UNAUTHENTICATED","status":401}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val req = Request.Builder().url(server.url("/api/v1/users/me")).get().build()
        val code = client.newCall(req).execute().use { it.code }
        testScheduler.advanceUntilIdle()

        assertEquals(401, code)
        assertNull(tokenStorage.currentAccessToken())
        assertNull(tokenStorage.getRefreshToken())
        assertTrue(events.any { it is SessionEvent.SessionExpired })
        collectJob.cancel()
    }

    @Test
    fun `ACCOUNT_SUSPENDED on refresh clears tokens and emits AccountSanctioned`() = runTest {
        tokenStorage.saveTokens(
            accessToken = "old-access",
            accessTokenExpiresAt = "2099-01-01T00:00:00Z",
            refreshToken = "refresh-1"
        )

        val events = mutableListOf<SessionEvent>()
        val collectJob = launch {
            sessionEventBus.events.collect { events.add(it) }
        }
        testScheduler.advanceUntilIdle()

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/refresh" -> MockResponse()
                        .setResponseCode(403)
                        .addHeader("Content-Type", "application/problem+json")
                        .setBody(
                            """{"code":"ACCOUNT_SUSPENDED","status":403,"reason":"Spam","suspendedUntil":"2026-12-25T00:00:00Z"}"""
                        )
                    else -> MockResponse().setResponseCode(401)
                }
            }
        }

        val req = Request.Builder().url(server.url("/api/v1/users/me")).get().build()
        client.newCall(req).execute().use { it.code }
        testScheduler.advanceUntilIdle()

        assertNull(tokenStorage.currentAccessToken())
        val sanctioned = events.filterIsInstance<SessionEvent.AccountSanctioned>().firstOrNull()
        assertEquals("Spam", sanctioned?.reason)
        assertEquals("2026-12-25T00:00:00Z", sanctioned?.suspendedUntil)
        assertEquals(false, sanctioned?.isBanned)
        collectJob.cancel()
    }

    @Test
    fun `auth endpoints omit Authorization header and skip refresh`() = runTest {
        tokenStorage.saveTokens(
            accessToken = "active-access",
            accessTokenExpiresAt = "2099-01-01T00:00:00Z",
            refreshToken = "refresh-1"
        )

        var recordedAuthHeader: String? = "NOT_CHECKED"
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedAuthHeader = request.getHeader("Authorization")
                return MockResponse().setResponseCode(401)
            }
        }

        val req = Request.Builder().url(server.url("/api/v1/auth/login")).get().build()
        val code = client.newCall(req).execute().use { it.code }

        assertEquals(401, code)
        assertNull(recordedAuthHeader)
        assertEquals(1, server.requestCount)
    }

    private class InMemoryTokenStorage : TokenStorage {
        private val _accessToken = MutableStateFlow<String?>(null)
        override val accessToken: StateFlow<String?> = _accessToken.asStateFlow()
        private var expiresAt: String? = null
        private var refreshToken: String? = null

        override fun currentAccessToken(): String? = _accessToken.value
        override fun currentAccessTokenExpiresAt(): String? = expiresAt
        override fun isAccessTokenExpiringSoon(thresholdSeconds: Long, nowEpochMs: Long): Boolean = false

        override suspend fun saveTokens(
            accessToken: String,
            accessTokenExpiresAt: String,
            refreshToken: String
        ) {
            _accessToken.value = accessToken
            this.expiresAt = accessTokenExpiresAt
            this.refreshToken = refreshToken
        }

        override suspend fun getRefreshToken(): String? = refreshToken

        override suspend fun clear() {
            _accessToken.value = null
            expiresAt = null
            refreshToken = null
        }
    }
}

