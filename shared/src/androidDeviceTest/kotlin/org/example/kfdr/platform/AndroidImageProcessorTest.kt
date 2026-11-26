package org.example.kfdr.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidImageProcessorTest {
    /** A landscape [w]×[h] JPEG tagged "rotate 90", i.e. a portrait photo, with GPS in its EXIF. */
    private fun rotatedJpeg(w: Int, h: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "test.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "52/1,13/1,4692/100")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }
        return file.readBytes().also { file.delete() }
    }

    private fun sizeOf(jpeg: ByteArray): Pair<Int, Int> {
        val exif = ExifInterface(ByteArrayInputStream(jpeg))
        assertEquals(
            ExifInterface.ORIENTATION_UNDEFINED,
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED),
        )
        assertEquals(null, exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE), "GPS metadata must be dropped")
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, opts)
        return opts.outWidth to opts.outHeight
    }

    @Test
    fun rotatesUprightAndDownscales() = runTest {
        val out = AndroidImageProcessor().process(rotatedJpeg(4000, 3000))
        assertEquals(1200 to 1600, sizeOf(out.full))
        assertEquals(192 to 256, sizeOf(out.thumb))
    }

    @Test
    fun smallPhotosAreNotUpscaled() = runTest {
        val out = AndroidImageProcessor().process(rotatedJpeg(400, 200))
        assertEquals(200 to 400, sizeOf(out.full))
        assertEquals(128 to 256, sizeOf(out.thumb))
    }
}
