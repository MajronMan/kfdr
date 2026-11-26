package org.example.kfdr.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A full-screen in-app camera. Calls [onPhoto] with the JPEG of one shot, or [onCancel].
 * Photos never pass through the system gallery or another camera app.
 *
 * [itemName], [photoNumber], [lastPhoto] and [draftCount] label the shot ("Passport · PHOTO 2")
 * and show the previous photo of this capture; platforms using a system camera UI may ignore them.
 */
@Composable
expect fun CameraCapture(
    itemName: String,
    photoNumber: Int,
    lastPhoto: ImageBitmap?,
    draftCount: Int,
    onPhoto: (ByteArray) -> Unit,
    onCancel: () -> Unit,
)
