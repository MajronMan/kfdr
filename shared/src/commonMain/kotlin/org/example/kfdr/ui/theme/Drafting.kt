package org.example.kfdr.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

// The drafting conventions every drawing in the app uses. Each one says something: hatching is a
// cut through solid material (put away), a dashed hidden line is an edge that isn't there now, a
// dash-dot centre line marks an axis, a dimension measures something real.

/** Dash-dot centre line, in dp: long dash, gap, dot, gap. */
fun Density.centreLine(): PathEffect =
    PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 2.5.dp.toPx(), 1.5.dp.toPx(), 2.5.dp.toPx()))

/** Dashed hidden line. */
fun Density.hiddenLine(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5.dp.toPx(), 2.dp.toPx()))

/** 45° section hatching inside [shape], [spacing] apart. */
fun DrawScope.hatch(shape: Path, color: Color = Palette.Ink, spacing: Float = 4.5.dp.toPx(), width: Float = Lines.Thin.toPx()) {
    val bounds = shape.getBounds()
    clipPath(shape) {
        var x = bounds.left - bounds.height
        while (x < bounds.right) {
            drawLine(color, Offset(x, bounds.bottom), Offset(x + bounds.height, bounds.top), width)
            x += spacing
        }
    }
}

fun DrawScope.hatchCircle(center: Offset, radius: Float, color: Color = Palette.Ink, spacing: Float = 4.5.dp.toPx()) =
    hatch(Path().apply { addOval(Rect(center, radius)) }, color, spacing)

fun DrawScope.hatchRect(rect: Rect, color: Color = Palette.Ink, spacing: Float = 4.5.dp.toPx()) =
    hatch(Path().apply { addRect(rect) }, color, spacing)

/** A slender filled drafting arrowhead with its point at [tip], pointing along [direction]. */
fun DrawScope.arrowhead(tip: Offset, direction: Offset, length: Float, color: Color, halfWidth: Float = length / 6f) {
    val d = direction.getDistance()
    if (d == 0f) return
    val dir = direction / d
    val normal = Offset(-dir.y, dir.x)
    val base = tip - dir * length
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        (base + normal * halfWidth).let { lineTo(it.x, it.y) }
        (base - normal * halfWidth).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, color)
}

/**
 * A dimension: two extension lines, the dimension line between them with arrowheads at both ends,
 * [value] written above it, and [start] and [end] under the extension lines. Used for the time an
 * item has been put away or out: |← 3 d →| from "stored 23.11" to "now".
 */
@Composable
fun DimensionLine(value: String, start: String, end: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Box(Modifier.fillMaxWidth().height(46.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val inset = 6.dp.toPx()
                val thin = Lines.Thin.toPx()
                val y = size.height - 10.dp.toPx()
                listOf(inset, size.width - inset).forEach { x ->
                    drawLine(Palette.Ink, Offset(x, 4.dp.toPx()), Offset(x, size.height), thin)
                }
                val head = 10.dp.toPx()
                drawLine(Palette.Ink, Offset(inset + head / 2, y), Offset(size.width - inset - head / 2, y), thin)
                arrowhead(Offset(inset, y), Offset(-1f, 0f), head, Palette.Ink)
                arrowhead(Offset(size.width - inset, y), Offset(1f, 0f), head, Palette.Ink)
            }
            Text(
                value,
                style = Kfdr.type.readout,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
            Text(start, style = Kfdr.type.small)
            Spacer(Modifier.weight(1f))
            Text(end, style = Kfdr.type.small)
        }
    }
}

/**
 * The empty list's illustration: a drawer drawn in section (walls hatched), the centre line through
 * the one thing in it, and a leader to position 1.
 */
@Composable
fun DrawerSection(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val numberStyle = Kfdr.type.annotation
    Canvas(modifier.clearAndSetSemantics { }) {
        // Drawn on a 280 x 150 grid, scaled to fit.
        val u = minOf(size.width / 280f, size.height / 150f)
        val ox = (size.width - 280f * u) / 2f
        val oy = (size.height - 150f * u) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
        val contour = Lines.Contour.toPx()
        val thin = Lines.Thin.toPx()

        // Front panel (taller), then the box: left wall, bottom, right wall.
        val front = Path().apply { addRect(Rect(p(10f, 10f), p(24f, 140f))) }
        val box = Path().apply {
            moveTo(p(24f, 30f).x, p(24f, 30f).y)
            listOf(p(38f, 30f), p(38f, 126f), p(256f, 126f), p(256f, 30f), p(270f, 30f), p(270f, 140f), p(24f, 140f)).forEach {
                lineTo(it.x, it.y)
            }
            close()
        }
        listOf(front, box).forEach {
            hatch(it, spacing = 4.dp.toPx())
            drawPath(it, Palette.Ink, style = Stroke(contour))
        }
        // The thing inside, its axis, and the leader to its position number.
        val thing = Rect(p(112f, 86f), p(162f, 126f))
        drawRect(Palette.Ink, thing.topLeft, thing.size, style = Stroke(thin * 1.6f))
        drawLine(Palette.Ink, p(137f, 66f), p(137f, 148f), thin, pathEffect = centreLine())
        val anchor = p(150f, 100f)
        val knee = p(196f, 62f)
        val shelfEnd = p(232f, 62f)
        drawCircle(Palette.Ink, 2.2.dp.toPx(), anchor)
        drawLine(Palette.Ink, anchor, knee, thin)
        drawLine(Palette.Ink, knee, shelfEnd, thin)
        val one = measurer.measure("1", numberStyle)
        drawText(one, topLeft = Offset((knee.x + shelfEnd.x - one.size.width) / 2f, knee.y - one.size.height - 1.dp.toPx()))
    }
}

/**
 * A camera drawn as a front view, for screens where the camera can't be used: the body's contour,
 * the lens barrel cut in section (its wall hatched), and the centre lines through the lens axis.
 */
@Composable
fun CameraDrawing(modifier: Modifier = Modifier, color: Color = Palette.Ink) {
    Canvas(modifier.clearAndSetSemantics { }) {
        // Drawn on a 200 x 130 grid, scaled to fit.
        val u = minOf(size.width / 200f, size.height / 130f)
        val ox = (size.width - 200f * u) / 2f
        val oy = (size.height - 130f * u) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
        val contour = Lines.Contour.toPx()
        val thin = Lines.Thin.toPx()

        val body = Rect(p(20f, 30f), p(180f, 120f))
        val button = Rect(p(140f, 20f), p(164f, 30f))
        drawRect(color, body.topLeft, body.size, style = Stroke(contour))
        drawRect(color, button.topLeft, button.size, style = Stroke(thin * 1.6f))
        val lens = p(100f, 75f)
        val outer = 34f * u
        val inner = 24f * u
        val ring = Path().apply {
            addOval(Rect(lens, outer))
            addOval(Rect(lens, inner))
            fillType = PathFillType.EvenOdd
        }
        hatch(ring, color, spacing = 4.dp.toPx())
        drawCircle(color, outer, lens, style = Stroke(contour))
        drawCircle(color, inner, lens, style = Stroke(contour))
        drawLine(color, p(52f, 75f), p(148f, 75f), thin, pathEffect = centreLine())
        drawLine(color, p(100f, 30f), p(100f, 124f), thin, pathEffect = centreLine())
    }
}
