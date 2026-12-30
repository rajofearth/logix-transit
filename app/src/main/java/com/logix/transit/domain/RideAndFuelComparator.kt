package com.logix.transit.domain

import java.util.Locale
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
enum class VehiclePreset(
    val labelEn: String,
    val labelMr: String,
    val defaultKmPerLitre: Double,
    val isElectric: Boolean = false,
    val electricInrPerKm: Double = 0.0,
    val rangeNoteEn: String,
    val rangeNoteMr: String
) {
    NONE(
        labelEn = "No personal vehicle",
        labelMr = "स्वतःचे वाहन नाही",
        defaultKmPerLitre = 0.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "",
        rangeNoteMr = ""
    ),
    COMMUTER_BIKE(
        labelEn = "Commuter Bike / Scooter",
        labelMr = "कॉम्युटर बाईक / स्कूटर",
        defaultKmPerLitre = 58.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "~58 km/L · high efficiency",
        rangeNoteMr = "~58 किमी/लि · कमी इंधन खर्च"
    ),
    MOTORCYCLE_150(
        labelEn = "150–250cc Motorcycle",
        labelMr = "150–250cc मोटारसायकल",
        defaultKmPerLitre = 38.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "~38 km/L · balanced",
        rangeNoteMr = "~38 किमी/लि · संतुलित"
    ),
    HEAVY_BIKE(
        labelEn = "Performance / Heavy Bike",
        labelMr = "हेवी / स्पोर्ट्स बाईक",
        defaultKmPerLitre = 14.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "~14 km/L · heavy fuel burn",
        rangeNoteMr = "~14 किमी/लि · जास्त इंधन खर्च"
    ),
    CAR_HATCHBACK(
        labelEn = "Hatchback / Sedan Car",
        labelMr = "हॅचबॅक / सेडान कार",
        defaultKmPerLitre = 16.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "~16 km/L · city traffic",
        rangeNoteMr = "~16 किमी/लि · शहर वाहतूक"
    ),
    SUV_V8(
        labelEn = "SUV / Heavy V8",
        labelMr = "SUV / हेवी V8",
        defaultKmPerLitre = 8.0,
        isElectric = false,
        electricInrPerKm = 0.0,
        rangeNoteEn = "~8 km/L · high fuel cost",
        rangeNoteMr = "~8 किमी/लि · खूप जास्त खर्च"
    ),
    EV_SCOOTER(
        labelEn = "EV Scooter / Bike",
        labelMr = "इलेक्ट्रिक स्कूटर / बाईक",
        defaultKmPerLitre = 0.0,
        isElectric = true,
        electricInrPerKm = 0.35,
        rangeNoteEn = "~₹0.35/km electricity est.",
        rangeNoteMr = "~₹0.35/किमी वीज खर्च अंदाजे"
    )
}

@Serializable
data class UserVehicleProfile(
    val preset: VehiclePreset = VehiclePreset.NONE,
    val customName: String = "",
    val kmPerLitre: Double = 58.0,
    val fuelPriceInrPerLitre: Double = 104.0
)

data class RideQuoteOption(
    val id: String,
    val providerNameEn: String,
    val providerNameMr: String,
    val categoryEn: String,
    val categoryMr: String,
    val minFareInr: Int,
    val maxFareInr: Int,
    val distanceKm: Double,
    val etaMinutes: Int,
    val detailEn: String,
    val detailMr: String,
    val isEstimate: Boolean,
    val accentHex: Long,
    val packageName: String?,
    val deepLinkUri: String?,
    val webUrl: String?
)

/**
 * Pure domain comparator between Smart City Bus, user's own vehicle fuel/EV cost,
 * and clearly-labelled estimated ride-hailing options with launch deep links.
 * Zero Android imports.
 */
object RideAndFuelComparator {

    private const val EST_DETAIL_EN = "Est. · check live fare in app"
    private const val EST_DETAIL_MR = "अंदाजे · अ‍ॅपमध्ये थेट दर तपासा"

