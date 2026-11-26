package org.example.kfdr.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.example.kfdr.model.ItemState
import org.example.kfdr.ui.SystemBackHandler
import kotlin.math.roundToInt

// ---- Lines -----------------------------------------------------------------------------------

/** A drawn frame: a visible contour by default. */
fun Modifier.frame(width: Dp = Lines.Contour, color: Color = Palette.Ink) = border(width, color)

/** The dashed hidden-line frame of a control that can't be used. */
fun Modifier.hiddenFrame(width: Dp = 1.5.dp, color: Color = Palette.Disabled) = drawBehind {
    val w = width.toPx()
    drawRect(color, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, pathEffect = hiddenLine()))
}

/** A thin line along the bottom to write on. */
fun Modifier.writingLine(width: Dp = Lines.Thin, color: Color = Palette.Ink) = drawBehind {
    val w = width.toPx()
    drawLine(color, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
}

@Composable
fun HRule(thickness: Dp = Lines.Thin, color: Color = Palette.Ink) =
    Box(Modifier.fillMaxWidth().height(thickness).background(color))

@Composable
fun VRule(thickness: Dp = Lines.Thin, color: Color = Palette.Ink) =
    Box(Modifier.fillMaxHeight().width(thickness).background(color))

// ---- Text ------------------------------------------------------------------------------------

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Palette.Ink) =
    Text(text.uppercase(), style = Kfdr.type.label.copy(color = color), modifier = modifier)

// ---- Header ----------------------------------------------------------------------------------

/**
 * A header action set in type rather than drawn as an icon: "BACK", "MORE", "SETTINGS". At least
 * 48 dp square to touch; [description] replaces the label for screen readers when the label has glyphs.
 */
@Composable
fun TypedAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    color: Color = Palette.Ink,
    enabled: Boolean = true,
    backArrow: Boolean = false,
) {
    val ink = if (enabled) color else Palette.Disabled
    Row(
        modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.clearAndSetSemantics { contentDescription = description; role = Role.Button } else Modifier)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (backArrow) BackArrow(ink)
        Text(label, style = Kfdr.type.label.copy(color = ink), maxLines = 1)
    }
}

/**
 * A drafting arrowhead on a short shaft, pointing back: the same slender head as a dimension
 * line's, so the screen carries one arrow.
 */
@Composable
private fun BackArrow(color: Color) {
    Canvas(Modifier.size(width = 18.dp, height = 8.dp)) {
        val y = size.height / 2f
        val head = 10.dp.toPx()
        drawLine(color, Offset(head * 0.6f, y), Offset(size.width, y), Lines.Thin.toPx() * 1.6f)
        arrowhead(Offset(0f, y), Offset(-1f, 0f), head, color)
    }
}

/** "BACK" with a drawn arrowhead, in headers. */
@Composable
fun BackMark(onBack: () -> Unit, label: String = "Back") =
    TypedAction(label.uppercase(), onBack, description = label, backArrow = true)

/** Width of each side of [SheetHeader], so the title stays centred. */
private val HeaderSide = 76.dp

/** Screen header below the status bar: typed back mark, lettered title, optional action, a contour rule. */
@Composable
fun SheetHeader(title: String, onBack: (() -> Unit)?, action: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(HeaderSide, 56.dp), contentAlignment = Alignment.CenterStart) {
                if (onBack != null) BackMark(onBack)
            }
            Text(
                title,
                style = Kfdr.type.title,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Box(Modifier.size(HeaderSide, 56.dp), contentAlignment = Alignment.CenterEnd) { action() }
        }
        Box(Modifier.padding(horizontal = 16.dp)) { HRule(Lines.Contour) }
    }
}

// ---- Buttons ---------------------------------------------------------------------------------

/**
 * A framed button on the sheet. Primary: a heavy frame and a lettered label ("TOOK IT"). Secondary:
 * a contour frame and a typed label. Disabled: a hidden-line frame.
 */
