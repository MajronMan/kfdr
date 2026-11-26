package org.example.kfdr.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.io.writeString
import org.example.kfdr.model.Change
import org.example.kfdr.model.Store
import org.example.kfdr.model.StoreJson
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The single owner of `store.json` and the photo files under [root].
 *
 * Every mutation goes through [update]: the new store is written to a temp file and atomically
 * renamed over `store.json`, and only after that are photo files it no longer references deleted.
 * Photo files are written before the store that references them, so a crash leaves at worst
 * unreferenced files, which [load] cleans up.
 */
class Repository(
    private val root: Path,
    private val clock: Clock = Clock.System,
    private val fs: FileSystem = SystemFileSystem,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val storeFile = Path(root, "store.json")
    private val tmpFile = Path(root, "store.json.tmp")
    private val photosDir = Path(root, "photos")

    private val mutex = Mutex()
    private val _store = MutableStateFlow(Store.EMPTY)
    val store: StateFlow<Store> = _store.asStateFlow()

    fun photoPath(photoId: String) = Path(photosDir, "$photoId.jpg")
    fun thumbPath(photoId: String) = Path(photosDir, "${photoId}_thumb.jpg")

    /**
     * Reads `store.json` (a missing file means an empty store) and deletes unreferenced photo files.
     *
     * An unreadable `store.json` is moved aside to `store.json.corrupt` rather than overwritten, and
     * photo cleanup is skipped, so nothing the old store referenced is lost.
     */
    suspend fun load() = mutex.withLock {
        withContext(io) {
            fs.createDirectories(photosDir)
            val loaded = if (fs.exists(storeFile)) {
                runCatching { StoreJson.decode(readText(storeFile)) }
                    .onFailure { fs.atomicMove(storeFile, Path(root, "store.json.corrupt")) }
                    .getOrNull()
            } else {
                Store.EMPTY
            }
            _store.value = loaded ?: Store.EMPTY
            if (loaded != null) deleteOrphans(loaded)
        }
    }

    /** Applies [op] to the current store, persists the result, then deletes the photos it dropped. */
    suspend fun update(op: (Store, Instant) -> Change) = mutex.withLock {
        val current = _store.value
        val change = op(current, clock.now())
        if (change.store == current && change.deletedPhotoIds.isEmpty()) return@withLock
        withContext(io) {
            if (change.store != current) {
                writeText(tmpFile, StoreJson.encode(change.store))
                fs.atomicMove(tmpFile, storeFile)
            }
            _store.value = change.store
            change.deletedPhotoIds.forEach(::deletePhotoFiles)
        }
    }

    suspend fun writePhoto(photoId: String, full: ByteArray, thumb: ByteArray) = withContext(io) {
        fs.sink(photoPath(photoId)).buffered().use { it.write(full) }
        fs.sink(thumbPath(photoId)).buffered().use { it.write(thumb) }
    }

    /** Deletes the files of draft photos that were never committed; referenced photos are kept. */
    suspend fun discardPhotos(photoIds: Collection<String>) = mutex.withLock {
        val referenced = _store.value.items.flatMap { it.place?.photos.orEmpty() }.mapTo(HashSet()) { it.id }
        withContext(io) { photoIds.filterNot { it in referenced }.forEach(::deletePhotoFiles) }
    }

    suspend fun readPhoto(path: Path): ByteArray = withContext(io) {
        fs.source(path).buffered().use { it.readByteArray() }
    }

    private fun deletePhotoFiles(photoId: String) {
        fs.delete(photoPath(photoId), mustExist = false)
        fs.delete(thumbPath(photoId), mustExist = false)
    }

    private fun deleteOrphans(store: Store) {
        val keep = store.items.flatMap { it.place?.photos.orEmpty() }
            .flatMap { listOf(photoPath(it.id).name, thumbPath(it.id).name) }
            .toSet()
        fs.list(photosDir).filter { it.name !in keep }.forEach { fs.delete(it, mustExist = false) }
    }

    private fun readText(path: Path) = fs.source(path).buffered().use { it.readString() }

    private fun writeText(path: Path, text: String) = fs.sink(path).buffered().use { it.writeString(text) }
}
