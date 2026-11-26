package org.example.kfdr.platform

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.example.kfdr.ui.SystemBackHandler
import org.example.kfdr.ui.theme.CameraDrawing
import org.example.kfdr.ui.theme.FramedButton
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.TypedAction
import org.example.kfdr.ui.theme.centreLine
import org.example.kfdr.ui.theme.frame
import java.io.File

@Composable
actual fun CameraCapture(
    itemName: String,
    photoNumber: Int,
    lastPhoto: ImageBitmap?,
    draftCount: Int,
    onPhoto: (ByteArray) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    fun granted() = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var permission by remember { mutableStateOf(if (granted()) Permission.Granted else Permission.Unknown) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permission = if (ok) Permission.Granted else Permission.Denied
    }
    LaunchedEffect(Unit) { if (permission == Permission.Unknown) launcher.launch(Manifest.permission.CAMERA) }
    SystemBackHandler(onBack = onCancel)

    val currentOnPhoto by rememberUpdatedState(onPhoto)
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FIT_CENTER } }

    fun shoot() {
        busy = true
        error = null
        // CameraX writes the EXIF orientation into the file; ImageProcessor applies it.
        imageCapture.targetRotation = previewView.display?.rotation ?: imageCapture.targetRotation
        val file = File(context.cacheDir, "capture.jpg")
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            context.mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val bytes = file.readBytes()
                    file.delete()
                    busy = false
                    currentOnPhoto(bytes)
                }

                override fun onError(exception: ImageCaptureException) {
                    file.delete()
                    busy = false
                    error = "Couldn't take the photo. Try again."
                }
            },
        )
    }

    // The sheet above and below; the live preview between, as the one dark view.
    Column(Modifier.fillMaxSize().background(Palette.Sheet)) {
        // "Passport · PHOTO 2": which item and which shot.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(itemName, style = Kfdr.type.itemName, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            Text("Photo $photoNumber", style = Kfdr.type.annotation.copy(color = Palette.InkSoft), modifier = Modifier.padding(bottom = 2.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Palette.Darkroom), contentAlignment = Alignment.Center) {
            when (permission) {
                Permission.Granted -> {
                    CameraBinding(previewView, imageCapture)
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    Crosshair()
                }
                Permission.Denied -> CameraDenied(
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onRetry = { if (granted()) permission = Permission.Granted else launcher.launch(Manifest.permission.CAMERA) },
                )
                Permission.Unknown -> Unit
            }
            error?.let {
                Text(
                    it,
                    style = Kfdr.type.body,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).background(Palette.Sheet).frame()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 8.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { TypedAction("CANCEL", onCancel) }
            Box(Modifier.width(8.dp))
            FramedButton(
                if (busy) "Taking…" else "Take photo",
                onClick = ::shoot,
                enabled = permission == Permission.Granted && !busy,
                modifier = Modifier.width(236.dp).semantics { contentDescription = "Take photo" },
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                if (draftCount > 0) LastPhoto(lastPhoto, draftCount)
            }
        }
    }
}

private enum class Permission { Unknown, Granted, Denied }

@Composable
private fun CameraBinding(previewView: PreviewView, imageCapture: ImageCapture) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            provider = future.get().apply {
                unbindAll()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            }
        }, context.mainExecutor)
        onDispose { provider?.unbindAll() }
    }
}

/** The view's centre lines, dash-dot, over the live picture. */
@Composable
private fun Crosshair() {
    Canvas(Modifier.size(72.dp)) {
        val line = Color.White.copy(alpha = 0.85f)
        val w = Lines.Thin.toPx() * 1.5f
        drawLine(line, Offset(0f, center.y), Offset(size.width, center.y), w, pathEffect = centreLine())
        drawLine(line, Offset(center.x, 0f), Offset(center.x, size.height), w, pathEffect = centreLine())
    }
}

/** The previous shot of this capture, framed, with how many there are so far. */
@Composable
private fun LastPhoto(image: ImageBitmap?, count: Int) {
    Box(Modifier.size(56.dp).semantics { contentDescription = "$count photo${if (count == 1) "" else "s"} so far" }) {
        Box(Modifier.fillMaxSize().padding(top = 6.dp, end = 6.dp).frame().background(Palette.Photo)) {
            image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        Text(
            "$count",
            style = Kfdr.type.annotation.copy(fontSize = Kfdr.type.small.fontSize),
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopEnd).background(Palette.Sheet).frame(Lines.Thin).size(20.dp),
        )
    }
}

/** No camera access: the camera drawn in section, why it's needed, and the way to allow it. */
@Composable
private fun CameraDenied(onOpenSettings: () -> Unit, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Palette.Sheet).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CameraDrawing(Modifier.fillMaxWidth().height(130.dp))
        Text(
            "kfdr needs the camera to photograph where you put things. Photos stay inside the app.",
            style = Kfdr.type.body,
            textAlign = TextAlign.Center,
        )
        FramedButton("Open settings", onOpenSettings, Modifier.fillMaxWidth(), primary = false)
        TypedAction("TRY AGAIN", onRetry)
    }
}