@Composable
fun FramedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    color: Color = Palette.Ink,
    enabled: Boolean = true,
) {
    val frame = when {
        !enabled -> Modifier.hiddenFrame()
        primary -> Modifier.frame(Lines.Heavy, color)
        else -> Modifier.frame(Lines.Contour, color)
    }
    Box(
        modifier.heightIn(min = if (primary) 60.dp else 52.dp).background(Palette.Sheet).then(frame)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val textColor = if (enabled) color else Palette.Disabled
        val style = (if (primary) Kfdr.type.value else Kfdr.type.button).copy(color = textColor)
        // One line always: a long label or a large font setting shrinks the lettering, never clips it.
        Text(
            label.uppercase(),
            style = style,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize),
        )
    }
}

class RuledButton(val label: String, val onClick: () -> Unit, val color: Color = Palette.Ink, val enabled: Boolean = true)

/** Typed buttons in a row split by thin rules, as at the bottom of dialogs: "CANCEL | ADD". */
@Composable
fun RuledButtons(buttons: List<RuledButton>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(54.dp)) {
        buttons.forEachIndexed { i, button ->
            if (i > 0) VRule()
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .clickable(enabled = button.enabled, role = Role.Button, onClick = button.onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    button.label.uppercase(),
                    style = Kfdr.type.button.copy(color = if (button.enabled) button.color else Palette.Disabled),
                )
            }
        }
    }
}

// ---- Switches and choices --------------------------------------------------------------------

/** OFF | ON, the chosen half filled with ink. Purely visual: the row around it handles the toggle. */
@Composable
fun RuledSwitch(checked: Boolean, enabled: Boolean = true) {
    Row(Modifier.size(92.dp, 40.dp).then(if (enabled) Modifier.frame(1.5.dp) else Modifier.hiddenFrame())) {
        listOf("OFF" to !checked, "ON" to checked).forEachIndexed { i, (label, on) ->
            if (i > 0 && enabled) VRule()
            // A disabled switch still shows its value, in disabled ink inside the hidden-line frame.
            val filled = on
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (!filled) Color.Transparent else if (enabled) Palette.Ink else Palette.Disabled),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = Kfdr.type.button.copy(
                        fontSize = Kfdr.type.label.fontSize,
                        color = when {
                            filled -> Palette.Sheet
                            !enabled -> Palette.Disabled
                            else -> Palette.InkSoft
                        },
                    ),
                )
            }
        }
    }
}

/** A framed row of typed choices; the chosen one filled with ink. */
@Composable
fun <T> RuledChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(48.dp).frame(1.5.dp).selectableGroup()) {
        options.forEachIndexed { i, (value, label) ->
            if (i > 0) VRule()
            val chosen = value == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (chosen) Palette.Ink else Color.Transparent)
                    .selectable(chosen, role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = Kfdr.type.button.copy(color = if (chosen) Palette.Sheet else Palette.Ink))
            }
        }
    }
}

// ---- Fields ----------------------------------------------------------------------------------

/** A typed label in capitals, then a thin line to write on. */
@Composable
fun LineField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    textStyle: TextStyle = Kfdr.type.note,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    fieldModifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) SectionLabel(label, color = Palette.InkSoft)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = textStyle.copy(color = Palette.Ink),
            cursorBrush = SolidColor(Palette.Ink),
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = fieldModifier.fillMaxWidth().writingLine(),
            decorationBox = { inner ->
                Box(Modifier.padding(top = 2.dp, bottom = 7.dp)) {
                    if (value.text.isEmpty() && placeholder != null) {
                        Text(placeholder, style = textStyle.copy(color = Palette.InkSoft))
                    }
                    inner()
                }
            },
        )
    }
}

// ---- Glyphs ----------------------------------------------------------------------------------

/**
 * Item state as a drafting symbol. Stored: a hatched section, the thing is put away in solid
 * material. With you: a dashed hidden outline, where it was but isn't now. No place yet: a centre
 * mark, a hole not yet drilled.
 */
@Composable
fun StateGlyph(state: ItemState, size: Dp = 20.dp) {
    Canvas(Modifier.size(size).clearAndSetSemantics { }) {
        val u = this.size.minDimension / 20f
        val c = center
        val r = 7.5f * u
        when (state) {
            ItemState.Stored -> {
                hatchCircle(c, r, spacing = 3.5f * u)
                drawCircle(Palette.Ink, r, c, style = Stroke(1.8f * u))
            }
            ItemState.WithYou -> drawCircle(
                Palette.Ink, r, c,
                style = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 2.1f * u))),
            )
            ItemState.NoPlace -> {
                drawCircle(Palette.InkSoft, r, c, style = Stroke(0.9f * u))
                val arm = 3.5f * u
                drawLine(Palette.InkSoft, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), 0.9f * u)
                drawLine(Palette.InkSoft, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), 0.9f * u)
            }
        }
    }
}

