package com.logix.transit.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AccessibilityPrefs(
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val autoReadSteps: Boolean = false,
    val preferDirectOnly: Boolean = false
)

class AccessibilityPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getPrefs(): AccessibilityPrefs {
        val raw = prefs.getString(KEY_ACCESSIBILITY_PREFS, null) ?: return AccessibilityPrefs()
        if (raw.isBlank()) return AccessibilityPrefs()
        return try {
            json.decodeFromString(AccessibilityPrefs.serializer(), raw)
        } catch (_: Throwable) {
            AccessibilityPrefs()
        }
    }

    fun savePrefs(prefs: AccessibilityPrefs) {
        val encoded = try {
            json.encodeToString(AccessibilityPrefs.serializer(), prefs)
        } catch (_: Throwable) {
            return
        }
        this.prefs.edit().putString(KEY_ACCESSIBILITY_PREFS, encoded).apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_accessibility_prefs"
        private const val KEY_ACCESSIBILITY_PREFS = "accessibility_prefs_json"
    }
}
