package vn.edu.uit.nearby.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.AuthInterceptor
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.core.network.TokenAuthenticator
import vn.edu.uit.nearby.core.network.TokenRefresher
import vn.edu.uit.nearby.core.storage.AppealAccessStore
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ModerationApiService
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportTarget

/** Requests and answers of the moderation API, through the app's real auth interceptor. */
class ModerationApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private val tokens = FakeTokenStorage("session")
    private val appealAccess = AppealAccessStore()
    private val refresher = mockk<TokenRefresher>()
    private val uploader = mockk<PresignedUploader> {
        coEvery { uploadBytes(any(), any(), any()) } returns AppResult.Success(Unit)
    }
    private lateinit var repo: ModerationRepositoryImpl

    @BeforeEach
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokens, refresher))
            .authenticator(TokenAuthenticator(refresher))
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ModerationApiService::class.java)
        repo = ModerationRepositoryImpl(api, uploader, tokens, appealAccess, ErrorMapper(json), Dispatchers.IO)
    }

    @AfterEach
    fun tearDown() = server.shutdown()

    private fun answer(body: String, code: Int = 200) = server.enqueue(
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
    )

    private fun sentBody() = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject

    private fun suspended(sanctionId: String?, token: String?) = DomainError.AccountSuspended(
        reason = "Spam",
        suspendedUntil = null,
        sanctionId = sanctionId,
        appealDeadline = null,
        appealToken = token,
        appealTokenExpiresAt = null
    )

    @Test
    fun `reports a message by its number`() = runTest {
        answer("""{"id":"r1"}""", 201)

        val result = repo.report(ReportInput(ReportTarget.MESSAGE, "42", 3, null, listOf("p1")))

        assertEquals(AppResult.Success(Unit), result)
        val body = sentBody()
        assertEquals("42", body.getValue("targetId").jsonPrimitive.content)
        assertEquals(setOf("targetType", "targetId", "reasonId", "evidenceImageIds"), body.keys)
    }

    @ParameterizedTest
    @CsvSource("TRANSACTION,transactionId", "REVIEW,reviewId", "NO_SHOW,appointmentId")
    fun `a dispute names only its own subject`(type: DisputeType, field: String) = runTest {
        answer("""{"id":"d1","type":"$type","raisedBy":"me","status":"OPEN","createdAt":"x"}""", 201)

        repo.openDispute(DisputeInput(type, "id-1", "OTHER", "Mô tả", emptyList()))

        val body = sentBody()
        assertEquals("id-1", body.getValue(field).jsonPrimitive.content)
        assertEquals(1, body.keys.count { it in setOf("transactionId", "reviewId", "appointmentId") })
    }

    @Test
    fun `uploads a photo and returns its id`() = runTest {
        answer("""{"imageId":"p1","uploadUrl":"http://s/x","uploadMethod":"PUT","contentType":"image/jpeg"}""", 201)
        answer("""{"imageId":"p1","status":"READY"}""")

        assertEquals(AppResult.Success("p1"), repo.uploadPhoto("image/jpg", ByteArray(3)))

        coVerify { uploader.uploadBytes("http://s/x", any(), mapOf("Content-Type" to "image/jpeg")) }
        assertEquals("3", sentBody().getValue("sizeBytes").jsonPrimitive.content)
        assertEquals("/api/v1/evidence-images/p1/complete", server.takeRequest().path)
    }

    @Test
    fun `refuses a file that is not a photo without calling the server`() = runTest {
        assertEquals(AppResult.Error(DomainError.InvalidImage), repo.uploadPhoto("application/pdf", ByteArray(3)))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `the last page has no cursor`() = runTest {
        answer("""{"items":[{"id":"r1","targetType":"USER","status":"OPEN","createdAt":"x"}],"nextCursor":"c","hasMore":false}""")

        val page = (repo.myReports("prev") as AppResult.Success).data

        assertNull(page.nextCursor)
        assertEquals("/api/v1/reports/mine?cursor=prev", server.takeRequest().path)
    }

    @Test
    fun `a locked-out user appeals with the appeal token`() = runTest {
        tokens.clear()
        appealAccess.remember(suspended("s1", "appeal"))
        answer("""{"id":"a1"}""", 201)

        assertEquals("s1", repo.refusedSignInSanctionId())
        assertEquals(AppResult.Success(Unit), repo.appeal("s1", "Nhầm"))

        assertEquals("Bearer appeal", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `an expired appeal token never refreshes the session`() = runTest {
        tokens.clear()
        appealAccess.remember(suspended("s1", "appeal"))
        answer("""{"status":401,"code":"UNAUTHENTICATED"}""", 401)

        assertEquals(AppResult.Error(DomainError.Unauthenticated), repo.sanction("s1"))

        assertEquals(1, server.requestCount)
        coVerify(exactly = 0) { refresher.refresh(any(), any()) }
    }

    @Test
    fun `a signed-in user appeals a warning with the session token`() = runTest {
        appealAccess.remember(suspended("s1", "appeal"))
        answer("""{"id":"a1"}""", 201)

        repo.appeal("s1", "Nhầm")

        assertEquals("Bearer session", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `a refusal without a token replaces the earlier access`() {
        appealAccess.remember(suspended("s1", "appeal"))
        appealAccess.remember(DomainError.InvalidCredentials)
        assertEquals("s1", repo.refusedSignInSanctionId())

        appealAccess.remember(suspended("s2", null))
        assertNull(repo.refusedSignInSanctionId())
    }
}
