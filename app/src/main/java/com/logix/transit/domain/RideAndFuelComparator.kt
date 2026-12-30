package com.logix.transit.domain

import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.VehiclePreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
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

/**
 * Offline, pure-Kotlin comparison of Smart City Bus vs own vehicle vs ride-hailing.
 * Ride-hailing numbers are honest heuristic ranges anchored on the RTA auto tariff in [FarePolicy.autoConfig];
 * they are always flagged [RideComparisonOption.isEstimate] and never presented as live app prices.
 */
object RideAndFuelComparator {
    /** Typical 2W EV energy cost (home charging incl. losses) in INR per km. */
    const val EV_COST_INR_PER_KM = 0.35

    private const val DEFAULT_FUEL_PRICE = 104.0
    private const val FALLBACK_KM_PER_LITRE = 40.0
    private const val BUS_AVG_SPEED_KMH = 15.0
    private const val BUS_WAIT_AND_WALK_MIN = 10
    private const val TWO_WHEELER_SPEED_KMH = 25.0
    private const val CAR_SPEED_KMH = 20.0
    private const val PARKING_MIN = 2

    private const val EST_NOTE_EN = "Est. · check live fare in app"
    private const val EST_NOTE_MR = "अंदाजे · अ‍ॅपमध्ये थेट दर तपासा"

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
        val auto = farePolicy.autoConfig
        val autoSpeed = if (auto.avgSpeedKmh > 0.0) auto.avgSpeedKmh else 20.0
        val autoRideMin = GeoMath.autoDurationMinutes(roadMeters, autoSpeed)
        // Daytime RTA meter fare (no night surcharge) used as the anchor for app autos.
        val meterFare = auto.baseFareInr + max(0.0, distKm - auto.baseKm) * auto.perKmInr

        val busFare = if (includeBus) {
            val single = cheapestBusFareInr?.coerceAtLeast(0)
                ?: farePolicy.bands.takeIf { it.isNotEmpty() }?.let { GeoMath.lookupBusFareInr(roadMeters, farePolicy, false) }
            single?.times(riders)
        } else null

        // Without provider quotes, autos share a single meter-based estimate.
        fun autoOption(kind: RideOptionKind, en: String, mr: String) = hailingOption(
            kind, en, mr, low = meterFare, highFactor = 1.3, etaMinutes = 6 + autoRideMin,
            extraEn = "based on the meter tariff", extraMr = "मीटर दरावर आधारित"
        )

        val hailing = listOf(
            hailingOption(
                RideOptionKind.RAPIDO_BIKE, "Rapido Bike Taxi", "रॅपिडो बाईक टॅक्सी",
                low = max(20.0, 20.0 + max(0.0, distKm - 2.0) * 6.0), highFactor = 1.3,
                etaMinutes = 4 + GeoMath.autoDurationMinutes(roadMeters, TWO_WHEELER_SPEED_KMH),
                extraEn = "solo rider", extraMr = "एकच प्रवासी"
            ),
            autoOption(RideOptionKind.RAPIDO_AUTO, "Rapido Auto", "रॅपिडो ऑटो"),
            autoOption(RideOptionKind.UBER_AUTO, "Uber Auto", "उबर ऑटो"),
            autoOption(RideOptionKind.OLA_AUTO, "Ola Auto", "ओला ऑटो"),
            hailingOption(
                RideOptionKind.CAB, "Ola / Uber Cab", "ओला / उबर कॅब",
                low = max(90.0, 40.0 + distKm * 13.0), highFactor = 1.35,
                etaMinutes = 8 + GeoMath.autoDurationMinutes(roadMeters, autoSpeed * 0.9),
                extraEn = "AC car, up to 4 riders", extraMr = "एसी कार, ४ प्रवाशांपर्यंत"
            )
        ).filter { option ->
            when (option.kind) {
                RideOptionKind.RAPIDO_BIKE -> riders == 1
                RideOptionKind.CAB -> riders <= 4
                else -> riders <= 3
            }
        }

        val options = mutableListOf<RideComparisonOption>()
        busFare?.let { fare ->
            options += busOption(fare, distKm, cheapestBusFareInr != null, cheapestBusDurationMin, hailing)
        }
        val seats = when (vehicle.preset) {
            VehiclePreset.NONE -> 0
            VehiclePreset.CAR_HATCHBACK, VehiclePreset.SUV_V8 -> 5
            else -> 2
        }
        if (riders <= seats) {
            options += ownVehicleOption(vehicle, distKm, roadMeters, busFare)
        }
        options += hailing
        return options.sortedWith(ORDER).map { option ->
            option.copy(averageKmh = (distKm * 60 / option.etaMinutes).roundToInt())
        }
    }

    private fun busOption(
        fare: Int,
        distKm: Double,
        fromPlanner: Boolean,
        plannerDurationMin: Int?,
        hailing: List<RideComparisonOption>
    ): RideComparisonOption {
        val eta = plannerDurationMin?.coerceAtLeast(1)
            ?: (BUS_WAIT_AND_WALK_MIN + ceil(distKm / BUS_AVG_SPEED_KMH * 60.0).toInt()).coerceAtLeast(1)
        val kmText = fmt1(distKm)
        val noteEn = if (fromPlanner) "Official ASCDCL stage fare for this journey" else "Official ASCDCL stage fare for ~$kmText km"
        val noteMr = if (fromPlanner) "या प्रवासासाठी अधिकृत ASCDCL टप्पा भाडे" else "~$kmText किमीसाठी अधिकृत ASCDCL टप्पा भाडे"
        val cheapestAuto = hailing
            .filter { it.kind == RideOptionKind.RAPIDO_AUTO || it.kind == RideOptionKind.UBER_AUTO || it.kind == RideOptionKind.OLA_AUTO }
            .minOfOrNull { it.minFareInr }
        val saves = cheapestAuto?.let { it - fare }?.takeIf { it > 0 }
        return RideComparisonOption(
            kind = RideOptionKind.SMART_CITY_BUS,
            titleEn = "Smart City Bus",
            titleMr = "स्मार्ट सिटी बस",
            minFareInr = fare,
            maxFareInr = fare,
            etaMinutes = eta,
            isEstimate = false,
            noteEn = if (plannerDurationMin == null) "$noteEn · time est." else noteEn,
            noteMr = if (plannerDurationMin == null) "$noteMr · वेळ अंदाजे" else noteMr,
            savingsNoteEn = saves?.let { "Saves ₹$it vs cheapest auto" },
            savingsNoteMr = saves?.let { "सर्वात स्वस्त ऑटोपेक्षा ₹$it बचत" }
        )
    }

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

    private fun hailingOption(
        kind: RideOptionKind,
        titleEn: String,
        titleMr: String,
        low: Double,
        highFactor: Double,
        etaMinutes: Int,
        extraEn: String,
        extraMr: String
    ): RideComparisonOption {
        val min = low.roundToInt().coerceAtLeast(1)
        val maxFare = max(min, ceilTo5(low * highFactor))
        return RideComparisonOption(
            kind = kind,
            titleEn = titleEn,
            titleMr = titleMr,
            minFareInr = min,
            maxFareInr = maxFare,
            etaMinutes = etaMinutes.coerceAtLeast(1),
            isEstimate = true,
            noteEn = "$EST_NOTE_EN · $extraEn",
            noteMr = "$EST_NOTE_MR · $extraMr"
        )
    }

    private fun ceilTo5(value: Double): Int = (ceil(value / 5.0) * 5.0).toInt()

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun fmtKmpl(v: Double): String =
        if (v == v.roundToInt().toDouble()) v.roundToInt().toString() else fmt1(v)
}
