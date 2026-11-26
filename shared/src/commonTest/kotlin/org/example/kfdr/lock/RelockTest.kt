package org.example.kfdr.lock

import org.example.kfdr.model.RelockAfter
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class RelockTest {
    @Test
    fun immediately() {
        assertTrue(shouldRelock(Duration.ZERO, RelockAfter.Immediately))
        assertTrue(shouldRelock(1.milliseconds, RelockAfter.Immediately))
    }

    @Test
    fun oneMinute() {
        assertFalse(shouldRelock(1.minutes - 1.milliseconds, RelockAfter.OneMinute))
        assertTrue(shouldRelock(1.minutes, RelockAfter.OneMinute))
    }

    @Test
    fun fiveMinutes() {
        assertFalse(shouldRelock(5.minutes - 1.milliseconds, RelockAfter.FiveMinutes))
        assertTrue(shouldRelock(5.minutes, RelockAfter.FiveMinutes))
    }
}
