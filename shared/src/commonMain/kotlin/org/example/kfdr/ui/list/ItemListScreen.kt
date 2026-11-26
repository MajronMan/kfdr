package org.example.kfdr.ui.list

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.example.kfdr.AppModel
import org.example.kfdr.model.Item
import org.example.kfdr.model.ItemState
import org.example.kfdr.model.addItem
import org.example.kfdr.model.deleteItem
import org.example.kfdr.model.newId
import org.example.kfdr.model.rename
import org.example.kfdr.ui.ConfirmDialog
import org.example.kfdr.ui.NameDialog
import org.example.kfdr.ui.format.listSubtitle
import org.example.kfdr.ui.photoCount
import org.example.kfdr.ui.rememberNow
import org.example.kfdr.ui.theme.DrawerSection
import org.example.kfdr.ui.theme.HRule
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.KfdrLogo
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.MenuEntry
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.SheetMenu
import org.example.kfdr.ui.theme.StateGlyph
import org.example.kfdr.ui.theme.TypedAction
import org.example.kfdr.ui.theme.VRule
import org.example.kfdr.ui.theme.frame
import org.example.kfdr.ui.theme.spoken
import kotlin.time.Instant

private val NumberColumn = 52.dp
private val StateColumn = 48.dp

/**
 * The home list, drawn as a sheet: items as numbered positions inside a contour frame, and a footer
 * that holds the add button and a title block with the count of each state.
 */
@Composable
fun ItemListScreen(model: AppModel, onOpen: (Item) -> Unit, onSettings: () -> Unit) {
    val store by model.store.collectAsState()
    val items = remember(store.items) { store.items.sortedByDescending { it.stateChangedAt } }
    val now by rememberNow()

    var adding by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Pair<Int, Rect>?>(null) }
    var renaming by remember { mutableStateOf<Item?>(null) }
    var deleting by remember { mutableStateOf<Pair<Int, Item>?>(null) }

    Column(Modifier.fillMaxSize().background(Palette.Sheet)) {
        Masthead(onSettings)
        Column(
            Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp).frame(),
        ) {
            if (items.isEmpty()) {
                EmptySheet(Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(items, key = { _, it -> it.id }) { index, item ->
                        var bounds by remember { mutableStateOf(Rect.Zero) }
                        ItemRow(
                            number = index + 1,
                            item = item,
                            now = now,
                            modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                            onClick = { onOpen(item) },
                            onLongClick = { menuFor = index to bounds },
                        )
                        HRule(color = Palette.Rule)
                    }
                }
            }
            HRule(Lines.Contour)
            Footer(items, onAdd = { adding = true })
        }
    }

    menuFor?.let { (index, rowBounds) ->
        val item = items.getOrNull(index) ?: return@let
        val lift = with(LocalDensity.current) { 4.dp.toPx() }
        SheetMenu(
            anchor = Rect(rowBounds.left - lift, rowBounds.top, rowBounds.right + lift, rowBounds.bottom),
            entries = listOf(
                MenuEntry("Rename", { renaming = item }),
                MenuEntry("Delete item", { deleting = index to item }, destructive = true),
            ),
            onDismiss = { menuFor = null },
            width = 220.dp,
            startInset = NumberColumn,
            title = item.name,
        ) {
            ItemRow(
                number = index + 1,
                item = item,
                now = now,
                modifier = Modifier.background(Palette.Highlight).frame(),
                onClick = {},
                onLongClick = {},
            )
        }
    }

    if (adding) {
        NameDialog(
            header = "New item",
            confirmLabel = "Add",
            onConfirm = { name ->
                adding = false
                val id = newId()
                model.update { s, t -> s.addItem(id, name, t) }
            },
            onDismiss = { adding = false },
        )
    }
    renaming?.let { item ->
        NameDialog(
            header = "Rename",
            confirmLabel = "Save",
            initial = item.name,
            onConfirm = { name ->
                renaming = null
                model.update { s, _ -> s.rename(item.id, name) }
            },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { (index, item) ->
        val photos = item.place?.photos?.size ?: 0
        ConfirmDialog(
            header = "Delete item",
            headerRight = "Pos. ${index + 1}",
            question = if (photos > 0) "Delete ${item.name} and ${photoCount(photos)}?" else "Delete ${item.name}?",
            note = if (photos > 0) "The marks, note and saved location go too. This can't be undone."
            else "This can't be undone.",
            dismissLabel = "Keep",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                deleting = null
                model.update { s, _ -> s.deleteItem(item.id) }
            },
            onDismiss = { deleting = null },
        )
    }
}

