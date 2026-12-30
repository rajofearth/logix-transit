package com.logix.transit.data

import android.content.Context
import com.logix.transit.domain.UserVehicleProfile
import kotlinx.serialization.json.Json

class UserVehicleStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getProfile(): UserVehicleProfile {
        val raw = prefs.getString(KEY_VEHICLE_PROFILE, null) ?: return UserVehicleProfile()
        if (raw.isBlank()) return UserVehicleProfile()
        return try {
            json.decodeFromString(UserVehicleProfile.serializer(), raw)
        } catch (_: Throwable) {
            UserVehicleProfile()
        }
    }

    fun saveProfile(profile: UserVehicleProfile) {
        val encoded = try {
            json.encodeToString(UserVehicleProfile.serializer(), profile)
        } catch (_: Throwable) {
            return
        }
        prefs.edit().putString(KEY_VEHICLE_PROFILE, encoded).apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_user_vehicle"
        private const val KEY_VEHICLE_PROFILE = "vehicle_profile_json"
    }
}
