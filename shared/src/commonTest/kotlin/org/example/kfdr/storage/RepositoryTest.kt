package org.example.kfdr.storage

import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString
import org.example.kfdr.model.Photo
import org.example.kfdr.model.Place
import org.example.kfdr.model.Store
import org.example.kfdr.model.addItem
import org.example.kfdr.model.commitPlace
import org.example.kfdr.model.newId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class RepositoryTest {
    private val fs = SystemFileSystem
    private val root = Path(SystemTemporaryDirectory, "kfdr-test-${newId()}")
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-11-02T10:00:00Z")
    }

    private fun repo() = Repository(root, clock)

    private fun deleteRecursively(path: Path) {
        if (fs.metadataOrNull(path)?.isDirectory == true) fs.list(path).forEach(::deleteRecursively)
        fs.delete(path, mustExist = false)
    }

    private fun write(path: Path, text: String) = fs.sink(path).buffered().use { it.writeString(text) }

    @AfterTest
    fun cleanUp() = deleteRecursively(root)

    private suspend fun Repository.withPlacedItem(vararg photoIds: String) {
        photoIds.forEach { writePhoto(it, byteArrayOf(1, 2, 3), byteArrayOf(4)) }
        update { s, now -> s.addItem("a", "Passport", now) }
        update { s, now -> s.commitPlace("a", Place("p1", photoIds.map { Photo(it) }), now) }
    }

    @Test
    fun freshLoadIsEmpty() = runTest {
        val repo = repo()
        repo.load()
        assertEquals(Store.EMPTY, repo.store.value)
        assertTrue(fs.exists(Path(root, "photos")))
    }

    @Test
    fun survivesReload() = runTest {
        val first = repo().apply { load() }
        first.withPlacedItem("ph1")

        val second = repo().apply { load() }
        assertEquals(first.store.value, second.store.value)
        assertEquals("Passport", second.store.value.items.single().name)
        assertContentEquals(byteArrayOf(1, 2, 3), second.readPhoto(second.photoPath("ph1")))
        assertContentEquals(byteArrayOf(4), second.readPhoto(second.thumbPath("ph1")))
    }

    @Test
    fun staleTempFileIsIgnored() = runTest {
        repo().apply { load() }.withPlacedItem("ph1")
        write(Path(root, "store.json.tmp"), "{ garbage")

        val reloaded = repo().apply { load() }
        assertEquals("Passport", reloaded.store.value.items.single().name)
    }

    @Test
    fun orphanPhotosAreRemovedOnLoad() = runTest {
        val repo = repo().apply { load() }
        repo.withPlacedItem("ph1")
        repo.writePhoto("orphan", byteArrayOf(9), byteArrayOf(9))

        val reloaded = repo().apply { load() }
        assertTrue(fs.exists(reloaded.photoPath("ph1")))
        assertTrue(fs.exists(reloaded.thumbPath("ph1")))
        assertFalse(fs.exists(reloaded.photoPath("orphan")))
        assertFalse(fs.exists(reloaded.thumbPath("orphan")))
    }

    @Test
    fun replacedPlaceDeletesOldPhotoFiles() = runTest {
        val repo = repo().apply { load() }
        repo.withPlacedItem("ph1", "ph2")
        repo.writePhoto("ph3", byteArrayOf(5), byteArrayOf(6))

        repo.update { s, now -> s.commitPlace("a", Place("p2", listOf(Photo("ph3"))), now) }

        assertFalse(fs.exists(repo.photoPath("ph1")))
        assertFalse(fs.exists(repo.thumbPath("ph2")))
        assertTrue(fs.exists(repo.photoPath("ph3")))
    }

    @Test
    fun corruptStoreIsMovedAsideAndPhotosKept() = runTest {
        repo().apply { load() }.withPlacedItem("ph1")
        write(Path(root, "store.json"), "{ not json")

        val reloaded = repo().apply { load() }
        assertEquals(Store.EMPTY, reloaded.store.value)
        assertTrue(fs.exists(Path(root, "store.json.corrupt")))
        assertTrue(fs.exists(reloaded.photoPath("ph1")))
    }

    @Test
    fun discardPhotosKeepsReferencedOnes() = runTest {
        val repo = repo().apply { load() }
        repo.withPlacedItem("ph1")
        repo.writePhoto("draft", byteArrayOf(7), byteArrayOf(8))

        repo.discardPhotos(listOf("ph1", "draft"))

        assertTrue(fs.exists(repo.photoPath("ph1")))
        assertFalse(fs.exists(repo.photoPath("draft")))
        assertFalse(fs.exists(repo.thumbPath("draft")))
    }
}