/** The logo and a typed SETTINGS. */
@Composable
private fun Masthead(onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KfdrLogo(40.dp)
        Box(Modifier.weight(1f))
        TypedAction("SETTINGS", onSettings)
    }
}

/** A position: its number in a circle, the name lettered, the subtitle, the state symbol. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(
    number: Int,
    item: Item,
    now: Instant,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val subtitle = listSubtitle(item, now)
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 72.dp)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .semantics(mergeDescendants = true) { contentDescription = "${item.name}, $subtitle" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(NumberColumn), contentAlignment = Alignment.Center) { PositionNumber(number) }
        Column(
            Modifier.weight(1f).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(item.name, style = Kfdr.type.itemName, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = Kfdr.type.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.width(StateColumn), contentAlignment = Alignment.Center) { StateGlyph(item.state) }
    }
}

/** A position number in a thin circle, as on a drawing's parts list. */
@Composable
private fun PositionNumber(number: Int) {
    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(30.dp)) {
            drawCircle(Palette.Ink, size.minDimension / 2f - Lines.Thin.toPx(), style = Stroke(Lines.Thin.toPx()))
        }
        Text("$number", style = Kfdr.type.annotation.copy(fontSize = Kfdr.type.small.fontSize), textAlign = TextAlign.Center)
    }
}

/**
 * The add button, and the title block: a cell per state with its symbol, how many items are in it,
 * and the legend word beneath, so a newcomer can read the symbols in the list.
 */
@Composable
private fun Footer(items: List<Item>, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 68.dp)) {
        Box(
            Modifier.weight(1f).fillMaxHeight()
                .clickable(role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = "Add item"; role = Role.Button }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "+ ADD ITEM",
                style = Kfdr.type.value,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = Kfdr.type.itemName.fontSize),
            )
        }
        listOf(ItemState.Stored, ItemState.WithYou, ItemState.NoPlace).forEach { state ->
            val count = items.count { it.state == state }
            VRule()
            Column(
                Modifier.width(66.dp).fillMaxHeight().padding(vertical = 8.dp)
                    .clearAndSetSemantics { contentDescription = "$count ${state.spoken()}" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StateGlyph(state, 18.dp)
                    Text("$count", style = Kfdr.type.annotation)
                }
                Text(
                    state.legend(),
                    style = Kfdr.type.small.copy(fontSize = 11.sp, lineHeight = 13.sp),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The title block's legend word for a state: shorter than the spoken one, to fit its cell. */
private fun ItemState.legend() = when (this) {
    ItemState.Stored -> "stored"
    ItemState.WithYou -> "with you"
    ItemState.NoPlace -> "no place"
}

/** No items: a drawer in section, and one line on how to begin. */
@Composable
private fun EmptySheet(modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionCaption("Section A–A")
        DrawerSection(Modifier.fillMaxWidth().height(150.dp).padding(vertical = 8.dp))
        Text(
            "Nothing stashed yet.",
            style = Kfdr.type.itemName,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 18.dp),
        )
        Text(
            "Tap + Add item, name the thing, then photograph where it goes.",
            style = Kfdr.type.bodySoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** A drawing's view designation, lettered: "Section A–A". */
@Composable
private fun SectionCaption(text: String) =
    Text(text, style = Kfdr.type.annotation.copy(color = Palette.InkSoft), modifier = Modifier.clearAndSetSemantics { })
