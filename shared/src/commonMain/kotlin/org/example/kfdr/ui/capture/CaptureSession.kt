package org.example.kfdr.ui.capture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.example.kfdr.AppModel
import org.example.kfdr.model.Mark
import org.example.kfdr.model.Photo
import org.example.kfdr.model.Place
import org.example.kfdr.model.appendPhotos
import org.example.kfdr.model.commitPlace
import org.example.kfdr.model.newId
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * One run of the capture flow: camera → mark, repeated, then Done. Lives in [AppModel] rather than
 * in a screen, so rotation and recomposition never lose the draft.
 *
 * Draft photo files are written immediately; until [commit] nothing references them, so cancelling
 * deletes them, and a crash leaves orphans that the next launch removes.
 */
class CaptureSession(private val model: AppModel, val itemId: String, val mode: CaptureMode) {
    sealed interface Step {
        data object Camera : Step
        data object Processing : Step
        data class Marking(val photoId: String, val marks: List<Mark>) : Step
    }

    var step: Step by mutableStateOf(Step.Camera)
        private set

    /** Photos finished with "Add another", in capture order. */
    var photos: List<Photo> by mutableStateOf(emptyList())
        private set

    val draftCount get() = photos.size + if (step is Step.Marking) 1 else 0

    private val fix = if (mode == CaptureMode.NewPlace) model.startFix() else null

    /** Location permission was just granted: start collecting now. */
    fun onLocationPermissionGranted() {
        fix?.start()
    }

    fun onPhotoTaken(jpeg: ByteArray) {
        step = Step.Processing
        model.scope.launch {
            try {
                val processed = model.platform.imageProcessor.process(jpeg)
                val id = newId()
                model.repository.writePhoto(id, processed.full, processed.thumb)
                if (model.capture !== this@CaptureSession) {
                    // Cancelled while processing.
                    model.repository.discardPhotos(listOf(id))
                    return@launch
                }
                model.images.putFull(id, withContext(Dispatchers.Default) { processed.full.decodeToImageBitmap() })
                step = Step.Marking(id, emptyList())
            } catch (e: Exception) {
                step = Step.Camera
                throw e
            }
        }
    }

    fun addMark(mark: Mark) = updateMarks { it + mark }

    fun undo() = updateMarks { it.dropLast(1) }

    private fun updateMarks(f: (List<Mark>) -> List<Mark>) {
        (step as? Step.Marking)?.let { step = it.copy(marks = f(it.marks)) }
    }

    /** Back from the mark step: drop this photo and take another. */
    fun retakeCurrent() {
        val marking = step as? Step.Marking ?: return
        step = Step.Camera
        model.scope.launch { model.repository.discardPhotos(listOf(marking.photoId)) }
    }

    fun addAnother() {
        val marking = step as? Step.Marking ?: return
        photos = photos + Photo(marking.photoId, marking.marks)
        step = Step.Camera
    }

    /** Done: replaces the place or appends to it, depending on [mode]. */
    fun commit() {
        val marking = step as? Step.Marking ?: return
        val all = photos + Photo(marking.photoId, marking.marks)
        when (mode) {
            CaptureMode.NewPlace -> {
                val place = Place(id = newId(), photos = all, location = fix?.best)
                model.update { s, t -> s.commitPlace(itemId, place, t) }
                fix?.finishFor(itemId, place.id)
            }
            CaptureMode.AppendPhotos -> model.update { s, _ -> s.appendPhotos(itemId, all) }
        }
        model.endCapture(this, discard = false)
    }

    fun cancel() = model.endCapture(this, discard = true)

    internal fun discardAll() {
        fix?.stop()
        val ids = photos.map { it.id } + listOfNotNull((step as? Step.Marking)?.photoId)
        if (ids.isNotEmpty()) model.scope.launch { model.repository.discardPhotos(ids) }
    }
}