/** The words a screen reader says for a state symbol. */
fun ItemState.spoken() = when (this) {
    ItemState.Stored -> "stored"
    ItemState.WithYou -> "with you"
    ItemState.NoPlace -> "no place yet"
}

// ---- Dialogs and menus -----------------------------------------------------------------------

private fun Modifier.consumeTaps() = pointerInput(Unit) { detectTapGestures { } }

/**
 * A dialog drawn as a small sheet: a contour frame, a typed header, the body, and ruled buttons.
 * Tapping the scrim or going back dismisses it.
 */
@Composable
fun SheetDialog(
    header: String,
    buttons: List<RuledButton>,
    onDismiss: () -> Unit,
    headerRight: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Overlay {
    SystemBackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Palette.Scrim).pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .imePadding().padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().background(Palette.Sheet).frame().consumeTaps()
                .semantics { paneTitle = header },
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                SectionLabel(header, Modifier.weight(1f))
                if (headerRight != null) SectionLabel(headerRight, color = Palette.InkSoft)
            }
            HRule()
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
            HRule(Lines.Contour)
            RuledButtons(buttons)
        }
    }
}

/** A question in a dialog, lettered. */
@Composable
fun DialogQuestion(text: String) = Text(text, style = Kfdr.type.question)

@Composable
fun DialogNote(text: String) = Text(text, style = Kfdr.type.bodySoft)

class MenuEntry(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    /** A contour rule after this entry, separating groups. */
    val groupEnd: Boolean = false,
)

/**
 * A framed menu over a scrim, placed under [anchor] (root coordinates, px), flipping above it when
 * there is no room. [highlight] is drawn at [anchor] above the scrim, so the row or button that
 * opened the menu stays visible.
 */
@Composable
fun SheetMenu(
    anchor: Rect,
    entries: List<MenuEntry>,
    onDismiss: () -> Unit,
    width: Dp,
    alignEnd: Boolean = false,
    startInset: Dp = 0.dp,
    title: String? = null,
    highlight: @Composable () -> Unit = {},
) = Overlay {
    SystemBackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(Palette.Scrim).pointerInput(Unit) { detectTapGestures { onDismiss() } })
    Layout(
        content = {
            Box(Modifier.consumeTaps()) { highlight() }
            Column(
                Modifier.width(width).background(Palette.Sheet).frame().consumeTaps()
                    .semantics { if (title != null) paneTitle = title },
            ) {
                entries.forEachIndexed { i, entry ->
                    Box(
                        Modifier.fillMaxWidth().height(52.dp)
                            .clickable(enabled = entry.enabled, role = Role.Button) {
                                onDismiss()
                                entry.onClick()
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            entry.label,
                            style = Kfdr.type.body.copy(
                                fontSize = Kfdr.type.note.fontSize,
                                color = when {
                                    !entry.enabled -> Palette.Disabled
                                    entry.destructive -> Palette.Red
                                    else -> Palette.Ink
                                },
                            ),
                        )
                    }
                    if (i < entries.lastIndex) if (entry.groupEnd) HRule(Lines.Contour) else HRule(color = Palette.Rule)
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val highlightPlaceable = measurables[0].measure(
            Constraints.fixed(anchor.width.roundToInt().coerceAtLeast(0), anchor.height.roundToInt().coerceAtLeast(0)),
        )
        val menu = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val gap = 8.dp.roundToPx()
        val x = if (alignEnd) anchor.right.roundToInt() - menu.width else anchor.left.roundToInt() + startInset.roundToPx()
        val below = anchor.bottom.roundToInt() + gap
        val y = if (below + menu.height <= constraints.maxHeight) below
        else (anchor.top.roundToInt() - gap - menu.height).coerceAtLeast(0)
        layout(constraints.maxWidth, constraints.maxHeight) {
            highlightPlaceable.place(IntOffset(anchor.left.roundToInt(), anchor.top.roundToInt()))
            menu.place(x.coerceIn(0, (constraints.maxWidth - menu.width).coerceAtLeast(0)), y)
        }
    }
}
