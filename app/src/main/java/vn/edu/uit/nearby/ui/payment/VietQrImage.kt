package vn.edu.uit.nearby.ui.payment

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private const val QR_PIXELS = 800

/** Four modules of white around the code, as the QR standard asks. */
private const val QUIET_ZONE = 4

internal fun qrMatrix(payload: String): BitMatrix = QRCodeWriter().encode(
    payload,
    BarcodeFormat.QR_CODE,
    QR_PIXELS,
    QR_PIXELS,
    mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to QUIET_ZONE)
)

internal fun qrBitmap(payload: String): Bitmap {
    val matrix = qrMatrix(payload)
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        if (matrix[index % matrix.width, index / matrix.width]) Color.BLACK else Color.WHITE
    }
    return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}

/** Android 10 and later let an app add its own picture without a storage permission. */
internal val canSaveQr: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

/** Saves the code to the gallery, where a banking app on the same phone can pick it. */
@RequiresApi(Build.VERSION_CODES.Q)
internal fun saveQrToGallery(context: Context, payload: String, name: String): Boolean {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Nearby")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = runCatching { resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull()
        ?: return false
    val saved = runCatching {
        val written = resolver.openOutputStream(uri)?.use {
            qrBitmap(payload).compress(Bitmap.CompressFormat.PNG, 100, it)
        } == true
        written && resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) > 0
    }.getOrDefault(false)
    if (!saved) runCatching { resolver.delete(uri, null, null) }
    return saved
}
