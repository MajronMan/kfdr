package org.example.kfdr.ui.format

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private enum class Span(val short: String, val long: String) {
    Minute("min", "minute"), Hour("h", "hour"), Day("d", "day"), Week("wk", "week"), Month("mo", "month"), Year("yr", "year")
}

/** Elapsed time in its largest sensible unit, with "just now" and "yesterday" as words. */
private sealed interface Elapsed {
    data object JustNow : Elapsed
    data object Yesterday : Elapsed
    data class Count(val n: Long, val unit: Span) : Elapsed
}

private fun elapsed(d: Duration): Elapsed = when {
    d < 1.minutes -> Elapsed.JustNow
    d < 1.hours -> Elapsed.Count(d.inWholeMinutes, Span.Minute)
    d < 1.days -> Elapsed.Count(d.inWholeHours, Span.Hour)
    d < 2.days -> Elapsed.Yesterday
    d < 7.days -> Elapsed.Count(d.inWholeDays, Span.Day)
    d < 56.days -> Elapsed.Count(d.inWholeDays / 7, Span.Week)
    d < 365.days -> Elapsed.Count(d.inWholeDays / 30, Span.Month)
    else -> Elapsed.Count(d.inWholeDays / 365, Span.Year)
}

/** Typed, for list rows: "just now", "5 min ago", "yesterday", "3 d ago", "2 wk ago", "5 mo ago". */
fun relativeTime(then: Instant, now: Instant): String = when (val e = elapsed(now - then)) {
    Elapsed.JustNow -> "just now"
    Elapsed.Yesterday -> "yesterday"
    is Elapsed.Count -> "${e.n} ${e.unit.short} ago"
}

/** Spelled out, for prose: "5 minutes ago", "yesterday", "3 days ago", "2 weeks ago". */
fun relativeTimeLong(then: Instant, now: Instant): String = when (val e = elapsed(now - then)) {
    Elapsed.JustNow -> "just now"
    Elapsed.Yesterday -> "yesterday"
    is Elapsed.Count -> "${e.n} ${e.unit.long}${if (e.n == 1L) "" else "s"} ago"
}

/** How long, without "ago": "3 days", "2 weeks". Null below two days. */
internal fun durationLong(then: Instant, now: Instant): String? = when (val e = elapsed(now - then)) {
    is Elapsed.Count -> if (e.unit == Span.Minute || e.unit == Span.Hour) null
    else "${e.n} ${e.unit.long}${if (e.n == 1L) "" else "s"}"
    else -> null
}
