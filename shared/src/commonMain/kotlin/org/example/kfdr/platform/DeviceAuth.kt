package org.example.kfdr.platform

/** The device's own authentication: biometrics with the phone's passcode as fallback. */
interface DeviceAuth {
    /** False when the phone has no screen lock (so there is nothing to authenticate with). */
    fun isAvailable(): Boolean

    /** Shows the system prompt; true on success, false on cancel or failure. */
    suspend fun authenticate(reason: String): Boolean
}
