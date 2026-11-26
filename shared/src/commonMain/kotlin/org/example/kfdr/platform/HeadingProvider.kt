package org.example.kfdr.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.example.kfdr.model.Location

/** Compass heading of the device's top edge, in degrees clockwise from true north. */
interface HeadingProvider {
    /** False on devices without a magnetometer. */
    fun isAvailable(): Boolean

    /**
     * Headings while collected. [position] is the latest known location, which platforms that only
     * report magnetic north need to correct for declination.
     */
    fun trueHeadings(position: StateFlow<Location?>): Flow<Double>
}
