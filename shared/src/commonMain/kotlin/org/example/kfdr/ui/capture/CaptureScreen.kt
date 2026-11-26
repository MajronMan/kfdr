package org.example.kfdr.ui.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.example.kfdr.AppModel
import org.example.kfdr.model.updateSettings
import org.example.kfdr.platform.CameraCapture
import org.example.kfdr.platform.RequestLocationPermission
import org.example.kfdr.ui.ConfirmDialog
import org.example.kfdr.ui.SystemBackHandler
import org.example.kfdr.ui.image.rememberFullImage
import org.example.kfdr.ui.image.rememberThumb
import org.example.kfdr.ui.photoCount
import org.example.kfdr.ui.theme.FramedButton
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Palette

/**
 * Camera → mark, repeated with "Add another", until Done ([onFinished] with true) or cancel
 * ([onFinished] with false).
 */
@Composable
fun CaptureScreen(model: AppModel, itemId: String, mode: CaptureMode, onFinished: (committed: Boolean) -> Unit) {
    val session = remember(itemId, mode) { model.captureSession(itemId, mode) }
    val store by model.store.collectAsState()
    val item = store.items.find { it.id == itemId }
    val name = item?.name ?: ""
    var confirmDiscard by remember { mutableStateOf(false) }

    fun cancel() {
        if (session.draftCount == 0) {
            session.cancel()
            onFinished(false)
        } else {
            confirmDiscard = true
        }
    }

    LocationPermissionOnce(model, session)

    when (val step = session.step) {
        CaptureSession.Step.Camera -> CameraCapture(
            itemName = name,
            // Adding to a place continues its numbering.
            photoNumber = session.photos.size + 1 +
                if (mode == CaptureMode.AppendPhotos) item?.place?.photos?.size ?: 0 else 0,
            lastPhoto = session.photos.lastOrNull()?.let { rememberThumb(model.images, it.id) },
            draftCount = session.photos.size,
            onPhoto = session::onPhotoTaken,
            onCancel = ::cancel,
        )
        CaptureSession.Step.Processing -> {
            SystemBackHandler { }
            Box(Modifier.fillMaxSize().background(Palette.Sheet), contentAlignment = Alignment.Center) {
                Text("Processing the photo…", style = Kfdr.type.annotation.copy(color = Palette.InkSoft))
            }
        }
        is CaptureSession.Step.Marking -> {
            SystemBackHandler { session.retakeCurrent() }
            MarkScreen(
                image = rememberFullImage(model.images, step.photoId),
                marks = step.marks,
                onAdd = session::addMark,
                onUndo = session::undo,
                backLabel = "Back",
                onBack = session::retakeCurrent,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FramedButton("Add another", session::addAnother, Modifier.weight(1f).height(60.dp), primary = false)
                    FramedButton(
                        "Done",
                        {
                            session.commit()
                            onFinished(true)
                        },
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            header = "Cancel capture",
            question = "Discard ${photoCount(session.draftCount)}?",
            note = when {
                mode == CaptureMode.AppendPhotos -> "$name keeps the photos it had."
                item?.place != null -> "$name keeps its previous place."
                else -> "$name stays without a place."
            },
            dismissLabel = "Keep",
            confirmLabel = "Discard",
            destructive = true,
            onConfirm = {
                confirmDiscard = false
                session.cancel()
                onFinished(false)
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

/**
 * Asks for location the first time a new place reaches the mark step. Asking there, rather than
 * when the camera opens, keeps it from colliding with the camera permission prompt.
 */
@Composable
private fun LocationPermissionOnce(model: AppModel, session: CaptureSession) {
    val store by model.store.collectAsState()
    val settings = store.settings
    var asking by remember { mutableStateOf(false) }
    val marking = session.step is CaptureSession.Step.Marking
    LaunchedEffect(marking) {
        if (marking && session.mode == CaptureMode.NewPlace && settings.saveLocation &&
            !settings.askedForLocation && !model.platform.location.hasPermission()
        ) {
            asking = true
        }
    }
    if (asking) {
        RequestLocationPermission { granted ->
            asking = false
            model.update { s, _ -> s.updateSettings { it.copy(askedForLocation = true) } }
            if (granted) session.onLocationPermissionGranted()
        }
    }
}
