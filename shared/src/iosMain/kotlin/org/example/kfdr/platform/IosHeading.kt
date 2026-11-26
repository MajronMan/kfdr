package org.example.kfdr.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import org.example.kfdr.model.Location
import platform.CoreLocation.CLHeading
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject

/** Core Location headings; true north when available (needs location), magnetic otherwise. */
class IosHeadingProvider : HeadingProvider {
    override fun isAvailable() = CLLocationManager.headingAvailable()

    override fun trueHeadings(position: StateFlow<Location?>): Flow<Double> = callbackFlow {
        val manager = CLLocationManager()
        val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
            override fun locationManager(manager: CLLocationManager, didUpdateHeading: CLHeading) {
                val heading = if (didUpdateHeading.trueHeading >= 0) didUpdateHeading.trueHeading
                else didUpdateHeading.magneticHeading
                if (heading >= 0) trySend(heading)
            }

            override fun locationManagerShouldDisplayHeadingCalibration(manager: CLLocationManager) = false
        }
        manager.delegate = delegate
        manager.headingFilter = 1.0
        manager.startUpdatingHeading()
        awaitClose {
            manager.stopUpdatingHeading()
            manager.delegate = null
            delegate.hashCode() // The manager holds its delegate weakly; keep it reachable until here.
        }
    }.flowOn(Dispatchers.Main)
}
