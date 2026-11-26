package org.example.kfdr.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import org.example.kfdr.model.Location
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject
import kotlin.time.Instant

private fun CLLocationManager.isAuthorized() =
    authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
        authorizationStatus == kCLAuthorizationStatusAuthorizedAlways

class IosLocationProvider : LocationProvider {
    override fun hasPermission(): Boolean = CLLocationManager().isAuthorized()

    override fun updates(): Flow<Location> = callbackFlow {
        val manager = CLLocationManager()
        if (!manager.isAuthorized()) {
            close()
            return@callbackFlow
        }
        val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
            override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
                didUpdateLocations.filterIsInstance<CLLocation>().forEach { it.toModel()?.let(::trySend) }
            }

            override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) = Unit
        }
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.startUpdatingLocation()
        awaitClose {
            manager.stopUpdatingLocation()
            manager.delegate = null
            delegate.hashCode() // The manager holds its delegate weakly; keep it reachable until here.
        }
    }.flowOn(Dispatchers.Main) // CLLocationManager delivers to the run loop of the thread that made it.
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toModel(): Location? {
    if (horizontalAccuracy < 0) return null // Invalid fix.
    return coordinate.useContents {
        Location(
            lat = latitude,
            lon = longitude,
            accuracyM = horizontalAccuracy.toFloat(),
            capturedAt = Instant.fromEpochMilliseconds((timestamp.timeIntervalSince1970 * 1000).toLong()),
        )
    }
}

private class PermissionRequest(onResult: (Boolean) -> Unit) {
    val manager = CLLocationManager()
    val delegate: CLLocationManagerDelegateProtocol = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            // Also called once with the current status when the delegate is set.
            if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) onResult(manager.isAuthorized())
        }
    }
}

@Composable
actual fun RequestLocationPermission(onResult: (granted: Boolean) -> Unit) {
    val currentOnResult by rememberUpdatedState(onResult)
    val request = remember { PermissionRequest { currentOnResult(it) } }
    DisposableEffect(request) {
        request.manager.delegate = request.delegate
        request.manager.requestWhenInUseAuthorization()
        onDispose { request.manager.delegate = null }
    }
}
