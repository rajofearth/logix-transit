package com.logix.transit.data

import android.content.Context
import android.content.SharedPreferences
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

/** Offline-only recent searches: newest first, deduplicated by (originId, destinationId), capped at 15. */
class RouteHistoryStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<RouteHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString(listSerializer, raw) }
            .getOrElse { emptyList() }
            .take(MAX_ENTRIES)
    }

    /** Inserts [entry] at the top, promoting (replacing) any existing entry for the same origin/destination pair. */
    fun record(entry: RouteHistoryEntry): List<RouteHistoryEntry> {
        val updated = buildList {
            add(entry)
            addAll(
                load().filterNot { it.originId == entry.originId && it.destinationId == entry.destinationId }
            )
        }.take(MAX_ENTRIES)
        persist(updated)
        return updated
    }

    fun clear() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply()
    }

    private fun persist(entries: List<RouteHistoryEntry>) {
        prefs.edit()
            .putString(KEY_HISTORY_JSON, json.encodeToString(listSerializer, entries))
            .apply()
    }

    companion object {
        const val MAX_ENTRIES = 15
        private const val PREFS_NAME = "logix_route_history"
        private const val KEY_HISTORY_JSON = "history_json"

        private val listSerializer = ListSerializer(RouteHistoryEntry.serializer())
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
