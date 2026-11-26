package org.example.kfdr.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RelativeTimeTest {
    private val now = Instant.parse("2026-11-02T10:00:00Z")
    private fun ago(d: Duration) = relativeTime(now - d, now)
    private fun agoLong(d: Duration) = relativeTimeLong(now - d, now)

    @Test
    fun shortBoundaries() {
        assertEquals("just now", ago(0.seconds))
        assertEquals("just now", ago(59.seconds))
        assertEquals("1 min ago", ago(60.seconds))
        assertEquals("59 min ago", ago(59.minutes + 59.seconds))
        assertEquals("1 h ago", ago(1.hours))
        assertEquals("23 h ago", ago(1.days - 1.seconds))
        assertEquals("yesterday", ago(1.days))
        assertEquals("yesterday", ago(2.days - 1.seconds))
        assertEquals("2 d ago", ago(2.days))
        assertEquals("6 d ago", ago(7.days - 1.seconds))
        assertEquals("1 wk ago", ago(7.days))
        assertEquals("2 wk ago", ago(14.days))
        assertEquals("7 wk ago", ago(56.days - 1.seconds))
        assertEquals("1 mo ago", ago(56.days))
        assertEquals("5 mo ago", ago(150.days))
        assertEquals("1 yr ago", ago(365.days))
    }

    @Test
    fun longForms() {
        assertEquals("just now", agoLong(10.seconds))
        assertEquals("1 minute ago", agoLong(1.minutes))
        assertEquals("5 minutes ago", agoLong(5.minutes))
        assertEquals("1 hour ago", agoLong(1.hours))
        assertEquals("yesterday", agoLong(1.days))
        assertEquals("3 days ago", agoLong(3.days))
        assertEquals("2 weeks ago", agoLong(14.days))
        assertEquals("1 month ago", agoLong(56.days))
        assertEquals("2 months ago", agoLong(60.days))
        assertEquals("2 years ago", agoLong(800.days))
    }

    @Test
    fun clockSkewIntoTheFutureReadsAsJustNow() = assertEquals("just now", ago((-5).minutes))
}
