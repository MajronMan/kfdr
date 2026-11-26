package org.example.kfdr.ui.place

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.example.kfdr.geo.LatLon
import org.example.kfdr.geo.arrowRotationDeg
import org.example.kfdr.geo.cardinal
import org.example.kfdr.geo.distanceMeters
import org.example.kfdr.geo.formatDistance
import org.example.kfdr.geo.initialBearingDeg
import org.example.kfdr.geo.isAboutHere
import org.example.kfdr.geo.smoothAngleDeg
import org.example.kfdr.model.Location
import org.example.kfdr.platform.Platform
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.VRule
import org.example.kfdr.ui.theme.arrowhead
import org.example.kfdr.ui.theme.centreLine
import org.example.kfdr.ui.theme.frame
import org.example.kfdr.ui.theme.hatchCircle
import org.example.kfdr.ui.theme.hiddenLine
import kotlin.math.roundToInt

private const val HEADING_SMOOTHING = 0.2

private val Location.latLon get() = LatLon(lat, lon)

/**
 * The distance readout, framed like a feature control frame: the compass dial, the distance with
 * its tolerance ("40 m ±15"), and the direction ("NE"). The dial's rose turns to true north and the
 * red needle points at the place. Location and compass run only while the screen is visible.
 */
@Composable
fun DirectionReadout(platform: Platform, target: Location) {
    if (!platform.location.hasPermission()) {
        MessageFrame("Location unavailable")
        return
    }

    var current by remember { mutableStateOf<Location?>(null) }
    var heading by remember { mutableStateOf<Double?>(null) }
    val hasCompass = remember { platform.heading.isAvailable() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val position = MutableStateFlow(current)
            launch {
                platform.location.updates().collect {
                    current = it
                    position.value = it
                }
            }
            if (hasCompass) {
                platform.heading.trueHeadings(position).collect { heading = smoothAngleDeg(heading, it, HEADING_SMOOTHING) }
            }
        }
    }

    val here = current
    if (here == null) {
        MessageFrame("Finding you…")
        return
    }
    val distance = distanceMeters(here.latLon, target.latLon)
    if (isAboutHere(distance, target.accuracyM, here.accuracyM)) {
        ReadoutFrame("You're about here") {
            Cell { HereTarget() }
            VRule()
            Box(Modifier.weight(1f).padding(horizontal = 14.dp)) { Text("You're about here", style = Kfdr.type.readout) }
        }
        return
    }
    val bearing = initialBearingDeg(here.latLon, target.latLon)
    val tolerance = "±${(target.accuracyM + here.accuracyM).roundToInt()}"
    val length = formatDistance(distance).removePrefix("~")
    val direction = cardinal(bearing).toString()
    val h = heading

    ReadoutFrame("About $length $direction, give or take $tolerance m${if (h == null) ", no compass" else ""}") {
        if (h != null) {
            Cell { Dial(northDeg = -h, needleDeg = arrowRotationDeg(bearing, h)) }
            VRule()
        }
        Row(
            Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(length, style = Kfdr.type.readout)
            Text(tolerance, style = Kfdr.type.annotation, modifier = Modifier.padding(bottom = 1.dp))
            if (h == null) Text("no compass", style = Kfdr.type.small, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
        }
        VRule()
        Cell { Text(direction, style = Kfdr.type.readout) }
    }
}

