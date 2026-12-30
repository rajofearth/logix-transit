package com.logix.transit.data

import android.content.Context
import android.content.SharedPreferences

data class UserProfile(
    val isLoggedIn: Boolean = false,
    val name: String = "Commuter",
    val phone: String = "",
    val defaultOriginPlaceId: String = "place_railway_station",
    val autoReadAloud: Boolean = false
)

class UserSessionStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): UserProfile {
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val name = prefs.getString(KEY_NAME, DEFAULT_NAME)
            ?.trim()
            ?.ifBlank { DEFAULT_NAME }
            ?: DEFAULT_NAME
        val phone = prefs.getString(KEY_PHONE, "").orEmpty().trim()
        val defaultOriginPlaceId = prefs.getString(KEY_DEFAULT_ORIGIN_PLACE_ID, DEFAULT_ORIGIN_PLACE_ID)
            ?.trim()
            ?.ifBlank { DEFAULT_ORIGIN_PLACE_ID }
            ?: DEFAULT_ORIGIN_PLACE_ID
        val autoReadAloud = prefs.getBoolean(KEY_AUTO_READ_ALOUD, false)

        return UserProfile(
            isLoggedIn = isLoggedIn,
            name = name,
            phone = phone,
            defaultOriginPlaceId = defaultOriginPlaceId,
            autoReadAloud = autoReadAloud
        )
    }

    fun login(name: String, phone: String): UserProfile {
        val current = load()
        val sanitizedName = name.trim().ifBlank { DEFAULT_NAME }
        val sanitizedPhone = phone.trim()
        val updated = current.copy(
            isLoggedIn = true,
            name = sanitizedName,
            phone = sanitizedPhone
        )
        save(updated)
        return updated
    }

    fun updatePreferences(
        defaultOriginPlaceId: String? = null,
        autoReadAloud: Boolean? = null
    ): UserProfile {
        val current = load()
        val updatedOrigin = defaultOriginPlaceId
            ?.trim()
            ?.ifBlank { current.defaultOriginPlaceId }
            ?: current.defaultOriginPlaceId
        val updated = current.copy(
            defaultOriginPlaceId = updatedOrigin,
            autoReadAloud = autoReadAloud ?: current.autoReadAloud
        )
        save(updated)
        return updated
    }

    fun logout(): UserProfile {
        val current = load()
        val updated = UserProfile(
            isLoggedIn = false,
            name = DEFAULT_NAME,
            phone = "",
            defaultOriginPlaceId = current.defaultOriginPlaceId,
            autoReadAloud = current.autoReadAloud
        )
        save(updated)
        return updated
    }

    private fun save(profile: UserProfile) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, profile.isLoggedIn)
            .putString(KEY_NAME, profile.name)
            .putString(KEY_PHONE, profile.phone)
            .putString(KEY_DEFAULT_ORIGIN_PLACE_ID, profile.defaultOriginPlaceId)
            .putBoolean(KEY_AUTO_READ_ALOUD, profile.autoReadAloud)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_transit_user_session"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_NAME = "name"
        private const val KEY_PHONE = "phone"
        private const val KEY_DEFAULT_ORIGIN_PLACE_ID = "default_origin_place_id"
        private const val KEY_AUTO_READ_ALOUD = "auto_read_aloud"

        private const val DEFAULT_NAME = "Commuter"
        private const val DEFAULT_ORIGIN_PLACE_ID = "place_railway_station"
    }
}
