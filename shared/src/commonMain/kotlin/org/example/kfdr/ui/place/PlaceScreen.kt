package org.example.kfdr.ui.place

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.example.kfdr.AppModel
import org.example.kfdr.model.ItemState
import org.example.kfdr.model.Photo
import org.example.kfdr.model.Place
import org.example.kfdr.model.deleteItem
import org.example.kfdr.model.deletePhoto
import org.example.kfdr.model.forgetPlace
import org.example.kfdr.model.putBack
import org.example.kfdr.model.setNote
import org.example.kfdr.model.tookIt
import org.example.kfdr.ui.ConfirmDialog
import org.example.kfdr.ui.capture.CaptureMode
import org.example.kfdr.ui.format.dimensionStart
import org.example.kfdr.ui.format.elapsedShort
import org.example.kfdr.ui.format.primaryActionCaption
import org.example.kfdr.ui.format.stateStamp
import org.example.kfdr.ui.format.viewLetter
import org.example.kfdr.ui.image.ImageLoader
import org.example.kfdr.ui.image.rememberFullImage
import org.example.kfdr.ui.image.rememberThumb
import org.example.kfdr.ui.marks.MarkedImage
import org.example.kfdr.ui.photoCount
import org.example.kfdr.ui.rememberNow
import org.example.kfdr.ui.theme.DimensionLine
import org.example.kfdr.ui.theme.FramedButton
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.LineField
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.MenuEntry
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.SheetHeader
import org.example.kfdr.ui.theme.SheetMenu
import org.example.kfdr.ui.theme.TypedAction
import org.example.kfdr.ui.theme.frame

private enum class Confirm { DeletePhoto, ForgetPlace, DeleteItem }

/**
 * Where an item is: its photos, note, state and actions.
 *
 * [onCapture] starts the capture flow; [onRemark] re-edits one photo's marks.
 */
@Composable
fun PlaceScreen(
    model: AppModel,
    itemId: String,
    onBack: () -> Unit,
    onCapture: (CaptureMode) -> Unit,
    onRemark: (photoId: String) -> Unit,
) {
    val store by model.store.collectAsState()
    val item = store.items.find { it.id == itemId }
    val place = item?.place
    if (item == null || place == null) {
        // Deleted or forgotten, from here or elsewhere.
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val pager = rememberPagerState { place.photos.size }
    val currentPhoto = place.photos.getOrNull(pager.currentPage) ?: place.photos.first()
    var menuAnchor by remember { mutableStateOf<Rect?>(null) }
    var moreBounds by remember { mutableStateOf(Rect.Zero) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    val now by rememberNow()

    Column(Modifier.fillMaxSize().background(Palette.Sheet).imePadding()) {
        SheetHeader(item.name, onBack) {
            TypedAction(
                "MORE",
                onClick = { menuAnchor = moreBounds },
                modifier = Modifier.onGloballyPositioned { moreBounds = it.boundsInRoot() },
                description = "More actions",
            )
        }

        // The photo is a framed view on the sheet (the frame is drawn around the picture itself).
        Box(Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            HorizontalPager(pager, key = { place.photos[it].id }, modifier = Modifier.fillMaxSize()) { page ->
                PhotoPage(model.images, place.photos[page])
            }
        }

        Views(model.images, place.photos, pager)

        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NoteField(model, item.id, place)
            if (item.state != ItemState.NoPlace) {
                val stamp = stateStamp(item, now)
                DimensionLine(
                    value = elapsedShort(item.stateChangedAt, now),
                    start = dimensionStart(item),
                    end = "now",
                    description = "${stamp.word.lowercase().replaceFirstChar { it.uppercase() }}, ${stamp.since}",
                )
            }
            val saveLocation = store.settings.saveLocation
            place.location?.takeIf { saveLocation }?.let { DirectionReadout(model.platform, it) }
            when (item.state) {
                ItemState.Stored -> PrimaryAction(primaryActionCaption(item), "Took it") {
                    model.update { s, t -> s.tookIt(item.id, t) }
                }
                ItemState.WithYou -> PrimaryAction(primaryActionCaption(item), "Put back") {
                    model.update { s, t -> s.putBack(item.id, t) }
                }
                ItemState.NoPlace -> Unit
            }
        }
    }

    menuAnchor?.let { anchor ->
        SheetMenu(
            anchor = anchor,
            alignEnd = true,
            width = 256.dp,
            title = "${item.name} actions",
            onDismiss = { menuAnchor = null },
            entries = listOf(
                MenuEntry("Add photo", { onCapture(CaptureMode.AppendPhotos) }),
                MenuEntry("Remark this photo", { onRemark(currentPhoto.id) }),
                MenuEntry("Delete this photo", { confirm = Confirm.DeletePhoto }, enabled = place.photos.size > 1),
                MenuEntry(
                    if (item.state == ItemState.WithYou) "Somewhere new" else "Retake",
                    { onCapture(CaptureMode.NewPlace) },
                    groupEnd = true,
                ),
                MenuEntry("Forget place", { confirm = Confirm.ForgetPlace }, destructive = true),
                MenuEntry("Delete item", { confirm = Confirm.DeleteItem }, destructive = true),
            ),
        ) {
            Box(Modifier.fillMaxSize().background(Palette.Sheet), contentAlignment = Alignment.Center) {
                Text("MORE", style = Kfdr.type.label, maxLines = 1)
            }
        }
    }

    when (confirm) {
        Confirm.DeletePhoto -> ConfirmDialog(
            header = "Delete photo",
            headerRight = "View ${viewLetter(pager.currentPage)}",
            question = "Delete this photo?",
            note = "Its marks go too. The other photos stay.",
            dismissLabel = "Keep",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirm = null
                val photoId = currentPhoto.id
                model.update { s, _ -> s.deletePhoto(itemId, photoId) }
            },
            onDismiss = { confirm = null },
        )
        Confirm.ForgetPlace -> ConfirmDialog(
            header = "Forget place",
            question = "Forget where ${item.name} is?",
            note = "Its ${photoCount(place.photos.size)}, marks, note and saved location are deleted. " +
                "${item.name} stays in the list.",
            dismissLabel = "Keep",
            confirmLabel = "Forget",
            destructive = true,
            onConfirm = {
                confirm = null
                model.update { s, t -> s.forgetPlace(itemId, t) }
            },
            onDismiss = { confirm = null },
        )
        Confirm.DeleteItem -> ConfirmDialog(
            header = "Delete item",
            question = "Delete ${item.name} and ${photoCount(place.photos.size)}?",
            note = "The marks, note and saved location go too. This can't be undone.",
            dismissLabel = "Keep",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirm = null
                model.update { s, _ -> s.deleteItem(itemId) }
            },
            onDismiss = { confirm = null },
        )
        null -> Unit
    }
}

