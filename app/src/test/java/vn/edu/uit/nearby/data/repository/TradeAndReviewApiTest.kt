package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ReputationApiService
import vn.edu.uit.nearby.data.remote.api.TransactionApiService
import vn.edu.uit.nearby.domain.model.ReviewInput

/** The requests and answers of the calls added in phase 1, against the shapes in openapi.yaml. */
class TradeAndReviewApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private lateinit var transactions: TransactionRepositoryImpl
    private lateinit var reputation: ReputationRepositoryImpl

    @BeforeEach
    fun setUp() {
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        val keys = object : IdempotencyKeyGenerator {
            override fun generate() = "key-1"
        }
        transactions = TransactionRepositoryImpl(
            retrofit.create(TransactionApiService::class.java), keys, ErrorMapper(json), Dispatchers.IO
        )
        reputation = ReputationRepositoryImpl(
            retrofit.create(ReputationApiService::class.java), ErrorMapper(json), Dispatchers.IO
        )
    }

    @AfterEach
    fun tearDown() = server.shutdown()

    private fun answer(body: String, code: Int = 200) = server.enqueue(
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
    )

    private val appointment =
        """{"id":"ap","proposedBy":"u1","meetAt":"2026-12-27T03:00:00Z","placeName":"UIT","status":"CANCELLED"}"""

    @Test
    fun `meeting commands carry an idempotency key`() = runTest {
        answer(appointment)
        answer(appointment)

        transactions.cancelAppointment("ap")
        transactions.reportNoShow("ap")

        listOf("cancel", "report-no-show").forEach { command ->
            val request = server.takeRequest()
            assertEquals("POST /api/v1/appointments/ap/$command HTTP/1.1", request.requestLine)
            assertEquals("key-1", request.getHeader("Idempotency-Key"))
        }
    }

    @Test
    fun `mark sold names the listing and buyer`() = runTest {
        answer(
            """{"summary":{"id":"t","listingId":"l","role":"SELLER","counterpartId":"b","status":"ACCEPTED",
            "price":1,"createdAt":"x","updatedAt":"x"},"saleMarkedAt":"2026-12-27T03:00:00Z","version":2,
            "appointments":[{"id":"ap","proposedBy":"u1","meetAt":"x","placeName":"UIT","status":"NO_SHOW_REPORTED",
            "noShowReportedBy":"b","contestDeadlineAt":"2026-12-29T03:00:00Z"}]}"""
        )

        val detail = (transactions.markSold("l", "b") as AppResult.Success).data

        assertEquals("2026-12-27T03:00:00Z", detail.saleMarkedAt)
        assertEquals("b", detail.noShowAppointment?.noShowReportedBy)
        val request = server.takeRequest()
        assertEquals("/api/v1/transactions/mark-sold", request.path)
        val body = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals(setOf("listingId", "buyerId"), body.keys)
    }

    @Test
    fun `deny sale sends the version and maps a closed window`() = runTest {
        answer("""{"code":"SALE_DENY_WINDOW_CLOSED"}""", code = 409)

        val result = transactions.denySale("t", 7) as AppResult.Error

        assertEquals("SALE_DENY_WINDOW_CLOSED", (result.error as DomainError.Conflict).code)
        val request = server.takeRequest()
        assertEquals("/api/v1/transactions/t/deny-sale", request.path)
        assertEquals("""{"version":7}""", request.body.readUtf8())
    }

    @Test
    fun `editing a review is a PATCH with the review version`() = runTest {
        answer("""{"id":"rv","stars":4,"status":"PENDING","version":3}""")

        transactions.editReview("rv", 2, ReviewInput(4, listOf("PUNCTUAL"), false, "  "))

        val request = server.takeRequest()
        assertEquals("PATCH /api/v1/reviews/rv HTTP/1.1", request.requestLine)
        val body = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("2", body.getValue("version").jsonPrimitive.content)
        assertNull(body["comment"])
    }

    @Test
    fun `public reviews page with the cursor and tolerate missing fields`() = runTest {
        answer(
            """{"items":[{"id":"r1","reviewer":{},"reviewerRole":"BUYER","stars":5,
            "positiveTags":[{"code":"PUNCTUAL","label":"Đúng giờ","polarity":"POSITIVE","appliesTo":"BOTH"}],
            "publishedAt":"2026-12-20T03:00:00Z"}],"nextCursor":"c2","hasMore":true}"""
        )

        val page = (reputation.getUserReviews("u", "c1") as AppResult.Success).data

        assertEquals("/api/v1/users/u/reviews?cursor=c1&limit=5", server.takeRequest().path)
        assertEquals("c2", page.nextCursor)
        assertEquals("Người dùng đã xoá", page.items.single().reviewerName)
        assertEquals(listOf("Đúng giờ"), page.items.single().positiveTags)
    }

    @Test
    fun `the trust panel gives the negative tag totals`() = runTest {
        answer("""{"score":50.0,"tier":"NEW","negativeFeedback":[{"code":"LATE","label":"Trễ hẹn","count":2}]}""")

        val feedback = (reputation.getMyNegativeFeedback() as AppResult.Success).data

        assertEquals("/api/v1/users/me/reputation", server.takeRequest().path)
        assertEquals(2, feedback.single().count)
    }
}
