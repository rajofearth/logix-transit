package com.logix.transit.ai

import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.Json
import kotlinx.coroutines.ensureActive
import com.logix.transit.speech.VoiceLanguage
import com.google.genai.types.Part
import com.google.genai.types.Content
import com.google.genai.Client
import com.google.genai.errors.ApiException
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.HttpOptions
import com.google.genai.types.HttpRetryOptions
import com.google.genai.types.Schema
import com.google.genai.types.Type
import com.logix.transit.domain.AiExplanation
import com.logix.transit.domain.AiParseResult
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.Place
import com.logix.transit.domain.formatMinutesOfDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class VoiceTranscript(val text: String, val language: VoiceLanguage?)

class GeminiTransitService(private val apiKeyProvider: () -> String) {
    // The SDK call blocks, so a coroutine timeout alone cannot bound network waits.
    private fun createClient(apiKey: String, timeoutMs: Int = 5_000): Client = Client.builder()
        .apiKey(apiKey)
        .httpOptions(
            HttpOptions.builder()
                .timeout(timeoutMs)
                .retryOptions(HttpRetryOptions.builder().attempts(1).build())
                .build()
        )
        .build()

    /** Speech in any mix of Hindi, Marathi and English. Null means the service could not be used. */
    suspend fun transcribe(wav: ByteArray, places: List<Place>): VoiceTranscript? = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) return@withContext null
        val names = places.joinToString(", ") { "${it.nameEn} (${it.nameMr})" }
        val prompt = """
            Transcribe this trip request spoken in Chhatrapati Sambhajinagar, India. The speaker may use Hindi, Marathi, English or a mix.
            Detect the language yourself. Write Hindi and Marathi in Devanagari and English in Latin script. Do not translate, answer or add words.
            Local places that may be mentioned: $names.
            Use a listed place only if it was actually spoken. If there is no clear speech, return an empty transcript.
        """.trimIndent()
        val content = Content.fromParts(Part.fromText(prompt), Part.fromBytes(wav, "audio/wav"))
        val config = GenerateContentConfig.builder()
            .responseMimeType("application/json")
            .responseSchema(
                Schema.builder().type(Type.Known.OBJECT).properties(
                    mapOf(
                        "transcript" to Schema.builder().type(Type.Known.STRING).build(),
                        "language" to Schema.builder().type(Type.Known.STRING).description("Main language: hi, mr or en.").build()
                    )
                ).required(listOf("transcript", "language")).build()
            )
            .temperature(0f)
            .build()
        val client = try { createClient(apiKey, 12_000) } catch (_: Exception) { return@withContext null }
        try {
            for (model in MODEL_FALLBACK_CHAIN) {
                try {
                    val raw = client.models.generateContent(model, content, config).text() ?: continue
                    val json = Json.parseToJsonElement(raw).jsonObject
                    val text = json["transcript"]?.jsonPrimitive?.contentOrNull ?: continue
                    ensureActive()
                    return@withContext VoiceTranscript(
                        text.trim().take(300),
                        VoiceLanguage.fromCode(json["language"]?.jsonPrimitive?.contentOrNull)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isAuthError(e)) break
                    // Try next model in fallback chain
                }
            }
            null
        } finally {
            runCatching { client.close() }
        }
    }

    suspend fun parseQuery(
        query: String,
        baseRequest: JourneyRequest,
        places: List<Place>
    ): AiParseResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val apiKey = apiKeyProvider().trim()
        if (cleanQuery.isEmpty() || apiKey.isEmpty() || places.isEmpty()) {
            return@withContext fallbackParse(cleanQuery)
        }

        val prompt = buildParsePrompt(cleanQuery, baseRequest, places)
        val config = GenerateContentConfig.builder()
            .responseMimeType("application/json")
            .responseSchema(buildParseSchema())
            .temperature(0.1f)
            .build()

        var client: Client? = null
        try {
            client = createClient(apiKey)
            for (model in MODEL_FALLBACK_CHAIN) {
                try {
                    val response = withTimeout(10_000L) {
                        client.models.generateContent(model, prompt, config)
                    }
                    val text = response.text()
                    if (!text.isNullOrBlank()) {
                        val validated = GeminiSchemaValidator.validateAndBuildRequest(
                            rawJson = text,
                            rawQuery = cleanQuery,
                            baseRequest = baseRequest,
                            places = places,
                            modelUsed = model
                        )
                        if (validated.usedAi) {
                            return@withContext validated
                        }
                    }
                } catch (_: TimeoutCancellationException) {
                    // Try next model in fallback chain
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ApiException) {
                    if (isAuthError(e)) break
                    // Try next model in fallback chain
                } catch (e: Exception) {
                    if (isAuthError(e)) break
                    // Try next model in fallback chain
                }
            }
            fallbackParse(cleanQuery)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fallbackParse(cleanQuery)
        } finally {
            try {
                client?.close()
            } catch (_: Throwable) {
                // Ignore close failures
            }
        }
    }

    suspend fun explainJourneys(
        request: JourneyRequest,
        journeys: List<Journey>
    ): AiExplanation? = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() || journeys.isEmpty()) {
            return@withContext null
        }

        val prompt = buildExplainPrompt(request, journeys)
        val config = GenerateContentConfig.builder()
            .responseMimeType("application/json")
            .responseSchema(buildExplainSchema())
            .temperature(0.1f)
            .build()

        var client: Client? = null
        try {
            client = createClient(apiKey)
            for (model in MODEL_FALLBACK_CHAIN) {
                try {
                    val response = withTimeout(10_000L) {
                        client.models.generateContent(model, prompt, config)
                    }
                    val text = response.text()
                    if (!text.isNullOrBlank()) {
                        val validated = GeminiSchemaValidator.validateExplanation(
                            rawJson = text,
                            candidateJourneys = journeys,
                            modelUsed = model
                        )
                        if (validated != null) {
                            return@withContext validated
                        }
                    }
                } catch (_: TimeoutCancellationException) {
                    // Try next model in fallback chain
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ApiException) {
                    if (isAuthError(e)) break
                    // Try next model in fallback chain
                } catch (e: Exception) {
                    if (isAuthError(e)) break
                    // Try next model in fallback chain
                }
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            try {
                client?.close()
            } catch (_: Throwable) {
                // Ignore close failures
            }
        }
    }

    private fun buildParseSchema(): Schema =
        Schema.builder()
            .type(Type.Known.OBJECT)
            .properties(
                mapOf(
                    "originPlaceId" to Schema.builder()
                        .type(Type.Known.STRING)
                        .nullable(true)
                        .description("Exact catalog place id of the origin named in the query. Null only if the query names no origin or it is ambiguous.")
                        .build(),
                    "destinationPlaceId" to Schema.builder()
                        .type(Type.Known.STRING)
                        .nullable(true)
                        .description("Exact catalog place id of the destination named in the query. Null only if the query names no destination or it is ambiguous.")
                        .build(),
                    "originCandidateIds" to Schema.builder()
                        .type(Type.Known.ARRAY)
                        .items(Schema.builder().type(Type.Known.STRING).build())
                        .description("Candidate place IDs from catalog when origin is ambiguous.")
                        .build(),
                    "destinationCandidateIds" to Schema.builder()
                        .type(Type.Known.ARRAY)
                        .items(Schema.builder().type(Type.Known.STRING).build())
                        .description("Candidate place IDs from catalog when destination is ambiguous.")
                        .build(),
                    "timeMode" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("One of: DEPART_AT, ARRIVE_BY.")
                        .build(),
                    "timeMinutesOfDay" to Schema.builder()
                        .type(Type.Known.INTEGER)
                        .description("Minutes since midnight, integer 0..1439.")
                        .build(),
                    "maxFareInr" to Schema.builder()
                        .type(Type.Known.INTEGER)
                        .description("Maximum budget in INR, integer 5..5000.")
                        .build(),
                    "maxWalkMeters" to Schema.builder()
                        .type(Type.Known.INTEGER)
                        .description("Maximum total walking distance in meters, integer 100..5000.")
                        .build(),
                    "maxTransfers" to Schema.builder()
                        .type(Type.Known.INTEGER)
                        .description("Maximum transfers, integer 0..3.")
                        .build(),
                    "wheelchairRequired" to Schema.builder()
                        .type(Type.Known.BOOLEAN)
                        .description("True only if user explicitly requests step-free/wheelchair access.")
                        .build(),
                    "studentConcession" to Schema.builder()
                        .type(Type.Known.BOOLEAN)
                        .description("True if user mentions student pass/concession.")
                        .build(),
                    "objective" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("One of: FASTEST, CHEAPEST, LEAST_WALKING.")
                        .build(),
                    "allowedModes" to Schema.builder()
                        .type(Type.Known.ARRAY)
                        .items(Schema.builder().type(Type.Known.STRING).build())
                        .description("Non-empty subset of: BUS, WALK, AUTO_RICKSHAW.")
                        .build(),
                    "language" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("MR for a Marathi query, otherwise EN.")
                        .build(),
                    "needsClarification" to Schema.builder()
                        .type(Type.Known.BOOLEAN)
                        .description("True if user query is ambiguous and needs place selection.")
                        .build(),
                    "clarificationPromptEn" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Short English clarification question if needsClarification is true.")
                        .build(),
                    "clarificationPromptMr" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Short Marathi clarification question if needsClarification is true.")
                        .build()
                )
            )
            .required(listOf("originPlaceId", "destinationPlaceId", "needsClarification"))
            .build()

    private fun buildExplainSchema(): Schema =
        Schema.builder()
            .type(Type.Known.OBJECT)
            .properties(
                mapOf(
                    "recommendedJourneyId" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Exact id of one of the provided candidate journeys.")
                        .build(),
                    "headlineEn" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Concise English recommendation headline (<= 70 chars) in natural commuter prose, without internal journey IDs.")
                        .build(),
                    "headlineMr" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Concise Marathi recommendation headline (<= 70 chars) in natural commuter prose, without internal journey IDs.")
                        .build(),
                    "tradeoffNoteEn" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Concise English tradeoff summary (<= 140 chars) comparing calculated prototype options in natural commuter prose, without internal journey IDs.")
                        .build(),
                    "tradeoffNoteMr" to Schema.builder()
                        .type(Type.Known.STRING)
                        .description("Concise Marathi tradeoff summary (<= 140 chars) comparing calculated prototype options in natural commuter prose, without internal journey IDs.")
                        .build()
                )
            )
            .required(
                listOf(
                    "recommendedJourneyId",
                    "headlineEn",
                    "headlineMr",
                    "tradeoffNoteEn",
                    "tradeoffNoteMr"
                )
            )
            .build()

    private fun buildParsePrompt(
        query: String,
        baseRequest: JourneyRequest,
        places: List<Place>
    ): String {
        val catalog = places.joinToString("\n") { place ->
            val aliasStr = if (place.aliases.isEmpty()) "" else " | aliases: ${place.aliases.joinToString(", ")}"
            "- ${place.id} | ${place.nameEn} | ${place.nameMr}$aliasStr"
        }
        return """
            You are a strict transit query parser for Chhatrapati Sambhajinagar (Aurangabad) city transit.
            Parse the user's English, Hindi, Marathi or mixed (Hinglish) query, in Devanagari or Latin script, into structured JSON matching the response schema.
            Rules:
            1. ONLY use exact place IDs from the catalog below. Never invent IDs.
            2. If a place mention matches multiple catalog places ambiguously, omit originPlaceId/destinationPlaceId for that side, put matching catalog IDs in originCandidateIds/destinationCandidateIds, and set needsClarification=true.
            3. Always set originPlaceId and destinationPlaceId when the query names them; use null otherwise. Omit other optional fields that the user did not mention so current defaults remain unchanged.
            4. Valid ranges: timeMinutesOfDay 0..1439, maxFareInr 5..5000, maxWalkMeters 100..5000, maxTransfers 0..3.
            5. Valid enums: timeMode in [DEPART_AT, ARRIVE_BY]; objective in [FASTEST, CHEAPEST, LEAST_WALKING]; allowedModes subset of [BUS, WALK, AUTO_RICKSHAW]; language in [EN, MR].
            6. Treat "my location" as the current origin. For "comfortable", prefer LEAST_WALKING. For a flight or aeroplane, use the local airport as destination.
            7. Queries often come from speech recognition. Match place names by sound across scripts and spellings (रेलवे/रेल्वे, प्रोजोन/प्रोझोन).
            8. Hindi: "X से" is the origin, "Y को/तक/जाना है" the destination. Marathi: "X पासून/हून/वरून" is the origin, "Y ला/पर्यंत/जायचे आहे" the destination. The destination may come first. "बस से" and "ऑटो से" name a mode, not an origin.

            Current form context:
            - originPlaceId: ${baseRequest.originPlaceId ?: "none"} (${baseRequest.originLabel})
            - destinationPlaceId: ${baseRequest.destinationPlaceId ?: "none"} (${baseRequest.destinationLabel})
            - timeMode: ${baseRequest.timeMode.name}, timeMinutesOfDay: ${baseRequest.timeMinutesOfDay} (${formatMinutesOfDay(baseRequest.timeMinutesOfDay)})
            - language: ${baseRequest.language.name}

            Bundled place catalog:
            $catalog

            User query:
            $query
        """.trimIndent()
    }

    private fun buildExplainPrompt(request: JourneyRequest, journeys: List<Journey>): String {
        val journeyLines = journeys.joinToString("\n") { j ->
            val legSummary = j.legs.joinToString(" -> ") { leg ->
                when (leg) {
                    is JourneyLeg.WalkLeg -> "WALK ${leg.distanceMeters}m (${leg.durationMinutes}m)"
                    is JourneyLeg.BusLeg -> "BUS DEMO CORRIDOR ${leg.routeNumber} ${leg.boardStopNameEn} to ${leg.alightStopNameEn} (wait=${leg.waitMinMinutes}-${leg.waitMaxMinutes}m, ${leg.etaCertainty.name}, ride=${leg.inVehicleMinutes}m, Rs ${leg.fareInr})"
                    is JourneyLeg.AutoLeg -> "AUTO ${leg.distanceMeters}m (${leg.durationMinutes}m, Rs ${leg.estimatedFareMinInr}-${leg.estimatedFareMaxInr})"
                }
            }
            val fareText = if (j.fareMinInr == j.fareMaxInr) "Rs ${j.fareMinInr}" else "Rs ${j.fareMinInr}-${j.fareMaxInr}"
            val advisoriesText = if (j.crowdAdvisories.isEmpty()) {
                "none"
            } else {
                j.crowdAdvisories.joinToString("; ") { adv ->
                    val e = adv.hotspot.evidence
                    "${e.title} (kind=${e.kind.name}, severity=${e.severity.name}, sourceName=${e.sourceName})"
                }
            }
            "- id=${j.id} | badge=${j.badgeLabelEn} | depart=${formatMinutesOfDay(j.departMinutes)} | arrive=${formatMinutesOfDay(j.arriveMinutes)} | total=${j.totalDurationMinutes}m | wait=${j.totalWaitMinutes}m | walk=${j.totalWalkMeters}m | transfers=${j.transfers} | fare=$fareText | etaCertainty=${j.etaCertainty.name} | fareCertainty=${j.fareCertainty.name} | access=${j.accessibilityStatus.name} | planningNotices(source-backed, NOT live traffic/crowd measurements)=[$advisoriesText] | legs=[$legSummary]"
        }
        return """
            You are a transit assistant summarizing ONLY locally calculated prototype itinerary estimates. Current bus route numbers, stops, schedules, and actual availability are unverified.
            Rules:
            1. Choose recommendedJourneyId STRICTLY from the candidate IDs listed below.
            2. Do NOT invent any bus routes, fares, times, or accessibility claims beyond the provided facts.
            3. Label bus routes and times as demo estimates, advise verifying current service with the operator or Chalo, frame any planningNotices strictly as source-backed planning notices (NOT live traffic or live crowd measurements), and never claim live traffic, live crowding, or confirmed availability.
            4. Provide concise, helpful bilingual output (English and Marathi).
            5. Never include raw internal journey IDs (such as j_540_a1b2c3) inside headlineEn, headlineMr, tradeoffNoteEn, or tradeoffNoteMr; keep exact journey IDs ONLY in recommendedJourneyId.

            User preferences:
            - objective: ${request.objective.name}
            - travelDate=${request.travelDate}, partySize=${request.partySize}, preferLessCrowding=${request.preferLessCrowding}
            - maxFareInr: ${request.maxFareInr ?: "none"}, maxWalkMeters: ${request.maxWalkMeters ?: "none"}
            - wheelchairRequired: ${request.wheelchairRequired}, studentConcession: ${request.studentConcession}

            Calculated prototype candidate journeys:
            $journeyLines
        """.trimIndent()
    }

    private fun isAuthError(e: Throwable): Boolean {
        if (e is ApiException && (e.code() == 401 || e.code() == 403)) {
            return true
        }
        val message = e.message.orEmpty()
        return message.contains("401") ||
            message.contains("403") ||
            message.contains("API_KEY_INVALID", ignoreCase = true)
    }

    private fun fallbackParse(query: String): AiParseResult =
        AiParseResult(
            request = null,
            rawTranscript = query,
            usedAi = false,
            fallbackMessageEn = FALLBACK_MESSAGE_EN,
            fallbackMessageMr = FALLBACK_MESSAGE_MR
        )

    companion object {
        val MODEL_FALLBACK_CHAIN: List<String> = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite"
        )
        const val FALLBACK_MESSAGE_EN = GeminiSchemaValidator.FALLBACK_MESSAGE_EN
        const val FALLBACK_MESSAGE_MR = GeminiSchemaValidator.FALLBACK_MESSAGE_MR
    }
}
