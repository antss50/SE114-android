package vn.edu.uit.nearby.ui.payment

import android.graphics.BitmapFactory
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class SaveQrTest {

    @Test
    fun savedCodeIsAReadablePictureInTheGallery() {
        assumeTrue(canSaveQr)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "HL-TEST-${System.nanoTime()}"
        val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val where = "${MediaStore.Images.Media.DISPLAY_NAME} = ?"
        val args = arrayOf("$name.png")
        try {
            assertTrue(saveQrToGallery(context, "0002010102123854", name))
            context.contentResolver.query(images, arrayOf(MediaStore.Images.Media._ID), where, args, null)!!.use { rows ->
                assertEquals(1, rows.count)
                rows.moveToFirst()
                val uri = android.content.ContentUris.withAppendedId(images, rows.getLong(0))
                val picture = context.contentResolver.openInputStream(uri).use(BitmapFactory::decodeStream)
                assertEquals(800, picture.width)
            }
        } finally {
            context.contentResolver.delete(images, where, args)
        }
    }
}
