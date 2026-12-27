package vn.edu.uit.nearby.ui.chat.detail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.network.PresignedUploader
import java.io.ByteArrayOutputStream

internal class PickedImage(val contentType: String?, val bytes: ByteArray?)

private const val MAX_SIDE = 2_048
private const val JPEG_QUALITY = 85

/** Reads a picked image. HEIC and photos over the size limit are converted to a smaller JPEG first. */
internal suspend fun readChatImage(context: Context, uri: Uri): PickedImage = withContext(Dispatchers.IO) {
    val type = context.contentResolver.getType(uri)
    val original = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
    if (original == null || PresignedUploader.isAllowedImage(type, original.size.toLong())) {
        return@withContext PickedImage(type, original)
    }
    val jpeg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) convertToJpeg(context, uri) else null
    if (jpeg != null) PickedImage("image/jpeg", jpeg) else PickedImage(type, original)
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
private fun convertToJpeg(context: Context, uri: Uri): ByteArray? = runCatching {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val longest = maxOf(info.size.width, info.size.height)
        if (longest > MAX_SIDE) {
            decoder.setTargetSize(
                (info.size.width.toLong() * MAX_SIDE / longest).toInt().coerceAtLeast(1),
                (info.size.height.toLong() * MAX_SIDE / longest).toInt().coerceAtLeast(1)
            )
        }
    }
    ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        bitmap.recycle()
        out.toByteArray()
    }
}.getOrNull()
