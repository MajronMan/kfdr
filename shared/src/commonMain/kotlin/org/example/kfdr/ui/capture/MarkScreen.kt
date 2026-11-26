package org.example.kfdr.ui.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import org.example.kfdr.model.Mark
import org.example.kfdr.ui.marks.MarkEditor
import org.example.kfdr.ui.theme.BackMark
import org.example.kfdr.ui.theme.HRule
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.TypedAction

/**
 * Editor for one photo's marks, on the sheet: [backLabel] and UNDO above, the photo mounted as a
 * framed view, and [actions] beneath. The caller decides what leaving and saving mean.
 */
@Composable
fun MarkScreen(
    image: ImageBitmap?,
    marks: List<Mark>,
    onAdd: (Mark) -> Unit,
    onUndo: () -> Unit,
    backLabel: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Palette.Sheet)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackMark(onBack, label = backLabel)
                Box(Modifier.weight(1f))
                TypedAction("UNDO", onUndo, enabled = marks.isNotEmpty())
            }
            Text(
                "Tap to mark a spot · drag for an arrow",
                style = Kfdr.type.small,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            )
        }
        Box(Modifier.padding(horizontal = 16.dp)) { HRule(Lines.Contour) }

        Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            if (image == null) {
                Text("Loading the photo…", style = Kfdr.type.annotation.copy(color = Palette.InkSoft))
            } else {
                MarkEditor(image, marks, onAdd, Modifier.fillMaxSize())
            }
        }

        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 20.dp)) {
            actions()
        }
    }
}
