package com.logix.transit.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class RouteHistoryEntry(
    val originId: String,
    val destinationId: String,
    val originNameEn: String,
    val originNameMr: String,
    val destNameEn: String,
    val destNameMr: String,
    val fareSummary: String,
    val durationMinutes: Int,
    val timestampMs: Long
)

class RouteHistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getHistory(): List<RouteHistoryEntry> {
        val raw = prefs.getString(KEY_ROUTE_HISTORY, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(RouteHistoryEntry.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun record(entry: RouteHistoryEntry): List<RouteHistoryEntry> {
        val filtered = getHistory().filterNot {
            it.originId == entry.originId && it.destinationId == entry.destinationId
        }
        val updated = (listOf(entry) + filtered).take(MAX_ENTRIES)
        persist(updated)
        return updated
    }

    fun clear(): List<RouteHistoryEntry> {
        prefs.edit().remove(KEY_ROUTE_HISTORY).apply()
        return emptyList()
    }

    private fun persist(entries: List<RouteHistoryEntry>) {
        val encoded = try {
            json.encodeToString(ListSerializer(RouteHistoryEntry.serializer()), entries)
        } catch (_: Throwable) {
            "[]"
        }
        prefs.edit().putString(KEY_ROUTE_HISTORY, encoded).apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_route_history"
        private const val KEY_ROUTE_HISTORY = "route_history_json"
        private const val MAX_ENTRIES = 15
    }
}
