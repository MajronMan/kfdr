package org.example.kfdr.ui.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import org.example.kfdr.storage.Repository
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Decodes photo files off the main thread and keeps the most recently used ones in memory.
 * Photos are immutable once written (a re-capture gets a new id), so entries never go stale.
 * Accessed from the main thread only.
 */
class ImageLoader(private val repository: Repository) {
    private val full = Lru<String, ImageBitmap>(capacity = 3)
    private val thumbs = Lru<String, ImageBitmap>(capacity = 30)

    fun cachedFull(photoId: String) = full[photoId]
    fun cachedThumb(photoId: String) = thumbs[photoId]

    suspend fun full(photoId: String): ImageBitmap? = full[photoId] ?: decode(repository.photoPath(photoId))
        ?.also { full[photoId] = it }

    suspend fun thumb(photoId: String): ImageBitmap? = thumbs[photoId] ?: decode(repository.thumbPath(photoId))
        ?.also { thumbs[photoId] = it }

    /** Adds an already decoded photo, e.g. one just captured. */
    fun putFull(photoId: String, image: ImageBitmap) {
        full[photoId] = image
    }

    private suspend fun decode(path: Path): ImageBitmap? = withContext(Dispatchers.Default) {
        runCatching { repository.readPhoto(path).decodeToImageBitmap() }.getOrNull()
    }
}

/** A tiny LRU cache; common Kotlin's LinkedHashMap has no access order, so re-insert on read. */
private class Lru<K, V>(private val capacity: Int) {
    private val map = LinkedHashMap<K, V>()

    operator fun get(key: K): V? = map.remove(key)?.also { map[key] = it }

    operator fun set(key: K, value: V) {
        map.remove(key)
        map[key] = value
        while (map.size > capacity) map.remove(map.keys.first())
    }
}

/** The full-size photo, or null while it loads (or if it is missing). */
@Composable
fun rememberFullImage(loader: ImageLoader, photoId: String): ImageBitmap? =
    produceState(loader.cachedFull(photoId), photoId) { value = loader.full(photoId) }.value

@Composable
fun rememberThumb(loader: ImageLoader, photoId: String): ImageBitmap? =
    produceState(loader.cachedThumb(photoId), photoId) { value = loader.thumb(photoId) }.value
