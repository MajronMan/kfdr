package org.example.kfdr.ui.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.example.kfdr.model.Mark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MarkGeometryTest {
    // A 200×100 image fitted into a 400×400 box: 400×200, letterboxed 100 px top and bottom.
    private val rect = fitRect(Size(200f, 100f), Size(400f, 400f))

    @Test
    fun fitLetterboxesAndPillarboxes() {
        assertEquals(Rect(0f, 100f, 400f, 300f), rect)
        assertEquals(Rect(100f, 0f, 300f, 400f), fitRect(Size(100f, 200f), Size(400f, 400f)))
        assertEquals(Rect.Zero, fitRect(Size(0f, 0f), Size(400f, 400f)))
    }

    @Test
    fun fractionsRoundTrip() {
        val f = toImageFraction(Offset(100f, 150f), rect)
        assertEquals(Offset(0.25f, 0.25f), f)
        assertEquals(Offset(100f, 150f), fromImageFraction(0.25f, 0.25f, rect))
    }

    @Test
    fun pointsOutsideTheImageAreNull() {
        assertNull(toImageFraction(Offset(200f, 50f), rect))
        assertEquals(Offset(0f, 0f), toImageFraction(Offset(0f, 100f), rect))
    }

    @Test
    fun shortMovementIsADot() {
        assertEquals(Mark.Dot(0.5f, 0.5f), gestureToMark(Offset(200f, 200f), Offset(205f, 203f), rect, 20f))
    }

    @Test
    fun longMovementIsAnArrow() {
        assertEquals(
            Mark.Arrow(0.25f, 0.25f, 0.75f, 0.75f),
            gestureToMark(Offset(100f, 150f), Offset(300f, 250f), rect, 20f),
        )
    }

    @Test
    fun arrowHeadIsClampedOntoTheImage() {
        assertEquals(
            Mark.Arrow(0.5f, 0.5f, 1f, 0f),
            gestureToMark(Offset(200f, 200f), Offset(450f, 20f), rect, 20f),
        )
    }

    @Test
    fun gesturesStartingOutsideAreIgnored() {
        assertNull(gestureToMark(Offset(200f, 50f), Offset(200f, 50f), rect, 20f))
        assertNull(gestureToMark(Offset(200f, 50f), Offset(200f, 250f), rect, 20f))
    }
}
