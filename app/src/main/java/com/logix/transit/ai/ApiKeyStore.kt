package com.logix.transit.ai

import android.content.Context
import android.content.SharedPreferences
import com.logix.transit.BuildConfig

class ApiKeyStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The rider's own key, or the demo key included in judge builds. */
    fun getApiKey(): String =
        prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty().trim().ifBlank { BuildConfig.GEMINI_DEMO_KEY }

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
        } else {
            prefs.edit().putString(KEY_GEMINI_API_KEY, trimmed).apply()
        }
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
    }

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    companion object {
        private const val PREFS_NAME = "logix_transit_ai_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_runtime_api_key"
    }
}
