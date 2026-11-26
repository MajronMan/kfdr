package org.example.kfdr.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TransitionsTest {
    private val t0 = Instant.parse("2026-11-02T10:00:00Z")
    private val t1 = t0 + 5.minutes
    private val fix = Location(52.0, 21.0, 8f, t0)

    private fun place(id: String, vararg photoIds: String) = Place(id, photoIds.map { Photo(it) })

    private val empty = Store.EMPTY.addItem("a", "Passport", t0).store
    private val stored = empty.commitPlace("a", place("p1", "ph1", "ph2"), t0).store
    private val withYou = stored.tookIt("a", t0).store

    private fun Store.item(id: String = "a") = items.single { it.id == id }

    private fun assertInvariant(store: Store) = store.items.forEach {
        assertEquals(it.state == ItemState.NoPlace, it.place == null, "invariant broken for $it")
    }

    @Test
    fun addItemTrimsAndStartsWithoutPlace() {
        val change = Store.EMPTY.addItem("a", "  Passport  ", t0)
        assertEquals(Item("a", "Passport", ItemState.NoPlace, t0), change.store.item())
        assertTrue(change.deletedPhotoIds.isEmpty())
    }

    @Test
    fun addItemRefusesBlankName() {
        assertSame(Store.EMPTY, Store.EMPTY.addItem("a", "   ", t0).store)
    }

    @Test
    fun renameKeepsStateTimestamp() {
        val renamed = stored.rename("a", " Passport (old) ").store.item()
        assertEquals("Passport (old)", renamed.name)
        assertEquals(t0, renamed.stateChangedAt)
        assertSame(stored, stored.rename("a", "  ").store)
    }

    @Test
    fun commitPlaceFromNoPlaceStores() {
        val change = empty.commitPlace("a", place("p1", "ph1"), t1)
        val item = change.store.item()
        assertEquals(ItemState.Stored, item.state)
        assertEquals(t1, item.stateChangedAt)
        assertEquals("p1", item.place?.id)
        assertTrue(change.deletedPhotoIds.isEmpty())
    }

    @Test
    fun retakeReplacesPlaceAndReportsOldPhotos() {
        val change = stored.commitPlace("a", place("p2", "ph3"), t1)
        assertEquals(ItemState.Stored, change.store.item().state)
        assertEquals("p2", change.store.item().place?.id)
        assertEquals(setOf("ph1", "ph2"), change.deletedPhotoIds.toSet())
    }

    @Test
    fun somewhereNewFromWithYouStores() {
        val change = withYou.commitPlace("a", place("p2", "ph3"), t1)
        assertEquals(ItemState.Stored, change.store.item().state)
        assertEquals(setOf("ph1", "ph2"), change.deletedPhotoIds.toSet())
    }

    @Test
    fun tookItKeepsPlace() {
        val item = stored.tookIt("a", t1).store.item()
        assertEquals(ItemState.WithYou, item.state)
        assertEquals(t1, item.stateChangedAt)
        assertEquals(stored.item().place, item.place)
    }

    @Test
    fun putBackKeepsPlaceAndUpdatesTimestamp() {
        val item = withYou.putBack("a", t1).store.item()
        assertEquals(ItemState.Stored, item.state)
        assertEquals(t1, item.stateChangedAt)
        assertEquals(stored.item().place, item.place)
    }

    @Test
    fun forgetPlaceDeletesPhotos() {
        for (start in listOf(stored, withYou)) {
            val change = start.forgetPlace("a", t1)
            assertEquals(Item("a", "Passport", ItemState.NoPlace, t1), change.store.item())
            assertEquals(setOf("ph1", "ph2"), change.deletedPhotoIds.toSet())
        }
    }

    @Test
    fun deleteItemDeletesPhotos() {
        val change = stored.deleteItem("a")
        assertTrue(change.store.items.isEmpty())
        assertEquals(setOf("ph1", "ph2"), change.deletedPhotoIds.toSet())
    }

    @Test
    fun illegalTransitionsAreNoOps() {
        assertSame(empty, empty.tookIt("a", t1).store)
        assertSame(empty, empty.putBack("a", t1).store)
        assertSame(empty, empty.forgetPlace("a", t1).store)
        assertSame(stored, stored.putBack("a", t1).store)
        assertSame(withYou, withYou.tookIt("a", t1).store)
        assertSame(stored, stored.tookIt("missing", t1).store)
        assertSame(empty, empty.appendPhotos("a", listOf(Photo("x"))).store)
    }

    @Test
    fun appendPhotosKeepsStateAndOrder() {
        val item = withYou.appendPhotos("a", listOf(Photo("ph3"), Photo("ph4"))).store.item()
        assertEquals(ItemState.WithYou, item.state)
        assertEquals(listOf("ph1", "ph2", "ph3", "ph4"), item.place?.photos?.map { it.id })
        assertEquals(t0, item.stateChangedAt)
    }

    @Test
    fun deletePhotoRemovesOneButNeverTheLast() {
        val change = stored.deletePhoto("a", "ph1")
        assertEquals(listOf("ph2"), change.store.item().place?.photos?.map { it.id })
        assertEquals(listOf("ph1"), change.deletedPhotoIds)

        val lastOne = change.store
        assertSame(lastOne, lastOne.deletePhoto("a", "ph2").store)
        assertTrue(lastOne.deletePhoto("a", "ph2").deletedPhotoIds.isEmpty())
    }

    @Test
    fun setMarksAndNote() {
        val marks = listOf(Mark.Dot(0.5f, 0.5f))
        val store = stored.setMarks("a", "ph2", marks).store.setNote("a", "drawer").store
        val place = store.item().place!!
        assertEquals(marks, place.photos.single { it.id == "ph2" }.marks)
        assertEquals(emptyList(), place.photos.single { it.id == "ph1" }.marks)
        assertEquals("drawer", place.note)
        assertEquals(t0, store.item().stateChangedAt)
    }

    @Test
    fun lateFixAppliesOnlyToTheSamePlace() {
        assertEquals(fix, stored.applyLateFix("a", "p1", fix).store.item().place?.location)

        val replaced = stored.commitPlace("a", place("p2", "ph3"), t1).store
        assertSame(replaced, replaced.applyLateFix("a", "p1", fix).store)

        val forgotten = stored.forgetPlace("a", t1).store
        assertSame(forgotten, forgotten.applyLateFix("a", "p1", fix).store)
    }

    @Test
    fun updateSettings() {
        val store = empty.updateSettings { it.copy(lockEnabled = true) }.store
        assertTrue(store.settings.lockEnabled)
    }

    @Test
    fun otherItemsAreUntouched() {
        val two = stored.addItem("b", "Key", t0).store
        val after = two.tookIt("a", t1).store
        assertEquals(two.item("b"), after.item("b"))
    }

    @Test
    fun invariantHoldsAfterEveryOperation() {
        val stores = listOf(
            empty, stored, withYou,
            stored.forgetPlace("a", t1).store,
            withYou.putBack("a", t1).store,
            stored.commitPlace("a", place("p2", "ph3"), t1).store,
            stored.deletePhoto("a", "ph1").store,
            empty.tookIt("a", t1).store,
        )
        stores.forEach(::assertInvariant)
        assertNull(empty.item().place)
    }
}
