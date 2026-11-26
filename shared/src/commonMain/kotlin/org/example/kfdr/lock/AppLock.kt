package org.example.kfdr.lock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.example.kfdr.AppModel
import org.example.kfdr.model.updateSettings
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The optional app lock, using the device's own credentials.
 *
 * Locks on cold start and when the app returns to the foreground after the relock timeout.
 * Background/foreground changes during authentication are ignored: Android's passcode screen is a
 * separate activity, which would otherwise relock the app the moment it unlocks.
 */
class AppLock(private val model: AppModel) {
    /** True until [onLoaded] decides; nothing is shown before the store is loaded anyway. */
    var locked by mutableStateOf(true)
        private set

    private var backgroundedAt: TimeMark? = null
    private var inactiveNoticeShown = false
    private var authenticating = false
    private val auth get() = model.platform.deviceAuth
    private val settings get() = model.store.value.settings

    fun onLoaded() {
        locked = false
        if (settings.lockEnabled) lockIfPossible()
        model.scope.launch {
            model.platform.foreground.drop(1).collect { foreground ->
                if (authenticating) return@collect
                if (!foreground) {
                    backgroundedAt = TimeSource.Monotonic.markNow()
                } else {
                    val mark = backgroundedAt ?: return@collect
                    backgroundedAt = null
                    if (settings.lockEnabled && shouldRelock(mark.elapsedNow(), settings.relockAfter)) lockIfPossible()
                }
            }
        }
        model.scope.launch {
            model.store.map { it.settings.lockEnabled }.distinctUntilChanged().collect {
                model.platform.setPrivacyScreen(it)
            }
        }
    }

    /**
     * Without a device screen lock there is nothing to unlock with (said once per launch); removing the screen lock already
     * required the device credential, so opening without a prompt doesn't weaken protection.
     */
    private fun lockIfPossible() {
        if (auth.isAvailable()) {
            locked = true
        } else if (!inactiveNoticeShown) {
            inactiveNoticeShown = true
            model.notify("Your phone has no screen lock, so kfdr's lock is off until you set one.")
        }
    }

    suspend fun unlock() {
        if (!locked || authenticating) return
        if (authenticate("Unlock to see where your things are")) locked = false
    }

    /** Turning the lock on requires authenticating once, so it can't lock you out. */
    suspend fun enable() {
        if (authenticate("Confirm to lock kfdr")) {
            model.update { s, _ -> s.updateSettings { it.copy(lockEnabled = true) } }
        }
    }

    private suspend fun authenticate(reason: String): Boolean {
        authenticating = true
        return try {
            auth.authenticate(reason)
        } finally {
            authenticating = false
            backgroundedAt = null
        }
    }
}
