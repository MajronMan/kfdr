package org.example.kfdr.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * Dialogs and menus are drawn by the app itself, above the screens, rather than in platform dialog
 * windows: the designs need their own scrim and paper, and menus are placed relative to the row or
 * button that opened them, in the same (root) coordinates as everything else.
 */
class OverlayHost {
    internal val entries = mutableStateListOf<OverlayEntry>()
}

internal class OverlayEntry(content: @Composable () -> Unit) {
    var content by mutableStateOf(content)
}

private val LocalOverlayHost = staticCompositionLocalOf<OverlayHost> { error("OverlayHostBox missing") }

/** Hosts overlays above [content]; while any is shown, [content] is hidden from accessibility. */
@Composable
fun OverlayHostBox(content: @Composable () -> Unit) {
    val host = remember { OverlayHost() }
    CompositionLocalProvider(LocalOverlayHost provides host) {
        Box(Modifier.fillMaxSize()) {
            Box(if (host.entries.isEmpty()) Modifier else Modifier.clearAndSetSemantics { }) { content() }
            host.entries.forEach { entry -> key(entry) { entry.content() } }
        }
    }
}

/** Shows [content] full-screen above everything while this call is in the composition. */
@Composable
fun Overlay(content: @Composable () -> Unit) {
    val host = LocalOverlayHost.current
    val entry = remember { OverlayEntry(content) }
    entry.content = content
    DisposableEffect(host, entry) {
        host.entries += entry
        onDispose { host.entries -= entry }
    }
}