    fun compare(
        origin: Place,
        dest: Place,
        cheapestBusFareInr: Int?,
        cheapestBusMinutes: Int?,
        vehicle: UserVehicleProfile
    ): List<RideQuoteOption> {
        val roadM = GeoMath.estimatedRoadMeters(origin.point, dest.point)
        val distKm = (roadM / 1000.0).coerceAtLeast(0.5)
        val effectiveRoadM = (distKm * 1000.0).roundToInt()

        val uberUniversalLink = buildUberUniversalLink(origin, dest)
        val olaDeepLink = buildOlaDeepLink(origin, dest)

        val options = mutableListOf<RideQuoteOption>()

        if (cheapestBusFareInr != null) {
            val busEta = (cheapestBusMinutes ?: GeoMath.autoDurationMinutes(effectiveRoadM, 18.0))
                .coerceAtLeast(1)
            options.add(
                RideQuoteOption(
                    id = "smart_city_bus",
                    providerNameEn = "Smart City Bus",
                    providerNameMr = "स्मार्ट सिटी बस",
                    categoryEn = "Public Bus",
                    categoryMr = "शहर बस",
                    minFareInr = cheapestBusFareInr,
                    maxFareInr = cheapestBusFareInr,
                    distanceKm = distKm,
                    etaMinutes = busEta,
                    detailEn = "Official stage fare band",
                    detailMr = "अधिकृत टप्पा भाडे दर",
                    isEstimate = false,
                    accentHex = 0xFF0F766E,
                    packageName = "app.zophop",
                    deepLinkUri = null,
                    webUrl = "https://chalo.com/cities"
                )
            )
        }

        if (vehicle.preset != VehiclePreset.NONE) {
            options.add(buildOwnVehicleOption(vehicle, distKm, effectiveRoadM, cheapestBusFareInr))
        }

        // Rapido Bike (est.)
        val rapidoBikeMin = (15.0 + max(0.0, distKm - 1.0) * 7.0).roundToInt().coerceAtLeast(15)
        val rapidoBikeMax = roundUpToFive(rapidoBikeMin * 1.25).coerceAtLeast(rapidoBikeMin + 5)
        options.add(
            RideQuoteOption(
                id = "rapido_bike",
                providerNameEn = "Rapido Bike (Est.)",
                providerNameMr = "रॅपिडो बाईक (अंदाजे)",
                categoryEn = "Bike Taxi",
                categoryMr = "बाईक टॅक्सी",
                minFareInr = rapidoBikeMin,
                maxFareInr = rapidoBikeMax,
                distanceKm = distKm,
                etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, 26.0) + 4,
                detailEn = EST_DETAIL_EN,
                detailMr = EST_DETAIL_MR,
                isEstimate = true,
                accentHex = 0xFFD97706,
                packageName = "com.rapido.passenger",
                deepLinkUri = null,
                webUrl = "https://www.rapido.bike/"
            )
        )

