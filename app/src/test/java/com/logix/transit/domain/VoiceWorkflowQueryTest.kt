package com.logix.transit.domain

import com.logix.transit.data.TransitRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class VoiceWorkflowQueryTest {

    companion object {
        private lateinit var queryParser: LocalQueryParser

        private fun readAssetJson(fileName: String): String {
            val primary = File("src/main/assets/transit/$fileName")
            val fallback = File("app/src/main/assets/transit/$fileName")
            val file = when {
                primary.exists() -> primary
                fallback.exists() -> fallback
                else -> error(
                    "Could not find transit asset '$fileName' at '${primary.absolutePath}' or '${fallback.absolutePath}'"
                )
            }
            return file.readText(Charsets.UTF_8)
        }

        @JvmStatic
        @BeforeClass
        fun setUpDataset() {
            val dataset = TransitRepository.loadFromJsonStrings(
                stopsJson = readAssetJson("stops.json"),
                routesJson = readAssetJson("routes.json"),
                journeyTimesJson = readAssetJson("journey-times.json"),
                faresJson = readAssetJson("fares.json"),
                placesJson = readAssetJson("places.json")
            )
            queryParser = LocalQueryParser(dataset.places)
        }
    }

    @Test
    fun myLocationToTheFrozenMall_keepsBaseOriginAndResolvesProzoneMallWithoutClarification() {
        val baseRequest = JourneyRequest(
            originPlaceId = "place_railway_station",
            originLabel = "Railway Station"
        )

        val result = queryParser.parse(
            "I want to go from my location to the Frozen Mall",
            baseRequest
        )

        assertNotNull(result.request)
        assertEquals("place_railway_station", result.request?.originPlaceId)
        assertEquals("Railway Station", result.request?.originLabel)
        assertEquals("place_prozone_mall", result.request?.destinationPlaceId)
        assertTrue(result.originCandidates.isEmpty())
        assertNull(result.clarificationPromptEn)
        assertNull(result.clarificationPromptMr)
    }

    @Test
    fun myLocationToProzoneMallComfortable_selectsLeastWalkingAndResolvesProzoneMall() {
        val baseRequest = JourneyRequest(
            originPlaceId = "place_cbs",
            originLabel = "Central Bus Stand (CBS)"
        )

        val result = queryParser.parse(
            "my location to Prozone Mall comfortable",
            baseRequest
        )

        assertNotNull(result.request)
        assertEquals("place_cbs", result.request?.originPlaceId)
        assertEquals("Central Bus Stand (CBS)", result.request?.originLabel)
        assertEquals("place_prozone_mall", result.request?.destinationPlaceId)
        assertEquals(RouteObjective.LEAST_WALKING, result.request?.objective)
        assertNull(result.clarificationPromptEn)
        assertNull(result.clarificationPromptMr)

        val optionResult = queryParser.parse(
            "comfortable option to Prozone Mall",
            baseRequest
        )
        assertEquals("place_cbs", optionResult.request?.originPlaceId)
        assertEquals("place_prozone_mall", optionResult.request?.destinationPlaceId)
        assertEquals(RouteObjective.LEAST_WALKING, optionResult.request?.objective)
        assertNull(optionResult.clarificationPromptEn)
    }

    @Test
    fun cheapestToFrozenMall_selectsCheapestAndResolvesProzoneMall() {
        val baseRequest = JourneyRequest(
            originPlaceId = "place_railway_station",
            originLabel = "Railway Station"
        )

        val result = queryParser.parse("cheapest to frozen mall", baseRequest)

        assertNotNull(result.request)
        assertEquals("place_railway_station", result.request?.originPlaceId)
        assertEquals("place_prozone_mall", result.request?.destinationPlaceId)
        assertEquals(RouteObjective.CHEAPEST, result.request?.objective)
        assertNull(result.clarificationPromptEn)
    }

    @Test
    fun fastestFromCbsToAirport_selectsFastestAndResolvesOriginAndDestination() {
        val result = queryParser.parse(
            "fastest from cbs to airport",
            JourneyRequest()
        )

        assertNotNull(result.request)
        assertEquals("place_cbs", result.request?.originPlaceId)
        assertEquals("place_airport", result.request?.destinationPlaceId)
        assertEquals(RouteObjective.FASTEST, result.request?.objective)
        assertNull(result.clarificationPromptEn)
    }

    @Test
    fun aeroplaneAndFlightQueries_resolveDestinationToAirport() {
        val baseRequest = JourneyRequest(
            originPlaceId = "place_railway_station",
            originLabel = "Railway Station"
        )

        val aeroplaneResult = queryParser.parse(
            "from my location to aeroplane",
            baseRequest
        )
        assertNotNull(aeroplaneResult.request)
        assertEquals("place_railway_station", aeroplaneResult.request?.originPlaceId)
        assertEquals("Railway Station", aeroplaneResult.request?.originLabel)
        assertEquals("place_airport", aeroplaneResult.request?.destinationPlaceId)
        assertNull(aeroplaneResult.clarificationPromptEn)

        val flightResult = queryParser.parse("flight", baseRequest)
        assertNotNull(flightResult.request)
        assertEquals("place_railway_station", flightResult.request?.originPlaceId)
        assertEquals("place_airport", flightResult.request?.destinationPlaceId)
        assertNull(flightResult.clarificationPromptEn)

        val marathiResult = queryParser.parse("माझे ठिकाण ते विमान", baseRequest)
        assertNotNull(marathiResult.request)
        assertEquals("place_railway_station", marathiResult.request?.originPlaceId)
        assertEquals("place_airport", marathiResult.request?.destinationPlaceId)
        assertNull(marathiResult.clarificationPromptMr)
    }

    @Test
    fun phoneticAliasesAndMarathiSelfOrigin_resolveCleanly() {
        val baseRequest = JourneyRequest(
            originPlaceId = "place_railway_station",
            originLabel = "Railway Station"
        )

        val waloojToSidco = queryParser.parse("from walooj to sidco", JourneyRequest())
        assertEquals("place_waluj_midc", waloojToSidco.request?.originPlaceId)
        assertEquals("place_cidco", waloojToSidco.request?.destinationPlaceId)
        assertNull(waloojToSidco.clarificationPromptEn)

        val fromHereToProzon = queryParser.parse("from here to Prozon Mall", baseRequest)
        assertEquals("place_railway_station", fromHereToProzon.request?.originPlaceId)
        assertEquals("place_prozone_mall", fromHereToProzon.request?.destinationPlaceId)
        assertNull(fromHereToProzon.clarificationPromptEn)

        val marathiFromHere = queryParser.parse("इथून प्रोझोन मॉल", baseRequest)
        assertEquals("place_railway_station", marathiFromHere.request?.originPlaceId)
        assertEquals("place_prozone_mall", marathiFromHere.request?.destinationPlaceId)
        assertNull(marathiFromHere.clarificationPromptMr)
    }
}
