package org.example.kfdr.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.example.kfdr.model.Location
import kotlin.time.Instant
import android.location.Location as AndroidLocation

/**
 * Uses the framework [LocationManager] with the GPS and network providers. The network provider is
 * an OS service (Wi-Fi/cell positioning); the app itself still has no network access. Without it,
 * indoor fixes are often unavailable.
 */
class AndroidLocationProvider(private val app: Application) : LocationProvider {
    private val manager = app.getSystemService(LocationManager::class.java)

    override fun hasPermission(): Boolean = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ).any { app.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission") // Checked by hasPermission().
    override fun updates(): Flow<Location> = callbackFlow {
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { it in manager.allProviders && manager.isProviderEnabled(it) }
        if (!hasPermission() || providers.isEmpty()) {
            close()
            return@callbackFlow
        }
        val listener = LocationListener { trySend(it.toModel()) }
        providers.forEach { manager.requestLocationUpdates(it, 1_000L, 0f, listener, Looper.getMainLooper()) }
        awaitClose { manager.removeUpdates(listener) }
    }
}

private fun AndroidLocation.toModel() = Location(
    lat = latitude,
    lon = longitude,
    accuracyM = if (hasAccuracy()) accuracy else UNKNOWN_ACCURACY_M,
    capturedAt = Instant.fromEpochMilliseconds(time),
)

/** Treated as a poor fix, so any fix with a real accuracy replaces it. */
private const val UNKNOWN_ACCURACY_M = 1_000f

@Composable
actual fun RequestLocationPermission(onResult: (granted: Boolean) -> Unit) {
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        currentOnResult(result.values.any { it })
    }
    LaunchedEffect(Unit) {
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}