        // Rapido Auto (est.)
        val rapidoAutoMin = (23.0 + max(0.0, distKm - 1.5) * 13.0).roundToInt().coerceAtLeast(23)
        val rapidoAutoMax = roundUpToFive(rapidoAutoMin * 1.20).coerceAtLeast(rapidoAutoMin + 5)
        options.add(
            RideQuoteOption(
                id = "rapido_auto",
                providerNameEn = "Rapido Auto (Est.)",
                providerNameMr = "रॅपिडो ऑटो (अंदाजे)",
                categoryEn = "Auto-Rickshaw",
                categoryMr = "ऑटो-रिक्षा",
                minFareInr = rapidoAutoMin,
                maxFareInr = rapidoAutoMax,
                distanceKm = distKm,
                etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, 21.0) + 5,
                detailEn = EST_DETAIL_EN,
                detailMr = EST_DETAIL_MR,
                isEstimate = true,
                accentHex = 0xFFB45309,
                packageName = "com.rapido.passenger",
                deepLinkUri = null,
                webUrl = "https://www.rapido.bike/"
            )
        )

        // Uber Auto (est.)
        val uberAutoMin = (25.0 + max(0.0, distKm - 1.5) * 13.5).roundToInt().coerceAtLeast(25)
        val uberAutoMax = roundUpToFive(uberAutoMin * 1.25).coerceAtLeast(uberAutoMin + 5)
        options.add(
            RideQuoteOption(
                id = "uber_auto",
                providerNameEn = "Uber Auto (Est.)",
                providerNameMr = "उबर ऑटो (अंदाजे)",
                categoryEn = "Auto-Rickshaw",
                categoryMr = "ऑटो-रिक्षा",
                minFareInr = uberAutoMin,
                maxFareInr = uberAutoMax,
                distanceKm = distKm,
                etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, 21.0) + 5,
                detailEn = EST_DETAIL_EN,
                detailMr = EST_DETAIL_MR,
                isEstimate = true,
                accentHex = 0xFF111318,
                packageName = "com.ubercab",
                deepLinkUri = uberUniversalLink,
                webUrl = uberUniversalLink
            )
        )

        // Ola Auto (est.)
        val olaAutoMin = (25.0 + max(0.0, distKm - 1.5) * 14.0).roundToInt().coerceAtLeast(25)
        val olaAutoMax = roundUpToFive(olaAutoMin * 1.25).coerceAtLeast(olaAutoMin + 5)
        options.add(
            RideQuoteOption(
                id = "ola_auto",
                providerNameEn = "Ola Auto (Est.)",
                providerNameMr = "ओला ऑटो (अंदाजे)",
                categoryEn = "Auto-Rickshaw",
                categoryMr = "ऑटो-रिक्षा",
                minFareInr = olaAutoMin,
                maxFareInr = olaAutoMax,
                distanceKm = distKm,
                etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, 21.0) + 5,
                detailEn = EST_DETAIL_EN,
                detailMr = EST_DETAIL_MR,
                isEstimate = true,
                accentHex = 0xFF15803D,
                packageName = "com.olacabs.customer",
                deepLinkUri = olaDeepLink,
                webUrl = "https://book.olacabs.com/"
            )
        )

        // Uber / Ola Cab (est.)
        val cabMin = (55.0 + max(0.0, distKm - 2.0) * 17.0).roundToInt().coerceAtLeast(55)
        val cabMax = roundUpToFive(cabMin * 1.30).coerceAtLeast(cabMin + 10)
        options.add(
            RideQuoteOption(
                id = "uber_ola_cab",
                providerNameEn = "Uber / Ola Cab (Est.)",
                providerNameMr = "उबर / ओला कॅब (अंदाजे)",
                categoryEn = "Cab",
                categoryMr = "कॅब",
                minFareInr = cabMin,
                maxFareInr = cabMax,
                distanceKm = distKm,
                etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, 22.0) + 6,
                detailEn = EST_DETAIL_EN,
                detailMr = EST_DETAIL_MR,
                isEstimate = true,
                accentHex = 0xFF1D4ED8,
                packageName = "com.ubercab",
                deepLinkUri = uberUniversalLink,
                webUrl = uberUniversalLink
            )
        )

        return options.sortedWith(
            compareBy<RideQuoteOption>({ it.minFareInr }, { it.maxFareInr }, { it.etaMinutes })
        )
    }

    private fun buildOwnVehicleOption(
        vehicle: UserVehicleProfile,
        distKm: Double,
        effectiveRoadM: Int,
        cheapestBusFareInr: Int?
    ): RideQuoteOption {
        val preset = vehicle.preset
        val nameEn = vehicle.customName.trim().ifEmpty { preset.labelEn }
        val nameMr = vehicle.customName.trim().ifEmpty { preset.labelMr }

        val costInr: Int
        val baseDetailEn: String
        val baseDetailMr: String

        if (preset.isElectric) {
            val rate = if (preset.electricInrPerKm > 0.0) preset.electricInrPerKm else 0.35
            costInr = (distKm * rate).roundToInt().coerceAtLeast(1)
            val rateStr = formatTwoDecimals(rate)
            baseDetailEn = "₹$costInr EV est. at ₹$rateStr/km"
            baseDetailMr = "₹$costInr वीज खर्च (₹$rateStr/किमी अंदाजे)"
        } else {
            val kmpl = (if (vehicle.kmPerLitre > 0.0) vehicle.kmPerLitre else preset.defaultKmPerLitre)
                .coerceAtLeast(1.0)
            val fuelPrice = if (vehicle.fuelPriceInrPerLitre > 0.0) vehicle.fuelPriceInrPerLitre else 104.0
            val litres = distKm / kmpl
            costInr = (litres * fuelPrice).roundToInt().coerceAtLeast(1)
            val litresStr = formatTwoDecimals(litres)
            val kmplStr = formatKmpl(kmpl)
            baseDetailEn = "$litresStr L petrol at $kmplStr km/L"
            baseDetailMr = "$litresStr लि. पेट्रोल ($kmplStr किमी/लि)"
        }

        val (busNoteEn, busNoteMr) = when {
            cheapestBusFareInr == null -> "" to ""
            costInr > cheapestBusFareInr -> {
                val diff = costInr - cheapestBusFareInr
                " — Bus saves ₹$diff" to " — बसने ₹$diff बचत"
            }
            cheapestBusFareInr > costInr -> {
                val diff = cheapestBusFareInr - costInr
                " — Saves ₹$diff vs Bus" to " — बसपेक्षा ₹$diff बचत"
            }
            else -> " — Same as Bus" to " — बस भाड्याइतकाच खर्च"
        }

        val speedKmh = when (preset) {
            VehiclePreset.CAR_HATCHBACK, VehiclePreset.SUV_V8 -> 22.0
            else -> 26.0
        }

        return RideQuoteOption(
            id = "own_vehicle",
            providerNameEn = nameEn,
            providerNameMr = nameMr,
            categoryEn = "Own Vehicle",
            categoryMr = "स्वतःचे वाहन",
            minFareInr = costInr,
            maxFareInr = costInr,
            distanceKm = distKm,
            etaMinutes = GeoMath.autoDurationMinutes(effectiveRoadM, speedKmh),
            detailEn = baseDetailEn + busNoteEn,
            detailMr = baseDetailMr + busNoteMr,
            isEstimate = true,
            accentHex = if (preset.isElectric) 0xFF15803D else 0xFF4F46E5,
            packageName = null,
            deepLinkUri = null,
            webUrl = null
        )
    }

    private fun buildUberUniversalLink(origin: Place, dest: Place): String =
        "https://m.uber.com/ul/?action=setPickup" +
            "&pickup[latitude]=${origin.lat}" +
            "&pickup[longitude]=${origin.lon}" +
            "&dropoff[latitude]=${dest.lat}" +
            "&dropoff[longitude]=${dest.lon}"

    private fun buildOlaDeepLink(origin: Place, dest: Place): String =
        "olacabs://app/launch?lat=${origin.lat}&lng=${origin.lon}" +
            "&drop_lat=${dest.lat}&drop_lng=${dest.lon}&landing_page=bk"

    private fun roundUpToFive(value: Double): Int =
        (ceil(value / 5.0) * 5.0).toInt()

    private fun formatTwoDecimals(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    private fun formatKmpl(value: Double): String =
        if (value % 1.0 == 0.0) value.roundToInt().toString()
        else String.format(Locale.US, "%.1f", value)
}
