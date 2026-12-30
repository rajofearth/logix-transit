package com.logix.transit.domain

import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.VehiclePreset
import java.util.Locale
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideAndFuelComparatorTest {

    private val railwayStation = LatLon(19.8605, 75.3107)
    private val cidco = LatLon(19.8755, 75.3671)

    private val farePolicy = FarePolicy(
        bands = listOf(
            FareBand(1, 0.0, 2.0, 5, 5),
            FareBand(2, 2.01, 8.0, 10, 5),
            FareBand(3, 8.01, 14.0, 15, 10),
            FareBand(4, 14.01, 20.0, 25, 15)
        ),
        studentConcessionPct = 66.67,
        pwdConcessionPct = 75.0,
        escortConcessionPct = 50.0,
        dailyPassInr = 80,
        autoConfig = AutoFareConfig(25, 1.5, 17, 1.25, 24.0, "Est", "2026-12-30"),
        source = "ASCDCL",
        verifiedDate = "2022-08-15"
    )

    private val hailingKinds = setOf(
        RideOptionKind.RAPIDO_BIKE,
        RideOptionKind.RAPIDO_AUTO,
        RideOptionKind.UBER_AUTO,
        RideOptionKind.OLA_AUTO,
        RideOptionKind.CAB
    )

    private val distKm: Double
        get() = GeoMath.estimatedRoadMeters(railwayStation, cidco) / 1000.0

    private fun compare(vehicle: UserVehicleProfile, busFare: Int? = 20, busMin: Int? = 35) =
        RideAndFuelComparator.compare(railwayStation, cidco, farePolicy, vehicle, busFare, busMin)

    @Test
    fun optionsAreSortedCheapestFirstByFareThenMaxFareThenEta() {
        val options = compare(UserVehicleProfile(VehiclePreset.CAR_HATCHBACK, kmPerLitre = 16.0))
        assertEquals(2, options.size)
        val expected = options.sortedWith(compareBy({ it.minFareInr }, { it.maxFareInr }, { it.etaMinutes }))
        assertEquals(expected, options)
        options.zipWithNext().forEach { (a, b) ->
            assertTrue(a.minFareInr <= b.minFareInr)
            if (a.minFareInr == b.minFareInr) {
                assertTrue(a.maxFareInr <= b.maxFareInr)
                if (a.maxFareInr == b.maxFareInr) assertTrue(a.etaMinutes <= b.etaMinutes)
            }
        }
        options.forEach { assertTrue("${it.kind} min<=max", it.minFareInr <= it.maxFareInr) }
    }

    @Test
    fun noFallbackBusWithoutPlannerFareAndDuration() {
        val noVehicle = UserVehicleProfile(VehiclePreset.NONE)
        assertTrue(compare(noVehicle, busFare = null).isEmpty())
        assertTrue(compare(noVehicle, busMin = null).isEmpty())
    }

    @Test
    fun noProviderFaresOrTimesWithoutQuotes() {
        val options = compare(UserVehicleProfile())
        assertTrue(options.none { it.kind in hailingKinds })
        val bus = options.single { it.kind == RideOptionKind.SMART_CITY_BUS }
        assertTrue(bus.savingsNoteEn == null && bus.savingsNoteMr == null)
        assertFalse(bus.isEstimate)
        assertEquals(20, bus.minFareInr)
        assertEquals(35, bus.etaMinutes)
    }

    @Test
    fun suvV8VsBusReportsAccuratePetrolLitresAndPositiveBusSavings() {
        val options = compare(
            UserVehicleProfile(VehiclePreset.SUV_V8, kmPerLitre = 8.0, fuelPriceInrPerLitre = 104.0),
            busFare = 20
        )
        val own = options.single { it.kind == RideOptionKind.OWN_VEHICLE }
        val litres = distKm / 8.0
        val expectedCost = (litres * 104.0).roundToInt()
        val litresText = String.format(Locale.US, "%.2f", litres)

        assertEquals(expectedCost, own.minFareInr)
        assertEquals(expectedCost, own.maxFareInr)
        assertTrue(own.noteEn, own.noteEn.contains("$litresText L petrol at 8 km/L"))
        assertTrue(own.noteMr, own.noteMr.contains("$litresText लि पेट्रोल"))

        val delta = expectedCost - 20
        assertTrue("SUV must cost more than the bus", delta > 0)
        assertEquals("Bus saves ₹$delta", own.savingsNoteEn)
        assertEquals("बसने ₹$delta वाचतात", own.savingsNoteMr)
        assertTrue(own.noteEn.contains("— Bus saves ₹$delta"))
    }

    @Test
    fun evScooterUsesAboutThirtyFivePaisePerKm() {
        val options = compare(UserVehicleProfile(VehiclePreset.EV_SCOOTER, kmPerLitre = 0.0), busFare = 20)
        val own = options.single { it.kind == RideOptionKind.OWN_VEHICLE }
        val raw = distKm * 0.35
        assertEquals(raw.roundToInt().coerceAtLeast(1), own.minFareInr)
        assertTrue(own.noteEn, own.noteEn.contains("₹0.35/km"))
        assertFalse(own.noteEn.contains("petrol"))
        assertNotNull(own.savingsNoteEn)
        val savings = own.savingsNoteEn!!
        assertTrue(savings, savings.startsWith("Saves ₹") && savings.endsWith("vs Bus"))
    }

    @Test
    fun usesRoadDistanceAndDoesNotInventAnAutoWinnerOrUnavailableBus() {
        val options = RideAndFuelComparator.compare(
            railwayStation, cidco, farePolicy, UserVehicleProfile(VehiclePreset.CAR_HATCHBACK, kmPerLitre = 10.0),
            roadMeters = 10_000, includeBus = false
        )
        assertTrue(options.none { it.kind == RideOptionKind.SMART_CITY_BUS })
        val own = options.single { it.kind == RideOptionKind.OWN_VEHICLE }
        assertEquals(104, own.minFareInr)
        assertEquals((600.0 / own.etaMinutes).roundToInt(), own.averageKmh)
        assertEquals(1, options.size)
    }

    @Test
    fun groupPaysPerRiderOnBusAndOnlySeesOptionsWithEnoughSeats() {
        fun group(count: Int) = RideAndFuelComparator.compare(
            railwayStation, cidco, farePolicy, UserVehicleProfile(VehiclePreset.COMMUTER_BIKE),
            cheapestBusFareInr = 15, cheapestBusDurationMin = 35, partySize = count
        )
        assertTrue(group(2).none { it.kind == RideOptionKind.RAPIDO_BIKE })
        assertTrue(group(3).none { it.kind == RideOptionKind.OWN_VEHICLE })
        assertEquals(setOf(RideOptionKind.SMART_CITY_BUS), group(4).map { it.kind }.toSet())
        val bus = group(5).single()
        assertEquals(RideOptionKind.SMART_CITY_BUS, bus.kind)
        assertEquals(75, bus.minFareInr)
    }

    @Test
    fun nonePresetOmitsOwnVehicle() {
        val options = compare(UserVehicleProfile(VehiclePreset.NONE))
        assertTrue(options.none { it.kind == RideOptionKind.OWN_VEHICLE })
        assertEquals(1, options.size)
    }
}
