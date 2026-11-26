@file:UseSerializers(InstantIsoSerializer::class)

package org.example.kfdr.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
data class Store(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val settings: Settings = Settings(),
    val items: List<Item> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        val EMPTY = Store()
    }
}

@Serializable
data class Settings(
    val lockEnabled: Boolean = false,
    val relockAfter: RelockAfter = RelockAfter.Immediately,
    val saveLocation: Boolean = true,
    val askedForLocation: Boolean = false,
)

@Serializable
enum class RelockAfter { Immediately, OneMinute, FiveMinutes }

@Serializable
enum class ItemState { NoPlace, Stored, WithYou }

/** Invariant: [place] is null exactly when [state] is [ItemState.NoPlace]. */
@Serializable
data class Item(
    val id: String,
    val name: String,
    val state: ItemState,
    val stateChangedAt: Instant,
    val place: Place? = null,
)

/** [id] is new on every capture-flow commit, so a late GPS fix can tell whether it still applies. */
@Serializable
data class Place(
    val id: String,
    val photos: List<Photo>,
    val note: String = "",
    val location: Location? = null,
)

/** The photo's files are named after [id]. */
@Serializable
data class Photo(
    val id: String,
    val marks: List<Mark> = emptyList(),
)

/** Coordinates are fractions (0..1) of the stored image's width and height. */
@Serializable
sealed interface Mark {
    @Serializable
    @SerialName("dot")
    data class Dot(val x: Float, val y: Float) : Mark

    /** Drawn from the tail (x1, y1) to the head (x2, y2). */
    @Serializable
    @SerialName("arrow")
    data class Arrow(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : Mark
}

@Serializable
data class Location(
    val lat: Double,
    val lon: Double,
    val accuracyM: Float,
    val capturedAt: Instant,
)

@OptIn(ExperimentalUuidApi::class)
fun newId(): String = Uuid.random().toString()
