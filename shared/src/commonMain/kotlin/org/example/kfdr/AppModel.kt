package org.example.kfdr

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.kfdr.lock.AppLock
import org.example.kfdr.model.Change
import org.example.kfdr.model.Store
import org.example.kfdr.platform.Platform
import org.example.kfdr.storage.Repository
import org.example.kfdr.ui.capture.CaptureMode
import org.example.kfdr.ui.capture.CaptureSession
import org.example.kfdr.ui.capture.FixCollector
import org.example.kfdr.ui.image.ImageLoader
import kotlin.time.Instant

/**
 * Process-wide state. Writes run in [scope], which outlives screens, so leaving a screen never
 * cancels a save halfway.
 */
class AppModel(val platform: Platform) {
    /** Buffered, so messages raised before the UI starts collecting (e.g. during load) aren't lost. */
    private val _messages = Channel<String>(capacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Short user-facing messages, shown as snackbars. Single consumer. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, e ->
            _messages.trySend("Something went wrong: ${e.message ?: e::class.simpleName}")
        },
    )

    val repository = Repository(platform.dataRoot)
    val store: StateFlow<Store> get() = repository.store
    val images = ImageLoader(repository)

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val lock = AppLock(this)

    init {
        scope.launch {
            repository.load()
            lock.onLoaded()
            _loaded.value = true
        }
    }

    fun notify(message: String) {
        _messages.trySend(message)
    }

    fun update(op: (Store, Instant) -> Change) {
        scope.launch { repository.update(op) }
    }

    /** The capture flow in progress, if any. At most one exists; starting another discards it. */
    var capture: CaptureSession? by mutableStateOf(null)
        private set

    /** Resumes the matching session (e.g. after rotation) or starts a new one. */
    fun captureSession(itemId: String, mode: CaptureMode): CaptureSession {
        capture?.let { if (it.itemId == itemId && it.mode == mode) return it else it.discardAll() }
        return CaptureSession(this, itemId, mode).also { capture = it }
    }

    fun endCapture(session: CaptureSession, discard: Boolean) {
        if (discard) session.discardAll()
        if (capture === session) capture = null
    }

    /** A GPS fix collector for a new place, or null when the user turned location saving off. */
    fun startFix(): FixCollector? =
        if (store.value.settings.saveLocation) FixCollector(this).also { it.start() } else null
}
