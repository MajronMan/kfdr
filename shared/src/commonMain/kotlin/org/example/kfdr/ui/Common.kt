package org.example.kfdr.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.example.kfdr.ui.theme.DialogNote
import org.example.kfdr.ui.theme.DialogQuestion
import org.example.kfdr.ui.theme.LineField
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.SheetDialog
import org.example.kfdr.ui.theme.RuledButton
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The current time, refreshed every 30 s, for relative timestamps. */
@Composable
fun rememberNow(): State<Instant> = produceState(Clock.System.now()) {
    while (true) {
        delay(30.seconds)
        value = Clock.System.now()
    }
}

/** A dialog with one required name, written on a line; used to add and rename items. */
@Composable
fun NameDialog(
    header: String,
    confirmLabel: String,
    initial: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    val focus = remember { FocusRequester() }
    val valid = value.text.isNotBlank()
    SheetDialog(
        header = header,
        onDismiss = onDismiss,
        buttons = listOf(
            RuledButton("Cancel", onDismiss),
            RuledButton(confirmLabel, { onConfirm(value.text) }, enabled = valid),
        ),
    ) {
        DialogQuestion("Name of the thing")
        LineField(
            value = value,
            onValueChange = { value = it },
            label = null,
            textStyle = Kfdr.type.itemName,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (valid) onConfirm(value.text) }),
            fieldModifier = Modifier.focusRequester(focus),
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
        // Here, inside the dialog's content: it is composed by the overlay host, a frame after
        // this function, and the field must exist before it can take focus.
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

/** A yes/no question: "KEEP | DELETE". The confirming button is red when it destroys something. */
@Composable
fun ConfirmDialog(
    header: String,
    question: String,
    note: String?,
    dismissLabel: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    headerRight: String? = null,
    destructive: Boolean = false,
) {
    SheetDialog(
        header = header,
        headerRight = headerRight,
        onDismiss = onDismiss,
        buttons = listOf(
            RuledButton(dismissLabel, onDismiss),
            RuledButton(confirmLabel, onConfirm, color = if (destructive) Palette.Red else Palette.Ink),
        ),
    ) {
        DialogQuestion(question)
        if (note != null) DialogNote(note)
    }
}

fun photoCount(n: Int) = if (n == 1) "1 photo" else "$n photos"
