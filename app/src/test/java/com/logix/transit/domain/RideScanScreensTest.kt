package com.logix.transit.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RideScanScreensTest {
    @Test fun confirmLocationPickupScreenIsDetectedFromVisibleText() {
        assertTrue(RideScanScreens.isPickupConfirmation(listOf("Confirm Location", "Set pickup")))
        assertTrue(RideScanScreens.isPickupConfirmation(listOf("CONFIRM LOCATION")))
        assertTrue(RideScanScreens.isPickupConfirmation(listOf("Confirm pickup")))
        assertTrue(RideScanScreens.isPickupConfirmation(listOf("Confirm pick-up location")))
        assertTrue(RideScanScreens.isPickupConfirmation(listOf("Confirm your pickup")))
    }

    @Test fun fareListingAndBookingConfirmAreNotPickupConfirmation() {
        assertFalse(RideScanScreens.isPickupConfirmation(listOf("Uber Go", "Pickup in 4 mins", "₹155.00")))
        assertFalse(RideScanScreens.isPickupConfirmation(listOf("Bike ride. Estimated fare ₹68in 3 mins.Selected.")))
        assertFalse(RideScanScreens.isPickupConfirmation(listOf("Confirm booking", "Auto", "₹80")))
        assertFalse(RideScanScreens.isPickupConfirmation(emptyList()))
    }
}
