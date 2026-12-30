package com.logix.transit.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Personal vehicle presets with honest, typical real-world city mileage (km per litre). */
@Serializable
enum class VehiclePreset(
    val labelEn: String,
    val labelMr: String,
    val defaultKmPerLitre: Double,
    val isElectric: Boolean = false
) {
    COMMUTER_BIKE("Commuter Bike / Scooter", "स्कूटर / बाईक", 58.0),
    MOTORCYCLE_150("150–250cc Motorcycle", "१५०–२५० सीसी बाईक", 38.0),
    HEAVY_BIKE("Performance / Heavy Bike", "हेवी बाईक", 14.0),
    CAR_HATCHBACK("Hatchback / Sedan Car", "कार (हॅचबॅक / सेडान)", 16.0),
    SUV_V8("SUV / Heavy V8", "एसयूव्ही / हेवी कार", 8.0),
    EV_SCOOTER("EV Scooter / Bike", "ईव्ही स्कूटर / बाईक", 0.0, isElectric = true),
    NONE("No personal vehicle", "स्वतःचे वाहन नाही", 0.0)
}

@Serializable
data class UserVehicleProfile(
    val preset: VehiclePreset = VehiclePreset.COMMUTER_BIKE,
    val customName: String = "",
    val kmPerLitre: Double = 58.0,
    val fuelPriceInrPerLitre: Double = 104.0
)

/** Offline-only persistence of the user's personal vehicle profile (JSON in SharedPreferences). */
class UserVehicleStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): UserVehicleProfile {
        val raw = prefs.getString(KEY_PROFILE_JSON, null) ?: return UserVehicleProfile(preset = VehiclePreset.NONE)
        return runCatching { json.decodeFromString(UserVehicleProfile.serializer(), raw) }
            .getOrElse { UserVehicleProfile(preset = VehiclePreset.NONE) }
    }

    fun save(profile: UserVehicleProfile) {
        val sanitized = profile.copy(
            customName = profile.customName.trim(),
            kmPerLitre = profile.kmPerLitre.takeIf { it.isFinite() && it >= 0.0 } ?: profile.preset.defaultKmPerLitre,
            fuelPriceInrPerLitre = profile.fuelPriceInrPerLitre.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_FUEL_PRICE
        )
        prefs.edit()
            .putString(KEY_PROFILE_JSON, json.encodeToString(UserVehicleProfile.serializer(), sanitized))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "logix_user_vehicle"
        private const val KEY_PROFILE_JSON = "profile_json"
        private const val DEFAULT_FUEL_PRICE = 104.0

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = true
        }
    }
}