/** The frame: a contour box of cells split by thin rules, read aloud as [description]. */
@Composable
private fun ReadoutFrame(description: String, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 88.dp).frame(1.5.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun RowScope.Cell(content: @Composable () -> Unit) =
    Box(Modifier.width(88.dp).fillMaxHeight().padding(vertical = 6.dp), contentAlignment = Alignment.Center) { content() }

/** No position to measure from: the dial drawn in hidden line, with no needle, and why beside it. */
@Composable
private fun MessageFrame(text: String) = ReadoutFrame(text) {
    Cell { AbsentDial() }
    VRule()
    Text(text, style = Kfdr.type.bodySoft, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
}

/**
 * The compass as a front view: an outer contour, the centre lines and dash-dot pitch circle turned to
 * true north with N lettered between them, a hatched hub where you stand, and the red needle.
 */
@Composable
private fun Dial(northDeg: Double, needleDeg: Double) {
    val measurer = rememberTextMeasurer()
    val lettering = Kfdr.type.annotation
    Canvas(Modifier.size(76.dp)) {
        val r = size.minDimension / 2f - 1.dp.toPx()
        val c = center
        val thin = Lines.Thin.toPx()
        val pitch = 0.58f * r
        rotate(northDeg.toFloat(), pivot = c) {
            val reach = r + 3.dp.toPx()
            drawLine(Palette.Ink, Offset(c.x - reach, c.y), Offset(c.x + reach, c.y), thin, pathEffect = centreLine())
            drawLine(Palette.Ink, Offset(c.x, c.y + reach), Offset(c.x, c.y - pitch), thin, pathEffect = centreLine())
            drawCircle(Palette.Ink, pitch, c, style = Stroke(thin, pathEffect = centreLine()))
            val n = measurer.measure("N", lettering.copy(fontSize = 13.sp, lineHeight = 13.sp))
            drawText(n, topLeft = Offset(c.x - n.size.width / 2f, c.y - 0.8f * r - n.size.height / 2f))
        }
        drawCircle(Palette.Ink, r, c, style = Stroke(Lines.Contour.toPx() * 0.8f))
        hatchCircle(c, 0.17f * r, spacing = 2.5.dp.toPx())
        drawCircle(Palette.Ink, 0.17f * r, c, style = Stroke(thin * 1.4f))
        rotate(needleDeg.toFloat(), pivot = c) {
            val tip = Offset(c.x, c.y - 0.95f * r)
            val shaftStart = Offset(c.x, c.y - 0.17f * r)
            val shaftEnd = Offset(c.x, c.y - 0.62f * r)
            drawLine(Color.White, shaftStart, shaftEnd, 4.2.dp.toPx())
            drawLine(Palette.Red, shaftStart, shaftEnd, 2.2.dp.toPx())
            arrowhead(tip, Offset(0f, -1f), 0.4f * r + 1.5.dp.toPx(), Color.White, halfWidth = 0.1f * r + 1.2.dp.toPx())
            arrowhead(tip, Offset(0f, -1f), 0.4f * r, Palette.Red, halfWidth = 0.1f * r)
        }
    }
}

/** The dial with nothing to point at: its outline as a hidden line, centre lines, no needle. */
@Composable
private fun AbsentDial() {
    Canvas(Modifier.size(64.dp).clearAndSetSemantics { }) {
        val r = size.minDimension / 2f - 1.dp.toPx()
        val c = center
        val thin = Lines.Thin.toPx()
        val reach = r + 3.dp.toPx()
        drawLine(Palette.InkSoft, Offset(c.x - reach, c.y), Offset(c.x + reach, c.y), thin, pathEffect = centreLine())
        drawLine(Palette.InkSoft, Offset(c.x, c.y - reach), Offset(c.x, c.y + reach), thin, pathEffect = centreLine())
        drawCircle(Palette.InkSoft, r, c, style = Stroke(1.4.dp.toPx(), pathEffect = hiddenLine()))
    }
}

/** "You're about here": the same front view, with the place as a red dot at the centre. */
@Composable
private fun HereTarget() {
    Canvas(Modifier.size(64.dp)) {
        val r = size.minDimension / 2f - 1.dp.toPx()
        val c = center
        val thin = Lines.Thin.toPx()
        drawLine(Palette.Ink, Offset(c.x - r - 3.dp.toPx(), c.y), Offset(c.x + r + 3.dp.toPx(), c.y), thin, pathEffect = centreLine())
        drawLine(Palette.Ink, Offset(c.x, c.y - r - 3.dp.toPx()), Offset(c.x, c.y + r + 3.dp.toPx()), thin, pathEffect = centreLine())
        drawCircle(Palette.Ink, r, c, style = Stroke(Lines.Contour.toPx() * 0.8f))
        drawCircle(Color.White, 0.24f * r, c)
        drawCircle(Palette.Red, 0.17f * r, c)
    }
}
