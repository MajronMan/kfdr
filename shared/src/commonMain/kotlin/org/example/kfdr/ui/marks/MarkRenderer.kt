package org.example.kfdr.ui.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.example.kfdr.model.Mark
import org.example.kfdr.ui.theme.Palette
import kotlin.math.max

/**
 * Marks drawn as drafting callouts. A tap is a dot on the spot, a drag is an arrow with a slender
 * filled head; each mark carries its position number on a shelf at the end of a leader, numbered
 * in the order the marks were made. A thin white edge keeps every line readable on any photo.
 */
val MarkColor = Palette.Red
private val EdgeColor = Color.White

// Proportions of the photo's shorter side.
private const val DOT_RADIUS = 0.019f
private const val SHAFT = 0.008f
private const val EDGE = 0.005f
private const val HEAD_LENGTH = 0.07f
private const val HEAD_HALF_WIDTH = 0.016f
private const val LEADER = 0.0045f
private const val LEADER_LENGTH = 0.09f
private const val NUMBER_SIZE = 0.05f

/** Draws [marks] over an image occupying [rect], numbered with [numbers] in [numberStyle]. */
fun DrawScope.drawMarks(marks: List<Mark>, rect: Rect, numbers: TextMeasurer, numberStyle: TextStyle) {
    if (rect.isEmpty) return
    val s = rect.minDimension
    marks.forEachIndexed { i, mark ->
        when (mark) {
            is Mark.Dot -> {
                val spot = fromImageFraction(mark.x, mark.y, rect)
                drawCallout(spot, away = Offset(1f, -1f), gap = (DOT_RADIUS + EDGE) * s, number = i + 1, rect, numbers, numberStyle)
                drawDot(spot, s)
            }
            is Mark.Arrow -> {
                val tail = fromImageFraction(mark.x1, mark.y1, rect)
                val head = fromImageFraction(mark.x2, mark.y2, rect)
                // The leader leaves the tail on the side away from the head, so it never crosses the shaft.
                val away = Offset(if (head.x > tail.x) -1f else 1f, if (head.y > tail.y) -1f else 1f)
                drawCallout(tail, away, gap = 0f, number = i + 1, rect, numbers, numberStyle)
                drawArrow(tail, head, s)
            }
        }
    }
}

private fun DrawScope.drawDot(center: Offset, s: Float) {
    drawCircle(EdgeColor, (DOT_RADIUS + EDGE) * s, center)
    drawCircle(MarkColor, DOT_RADIUS * s, center)
}

/** A line from [tail] to [head] ending in a slender filled drafting arrowhead. Screen coordinates. */
fun DrawScope.drawArrow(tail: Offset, head: Offset, s: Float) {
    val vector = head - tail
    val length = vector.getDistance()
    if (length < 1f) return
    val dir = vector / length
    val normal = Offset(-dir.y, dir.x)
    val headLength = minOf(HEAD_LENGTH * s, 0.6f * length)
    val headHalfWidth = headLength * (HEAD_HALF_WIDTH / HEAD_LENGTH)
    val base = head - dir * headLength
    val shaftEnd = head - dir * (headLength * 0.7f)
    val point = Path().apply {
        moveTo(head.x, head.y)
        (base + normal * headHalfWidth).let { lineTo(it.x, it.y) }
        (base - normal * headHalfWidth).let { lineTo(it.x, it.y) }
        close()
    }
    val edge = 2 * EDGE * s
    drawLine(EdgeColor, tail, shaftEnd, (SHAFT + 2 * EDGE) * s, cap = StrokeCap.Round)
    drawPath(point, EdgeColor, style = Stroke(edge, join = StrokeJoin.Miter))
    drawLine(MarkColor, tail, shaftEnd, SHAFT * s, cap = StrokeCap.Round)
    drawPath(point, MarkColor)
}

/**
 * A leader from [anchor] at 45° towards [away] (flipped to stay on the photo), a horizontal shelf,
 * and [number] written above the shelf.
 */
private fun DrawScope.drawCallout(
    anchor: Offset,
    away: Offset,
    gap: Float,
    number: Int,
    rect: Rect,
    numbers: TextMeasurer,
    numberStyle: TextStyle,
) {
    val s = rect.minDimension
    val fontPx = max(NUMBER_SIZE * s, 15.sp.toPx())
    val text = numbers.measure("$number", numberStyle.copy(fontSize = fontPx.toSp(), lineHeight = fontPx.toSp()))
    val shelf = max(text.size.width + 0.03f * s, 0.06f * s)
    val reach = LEADER_LENGTH * s * 0.7071f
    val lift = text.size.height + 0.006f * s

    var sx = away.x
    var sy = away.y
    if (anchor.x + sx * (reach + shelf) !in rect.left..rect.right) sx = -sx
    if (sy < 0 && anchor.y - reach - lift < rect.top) sy = 1f
    if (sy > 0 && anchor.y + reach > rect.bottom) sy = -1f

    val dir = Offset(sx, sy) * 0.7071f
    val start = anchor + dir * gap
    val knee = anchor + Offset(sx * reach, sy * reach)
    val end = knee + Offset(sx * shelf, 0f)
    val leader = Path().apply {
        moveTo(start.x, start.y)
        lineTo(knee.x, knee.y)
        lineTo(end.x, end.y)
    }
    val width = max(LEADER * s, 1.2.dp.toPx())
    drawPath(leader, EdgeColor, style = Stroke(width + 2 * EDGE * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(leader, MarkColor, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    val topLeft = Offset((knee.x + end.x - text.size.width) / 2f, knee.y - lift)
    // The halo, then the figure. Fill must be named: a paragraph keeps the last draw style it was given.
    drawText(text, color = EdgeColor, topLeft = topLeft, drawStyle = Stroke(max(1.6f * EDGE * s, 3.dp.toPx()), join = StrokeJoin.Round))
    drawText(text, color = MarkColor, topLeft = topLeft, drawStyle = Fill)
}
