package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError

@OptIn(ExperimentalCoroutinesApi::class)
class PresignedUploaderTest {

    private lateinit var server: MockWebServer
    private lateinit var uploader: PresignedUploader

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        uploader = PresignedUploader(
            uploadClient = OkHttpClient(),
            ioDispatcher = UnconfinedTestDispatcher()
        )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `puts raw bytes with exact Content-Type header and no Authorization`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200))
        val payload = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

        val result = uploader.uploadBytes(
            uploadUrl = server.url("/avatars/test.jpg").toString(),
            bytes = payload,
            requiredHeaders = mapOf("Content-Type" to "image/jpeg")
        )

        assertTrue(result is AppResult.Success)
        val recorded = server.takeRequest()
        assertEquals("PUT", recorded.method)
        assertEquals("image/jpeg", recorded.getHeader("Content-Type"))
        assertNull(recorded.getHeader("Authorization"))
        assertArrayEquals(payload, recorded.body.readByteArray())
    }

    @Test
    fun `returns error when storage rejects upload`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("<Error><Code>SignatureDoesNotMatch</Code></Error>"))

        val result = uploader.uploadBytes(
            uploadUrl = server.url("/avatars/test.jpg").toString(),
            bytes = byteArrayOf(1, 2, 3),
            requiredHeaders = mapOf("Content-Type" to "image/jpeg")
        )

        assertTrue(result is AppResult.Error)
        assertEquals("UPLOAD_HTTP_403", ((result as AppResult.Error).error as DomainError.Unknown).code)
    }

    @Test
    fun `validates allowed mime types and 5MB limit`() {
        assertTrue(PresignedUploader.isAllowedImage("image/jpeg", 1024))
        assertTrue(PresignedUploader.isAllowedImage("image/png", PresignedUploader.MAX_IMAGE_BYTES))
        assertTrue(PresignedUploader.isAllowedImage("image/webp", 500))
        assertFalse(PresignedUploader.isAllowedImage("image/gif", 1024))
        assertFalse(PresignedUploader.isAllowedImage("image/jpeg", PresignedUploader.MAX_IMAGE_BYTES + 1))
        assertFalse(PresignedUploader.isAllowedImage("image/jpeg", 0))
        assertEquals("image/jpeg", PresignedUploader.normalizeContentType("image/jpg"))
        assertEquals("image/jpeg", PresignedUploader.normalizeContentType(null))
    }
}

