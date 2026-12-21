package vn.edu.uit.nearby.core.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.di.UploadClient
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uploads raw binary bytes directly to object storage (MinIO/S3) via a presigned PUT URL.
 * Uses a dedicated OkHttpClient without Authorization interceptors and sets RequestBody.contentType()
 * to null so OkHttp never appends a charset parameter that breaks the presigned signature.
 */
@Singleton
class PresignedUploader @Inject constructor(
    @UploadClient private val uploadClient: OkHttpClient,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun uploadBytes(
        uploadUrl: String,
        bytes: ByteArray,
        requiredHeaders: Map<String, String>
    ): AppResult<Unit> = withContext(ioDispatcher) {
        val rawBody = object : RequestBody() {
            override fun contentType(): MediaType? = null
            override fun contentLength(): Long = bytes.size.toLong()
            override fun writeTo(sink: BufferedSink) {
                sink.write(bytes)
            }
        }

        val requestBuilder = Request.Builder()
            .url(uploadUrl)
            .put(rawBody)

        requiredHeaders.forEach { (name, value) ->
            requestBuilder.header(name, value)
        }

        try {
            uploadClient.newCall(requestBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    AppResult.Success(Unit)
                } else {
                    AppResult.Error(
                        DomainError.Unknown(
                            code = "UPLOAD_HTTP_${response.code}",
                            detail = "Tải ảnh lên thất bại (HTTP ${response.code})."
                        )
                    )
                }
            }
        } catch (_: IOException) {
            AppResult.Error(DomainError.Network)
        } catch (t: Throwable) {
            AppResult.Error(DomainError.Unknown(detail = t.localizedMessage))
        }
    }

    companion object {
        const val MAX_IMAGE_BYTES: Long = 5_242_880L
        val ALLOWED_MIME_TYPES: Set<String> = setOf(
            "image/jpeg",
            "image/jpg",
            "image/pjpeg",
            "image/png",
            "image/webp"
        )

        fun normalizeContentType(mimeType: String?): String = when (mimeType?.trim()?.lowercase()) {
            "image/jpg", "image/pjpeg", null, "" -> "image/jpeg"
            else -> mimeType.trim().lowercase()
        }

        fun isAllowedImage(mimeType: String?, sizeBytes: Long): Boolean {
            if (sizeBytes <= 0L || sizeBytes > MAX_IMAGE_BYTES) return false
            val normalized = normalizeContentType(mimeType)
            return normalized in ALLOWED_MIME_TYPES
        }
    }
}

