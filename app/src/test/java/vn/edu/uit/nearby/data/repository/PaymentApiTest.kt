package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.PaymentApiService
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput

/** Requests and answers of the payment API, with bodies taken from backend payment-api.md. */
class PaymentApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private lateinit var repo: PaymentRepositoryImpl

    @BeforeEach
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PaymentApiService::class.java)
        val keys = object : IdempotencyKeyGenerator {
            override fun generate() = "key-1"
        }
        repo = PaymentRepositoryImpl(api, keys, ErrorMapper(json), Dispatchers.IO)
    }

    @AfterEach
    fun tearDown() = server.shutdown()

    private fun answer(body: String, code: Int = 200) = server.enqueue(
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
    )

    private fun <T> AppResult<T>.value(): T = (this as AppResult.Success).data

    @Test
    fun `chooses a method with the version the buyer saw`() = runTest {
        answer(
            """{"transactionId":"t1","transactionVersion":4,"chosenMethod":"BANK_TRANSFER_QR","price":500000,
               "methodLocked":false,"livePaymentId":null,"paymentStatus":"NONE","options":[
               {"method":"BANK_TRANSFER_QR","enabled":false,"disabledReason":"SELLER_HAS_NO_PAYOUT_ACCOUNT",
                "price":500000,"fee":0,"total":500000}]}"""
        )

        val options = repo.chooseMethod("t1", PaymentMethod.BANK_TRANSFER_QR, 3).value()

        assertEquals(4, options.transactionVersion)
        assertEquals("SELLER_HAS_NO_PAYOUT_ACCOUNT", options.option(PaymentMethod.BANK_TRANSFER_QR)?.disabledReason)
        val request = server.takeRequest()
        assertEquals("PUT /api/v1/transactions/t1/payment-method", "${request.method} ${request.path}")
        assertEquals("""{"method":"BANK_TRANSFER_QR","version":3}""", request.body.readUtf8())
    }

    @Test
    fun `issues a code with an idempotency key`() = runTest {
        answer("""{"paymentId":"p1","qrPayload":"0002","memo":"HL-A","amount":500000}""", code = 201)

        assertEquals("p1", repo.issueVietQr("t1").value())

        val request = server.takeRequest()
        assertEquals("POST /api/v1/transactions/t1/payments/vietqr", "${request.method} ${request.path}")
        assertEquals("key-1", request.getHeader("Idempotency-Key"))
    }

    @Test
    fun `reads the history of one role`() = runTest {
        answer(
            """{"items":[{"paymentId":"p1","transactionId":"t1","role":"PAYEE","method":"BANK_TRANSFER_QR",
               "status":"QR_ISSUED","provider":null,"amount":500000,"fee":0,"total":500000,"counterpartId":"u2",
               "counterpartName":"Lan","createdAt":"2026-12-01T03:00:00Z"}],"nextCursor":"c2","hasMore":true}"""
        )

        val page = repo.history(PaymentRole.PAYEE, null).value()

        assertEquals("c2", page.nextCursor)
        assertEquals(PaymentRole.PAYEE, page.items.single().role)
        assertEquals("/api/v1/payments?role=PAYEE", server.takeRequest().path)
    }

    @Test
    fun `no payout account is not an error`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        assertEquals(AppResult.Success(null), repo.payoutAccount())
    }

    @Test
    fun `a failed payout account read is an error`() = runTest {
        answer("""{"code":"UNAUTHENTICATED"}""", code = 401)

        assertEquals(AppResult.Error(DomainError.Unauthenticated), repo.payoutAccount())
    }

    @Test
    fun `saves the account and never prints its secrets`() = runTest {
        answer(
            """{"bankBin":"970436","bankName":"Vietcombank","maskedAccountNumber":"•••• 6789",
               "accountHolderName":"NGUYEN VAN A","payoutLockedUntil":null,"updatedAt":"2026-12-01T03:00:00Z"}"""
        )
        val input = PayoutAccountInput("970436", "0123456789", "Nguyễn Văn A", "secret123")

        assertEquals(
            PayoutAccount("970436", "Vietcombank", "•••• 6789", "NGUYEN VAN A"),
            repo.savePayoutAccount(input).value()
        )
        assertEquals(
            """{"bankBin":"970436","accountNumber":"0123456789","accountHolderName":"Nguyễn Văn A","password":"secret123"}""",
            server.takeRequest().body.readUtf8()
        )
        assertFalse("0123456789" in input.toString() || "secret123" in input.toString())
    }
}
