package org.example.kfdr.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.Flow
import org.example.kfdr.model.Location

/** Device location from the OS's own location APIs (no Google Play Services, no network calls). */
interface LocationProvider {
    /**
     * Whether "while using the app" location is granted. Android can't tell "never asked" from
     * "denied" without an activity, so asking only once is tracked in `Settings.askedForLocation`.
     */
    fun hasPermission(): Boolean

    /**
     * Fixes while collected; starts on collect and stops on cancel. Completes without emitting if
     * permission is missing or location is switched off.
     */
    fun updates(): Flow<Location>
}

/** Asks for "while using the app" location permission once, when composed, and reports the outcome. */
@Composable
expect fun RequestLocationPermission(onResult: (granted: Boolean) -> Unit)
