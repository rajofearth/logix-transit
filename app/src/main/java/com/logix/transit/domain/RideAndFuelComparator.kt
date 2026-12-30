package com.logix.transit.domain

import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.VehiclePreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RideOptionKind { SMART_CITY_BUS, OWN_VEHICLE, RAPIDO_BIKE, RAPIDO_AUTO, UBER_AUTO, OLA_AUTO, CAB }

data class RideComparisonOption(
    val kind: RideOptionKind,
    val titleEn: String,
    val titleMr: String,
    val minFareInr: Int,
    val maxFareInr: Int,
    val etaMinutes: Int,
    val isEstimate: Boolean,
    val noteEn: String,
    val noteMr: String,
    val savingsNoteEn: String? = null,
    val savingsNoteMr: String? = null,
    val averageKmh: Int = 0
)

/** Compare planner itineraries and personal fuel costs. External quotes belong to providers. */
object RideAndFuelComparator {
    /** Typical 2W EV energy cost (home charging incl. losses) in INR per km. */
    const val EV_COST_INR_PER_KM = 0.35

    private const val DEFAULT_FUEL_PRICE = 104.0
    private const val FALLBACK_KM_PER_LITRE = 40.0
    private const val TWO_WHEELER_SPEED_KMH = 25.0
    private const val CAR_SPEED_KMH = 20.0
    private const val PARKING_MIN = 2


    private val ORDER = compareBy<RideComparisonOption>({ it.minFareInr }, { it.maxFareInr }, { it.etaMinutes })

    fun compare(
        origin: LatLon,
        destination: LatLon,
        farePolicy: FarePolicy,
        vehicle: UserVehicleProfile,
        cheapestBusFareInr: Int? = null,
        cheapestBusDurationMin: Int? = null,
        roadMeters: Int = GeoMath.estimatedRoadMeters(origin, destination),
        includeBus: Boolean = true,
        partySize: Int = 1
    ): List<RideComparisonOption> {
        val riders = partySize.coerceAtLeast(1)
        val distKm = roadMeters / 1000.0
        val options = mutableListOf<RideComparisonOption>()
        val busFare = if (includeBus && cheapestBusFareInr != null && cheapestBusFareInr >= 0 &&
            cheapestBusDurationMin != null && cheapestBusDurationMin > 0
        ) {
            val total = cheapestBusFareInr * riders
            options += busOption(total, cheapestBusDurationMin)
            total
        } else null
        val seats = when (vehicle.preset) {
            VehiclePreset.NONE -> 0
            VehiclePreset.CAR_HATCHBACK, VehiclePreset.SUV_V8 -> 5
            else -> 2
        }
        if (riders <= seats) {
            options += ownVehicleOption(vehicle, distKm, roadMeters, busFare)
        }
        return options.sortedWith(ORDER).map { option ->
            option.copy(averageKmh = (distKm * 60 / option.etaMinutes).roundToInt())
        }
    }

    private fun busOption(fare: Int, eta: Int) = RideComparisonOption(
        kind = RideOptionKind.SMART_CITY_BUS,
        titleEn = "Smart City Bus",
        titleMr = "स्मार्ट सिटी बस",
        minFareInr = fare,
        maxFareInr = fare,
        etaMinutes = eta,
        isEstimate = false,
        noteEn = "Bus fare for this trip · planned duration",
        noteMr = "या प्रवासाचे बस भाडे · नियोजित वेळ"
    )

    private fun ownVehicleOption(
        vehicle: UserVehicleProfile,
        distKm: Double,
        roadMeters: Int,
        busFare: Int?
    ): RideComparisonOption {
        val preset = vehicle.preset
        val nameEn = vehicle.customName.trim().ifBlank { preset.labelEn }
        val nameMr = vehicle.customName.trim().ifBlank { preset.labelMr }
        val isCar = preset == VehiclePreset.CAR_HATCHBACK || preset == VehiclePreset.SUV_V8
        val speed = if (isCar) CAR_SPEED_KMH else TWO_WHEELER_SPEED_KMH
        val eta = PARKING_MIN + GeoMath.autoDurationMinutes(roadMeters, speed)

        val rawCost: Double
        val baseEn: String
        val baseMr: String
        if (preset.isElectric) {
            rawCost = distKm * EV_COST_INR_PER_KM
            baseEn = "≈ ₹${fmt2(EV_COST_INR_PER_KM)}/km electricity for ${fmt1(distKm)} km"
            baseMr = "${fmt1(distKm)} किमीसाठी ≈ ₹${fmt2(EV_COST_INR_PER_KM)}/किमी वीज खर्च"
        } else {
            val kmpl = vehicle.kmPerLitre.takeIf { it.isFinite() && it > 0.0 }
                ?: preset.defaultKmPerLitre.takeIf { it > 0.0 }
                ?: FALLBACK_KM_PER_LITRE
            val price = vehicle.fuelPriceInrPerLitre.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_FUEL_PRICE
            val litres = distKm / kmpl
            rawCost = litres * price
            baseEn = "${fmt2(litres)} L petrol at ${fmtKmpl(kmpl)} km/L"
            baseMr = "${fmtKmpl(kmpl)} किमी/लि दराने ${fmt2(litres)} लि पेट्रोल"
        }
        val cost = rawCost.roundToInt().coerceAtLeast(if (rawCost > 0.0) 1 else 0)

        var savingsEn: String? = null
        var savingsMr: String? = null
        if (busFare != null) {
            val delta = cost - busFare
            when {
                delta > 0 -> { savingsEn = "Bus saves ₹$delta"; savingsMr = "बसने ₹$delta वाचतात" }
                delta < 0 -> { savingsEn = "Saves ₹${abs(delta)} vs Bus"; savingsMr = "बसपेक्षा ₹${abs(delta)} बचत" }
                else -> { savingsEn = "Same cost as Bus"; savingsMr = "बसइतकाच खर्च" }
            }
        }
        val fuelOnlyEn = "fuel only, excl. parking & wear"
        val fuelOnlyMr = "फक्त इंधन, पार्किंग व झीज वगळून"
        return RideComparisonOption(
            kind = RideOptionKind.OWN_VEHICLE,
            titleEn = "Your $nameEn",
            titleMr = "तुमचे वाहन · $nameMr",
            minFareInr = cost,
            maxFareInr = cost,
            etaMinutes = eta,
            isEstimate = true,
            noteEn = listOfNotNull(baseEn, savingsEn).joinToString(" — ") + " · $fuelOnlyEn",
            noteMr = listOfNotNull(baseMr, savingsMr).joinToString(" — ") + " · $fuelOnlyMr",
            savingsNoteEn = savingsEn,
            savingsNoteMr = savingsMr
        )
    }

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun fmtKmpl(v: Double): String =
        if (v == v.roundToInt().toDouble()) v.roundToInt().toString() else fmt1(v)
}
