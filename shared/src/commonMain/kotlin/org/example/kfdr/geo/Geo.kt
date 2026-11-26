package org.example.kfdr.geo

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val lat: Double, val lon: Double)

/** Mean Earth radius (IUGG). */
private const val EARTH_RADIUS_M = 6_371_008.8

private fun Double.toRad() = this * PI / 180.0
private fun Double.toDeg() = this * 180.0 / PI

/** Great-circle distance (haversine). */
fun distanceMeters(a: LatLon, b: LatLon): Double {
    val dLat = (b.lat - a.lat).toRad()
    val dLon = (b.lon - a.lon).toRad()
    val h = sin(dLat / 2).let { it * it } +
        cos(a.lat.toRad()) * cos(b.lat.toRad()) * sin(dLon / 2).let { it * it }
    return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

/** Initial great-circle bearing from [from] to [to], in degrees clockwise from true north, 0..360. */
fun initialBearingDeg(from: LatLon, to: LatLon): Double {
    val phi1 = from.lat.toRad()
    val phi2 = to.lat.toRad()
    val dLon = (to.lon - from.lon).toRad()
    val y = sin(dLon) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
    return normalizeDeg(atan2(y, x).toDeg())
}

/** Wraps any angle into 0 (inclusive) .. 360 (exclusive). */
fun normalizeDeg(deg: Double): Double {
    val r = deg % 360.0
    return if (r < 0) r + 360.0 else r
}

enum class Cardinal { N, NE, E, SE, S, SW, W, NW }

/** 8-point compass label; each sector spans ±22.5° around its direction. */
fun cardinal(bearingDeg: Double): Cardinal =
    Cardinal.entries[((normalizeDeg(bearingDeg) + 22.5) / 45.0).toInt() % 8]

/** "~40 m" below a kilometre, "~1.3 km" from there on. */
fun formatDistance(meters: Double): String {
    val roundedM = meters.roundToInt()
    if (roundedM < 1000) return "~$roundedM m"
    val tenthsKm = (meters / 100.0).roundToInt()
    return "~${tenthsKm / 10}.${tenthsKm % 10} km"
}

/** The user is as close as the two fixes can tell apart. */
fun isAboutHere(distanceM: Double, storedAccuracyM: Float, currentAccuracyM: Float): Boolean =
    distanceM <= storedAccuracyM + currentAccuracyM

/** Signed shortest rotation from [from] to [to], in (-180, 180]. */
fun angleDeltaDeg(from: Double, to: Double): Double {
    val d = normalizeDeg(to - from)
    return if (d > 180.0) d - 360.0 else d
}

/** Exponential smoothing for angles: moves [previous] a fraction [alpha] towards [next], across 0°/360°. */
fun smoothAngleDeg(previous: Double?, next: Double, alpha: Double): Double =
    if (previous == null) normalizeDeg(next) else normalizeDeg(previous + alpha * angleDeltaDeg(previous, next))

/** How far to rotate an "up" arrow so it points along [bearingDeg] when the device faces [headingDeg]. */
fun arrowRotationDeg(bearingDeg: Double, headingDeg: Double): Double = normalizeDeg(bearingDeg - headingDeg)
