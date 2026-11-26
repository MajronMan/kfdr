package org.example.kfdr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import kotlinx.coroutines.launch
import org.example.kfdr.AppModel
import org.example.kfdr.lock.LockScreen
import org.example.kfdr.ui.capture.CaptureMode
import org.example.kfdr.ui.capture.CaptureRoute
import org.example.kfdr.ui.capture.CaptureScreen
import org.example.kfdr.ui.capture.RemarkRoute
import org.example.kfdr.ui.capture.RemarkScreen
import org.example.kfdr.ui.list.ItemListScreen
import org.example.kfdr.ui.place.PlaceScreen
import org.example.kfdr.ui.settings.LockToggle
import org.example.kfdr.ui.settings.SettingsScreen
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.KfdrTheme
import org.example.kfdr.ui.theme.OverlayHostBox
import org.example.kfdr.ui.theme.Palette

@Serializable data object ListRoute
@Serializable data object SettingsRoute
@Serializable data class PlaceRoute(val itemId: String)

@Composable
fun App(model: AppModel) {
    KfdrTheme {
        Surface(Modifier.fillMaxSize(), color = Palette.Sheet) {
            val loaded by model.loaded.collectAsState()
            if (loaded) Locked(model) { OverlayHostBox { SheetWidth { Navigation(model) } } }
            Messages(model)
        }
    }
}

@Composable
private fun Navigation(model: AppModel) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = ListRoute) {
        composable<ListRoute> {
            ItemListScreen(
                model = model,
                onOpen = { item ->
                    if (item.place != null) nav.navigate(PlaceRoute(item.id))
                    else nav.navigate(CaptureRoute(item.id, CaptureMode.NewPlace))
                },
                onSettings = { nav.navigate(SettingsRoute) },
            )
        }
        composable<PlaceRoute> { entry ->
            val itemId = entry.toRoute<PlaceRoute>().itemId
            PlaceScreen(
                model = model,
                itemId = itemId,
                onBack = { nav.popBackStack() },
                onCapture = { mode -> nav.navigate(CaptureRoute(itemId, mode)) },
                onRemark = { photoId -> nav.navigate(RemarkRoute(itemId, photoId)) },
            )
        }
        composable<CaptureRoute> { entry ->
            val route = entry.toRoute<CaptureRoute>()
            CaptureScreen(model, route.itemId, route.mode) { committed ->
                if (committed) {
                    // Show the result in the viewer, with the list underneath, whichever way we came.
                    nav.navigate(PlaceRoute(route.itemId)) { popUpTo<ListRoute>() }
                } else {
                    nav.popBackStack()
                }
            }
        }
        composable<RemarkRoute> { entry ->
            val route = entry.toRoute<RemarkRoute>()
            RemarkScreen(model, route.itemId, route.photoId, onDone = { nav.popBackStack() })
        }
        composable<SettingsRoute> {
            val scope = rememberCoroutineScope()
            SettingsScreen(
                model = model,
                lock = LockToggle(
                    available = model.platform.deviceAuth.isAvailable(),
                    onRequestEnable = { scope.launch { model.lock.enable() } },
                ),
                onBack = { nav.popBackStack() },
            )
        }
    }
}

/**
 * Until the first unlock, [content] isn't composed at all. On a later relock it stays composed (so
 * the screen you were on survives) but is covered and hidden from accessibility.
 */
@Composable
private fun Locked(model: AppModel, content: @Composable () -> Unit) {
    var everUnlocked by remember { mutableStateOf(false) }
    val locked = model.lock.locked
    if (!locked) everUnlocked = true
    Box(Modifier.fillMaxSize()) {
        if (everUnlocked) {
            Box(if (locked) Modifier.clearAndSetSemantics { } else Modifier) { content() }
        }
        if (locked) LockScreen(model.lock)
    }
}

@Composable
private fun Messages(model: AppModel) {
    val host = remember { SnackbarHostState() }
    LaunchedEffect(model) { model.messages.collect { host.showSnackbar(it) } }
    Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        SnackbarHost(host) { data ->
            Text(
                data.visuals.message,
                style = Kfdr.type.body.copy(color = Palette.Sheet),
                modifier = Modifier.padding(16.dp).background(Palette.Ink).padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

/**
 * The drawing sheet keeps a phone's width on tablets, centred on the ground, so names stay near
 * their state symbols and the photo near its notes. Overlays still cover the whole screen.
 */
@Composable
fun SheetWidth(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = SheetMaxWidth).fillMaxSize()) { content() }
    }
}

private val SheetMaxWidth = 600.dp
