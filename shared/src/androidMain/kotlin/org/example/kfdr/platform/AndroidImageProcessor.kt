package org.example.kfdr.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.kfdr.platform.ImageProcessor.Companion.FULL_LONG_EDGE
import org.example.kfdr.platform.ImageProcessor.Companion.FULL_QUALITY
import org.example.kfdr.platform.ImageProcessor.Companion.THUMB_LONG_EDGE
import org.example.kfdr.platform.ImageProcessor.Companion.THUMB_QUALITY
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class AndroidImageProcessor : ImageProcessor {
    override suspend fun process(jpeg: ByteArray): ProcessedPhoto = withContext(Dispatchers.Default) {
        val orientation = ExifInterface(ByteArrayInputStream(jpeg))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        val decoded = BitmapFactory.decodeByteArray(
            jpeg, 0, jpeg.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize(max(bounds.outWidth, bounds.outHeight)) },
        ) ?: error("Could not decode the captured photo")

        val full = decoded.transformed(orientation, FULL_LONG_EDGE)
        val thumb = full.transformed(ExifInterface.ORIENTATION_NORMAL, THUMB_LONG_EDGE)
        ProcessedPhoto(full.toJpeg(FULL_QUALITY), thumb.toJpeg(THUMB_QUALITY))
    }

    /** The largest power of two that still decodes at least [FULL_LONG_EDGE] px on the long edge. */
    private fun sampleSize(longEdge: Int): Int {
        var sample = 1
        while (longEdge / (sample * 2) >= FULL_LONG_EDGE) sample *= 2
        return sample
    }

    /** Applies the EXIF [orientation] and scales down so the long edge is at most [maxLongEdge]. */
    private fun Bitmap.transformed(orientation: Int, maxLongEdge: Int): Bitmap {
        val scale = minOf(1f, maxLongEdge.toFloat() / max(width, height))
        val matrix = Matrix().apply {
            postScale(scale, scale)
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
            }
        }
        if (matrix.isIdentity) return this
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }

    private fun Bitmap.toJpeg(quality: Int): ByteArray =
        ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
}
