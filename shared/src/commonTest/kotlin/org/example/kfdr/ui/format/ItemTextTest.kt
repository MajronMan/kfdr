package org.example.kfdr.ui.format

import org.example.kfdr.model.Item
import org.example.kfdr.model.ItemState
import org.example.kfdr.model.Photo
import org.example.kfdr.model.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ItemTextTest {
    private val now = Instant.parse("2026-11-02T10:00:00Z")
    private val place = Place("p", listOf(Photo("ph")))

    private fun item(state: ItemState, note: String = "", ago: Duration = 3.days) = Item(
        "a", "Passport", state, now - ago,
        if (state == ItemState.NoPlace) null else place.copy(note = note),
    )

    @Test
    fun subtitles() {
        assertEquals("no place yet", listSubtitle(item(ItemState.NoPlace), now))
        assertEquals("stored · 3 d ago", listSubtitle(item(ItemState.Stored), now))
        assertEquals("stored · 3 d ago", listSubtitle(item(ItemState.Stored, "inner pocket"), now))
        assertEquals("with you · last: inner pocket", listSubtitle(item(ItemState.WithYou, "\n  inner pocket \nleft"), now))
        assertEquals("with you · 3 d ago", listSubtitle(item(ItemState.WithYou, "   "), now))
        assertEquals("with you · last: drawer", listSubtitle(item(ItemState.WithYou, "drawer"), now))
    }

    @Test
    fun stateStamps() {
        assertEquals(StateStamp("STORED", "3 days ago"), stateStamp(item(ItemState.Stored), now))
        assertEquals(StateStamp("STORED", "yesterday"), stateStamp(item(ItemState.Stored, ago = 1.days), now))
        assertEquals(StateStamp("WITH YOU", "since yesterday"), stateStamp(item(ItemState.WithYou, ago = 1.days), now))
        assertEquals(StateStamp("WITH YOU", "for 3 days"), stateStamp(item(ItemState.WithYou), now))
        assertEquals(StateStamp("WITH YOU", "taken out 2 hours ago"), stateStamp(item(ItemState.WithYou, ago = 2.hours), now))
    }

    @Test
    fun primaryCaptions() {
        assertEquals("Taking it out", primaryActionCaption(item(ItemState.Stored, "top drawer")))
        assertEquals("Back to top drawer", primaryActionCaption(item(ItemState.WithYou, "top drawer")))
        assertEquals("Back where it was", primaryActionCaption(item(ItemState.WithYou)))
    }

    @Test
    fun timeDimension() {
        assertEquals("3 d", elapsedShort(now - 3.days, now))
        assertEquals("2 h", elapsedShort(now - 2.hours, now))
        assertEquals("1 d", elapsedShort(now - 1.days, now))
        assertEquals("now", elapsedShort(now, now))
        assertEquals("stored", dimensionStart(item(ItemState.Stored)))
        assertEquals("taken out", dimensionStart(item(ItemState.WithYou)))
    }

    @Test
    fun viewLetters() {
        assertEquals(listOf("A", "B", "Z", "AA", "AB", "AZ", "BA"), listOf(0, 1, 25, 26, 27, 51, 52).map(::viewLetter))
    }
}
