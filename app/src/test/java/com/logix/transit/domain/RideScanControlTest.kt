package com.logix.transit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RideScanControlTest {
    private val logix = "com.logix.transit"
    private val uber = "com.ubercab"

    @Test fun slowLaunchWaitsInsteadOfEndingTheScan() {
        assertEquals(ScanTickAction.WAIT, RideScanControl.onTick(
            RideScanControl.classify(logix, uber, logix), entered = false, tick = 10, firstApp = true))
        assertEquals(ScanTickAction.WAIT, RideScanControl.onTick(
            RideScanControl.classify("com.rapido.passenger", uber, logix), entered = false, tick = 10, firstApp = true))
        assertEquals(ScanTickAction.WAIT, RideScanControl.onTick(
            RideScanControl.classify("com.android.permissioncontroller", uber, logix), entered = false, tick = 10, firstApp = true))
        assertEquals(ScanTickAction.READ, RideScanControl.onTick(
            RideScanControl.classify(uber, uber, logix), entered = false, tick = 10, firstApp = true))
    }

    @Test fun leavingTheRideAppStopsTheScanWithoutReadingOtherWindows() {
        assertEquals(ScanTickAction.USER_LEFT, RideScanControl.onTick(
            RideScanControl.classify(logix, uber, logix), entered = true, tick = 10, firstApp = true))
        assertEquals(ScanForeground.OTHER, RideScanControl.classify("com.android.launcher", uber, logix))
        assertEquals(ScanTickAction.USER_LEFT, RideScanControl.onTick(
            RideScanControl.classify("com.android.launcher", uber, logix), entered = true, tick = 10, firstApp = true))
        assertEquals(ScanTickAction.WAIT, RideScanControl.onTick(
            RideScanControl.classify("com.android.systemui", uber, logix), entered = true, tick = 10, firstApp = true))
    }

    @Test fun leavingWhileTheNextAppLoadsStopsTheScan() {
        fun action(f: ScanForeground, tick: Int, first: Boolean) =
            RideScanControl.onTick(f, entered = false, tick = tick, firstApp = first)
        assertEquals(ScanTickAction.WAIT, action(ScanForeground.LOGIX, 1, false))
        assertEquals(ScanTickAction.USER_LEFT, action(ScanForeground.LOGIX, 4, false))
        assertEquals(ScanTickAction.USER_LEFT, action(ScanForeground.OTHER, 4, true))
        assertEquals(ScanTickAction.WAIT, action(ScanForeground.OTHER_RIDE, 20, false))
        assertEquals(ScanTickAction.WAIT, action(ScanForeground.SYSTEM, 20, false))
    }

    @Test fun stuckOrMissingAppGetsAnEmptyHonestMessage() {
        assertEquals("Pickup confirmation needed", RideScanControl.emptyMessage(entered = true, pickupConfirm = true))
        assertEquals("App did not open", RideScanControl.emptyMessage(entered = false, pickupConfirm = false))
        assertEquals("No readable quote", RideScanControl.emptyMessage(entered = true, pickupConfirm = false))
    }

    @Test fun longestScanFitsInsideQuoteLifetime() {
        assertTrue(RideScanTiming.longestScanMs < RideScanTiming.QUOTE_LIFETIME_MS)
        assertEquals(120_000L, RideScanTiming.QUOTE_LIFETIME_MS)
    }
}

class RideEndpointMatchTest {
    private fun place(name: String, category: String) = Place(
        id = name, nameEn = name, nameMr = name, aliases = emptyList(), category = category,
        lat = 19.86, lon = 75.31, nearestStopIds = emptyList(), source = "test", verifiedDate = "2026-12-30"
    )

    @Test fun bothLabeledEndpointsMustMatchExactly() {
        val origin = place("Railway Station", "transit_hub")
        val dest = place("Prozone Mall", "mall")
        assertTrue(RideEndpointMatch.verified(
            listOf("Pickup: Railway Station", "Drop: Prozone Mall", "Uber Go", "₹155.00"), origin, dest))
        assertFalse(RideEndpointMatch.verified(
            listOf("Pickup: Railway Station", "Uber Go", "₹155.00"), origin, dest))
        assertFalse(RideEndpointMatch.verified(
            listOf("Railway Station", "Prozone Mall", "Uber Go", "₹155.00"), origin, dest))
        assertFalse(RideEndpointMatch.verified(
            listOf("Pickup: Nearby", "Drop: Prozone Mall"), origin, dest))
    }

    @Test fun gpsAndPinPlacesStayUnverified() {
        val gps = place("Current location", "location")
        val pin = place("Dropped pin", "pin")
        val dest = place("Prozone Mall", "mall")
        assertFalse(RideEndpointMatch.verified(
            listOf("Pickup: Current location", "Drop: Prozone Mall"), gps, dest))
        assertFalse(RideEndpointMatch.verified(
            listOf("Pickup: Dropped pin", "Destination: Prozone Mall"), pin, dest))
    }
}
