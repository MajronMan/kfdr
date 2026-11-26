package org.example.kfdr.platform

class ProcessedPhoto(val full: ByteArray, val thumb: ByteArray)

/**
 * Turns a captured JPEG into what is stored: rotated upright per its EXIF orientation, long edge at
 * most [FULL_LONG_EDGE] px (and [THUMB_LONG_EDGE] for the thumbnail), re-encoded without metadata.
 */
interface ImageProcessor {
    suspend fun process(jpeg: ByteArray): ProcessedPhoto

    companion object {
        const val FULL_LONG_EDGE = 1600
        const val THUMB_LONG_EDGE = 256
        const val FULL_QUALITY = 85
        const val THUMB_QUALITY = 80
    }
}
