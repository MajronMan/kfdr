package org.example.kfdr.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.test.runTest
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIRectFill
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalForeignApi::class)
class IosImageProcessorTest {
    /** A landscape [w]×[h] JPEG whose EXIF says "rotate right", i.e. a portrait photo. */
    private fun rotatedJpeg(w: Double, h: Double): ByteArray {
        val format = UIGraphicsImageRendererFormat.preferredFormat().apply { setScale(1.0) }
        val pixels = UIGraphicsImageRenderer(size = CGSizeMake(w, h), format = format).imageWithActions { _ ->
            UIColor.redColor.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, w, h))
        }
        val oriented = UIImage.imageWithCGImage(pixels.CGImage, 1.0, UIImageOrientation.UIImageOrientationRight)
        return UIImageJPEGRepresentation(oriented, 0.9)!!.toByteArray()
    }

    private fun sizeOf(jpeg: ByteArray): Pair<Double, Double> {
        val image = UIImage.imageWithData(jpeg.toNSData())!!
        assertEquals(UIImageOrientation.UIImageOrientationUp, image.imageOrientation)
        return image.size.useContents { width to height }
    }

    @Test
    fun rotatesUprightAndDownscales() = runTest {
        val out = IosImageProcessor().process(rotatedJpeg(4000.0, 3000.0))
        assertEquals(1200.0 to 1600.0, sizeOf(out.full))
        assertEquals(192.0 to 256.0, sizeOf(out.thumb))
    }

    @Test
    fun smallPhotosAreNotUpscaled() = runTest {
        val out = IosImageProcessor().process(rotatedJpeg(400.0, 200.0))
        assertEquals(200.0 to 400.0, sizeOf(out.full))
        assertEquals(128.0 to 256.0, sizeOf(out.thumb))
    }
}
