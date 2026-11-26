package org.example.kfdr.ui.format

import org.example.kfdr.model.Item
import org.example.kfdr.model.ItemState
import kotlin.time.Instant

fun Item.noteFirstLine(): String? =
    place?.note?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }

/**
 * The second line of a row in the item list. A stored item shows how long it has been put away;
 * an item you have with you shows where it goes back (its note), if there is one.
 */
fun listSubtitle(item: Item, now: Instant): String {
    val time = relativeTime(item.stateChangedAt, now)
    return when (item.state) {
        ItemState.NoPlace -> "no place yet"
        ItemState.Stored -> "stored · $time"
        ItemState.WithYou -> "with you · ${item.noteFirstLine()?.let { "last: $it" } ?: time}"
    }
}

/** The state cell in the place viewer: a typed [word] and, beneath it, [since]. */
data class StateStamp(val word: String, val since: String)

/** "STORED" / "3 days ago", "WITH YOU" / "since yesterday". */
fun stateStamp(item: Item, now: Instant): StateStamp = when (item.state) {
    ItemState.NoPlace -> StateStamp("NO PLACE", "")
    ItemState.Stored -> StateStamp("STORED", relativeTimeLong(item.stateChangedAt, now))
    ItemState.WithYou -> {
        val long = relativeTimeLong(item.stateChangedAt, now)
        val duration = durationLong(item.stateChangedAt, now)
        StateStamp(
            "WITH YOU",
            when {
                long == "yesterday" -> "since yesterday"
                duration != null -> "for $duration"
                else -> "taken out $long"
            },
        )
    }
}

/** The caption above the viewer's main action. */
fun primaryActionCaption(item: Item): String = when (item.state) {
    ItemState.WithYou -> item.noteFirstLine()?.let { "Back to $it" } ?: "Back where it was"
    else -> "Taking it out"
}

/** The value written on the time dimension: "3 d", "5 min", "1 d" for yesterday, "now". */
fun elapsedShort(then: Instant, now: Instant): String = when (val t = relativeTime(then, now)) {
    "just now" -> "now"
    "yesterday" -> "1 d"
    else -> t.removeSuffix(" ago")
}

/** Where the time dimension starts: the moment the item went in, or came out. */
fun dimensionStart(item: Item): String = when (item.state) {
    ItemState.WithYou -> "taken out"
    else -> "stored"
}

/** A photo's view letter, as on a drawing: A, B, … Z, AA, AB, … */
fun viewLetter(index: Int): String {
    var n = index
    val letters = StringBuilder()
    do {
        letters.insert(0, 'A' + n % 26)
        n = n / 26 - 1
    } while (n >= 0)
    return letters.toString()
}
