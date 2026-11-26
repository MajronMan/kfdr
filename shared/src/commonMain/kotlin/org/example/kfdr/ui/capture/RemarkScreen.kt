package org.example.kfdr.ui.capture

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.example.kfdr.AppModel
import org.example.kfdr.model.setMarks
import org.example.kfdr.ui.SystemBackHandler
import org.example.kfdr.ui.image.rememberFullImage
import org.example.kfdr.ui.theme.FramedButton

/** Re-edits the marks of one existing photo. Undo also removes marks saved earlier. */
@Composable
fun RemarkScreen(model: AppModel, itemId: String, photoId: String, onDone: () -> Unit) {
    val store by model.store.collectAsState()
    val item = store.items.find { it.id == itemId }
    val original = item?.place?.photos?.find { it.id == photoId }?.marks
    if (item == null || original == null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }
    var marks by rememberSaveable(photoId, stateSaver = MarksSaver) { mutableStateOf(original) }
    SystemBackHandler(onBack = onDone)
    MarkScreen(
        image = rememberFullImage(model.images, photoId),
        marks = marks,
        onAdd = { marks = marks + it },
        onUndo = { marks = marks.dropLast(1) },
        backLabel = "Cancel",
        onBack = onDone,
    ) {
        FramedButton(
            "Save",
            onClick = {
                val result = marks
                model.update { s, _ -> s.setMarks(itemId, photoId, result) }
                onDone()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
