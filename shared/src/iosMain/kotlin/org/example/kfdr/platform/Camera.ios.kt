package org.example.kfdr.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import org.example.kfdr.ui.theme.CameraDrawing
import org.example.kfdr.ui.theme.FramedButton
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.TypedAction
import org.example.kfdr.ui.theme.Palette
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIRectFill
import platform.darwin.NSObject
import kotlin.experimental.ExperimentalNativeApi

@Composable
actual fun CameraCapture(
    itemName: String,
    photoNumber: Int,
    lastPhoto: ImageBitmap?,
    draftCount: Int,
    onPhoto: (ByteArray) -> Unit,
    onCancel: () -> Unit,
) {
    val cameraSource = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
    if (!UIImagePickerController.isSourceTypeAvailable(cameraSource)) {
        NoCamera(onPhoto, onCancel)
        return
    }

    val host = LocalUIViewController.current
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    val currentOnCancel by rememberUpdatedState(onCancel)
    // The picker dismisses itself on cancel, so a confirmation dialog shown by the caller isn't
    // hidden behind it; this screen then offers to reopen it.
    var showPicker by remember { mutableStateOf(true) }

    Column(
        Modifier.fillMaxSize().background(Palette.Sheet).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!showPicker) {
            Text(itemName, style = Kfdr.type.itemName)
            Text("Photo $photoNumber", style = Kfdr.type.annotation.copy(color = Palette.InkSoft))
            FramedButton("Take photo", onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth())
            TypedAction("CANCEL", onCancel)
        }
    }

    DisposableEffect(host, showPicker) {
        if (!showPicker) return@DisposableEffect onDispose { }
        // The picker holds its delegate weakly; this effect keeps it alive.
        val delegate = PickerDelegate(
            onImage = { image ->
                showPicker = false
                currentOnPhoto(UIImageJPEGRepresentation(image, 0.95)!!.toByteArray())
            },
            onCancel = {
                showPicker = false
                currentOnCancel()
            },
        )
        val picker = UIImagePickerController().apply {
            sourceType = cameraSource
            allowsEditing = false
            setDelegate(delegate)
        }
        host.presentViewController(picker, animated = true, completion = null)
        onDispose {
            picker.setDelegate(null)
            if (picker.presentingViewController != null) picker.dismissViewControllerAnimated(true, completion = null)
        }
    }
}

/**
 * Receives the shot. The image goes to the app only; nothing calls UIImageWriteToSavedPhotosAlbum.
 * The picker is dismissed when `showPicker` turns false and its effect is disposed.
 */
private class PickerDelegate(
    private val onImage: (UIImage) -> Unit,
    private val onCancel: () -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>,
    ) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        if (image != null) onImage(image) else onCancel()
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) = onCancel()
}

/** The simulator has no camera. Debug builds can use a generated test photo instead. */
@OptIn(ExperimentalNativeApi::class)
@Composable
private fun NoCamera(onPhoto: (ByteArray) -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Palette.Sheet).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CameraDrawing(Modifier.fillMaxWidth().height(130.dp))
        Text("This device has no camera.", style = Kfdr.type.body, textAlign = TextAlign.Center)
        if (kotlin.native.Platform.isDebugBinary) {
            FramedButton("Use a test photo", onClick = { onPhoto(testPhoto()) }, modifier = Modifier.fillMaxWidth(), primary = false)
        }
        TypedAction("CANCEL", onCancel)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun testPhoto(): ByteArray {
    val w = 1200.0
    val h = 900.0
    val format = UIGraphicsImageRendererFormat.preferredFormat().apply { setScale(1.0) }
    val image = UIGraphicsImageRenderer(size = CGSizeMake(w, h), format = format).imageWithActions { _ ->
        UIColor.colorWithRed(0.85, 0.80, 0.70, 1.0).setFill()
        UIRectFill(CGRectMake(0.0, 0.0, w, h))
        UIColor.colorWithRed(0.20, 0.30, 0.55, 1.0).setFill()
        UIRectFill(CGRectMake(250.0, 200.0, 700.0, 550.0))
        UIColor.colorWithRed(0.12, 0.18, 0.35, 1.0).setFill()
        UIRectFill(CGRectMake(300.0, 450.0, 280.0, 250.0))
    }
    return UIImageJPEGRepresentation(image, 0.9)!!.toByteArray()
}
