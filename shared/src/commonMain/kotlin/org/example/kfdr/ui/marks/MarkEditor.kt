package org.example.kfdr.ui.marks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.text.rememberTextMeasurer
import org.example.kfdr.model.Mark
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.Palette

private val ImageBitmap.size get() = Size(width.toFloat(), height.toFloat())

/**
 * Draws [image] fitted and mounted as a drawing's view: a contour frame around the photo itself,
 * so the frame hugs the picture whatever its proportions. Leaves room for the frame inside the box.
 */
private fun DrawScope.drawFitted(image: ImageBitmap): Rect {
    val line = Lines.Contour.toPx()
    val inner = Size(size.width - 2 * line, size.height - 2 * line)
    val rect = fitRect(image.size, inner).translate(Offset(line, line))
    drawImage(
        image,
        dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
        dstSize = IntSize(rect.width.toInt(), rect.height.toInt()),
    )
    drawRect(Palette.Ink, rect.topLeft - Offset(line / 2, line / 2), Size(rect.width + line, rect.height + line), style = Stroke(line))
    return rect
}

/** [image] fitted into the available space, with [marks] drawn over it. */
@Composable
fun MarkedImage(image: ImageBitmap, marks: List<Mark>, modifier: Modifier = Modifier) {
    val numbers = rememberTextMeasurer()
    val numberStyle = Kfdr.type.annotation
    Canvas(modifier.semantics { contentDescription = describe(marks) }) {
        drawMarks(marks, drawFitted(image), numbers, numberStyle)
    }
}

/**
 * [MarkedImage] that marks a spot on tap and adds an arrow on drag, previewing the arrow while dragging.
 * [onAdd] receives each new mark; the caller owns the list (and its undo).
 */
@Composable
fun MarkEditor(image: ImageBitmap, marks: List<Mark>, onAdd: (Mark) -> Unit, modifier: Modifier = Modifier) {
    var drag by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    val currentOnAdd by rememberUpdatedState(onAdd)
    val numbers = rememberTextMeasurer()
    val numberStyle = Kfdr.type.annotation

    Canvas(
        modifier
            .semantics { contentDescription = "Photo. Tap to mark a spot, drag to add an arrow. ${describe(marks)}" }
            .pointerInput(image) {
                val threshold = 12.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val line = Lines.Contour.toPx()
                    val box = size.toSize()
                    val rect = fitRect(image.size, Size(box.width - 2 * line, box.height - 2 * line)).translate(Offset(line, line))
                    var last = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        last = change.position
                        change.consume()
                        if (!change.pressed) break
                        val dragging = drag != null || (last - down.position).getDistance() >= threshold
                        if (dragging && toImageFraction(down.position, rect) != null) drag = down.position to last
                    }
                    drag = null
                    gestureToMark(down.position, last, rect, threshold)?.let(currentOnAdd)
                }
            },
    ) {
        val rect = drawFitted(image)
        drawMarks(marks, rect, numbers, numberStyle)
        drag?.let { (start, end) ->
            val clampedEnd = toClampedImageFraction(end, rect).let { fromImageFraction(it.x, it.y, rect) }
            drawArrow(start, clampedEnd, rect.minDimension)
            // Where the finger is, as in the design.
            val ring = 26.dp.toPx()
            drawCircle(Palette.Ink.copy(alpha = 0.12f), ring, end)
            drawCircle(Palette.Ink.copy(alpha = 0.6f), ring, end, style = Stroke(Lines.Thin.toPx()))
        }
    }
}

private fun describe(marks: List<Mark>): String {
    val dots = marks.count { it is Mark.Dot }
    val arrows = marks.count { it is Mark.Arrow }
    return when {
        marks.isEmpty() -> "No marks."
        else -> listOfNotNull(
            dots.takeIf { it > 0 }?.let { if (it == 1) "1 dot" else "$it dots" },
            arrows.takeIf { it > 0 }?.let { if (it == 1) "1 arrow" else "$it arrows" },
        ).joinToString(" and ", postfix = ".")
    }
}
