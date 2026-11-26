package org.example.kfdr.model

import kotlin.time.Instant

/**
 * The result of an operation on a [Store]. [deletedPhotoIds] are photos no longer referenced, whose
 * files the repository deletes once [store] is safely written.
 *
 * Operations that don't apply (unknown item, illegal transition) return the receiver unchanged.
 */
data class Change(val store: Store, val deletedPhotoIds: List<String> = emptyList())

private fun Store.unchanged() = Change(this)

private fun Place?.photoIds(): List<String> = this?.photos?.map { it.id }.orEmpty()

/** Applies [transform] to item [itemId]; a null result from [transform] means "doesn't apply". */
private inline fun Store.updateItem(
    itemId: String,
    transform: (Item) -> Pair<Item, List<String>>?,
): Change {
    val index = items.indexOfFirst { it.id == itemId }
    if (index < 0) return unchanged()
    val (updated, deleted) = transform(items[index]) ?: return unchanged()
    return Change(copy(items = items.toMutableList().also { it[index] = updated }), deleted)
}

private inline fun Store.updatePlace(itemId: String, crossinline transform: (Place) -> Place?): Change =
    updateItem(itemId) { item ->
        val place = item.place ?: return@updateItem null
        transform(place)?.let { item.copy(place = it) to emptyList() }
    }

fun Store.addItem(id: String, name: String, now: Instant): Change {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return unchanged()
    return Change(copy(items = items + Item(id, trimmed, ItemState.NoPlace, now)))
}

fun Store.rename(itemId: String, name: String): Change {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return unchanged()
    return updateItem(itemId) { it.copy(name = trimmed) to emptyList() }
}

fun Store.deleteItem(itemId: String): Change {
    val item = items.find { it.id == itemId } ?: return unchanged()
    return Change(copy(items = items - item), item.place.photoIds())
}

/** Place it, Retake, or Somewhere new: the item becomes [ItemState.Stored] at [place]. */
fun Store.commitPlace(itemId: String, place: Place, now: Instant): Change = updateItem(itemId) { item ->
    val kept = place.photoIds().toSet()
    item.copy(state = ItemState.Stored, stateChangedAt = now, place = place) to
        item.place.photoIds().filterNot { it in kept }
}

fun Store.tookIt(itemId: String, now: Instant): Change = updateItem(itemId) { item ->
    if (item.state != ItemState.Stored) null
    else item.copy(state = ItemState.WithYou, stateChangedAt = now) to emptyList()
}

fun Store.putBack(itemId: String, now: Instant): Change = updateItem(itemId) { item ->
    if (item.state != ItemState.WithYou) null
    else item.copy(state = ItemState.Stored, stateChangedAt = now) to emptyList()
}

fun Store.forgetPlace(itemId: String, now: Instant): Change = updateItem(itemId) { item ->
    if (item.place == null) null
    else item.copy(state = ItemState.NoPlace, stateChangedAt = now, place = null) to item.place.photoIds()
}

fun Store.appendPhotos(itemId: String, photos: List<Photo>): Change =
    updatePlace(itemId) { it.copy(photos = it.photos + photos) }

/** Refused for the last photo of a place: forget the place instead. */
fun Store.deletePhoto(itemId: String, photoId: String): Change {
    val change = updatePlace(itemId) { place ->
        if (place.photos.size <= 1 || place.photos.none { it.id == photoId }) null
        else place.copy(photos = place.photos.filterNot { it.id == photoId })
    }
    return if (change.store === this) change else change.copy(deletedPhotoIds = listOf(photoId))
}

fun Store.setMarks(itemId: String, photoId: String, marks: List<Mark>): Change = updatePlace(itemId) { place ->
    if (place.photos.none { it.id == photoId }) null
    else place.copy(photos = place.photos.map { if (it.id == photoId) it.copy(marks = marks) else it })
}

fun Store.setNote(itemId: String, note: String): Change = updatePlace(itemId) { it.copy(note = note) }

/** Records a GPS fix that arrived after the place was committed, unless the place has since changed. */
fun Store.applyLateFix(itemId: String, placeId: String, location: Location): Change = updatePlace(itemId) { place ->
    if (place.id != placeId) null else place.copy(location = location)
}

fun Store.updateSettings(transform: (Settings) -> Settings): Change = Change(copy(settings = transform(settings)))
