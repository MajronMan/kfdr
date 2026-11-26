package org.example.kfdr.ui.capture

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.example.kfdr.AppModel
import org.example.kfdr.model.Location
import org.example.kfdr.model.applyLateFix
import kotlin.time.Duration.Companion.seconds

/**
 * Collects GPS fixes while a new place is being captured and keeps the most accurate one. Runs in
 * the app scope, so leaving the capture screen doesn't cut a late fix short.
 */
class FixCollector(private val model: AppModel) {
    private val bestFix = MutableStateFlow<Location?>(null)
    private var job: Job? = null

    val best: Location? get() = bestFix.value

    /** Starts collecting if permitted; safe to call again, e.g. right after permission is granted. */
    fun start() {
        if (job != null) return
        if (!model.platform.location.hasPermission()) return
        job = model.scope.launch {
            model.platform.location.updates().collect { fix ->
                val current = bestFix.value
                if (current == null || fix.accuracyM < current.accuracyM) bestFix.value = fix
            }
        }
    }

    /**
     * The place was committed. With a fix already included there is nothing left to do; otherwise
     * wait up to [LATE_FIX_TIMEOUT] for one and attach it, unless the place has changed since.
     */
    fun finishFor(itemId: String, placeId: String) {
        if (bestFix.value != null || job == null) {
            stop()
            return
        }
        model.scope.launch {
            val late = withTimeoutOrNull(LATE_FIX_TIMEOUT) { bestFix.filterNotNull().first() }
            stop()
            if (late != null) model.update { s, _ -> s.applyLateFix(itemId, placeId, late) }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    companion object {
        val LATE_FIX_TIMEOUT = 30.seconds
    }
}
