package org.example.kfdr.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.example.kfdr.ui.theme.FramedButton
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.KfdrLogo
import org.example.kfdr.ui.theme.Palette

/** Shown instead of (or over) the app while locked; prompts automatically when it appears. */
@Composable
fun LockScreen(lock: AppLock) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { lock.unlock() }
    Box(Modifier.fillMaxSize().background(Palette.Sheet), contentAlignment = Alignment.TopCenter) {
        LockContent(scope, lock)
    }
}

@Composable
private fun LockContent(scope: CoroutineScope, lock: AppLock) {
    Column(
        Modifier.widthIn(max = 600.dp).fillMaxSize().navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 44.dp),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                KfdrLogo(80.dp)
                Text("by DRRH", style = Kfdr.type.label.copy(color = Palette.InkSoft, letterSpacing = 0.16.em))
            }
        }
        FramedButton("Unlock", onClick = { scope.launch { lock.unlock() } }, modifier = Modifier.fillMaxWidth())
    }
}

