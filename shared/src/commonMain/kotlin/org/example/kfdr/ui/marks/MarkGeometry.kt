package org.example.kfdr.ui.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.example.kfdr.model.Mark

/** Where an image of [image] size lands when fitted, centred, inside [box] (like `ContentScale.Fit`). */
fun fitRect(image: Size, box: Size): Rect {
    if (image.width <= 0f || image.height <= 0f) return Rect.Zero
    val scale = minOf(box.width / image.width, box.height / image.height)
    val w = image.width * scale
    val h = image.height * scale
    return Rect(Offset((box.width - w) / 2f, (box.height - h) / 2f), Size(w, h))
}

/** Screen point → image fractions (0..1), or null if [point] is outside [rect]. */
fun toImageFraction(point: Offset, rect: Rect): Offset? {
    if (rect.isEmpty || !rect.containsInclusive(point)) return null
    return Offset((point.x - rect.left) / rect.width, (point.y - rect.top) / rect.height)
}

/** Screen point → image fractions, clamped onto the image. */
fun toClampedImageFraction(point: Offset, rect: Rect): Offset = Offset(
    ((point.x - rect.left) / rect.width).coerceIn(0f, 1f),
    ((point.y - rect.top) / rect.height).coerceIn(0f, 1f),
)

/** Image fractions → screen point. */
fun fromImageFraction(x: Float, y: Float, rect: Rect) = Offset(rect.left + x * rect.width, rect.top + y * rect.height)

private fun Rect.containsInclusive(p: Offset) = p.x in left..right && p.y in top..bottom

/**
 * Turns a finished gesture into a mark: a movement shorter than [thresholdPx] is a tap (a dot),
 * anything longer is a drag (an arrow from [start] to [end]). Gestures starting outside the image are
 * ignored; an arrow's head is clamped onto the image.
 */
fun gestureToMark(start: Offset, end: Offset, rect: Rect, thresholdPx: Float): Mark? {
    val tail = toImageFraction(start, rect) ?: return null
    if ((end - start).getDistance() < thresholdPx) return Mark.Dot(tail.x, tail.y)
    val head = toClampedImageFraction(end, rect)
    return Mark.Arrow(tail.x, tail.y, head.x, head.y)
}
