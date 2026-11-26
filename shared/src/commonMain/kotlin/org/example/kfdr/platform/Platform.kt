package org.example.kfdr.platform

import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.files.Path

/** Everything the shared code needs from the operating system. One instance per process. */
interface Platform {
    /** App-private directory holding `store.json` and `photos/`; excluded from backups. */
    val dataRoot: Path

    val imageProcessor: ImageProcessor

    val location: LocationProvider

    val heading: HeadingProvider

    val deviceAuth: DeviceAuth

    /**
     * Whether the app is in the foreground, at the app level: in-app screens and the iOS camera
     * picker don't count as leaving; another app or the home screen does.
     */
    val foreground: StateFlow<Boolean>

    /** Hides the app's content in the app switcher (and, on Android, from screenshots). */
    fun setPrivacyScreen(enabled: Boolean)
}
