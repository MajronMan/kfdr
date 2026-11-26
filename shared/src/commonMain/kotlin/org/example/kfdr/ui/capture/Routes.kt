package org.example.kfdr.ui.capture

import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.example.kfdr.model.Mark

@Serializable
enum class CaptureMode {
    /** Place it, Retake, or Somewhere new: Done replaces the whole place. */
    NewPlace,

    /** Done appends the photos to the existing place. */
    AppendPhotos,
}

/** [modeName] rather than the enum: enum route arguments need an explicit NavType on iOS. */
@Serializable
data class CaptureRoute(val itemId: String, val modeName: String) {
    constructor(itemId: String, mode: CaptureMode) : this(itemId, mode.name)

    val mode: CaptureMode get() = CaptureMode.valueOf(modeName)
}
@Serializable data class RemarkRoute(val itemId: String, val photoId: String)

private val marksSerializer = ListSerializer(Mark.serializer())

/** Keeps in-progress marks across configuration changes and process death. */
val MarksSaver = Saver<List<Mark>, String>(
    save = { Json.encodeToString(marksSerializer, it) },
    restore = { Json.decodeFromString(marksSerializer, it) },
)
