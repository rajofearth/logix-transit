package com.logix.transit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class RideQuoteParserTest {
    @Test fun rapidoAccessibleDescriptionsDoNotGuessPickupOrTripTime() {
        assertEquals(listOf(ScreenFare("Bike", BigDecimal("68")), ScreenFare("Auto Lite", BigDecimal("146"))),
            RideQuoteParser.parse(listOf("Bike ride. Estimated fare ₹68in 3 mins.Selected.",
                "Auto Lite ride. Estimated fare ₹146Not selected.")))
    }

    @Test fun multilineRowsKeepExplicitTimesWithTheirVehicle() {
        assertEquals(listOf(ScreenFare("Uber Go", BigDecimal("155.00"), 4, 22), ScreenFare("Prime Sedan", BigDecimal("1140"), null, 38)),
            RideQuoteParser.parse(listOf("Uber Go", "4", "Pickup in 4 mins", "Trip time: 22 min", "₹155.00",
                "Prime Sedan\n5 min away\nRide duration: 38 mins\n₹1,140")))
    }

    @Test fun uberKeepsPaiseAndDisplayedArrivalWithoutInferringTripDuration() {
        val rows = listOf(
            "selected,Auto,Fare ₹144.32,Estimated drop-off: 3:13pm, driver is 1 minutes away,Driver nearby",
            "Uber Go,Fare ₹561.84,Estimated drop-off: 3:14pm, driver is 3 minutes away",
            "Bike,Fare ₹70.42,Estimated drop-off: 3:17pm, driver is 4 minutes away,estimated capacity 1",
            "Parcel Bike,Fare ₹40.10,Estimated drop-off: 3:12pm, driver is 2 minutes away"
        )
        assertEquals(listOf(
            ScreenFare("Auto", BigDecimal("144.32"), 1, null, "3:13pm"),
            ScreenFare("Uber Go", BigDecimal("561.84"), 3, null, "3:14pm"),
            ScreenFare("Bike", BigDecimal("70.42"), 4, null, "3:17pm")
        ), RideQuoteParser.parse(rows))
    }

    @Test fun ambiguousOrPromotionalPricesAreNotQuotes() {
        listOf("Auto ₹100–120", "Mini ₹100 to ₹120", "Auto ₹70 ₹100",
            "UberGo ₹85.951", "Bike ₹89 + fees", "Bike ₹90 120", "Auto ₹150\nSave ₹25",
            "Prime SUV\n₹160\n₹140", "Bike ride. 3 mins", "₹88", "Auto ₹80\nAuto ₹110",
            "Auto\nUnsupported Taxi\n₹101").forEach {
            assertTrue(it, RideQuoteParser.parse(listOf(it)).isEmpty())
        }
    }

    @Test fun pickupConfirmationScreenNeverYieldsAFare() {
        assertTrue(RideQuoteParser.parse(listOf(
            "Confirm Location",
            "Bike ride. Estimated fare ₹68in 3 mins.Selected.",
            "Auto Lite ride. Estimated fare ₹146Not selected."
        )).isEmpty())
        assertTrue(RideQuoteParser.parse(listOf(
            "Confirm pickup location",
            "Uber Go", "4", "Pickup in 4 mins", "Trip time: 22 min", "₹155.00"
        )).isEmpty())
    }
}
