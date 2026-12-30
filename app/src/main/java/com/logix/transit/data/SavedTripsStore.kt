package com.logix.transit.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class SavedTrip(
    val originId: String,
    val destinationId: String,
    val originNameEn: String,
    val originNameMr: String,
    val destNameEn: String,
    val destNameMr: String
)

class SavedTripsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getSaved(): List<SavedTrip> {
        val raw = prefs.getString(KEY_SAVED_TRIPS, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(SavedTrip.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun isSaved(originId: String?, destId: String?): Boolean {
        if (originId.isNullOrBlank() || destId.isNullOrBlank()) return false
        return getSaved().any { it.originId == originId && it.destinationId == destId }
    }

    fun toggle(trip: SavedTrip): List<SavedTrip> {
        val current = getSaved()
        val exists = current.any {
            it.originId == trip.originId && it.destinationId == trip.destinationId
        }
        val updated = if (exists) {
            current.filterNot {
                it.originId == trip.originId && it.destinationId == trip.destinationId
            }
        } else {
            listOf(trip) + current
        }
        persist(updated)
        return updated
    }

    fun remove(originId: String, destId: String): List<SavedTrip> {
        val updated = getSaved().filterNot {
            it.originId == originId && it.destinationId == destId
        }
        persist(updated)
        return updated
    }

    private fun persist(trips: List<SavedTrip>) {
        val encoded = try {
            json.encodeToString(ListSerializer(SavedTrip.serializer()), trips)
        } catch (_: Throwable) {
            "[]"
        }
        prefs.edit().putString(KEY_SAVED_TRIPS, encoded).apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_saved_trips"
        private const val KEY_SAVED_TRIPS = "saved_trips_json"
    }
}