@Composable
private fun PhotoPage(images: ImageLoader, photo: Photo) {
    val full = rememberFullImage(images, photo.id)
    val shown = full ?: rememberThumb(images, photo.id)
    ZoomBox(Modifier.fillMaxSize().clipToBounds()) {
        if (shown != null) MarkedImage(shown, photo.marks, Modifier.fillMaxSize())
    }
}

/**
 * The photos as a drawing's views: each thumbnail with its letter in a box beneath, the current one
 * framed. With one photo there is nothing to choose, so nothing is shown.
 */
@Composable
private fun Views(images: ImageLoader, photos: List<Photo>, pager: PagerState) {
    if (photos.size < 2) return
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    LaunchedEffect(pager.currentPage) { list.animateScrollToItem((pager.currentPage - 2).coerceAtLeast(0)) }
    LazyRow(
        state = list,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(photos, key = { _, p -> p.id }) { index, photo ->
            val letter = viewLetter(index)
            val current = index == pager.currentPage
            Column(
                Modifier.clickable(role = Role.Tab) { scope.launch { pager.animateScrollToPage(index) } }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "View $letter, ${photo.marks.size} marks"
                        selected = current
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    Modifier.size(width = 60.dp, height = 46.dp).background(Palette.Photo)
                        .then(if (current) Modifier.frame(Lines.Heavy) else Modifier),
                ) {
                    rememberThumb(images, photo.id)?.let {
                        Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Box(Modifier.size(20.dp).frame(if (current) Lines.Contour else Lines.Thin), contentAlignment = Alignment.Center) {
                    Text(letter, style = Kfdr.type.label.copy(letterSpacing = TextUnit.Unspecified))
                }
            }
        }
    }
}

/** A typed reminder of what the action means, then the action in a heavy frame. */
@Composable
private fun PrimaryAction(caption: String, label: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(caption, style = Kfdr.type.small)
        FramedButton(label, onClick, Modifier.fillMaxWidth())
    }
}

/** Saves when focus leaves the field, and when the screen goes away while still focused. */
@Composable
private fun NoteField(model: AppModel, itemId: String, place: Place) {
    var note by rememberSaveable(place.id, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(place.note)) }
    val latestNote by rememberUpdatedState(note.text)
    val savedNote by rememberUpdatedState(place.note)
    fun save() {
        val value = latestNote.trim()
        if (value != savedNote) model.update { s, _ -> s.setNote(itemId, value) }
    }
    DisposableEffect(place.id) { onDispose { save() } }
    LineField(
        value = note,
        onValueChange = { note = it },
        label = "Note",
        placeholder = "Add a note…",
        maxLines = 3,
        fieldModifier = Modifier.onFocusChanged { if (!it.isFocused) save() },
    )
}
