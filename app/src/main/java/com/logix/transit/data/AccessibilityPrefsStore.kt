package com.logix.transit.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Functional display/travel preferences only; never collects a diagnosis. */
@Serializable
data class AccessibilityPrefs(
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val autoReadSteps: Boolean = false,
    val preferDirectOnly: Boolean = false
)

class AccessibilityPrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AccessibilityPrefs {
        val raw = prefs.getString(KEY_PREFS_JSON, null) ?: return AccessibilityPrefs()
        return runCatching { json.decodeFromString(AccessibilityPrefs.serializer(), raw) }
            .getOrElse { AccessibilityPrefs() }
    }

    fun save(prefs: AccessibilityPrefs) {
        this.prefs.edit()
            .putString(KEY_PREFS_JSON, json.encodeToString(AccessibilityPrefs.serializer(), prefs))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_accessibility_prefs"
        private const val KEY_PREFS_JSON = "prefs_json"

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
