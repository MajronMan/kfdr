package org.example.kfdr.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class StoreJsonTest {
    private val t0 = Instant.parse("2026-11-02T10:15:30Z")

    private val sample = Store(
        settings = Settings(lockEnabled = true, relockAfter = RelockAfter.OneMinute, saveLocation = false),
        items = listOf(
            Item(id = "a", name = "Passport", state = ItemState.NoPlace, stateChangedAt = t0),
            Item(
                id = "b", name = "Spare key", state = ItemState.Stored, stateChangedAt = t0,
                place = Place(
                    id = "p1",
                    photos = listOf(
                        Photo("ph1", listOf(Mark.Dot(0.25f, 0.5f), Mark.Arrow(0.1f, 0.2f, 0.3f, 0.4f))),
                        Photo("ph2"),
                    ),
                    note = "inner zip pocket",
                    location = Location(52.2297, 21.0122, 12.5f, t0),
                ),
            ),
            Item(
                id = "c", name = "Earbuds", state = ItemState.WithYou, stateChangedAt = t0,
                place = Place(id = "p2", photos = listOf(Photo("ph3"))),
            ),
        ),
    )

    @Test
    fun roundTripsEveryShape() {
        assertEquals(sample, StoreJson.decode(StoreJson.encode(sample)))
    }

    @Test
    fun emptyStoreRoundTrips() {
        assertEquals(Store.EMPTY, StoreJson.decode(StoreJson.encode(Store.EMPTY)))
    }

    @Test
    fun ignoresUnknownFields() {
        val text = """{"schemaVersion":1,"futureField":42,"items":[
            {"id":"a","name":"Passport","state":"NoPlace","stateChangedAt":"2026-11-02T10:15:30Z","extra":true}
        ]}"""
        val store = StoreJson.decode(text)
        assertEquals(listOf(Item("a", "Passport", ItemState.NoPlace, t0)), store.items)
        assertEquals(Settings(), store.settings)
    }

    @Test
    fun marksUseTypeDiscriminator() {
        val text = StoreJson.encode(sample)
        assertEquals(true, "\"type\": \"dot\"" in text, text)
        assertEquals(true, "\"type\": \"arrow\"" in text, text)
    }
}
