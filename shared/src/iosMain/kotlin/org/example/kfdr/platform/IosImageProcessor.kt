package org.example.kfdr.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.kfdr.platform.ImageProcessor.Companion.FULL_LONG_EDGE
import org.example.kfdr.platform.ImageProcessor.Companion.FULL_QUALITY
import org.example.kfdr.platform.ImageProcessor.Companion.THUMB_LONG_EDGE
import org.example.kfdr.platform.ImageProcessor.Companion.THUMB_QUALITY
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import kotlin.math.floor
import kotlin.math.max

@OptIn(ExperimentalForeignApi::class)
class IosImageProcessor : ImageProcessor {
    override suspend fun process(jpeg: ByteArray): ProcessedPhoto = withContext(Dispatchers.Default) {
        val image = UIImage.imageWithData(jpeg.toNSData()) ?: error("Could not decode the captured photo")
        ProcessedPhoto(
            full = render(image, FULL_LONG_EDGE, FULL_QUALITY),
            thumb = render(image, THUMB_LONG_EDGE, THUMB_QUALITY),
        )
    }

    /**
     * Redraws [image] upright (drawing applies its orientation) at most [maxLongEdge] px on the long
     * edge, at scale 1 so points are pixels, and encodes it as JPEG without the original metadata.
     */
    private fun render(image: UIImage, maxLongEdge: Int, quality: Int): ByteArray {
        val (w, h) = image.size.useContents { width to height }
        val scale = minOf(1.0, maxLongEdge / max(w, h))
        val tw = floor(w * scale).coerceAtLeast(1.0)
        val th = floor(h * scale).coerceAtLeast(1.0)
        val format = UIGraphicsImageRendererFormat.preferredFormat().apply {
            setScale(1.0)
            setOpaque(true)
        }
        val renderer = UIGraphicsImageRenderer(size = CGSizeMake(tw, th), format = format)
        val data = renderer.JPEGDataWithCompressionQuality(quality / 100.0) { _ ->
            image.drawInRect(CGRectMake(0.0, 0.0, tw, th))
        }
        return data.toByteArray()
    }
}
