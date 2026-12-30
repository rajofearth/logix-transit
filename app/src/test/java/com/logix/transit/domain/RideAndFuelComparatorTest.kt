package com.logix.transit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideAndFuelComparatorTest {

    private val origin = Place(
        id = "railway_station",
        nameEn = "Chhatrapati Sambhajinagar Railway Station",
        nameMr = "छत्रपती संभाजीनगर रेल्वे स्थानक",
        aliases = listOf("Station"),
        category = "transit",
        lat = 19.8602,
        lon = 75.3114,
        nearestStopIds = listOf("S_RAIL"),
        source = "test",
        verifiedDate = "2026-12-30"
    )

    private val dest = Place(
        id = "cidco_bus_stand",
        nameEn = "CIDCO Bus Stand",
        nameMr = "सिडको बस स्थानक",
        aliases = listOf("CIDCO"),
        category = "transit",
        lat = 19.8768,
        lon = 75.3722,
        nearestStopIds = listOf("S_CIDCO"),
        source = "test",
        verifiedDate = "2026-12-30"
    )

    @Test
    fun commuterBike_costsFarLessFuelThanHeavyV8() {
        val commuterProfile = UserVehicleProfile(
            preset = VehiclePreset.COMMUTER_BIKE,
            kmPerLitre = 58.0,
            fuelPriceInrPerLitre = 104.0
        )
        val v8Profile = UserVehicleProfile(
            preset = VehiclePreset.SUV_V8,
            kmPerLitre = 8.0,
            fuelPriceInrPerLitre = 104.0
        )

        val commuterResults = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = 20,
            cheapestBusMinutes = 28,
            vehicle = commuterProfile
        )
        val v8Results = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = 20,
            cheapestBusMinutes = 28,
            vehicle = v8Profile
        )

        val commuterOwn = commuterResults.first { it.id == "own_vehicle" }
        val v8Own = v8Results.first { it.id == "own_vehicle" }

        assertTrue(
            "Expected commuter bike (${commuterOwn.minFareInr}) to cost less than half of V8 (${v8Own.minFareInr})",
            commuterOwn.minFareInr * 4 < v8Own.minFareInr
        )
        assertTrue(commuterOwn.detailEn.contains("58 km/L"))
        assertTrue(v8Own.detailEn.contains("8 km/L"))
    }

    @Test
    fun bus_beatsHeavyV8FuelCost_andShowsSavings() {
        val v8Profile = UserVehicleProfile(
            preset = VehiclePreset.SUV_V8,
            kmPerLitre = 8.0,
            fuelPriceInrPerLitre = 104.0
        )

        val results = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = 20,
            cheapestBusMinutes = 30,
            vehicle = v8Profile
        )

        val bus = results.first { it.id == "smart_city_bus" }
        val v8 = results.first { it.id == "own_vehicle" }

        assertTrue("Bus (${bus.minFareInr}) should be cheaper than V8 (${v8.minFareInr})", bus.minFareInr < v8.minFareInr)
        assertEquals("smart_city_bus", results.first().id)
        val expectedSavings = v8.minFareInr - bus.minFareInr
        assertTrue(
            "Expected V8 detail to note bus savings of ₹$expectedSavings, got: ${v8.detailEn}",
            v8.detailEn.contains("Bus saves ₹$expectedSavings")
        )
    }

    @Test
    fun uberAndOlaDeepLinks_includeExactOriginAndDestLatLon() {
        val results = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = 20,
            cheapestBusMinutes = 30,
            vehicle = UserVehicleProfile(preset = VehiclePreset.NONE)
        )

        val uberAuto = results.first { it.id == "uber_auto" }
        val olaAuto = results.first { it.id == "ola_auto" }

        val uberLink = uberAuto.deepLinkUri
        assertNotNull(uberLink)
        assertTrue(uberLink!!.contains("pickup[latitude]=${origin.lat}"))
        assertTrue(uberLink.contains("pickup[longitude]=${origin.lon}"))
        assertTrue(uberLink.contains("dropoff[latitude]=${dest.lat}"))
        assertTrue(uberLink.contains("dropoff[longitude]=${dest.lon}"))
        assertEquals("com.ubercab", uberAuto.packageName)

        val olaLink = olaAuto.deepLinkUri
        assertNotNull(olaLink)
        assertEquals(
            "olacabs://app/launch?lat=${origin.lat}&lng=${origin.lon}&drop_lat=${dest.lat}&drop_lng=${dest.lon}&landing_page=bk",
            olaLink
        )
        assertEquals("com.olacabs.customer", olaAuto.packageName)
        assertEquals("https://book.olacabs.com/", olaAuto.webUrl)
    }

    @Test
    fun results_sortCheapestFirst_andLabelRideHailingAsEstimates() {
        val results = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = 20,
            cheapestBusMinutes = 30,
            vehicle = UserVehicleProfile(
                preset = VehiclePreset.CAR_HATCHBACK,
                kmPerLitre = 16.0,
                fuelPriceInrPerLitre = 104.0
            )
        )

        assertTrue(results.size == 7)
        for (i in 0 until results.lastIndex) {
            assertTrue(
                "Expected ascending minFareInr at index $i: ${results[i].minFareInr} <= ${results[i + 1].minFareInr}",
                results[i].minFareInr <= results[i + 1].minFareInr
            )
        }

        val rideHailingIds = setOf("rapido_bike", "rapido_auto", "uber_auto", "ola_auto", "uber_ola_cab")
        results.filter { it.id in rideHailingIds }.forEach { option ->
            assertTrue("${option.id} must be marked as estimate", option.isEstimate)
            assertTrue(
                "${option.id} must clearly state live fare check in app",
                option.detailEn.contains("Est. · check live fare in app")
            )
        }
    }

    @Test
    fun noVehicleProfile_omitsOwnVehicleRow() {
        val results = RideAndFuelComparator.compare(
            origin = origin,
            dest = dest,
            cheapestBusFareInr = null,
            cheapestBusMinutes = null,
            vehicle = UserVehicleProfile(preset = VehiclePreset.NONE)
        )

        assertNull(results.firstOrNull { it.id == "own_vehicle" })
        assertNull(results.firstOrNull { it.id == "smart_city_bus" })
        assertEquals(5, results.size)
    }
}
