package com.logix.transit.ai

import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CertaintyLevel
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiValidationTest {

    private val samplePlaces = listOf(
        Place(
            id = "place_railway_station",
            nameEn = "Railway Station",
            nameMr = "रेल्वे स्थानक",
            aliases = listOf("Aurangabad Station"),
            category = "transit_hub",
            lat = 19.8600,
            lon = 75.3110,
            nearestStopIds = listOf("stop_rly"),
            source = "verified",
            verifiedDate = "2026-01-01"
        ),
        Place(
            id = "place_prozone_mall",
            nameEn = "Prozone Mall",
            nameMr = "प्रोझोन मॉल",
            aliases = listOf("Prozone"),
            category = "mall",
            lat = 19.8760,
            lon = 75.3710,
            nearestStopIds = listOf("stop_prozone"),
            source = "verified",
            verifiedDate = "2026-01-01"
        ),
        Place(
            id = "place_cidco_bus_stand",
            nameEn = "CIDCO Bus Stand",
            nameMr = "सिडको बस स्थानक",
            aliases = listOf("CIDCO"),
            category = "transit_hub",
            lat = 19.8775,
            lon = 75.3570,
            nearestStopIds = listOf("stop_cidco"),
            source = "verified",
            verifiedDate = "2026-01-01"
        ),
        Place(
            id = "place_central_bus_stand",
            nameEn = "Central Bus Stand",
            nameMr = "मध्यवर्ती बस स्थानक",
            aliases = listOf("CBS"),
            category = "transit_hub",
            lat = 19.8825,
            lon = 75.3170,
            nearestStopIds = listOf("stop_cbs"),
            source = "verified",
            verifiedDate = "2026-01-01"
        )
    )

    private val baseRequest = JourneyRequest(
        originPlaceId = "place_railway_station",
        destinationPlaceId = "place_prozone_mall",
        originLabel = "Railway Station",
        destinationLabel = "Prozone Mall",
        timeMode = TimeMode.DEPART_AT,
        timeMinutesOfDay = 540,
        language = AppLanguage.EN
    )

    private fun sampleJourney(id: String): Journey = Journey(
        id = id,
        badgeLabelEn = "Fastest",
        badgeLabelMr = "वेगवान",
        legs = emptyList(),
        departMinutes = 540,
        arriveMinutes = 570,
        totalDurationMinutes = 30,
        totalWaitMinutes = 5,
        totalWalkMeters = 350,
        transfers = 0,
        fareMinInr = 15,
        fareMaxInr = 15,
        hasEstimatedFare = false,
        hasEstimatedEta = false,
        fareCertainty = CertaintyLevel.VERIFIED,
        etaCertainty = CertaintyLevel.VERIFIED,
        accessibilityStatus = AccessibilityStatus.CONFIRMED,
        accessibilityNoteEn = "Step-free confirmed",
        accessibilityNoteMr = "व्हीलचेअरसाठी अनुकूल",
        dataSourcesSummary = "Official",
        oldestVerifiedDate = "2026-01-01",
        usesAutoEstimate = false,
        usesStudentConcession = false
    )

    @Test
    fun validStructuredJsonBuildsVerifiedRequest() {
        val raw = """
            {
              "originPlaceId": "place_railway_station",
              "destinationPlaceId": "place_cidco_bus_stand",
              "timeMode": "ARRIVE_BY",
              "timeMinutesOfDay": 630,
              "maxFareInr": 25,
              "maxWalkMeters": 600,
              "maxTransfers": 1,
              "wheelchairRequired": true,
              "studentConcession": true,
              "objective": "CHEAPEST",
              "allowedModes": ["BUS", "WALK"],
              "language": "EN",
              "needsClarification": false
            }
        """.trimIndent()

        val result = GeminiSchemaValidator.validateAndBuildRequest(
            rawJson = raw,
            rawQuery = "Railway station to CIDCO by 10:30 AM under 25 rupees wheelchair student",
            baseRequest = baseRequest,
            places = samplePlaces,
            modelUsed = "gemini-3.5-flash-lite"
        )

        assertTrue(result.usedAi)
        assertEquals("gemini-3.5-flash-lite", result.modelUsed)
        val req = result.request
        assertNotNull(req)
        assertEquals("place_railway_station", req!!.originPlaceId)
        assertEquals("place_cidco_bus_stand", req.destinationPlaceId)
        assertEquals(TimeMode.ARRIVE_BY, req.timeMode)
        assertEquals(630, req.timeMinutesOfDay)
        assertEquals(25, req.maxFareInr)
        assertEquals(600, req.maxWalkMeters)
        assertEquals(1, req.maxTransfers)
        assertTrue(req.wheelchairRequired)
        assertTrue(req.studentConcession)
        assertEquals(RouteObjective.CHEAPEST, req.objective)
        assertEquals(setOf(TransitMode.BUS, TransitMode.WALK), req.allowedModes)
    }

    @Test
    fun stripsMarkdownCodeFencesBeforeValidating() {
        val raw = """
            ```json
            {
              "originPlaceId": "place_central_bus_stand",
              "destinationPlaceId": "place_prozone_mall",
              "objective": "LEAST_WALKING",
              "needsClarification": false
            }
            ```
        """.trimIndent()

        val result = GeminiSchemaValidator.validateAndBuildRequest(
            rawJson = raw,
            rawQuery = "CBS to Prozone least walking",
            baseRequest = baseRequest,
            places = samplePlaces,
            modelUsed = "gemini-3.1-flash-lite"
        )

        assertTrue(result.usedAi)
        assertEquals("place_central_bus_stand", result.request?.originPlaceId)
        assertEquals("place_prozone_mall", result.request?.destinationPlaceId)
        assertEquals(RouteObjective.LEAST_WALKING, result.request?.objective)
    }

    @Test
    fun rejectsUnknownPlaceId() {
        val raw = """
            {
              "originPlaceId": "place_hallucinated_airport",
              "destinationPlaceId": "place_prozone_mall",
              "needsClarification": false
            }
        """.trimIndent()

        val result = GeminiSchemaValidator.validateAndBuildRequest(
            rawJson = raw,
            rawQuery = "Hallucinated to Prozone",
            baseRequest = baseRequest,
            places = samplePlaces,
            modelUsed = "gemini-3.5-flash-lite"
        )

        assertFalse(result.usedAi)
        assertNull(result.request)
        assertEquals(GeminiSchemaValidator.FALLBACK_MESSAGE_EN, result.fallbackMessageEn)
        assertEquals(GeminiSchemaValidator.FALLBACK_MESSAGE_MR, result.fallbackMessageMr)
    }

    @Test
    fun rejectsOutOfRangeNumericConstraints() {
        val invalidPayloads = listOf(
            """{"timeMinutesOfDay": 1500, "needsClarification": false}""",
            """{"timeMinutesOfDay": -1, "needsClarification": false}""",
            """{"maxFareInr": 0, "needsClarification": false}""",
            """{"maxFareInr": 99999, "needsClarification": false}""",
            """{"maxWalkMeters": 50, "needsClarification": false}""",
            """{"maxWalkMeters": 12000, "needsClarification": false}""",
            """{"maxTransfers": -1, "needsClarification": false}""",
            """{"maxTransfers": 6, "needsClarification": false}"""
        )

        for (payload in invalidPayloads) {
            val result = GeminiSchemaValidator.validateAndBuildRequest(
                rawJson = payload,
                rawQuery = "test",
                baseRequest = baseRequest,
                places = samplePlaces,
                modelUsed = "gemini-3.5-flash-lite"
            )
            assertFalse("Expected rejection for $payload", result.usedAi)
            assertNull(result.request)
        }
    }

    @Test
    fun rejectsInvalidEnumsAndEmptyAllowedModes() {
        val invalidPayloads = listOf(
            """{"timeMode": "NOW", "needsClarification": false}""",
            """{"objective": "SCENIC", "needsClarification": false}""",
            """{"allowedModes": [], "needsClarification": false}""",
            """{"allowedModes": ["HELICOPTER"], "needsClarification": false}"""
        )

        for (payload in invalidPayloads) {
            val result = GeminiSchemaValidator.validateAndBuildRequest(
                rawJson = payload,
                rawQuery = "test",
                baseRequest = baseRequest,
                places = samplePlaces,
                modelUsed = "gemini-3.5-flash-lite"
            )
            assertFalse("Expected rejection for $payload", result.usedAi)
            assertNull(result.request)
        }
    }

    @Test
    fun returnsClarificationForAmbiguousCandidates() {
        val raw = """
            {
              "destinationPlaceId": "place_prozone_mall",
              "originCandidateIds": ["place_cidco_bus_stand", "place_central_bus_stand"],
              "needsClarification": true,
              "clarificationPromptEn": "Which bus stand are you starting from?",
              "clarificationPromptMr": "तुम्ही कोणत्या बस स्थानकावरून निघणार आहात?"
            }
        """.trimIndent()

        val result = GeminiSchemaValidator.validateAndBuildRequest(
            rawJson = raw,
            rawQuery = "bus stand to prozone",
            baseRequest = baseRequest,
            places = samplePlaces,
            modelUsed = "gemini-3.5-flash-lite"
        )

        assertTrue(result.usedAi)
        assertNull(result.request)
        assertEquals(2, result.originCandidates.size)
        assertEquals("Which bus stand are you starting from?", result.clarificationPromptEn)
        assertEquals("तुम्ही कोणत्या बस स्थानकावरून निघणार आहात?", result.clarificationPromptMr)
    }

    @Test
    fun rejectsMalformedJsonGracefully() {
        val result = GeminiSchemaValidator.validateAndBuildRequest(
            rawJson = "{not valid json",
            rawQuery = "railway station to prozone",
            baseRequest = baseRequest,
            places = samplePlaces,
            modelUsed = "gemini-3.5-flash-lite"
        )

        assertFalse(result.usedAi)
        assertNull(result.request)
        assertEquals(GeminiSchemaValidator.FALLBACK_MESSAGE_EN, result.fallbackMessageEn)
    }

    @Test
    fun validatesExplanationStrictlyAgainstCandidateJourneyIds() {
        val candidates = listOf(sampleJourney("j-1"), sampleJourney("j-2"))

        val validJson = """
            {
              "recommendedJourneyId": "j-2",
              "headlineEn": "Direct bus saves 10 minutes",
              "headlineMr": "थेट बसने १० मिनिटे वाचतात",
              "tradeoffNoteEn": "Costs Rs 15 with minimal walking.",
              "tradeoffNoteMr": "फक्त १५ रुपये भाडे आणि कमी चालणे."
            }
        """.trimIndent()
        val valid = GeminiSchemaValidator.validateExplanation(validJson, candidates, "gemini-3.5-flash-lite")
        assertNotNull(valid)
        assertEquals("j-2", valid!!.recommendedJourneyId)
        assertEquals("gemini-3.5-flash-lite", valid.modelUsed)

        val hallucinatedIdJson = """
            {
              "recommendedJourneyId": "j-999",
              "headlineEn": "Direct bus",
              "headlineMr": "थेट बस",
              "tradeoffNoteEn": "Fast",
              "tradeoffNoteMr": "वेगवान"
            }
        """.trimIndent()
        assertNull(GeminiSchemaValidator.validateExplanation(hallucinatedIdJson, candidates, "gemini-3.5-flash-lite"))

        val blankFieldJson = """
            {
              "recommendedJourneyId": "j-1",
              "headlineEn": "   ",
              "headlineMr": "थेट बस",
              "tradeoffNoteEn": "Fast",
              "tradeoffNoteMr": "वेगवान"
            }
        """.trimIndent()
        assertNull(GeminiSchemaValidator.validateExplanation(blankFieldJson, candidates, "gemini-3.5-flash-lite"))
    }

    @Test
    fun validateExplanationStripsLeakedInternalJourneyIdsFromProse() {
        val candidates = listOf(sampleJourney("j_540_abc123"), sampleJourney("j_540_def456"))

        val leakedJson = """
            {
              "recommendedJourneyId": "j_540_abc123",
              "headlineEn": "Fastest bus option (j_540_abc123) saves 10 min.",
              "headlineMr": "वेगवान बस पर्याय (j_540_abc123) १० मिनिटे वाचवतो.",
              "tradeoffNoteEn": "Take the direct bus j_540_abc123 , cheaper than the alternate (j_540_def456).",
              "tradeoffNoteMr": "थेट बस j_540_abc123 , पर्यायापेक्षा स्वस्त (j_540_def456)."
            }
        """.trimIndent()

        val result = GeminiSchemaValidator.validateExplanation(leakedJson, candidates, "gemini-3.5-flash-lite")
        assertNotNull(result)
        assertEquals("j_540_abc123", result!!.recommendedJourneyId)
        assertEquals("Fastest bus option saves 10 min.", result.headlineEn)
        assertEquals("वेगवान बस पर्याय १० मिनिटे वाचवतो.", result.headlineMr)
        assertEquals("Take the direct bus, cheaper than the alternate.", result.tradeoffNoteEn)
        assertEquals("थेट बस, पर्यायापेक्षा स्वस्त.", result.tradeoffNoteMr)
    }

    @Test
    fun serviceFallsBackCleanlyWhenApiKeyIsBlank() = runBlocking {
        val service = GeminiTransitService { "" }
        val parseResult = service.parseQuery("Railway Station to Prozone", baseRequest, samplePlaces)
        assertFalse(parseResult.usedAi)
        assertNull(parseResult.request)
        assertEquals(GeminiTransitService.FALLBACK_MESSAGE_EN, parseResult.fallbackMessageEn)
        assertEquals(GeminiTransitService.FALLBACK_MESSAGE_MR, parseResult.fallbackMessageMr)

        val explanation = service.explainJourneys(baseRequest, listOf(sampleJourney("j-1")))
        assertNull(explanation)
    }
}
