package vn.edu.uit.nearby.data.repository

import io.mockk.coEvery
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
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.core.storage.DeviceIdStore
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ChatApiService
import vn.edu.uit.nearby.data.remote.api.NotificationApiService
import vn.edu.uit.nearby.domain.model.MessageContent
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage

/** Requests and answers of the chat API, against the shapes in openapi.yaml. */
class ChatAndNotificationApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private lateinit var chat: ChatRepositoryImpl
    private lateinit var notifications: NotificationRepositoryImpl

    @BeforeEach
    fun setUp() {
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        val deviceIds = mockk<DeviceIdStore> { coEvery { get() } returns "device-1" }
        val uploader = mockk<PresignedUploader> {
            coEvery { uploadBytes(any(), any(), any()) } returns AppResult.Success(Unit)
        }
        chat = ChatRepositoryImpl(retrofit.create(ChatApiService::class.java), uploader, ErrorMapper(json), Dispatchers.IO)
        notifications = NotificationRepositoryImpl(
            retrofit.create(NotificationApiService::class.java), deviceIds, ErrorMapper(json), Dispatchers.IO
        )
    }

    @AfterEach
    fun tearDown() = server.shutdown()

    private fun answer(body: String, code: Int = 200) = server.enqueue(
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)
    )

    private fun <T> AppResult<T>.value(): T = (this as AppResult.Success).data

    @Test
    fun `reads every kind of message`() = runTest {
        val rest = ""","conversationId":"c1","createdAt":"2026-12-27T03:00:00Z"}"""
        answer(
            """[{"id":1,"type":"TEXT","senderId":"u1","body":"Chào"$rest,
            {"id":2,"type":"IMAGE","senderId":"u1","images":[{"url":"u","thumbnailUrl":"t","width":1,"height":1}]$rest,
            {"id":3,"type":"LOCATION","senderId":"u1","location":{"latitude":10.8,"longitude":106.7,"placeName":"UIT"}$rest,
            {"id":4,"type":"SYSTEM","body":"Đã giữ chỗ","system":{"kind":"X","facts":{"transactionId":"tx"}}$rest]"""
        )

        val messages = chat.getMessages("c1", beforeId = 9).value()

        assertEquals("/api/v1/conversations/c1/messages?before=9&limit=30", server.takeRequest().path)
        assertEquals(MessageContent.Text("Chào"), messages[0].content)
        assertEquals("t", (messages[1].content as MessageContent.Images).images.single().thumbnailUrl)
        assertEquals(MessageContent.Location(10.8, 106.7, "UIT"), messages[2].content)
        assertEquals(MessageContent.System("Đã giữ chỗ", "tx"), messages[3].content)
        assertNull(messages[3].senderId)
    }

    @Test
    fun `sends only the fields of the message type`() = runTest {
        answer("""{"id":7,"conversationId":"c1","senderId":"me","type":"TEXT","body":"a","clientMsgId":"k","createdAt":"x"}""", 201)

        val stored = chat.sendMessage(OutgoingMessage("k", "c1", OutgoingContent.Text("a"))).value()

        val body = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals(setOf("clientMsgId", "type", "body"), body.keys)
        assertEquals("k", stored.clientMsgId)
    }

    @Test
    fun `maps a closed conversation`() = runTest {
        answer("""{"status":409,"code":"CONVERSATION_CLOSED"}""", 409)

        val result = chat.sendMessage(OutgoingMessage("k", "c1", OutgoingContent.Text("a")))

        assertEquals(DomainError.ConversationClosed, (result as AppResult.Error).error)
    }

    @Test
    fun `a failed read command is an error`() = runTest {
        answer("""{"status":404,"code":"CONVERSATION_NOT_FOUND"}""", 404)

        val result = chat.markRead("c1", 5)

        assertEquals("CONVERSATION_NOT_FOUND", ((result as AppResult.Error).error as DomainError.NotFound).code)
    }

    @Test
    fun `an image is usable only after the server processed it`() = runTest {
        answer("""{"imageId":"i1","uploadUrl":"http://x/up","contentType":"image/jpeg"}""")
        answer("""{"imageId":"i1","status":"UPLOADING"}""", 202)
        answer("""{"imageId":"i1","status":"READY"}""")

        assertEquals("i1", chat.uploadImage("c1", "image/jpeg", ByteArray(10)).value())
    }

    @Test
    fun `a rejected image is an error`() = runTest {
        answer("""{"imageId":"i1","uploadUrl":"http://x/up","contentType":"image/jpeg"}""")
        answer("""{"imageId":"i1","status":"REJECTED","rejectReason":"DECODE_ERROR"}""", 202)

        val result = chat.uploadImage("c1", "image/jpeg", ByteArray(10))

        assertEquals(DomainError.ImageInvalid, (result as AppResult.Error).error)
    }

    @Test
    fun `an unsupported image never reaches the server`() = runTest {
        val result = chat.uploadImage("c1", "image/heic", ByteArray(10))

        assertEquals(DomainError.InvalidImage, (result as AppResult.Error).error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `registers the device under its installation id`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        notifications.registerDevice("fcm").value()

        val request = server.takeRequest()
        assertEquals("PUT /api/v1/devices/device-1 HTTP/1.1", request.requestLine)
        val body = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("ANDROID", body.getValue("platform").jsonPrimitive.content)
        assertEquals("fcm", body.getValue("fcmToken").jsonPrimitive.content)
    }

    @Test
    fun `preferences keep their version in the update`() = runTest {
        val body = """{"chatPush":true,"tradePush":true,"keywordAlertPush":true,"marketingPush":false,"systemPush":true,
            "dndEnabled":false,"dndStart":"22:00","dndEnd":"07:00","timeZone":"Asia/Ho_Chi_Minh",
            "marketingConsentGranted":true,"version":3}"""
        answer(body)
        answer(body)

        notifications.updatePreferences(notifications.getPreferences().value()).value()

        server.takeRequest()
        val sent = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals("3", sent.getValue("version").jsonPrimitive.content)
        assertEquals("22:00", sent.getValue("dndStart").jsonPrimitive.content)
        assertNull(sent["marketingConsentGranted"])
    }
}
