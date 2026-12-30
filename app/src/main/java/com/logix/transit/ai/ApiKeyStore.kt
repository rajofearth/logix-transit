package com.logix.transit.ai

import android.content.Context
import android.content.SharedPreferences

class ApiKeyStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty().trim()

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
