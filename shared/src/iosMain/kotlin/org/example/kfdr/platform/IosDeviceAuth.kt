package org.example.kfdr.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import kotlin.coroutines.resume

/** Face ID / Touch ID with the device passcode as fallback. */
@OptIn(ExperimentalForeignApi::class)
class IosDeviceAuth : DeviceAuth {
    override fun isAvailable(): Boolean =
        LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)

    override suspend fun authenticate(reason: String): Boolean = suspendCancellableCoroutine { cont ->
        val context = LAContext()
        context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, localizedReason = reason) { ok, _ ->
            if (cont.isActive) cont.resume(ok)
        }
        cont.invokeOnCancellation { context.invalidate() }
    }
}
