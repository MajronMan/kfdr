package org.example.kfdr.geo

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeoTest {
    private val warsaw = LatLon(52.2297, 21.0122)
    private val krakow = LatLon(50.0647, 19.9450)

    private fun assertNear(expected: Double, actual: Double, tolerance: Double) =
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected ± $tolerance, was $actual")

    @Test
    fun distanceBetweenCities() = assertNear(251_977.0, distanceMeters(warsaw, krakow), 100.0)

    @Test
    fun distanceOfOneDegreeOfLongitudeAtEquator() =
        assertNear(111_195.0, distanceMeters(LatLon(0.0, 0.0), LatLon(0.0, 1.0)), 1.0)

    @Test
    fun distanceToSelfIsZero() = assertEquals(0.0, distanceMeters(warsaw, warsaw))

    @Test
    fun bearingBetweenCities() {
        assertNear(197.6, initialBearingDeg(warsaw, krakow), 0.1)
        assertNear(16.77, initialBearingDeg(krakow, warsaw), 0.1)
    }

    @Test
    fun bearingAlongAxes() {
        val origin = LatLon(0.0, 0.0)
        assertNear(0.0, initialBearingDeg(origin, LatLon(1.0, 0.0)), 1e-9)
        assertNear(90.0, initialBearingDeg(origin, LatLon(0.0, 1.0)), 1e-9)
        assertNear(180.0, initialBearingDeg(origin, LatLon(-1.0, 0.0)), 1e-9)
        assertNear(270.0, initialBearingDeg(origin, LatLon(0.0, -1.0)), 1e-9)
    }

    @Test
    fun normalizeWrapsIntoRange() {
        assertEquals(359.0, normalizeDeg(-1.0))
        assertEquals(0.0, normalizeDeg(360.0))
        assertEquals(10.0, normalizeDeg(730.0))
    }

    @Test
    fun cardinalSectors() {
        assertEquals(Cardinal.N, cardinal(0.0))
        assertEquals(Cardinal.N, cardinal(22.49))
        assertEquals(Cardinal.NE, cardinal(22.5))
        assertEquals(Cardinal.NE, cardinal(67.49))
        assertEquals(Cardinal.E, cardinal(67.5))
        assertEquals(Cardinal.S, cardinal(180.0))
        assertEquals(Cardinal.NW, cardinal(337.49))
        assertEquals(Cardinal.N, cardinal(337.5))
        assertEquals(Cardinal.N, cardinal(359.99))
        assertEquals(Cardinal.N, cardinal(-10.0))
    }

    @Test
    fun formatsMetresAndKilometres() {
        assertEquals("~0 m", formatDistance(0.2))
        assertEquals("~40 m", formatDistance(40.4))
        assertEquals("~999 m", formatDistance(999.0))
        assertEquals("~1.0 km", formatDistance(999.6))
        assertEquals("~1.0 km", formatDistance(1000.0))
        assertEquals("~1.3 km", formatDistance(1_260.0))
        assertEquals("~252.0 km", formatDistance(251_977.0))
    }

    @Test
    fun aboutHereWhenWithinCombinedAccuracy() {
        assertTrue(isAboutHere(distanceM = 20.0, storedAccuracyM = 10f, currentAccuracyM = 10f))
        assertFalse(isAboutHere(distanceM = 20.1, storedAccuracyM = 10f, currentAccuracyM = 10f))
    }

    @Test
    fun angleDeltaTakesTheShortWay() {
        assertEquals(20.0, angleDeltaDeg(350.0, 10.0))
        assertEquals(-20.0, angleDeltaDeg(10.0, 350.0))
        assertEquals(180.0, angleDeltaDeg(0.0, 180.0))
        assertEquals(0.0, angleDeltaDeg(90.0, 90.0))
    }

    @Test
    fun smoothingWrapsAroundNorth() {
        assertEquals(10.0, smoothAngleDeg(null, 370.0, 0.5))
        assertNear(0.0, smoothAngleDeg(350.0, 10.0, 0.5), 1e-9)
        assertNear(355.0, smoothAngleDeg(350.0, 10.0, 0.25), 1e-9)
    }

    @Test
    fun arrowRotation() {
        assertEquals(0.0, arrowRotationDeg(90.0, 90.0))
        assertEquals(90.0, arrowRotationDeg(90.0, 0.0))
        assertEquals(270.0, arrowRotationDeg(0.0, 90.0))
        assertEquals(20.0, arrowRotationDeg(10.0, 350.0))
    }
}
