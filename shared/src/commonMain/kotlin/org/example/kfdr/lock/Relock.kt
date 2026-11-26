package org.example.kfdr.lock

import org.example.kfdr.model.RelockAfter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Whether returning to the foreground after [elapsed] in the background locks the app again. */
fun shouldRelock(elapsed: Duration, setting: RelockAfter): Boolean = elapsed >= when (setting) {
    RelockAfter.Immediately -> Duration.ZERO
    RelockAfter.OneMinute -> 1.minutes
    RelockAfter.FiveMinutes -> 5.minutes
}
