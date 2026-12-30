package com.logix.transit.ai

import com.logix.transit.domain.AiExplanation
import com.logix.transit.domain.AiParseResult
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

object GeminiSchemaValidator {
    const val FALLBACK_MESSAGE_EN = "AI unavailable. Plan using the form."
    const val FALLBACK_MESSAGE_MR = "AI उपलब्ध नाही. कृपया फॉर्म वापरून प्रवास नियोजन करा."

    private const val MIN_TIME_MINUTES = 0
    private const val MAX_TIME_MINUTES = 1439
    private const val MIN_FARE_INR = 5
    private const val MAX_FARE_INR = 5000
    private const val MIN_WALK_METERS = 100
    private const val MAX_WALK_METERS = 5000
    private const val MIN_TRANSFERS = 0
    private const val MAX_TRANSFERS = 3
    private const val MAX_EXPLANATION_LEN = 260

    private val PAREN_JOURNEY_ID_REGEX = Regex("""\(\s*(?:id\s*=\s*)?j_[A-Za-z0-9_]+\s*\)""")
    private val BARE_JOURNEY_ID_REGEX = Regex("""\b(?:id\s*=\s*)?j_[A-Za-z0-9_]+\b""")
    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")
    private val SPACE_BEFORE_PUNCT_REGEX = Regex("""\s+([,.;:!?।])""")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun validateAndBuildRequest(
        rawJson: String,
        rawQuery: String,
        baseRequest: JourneyRequest,
        places: List<Place>,
        modelUsed: String
    ): AiParseResult {
        val obj = parseJsonObject(rawJson) ?: return fallbackResult(rawQuery, modelUsed)
        val placesById = places.associateBy { it.id }

        val originPlaceId = readOptionalString(obj, "originPlaceId") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val destinationPlaceId = readOptionalString(obj, "destinationPlaceId") {
            return fallbackResult(rawQuery, modelUsed)
        }

        if (originPlaceId != null && originPlaceId !in placesById) {
            return fallbackResult(rawQuery, modelUsed)
        }
        if (destinationPlaceId != null && destinationPlaceId !in placesById) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val originCandidateIds = readOptionalStringList(obj, "originCandidateIds") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val destinationCandidateIds = readOptionalStringList(obj, "destinationCandidateIds") {
            return fallbackResult(rawQuery, modelUsed)
        }

        if (originCandidateIds.any { it !in placesById } || destinationCandidateIds.any { it !in placesById }) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val originCandidates = originCandidateIds.distinct().mapNotNull { placesById[it] }
        val destinationCandidates = destinationCandidateIds.distinct().mapNotNull { placesById[it] }

        val timeModeRaw = readOptionalString(obj, "timeMode") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val parsedTimeMode = when (timeModeRaw?.uppercase()) {
            null -> null
            "DEPART_AT" -> TimeMode.DEPART_AT
            "ARRIVE_BY" -> TimeMode.ARRIVE_BY
            else -> return fallbackResult(rawQuery, modelUsed)
        }

        val parsedTimeMinutes = readOptionalInt(obj, "timeMinutesOfDay") {
            return fallbackResult(rawQuery, modelUsed)
        }
        if (parsedTimeMinutes != null && parsedTimeMinutes !in MIN_TIME_MINUTES..MAX_TIME_MINUTES) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val hasMaxFare = hasNonNullField(obj, "maxFareInr")
        val parsedMaxFare = readOptionalInt(obj, "maxFareInr") {
            return fallbackResult(rawQuery, modelUsed)
        }
        if (parsedMaxFare != null && parsedMaxFare !in MIN_FARE_INR..MAX_FARE_INR) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val hasMaxWalk = hasNonNullField(obj, "maxWalkMeters")
        val parsedMaxWalk = readOptionalInt(obj, "maxWalkMeters") {
            return fallbackResult(rawQuery, modelUsed)
        }
        if (parsedMaxWalk != null && parsedMaxWalk !in MIN_WALK_METERS..MAX_WALK_METERS) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val hasMaxTransfers = hasNonNullField(obj, "maxTransfers")
        val parsedMaxTransfers = readOptionalInt(obj, "maxTransfers") {
            return fallbackResult(rawQuery, modelUsed)
        }
        if (parsedMaxTransfers != null && parsedMaxTransfers !in MIN_TRANSFERS..MAX_TRANSFERS) {
            return fallbackResult(rawQuery, modelUsed)
        }

        val parsedWheelchair = readOptionalBoolean(obj, "wheelchairRequired") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val parsedStudent = readOptionalBoolean(obj, "studentConcession") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val needsClarification = readOptionalBoolean(obj, "needsClarification") {
            return fallbackResult(rawQuery, modelUsed)
        } ?: false

        val objectiveRaw = readOptionalString(obj, "objective") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val parsedObjective = when (objectiveRaw?.uppercase()) {
            null -> null
            "FASTEST" -> RouteObjective.FASTEST
            "CHEAPEST" -> RouteObjective.CHEAPEST
            "LEAST_WALKING" -> RouteObjective.LEAST_WALKING
            else -> return fallbackResult(rawQuery, modelUsed)
        }

        val languageRaw = readOptionalString(obj, "language") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val parsedLanguage = when (languageRaw?.uppercase()) {
            null -> null
            "EN" -> AppLanguage.EN
            "MR" -> AppLanguage.MR
            "HI" -> null // understood, but the app has no Hindi screens
            else -> return fallbackResult(rawQuery, modelUsed)
        }

        val allowedModesElement = obj["allowedModes"]
        val parsedModes: Set<TransitMode>? = if (allowedModesElement == null || allowedModesElement is JsonNull) {
            null
        } else {
            val arr = allowedModesElement as? JsonArray ?: return fallbackResult(rawQuery, modelUsed)
            if (arr.isEmpty()) return fallbackResult(rawQuery, modelUsed)
            val set = linkedSetOf<TransitMode>()
            for (item in arr) {
                val prim = item as? JsonPrimitive ?: return fallbackResult(rawQuery, modelUsed)
                if (!prim.isString) return fallbackResult(rawQuery, modelUsed)
                val mode = when (prim.content.trim().uppercase()) {
                    "BUS" -> TransitMode.BUS
                    "WALK" -> TransitMode.WALK
                    "AUTO_RICKSHAW", "AUTO" -> TransitMode.AUTO_RICKSHAW
                    else -> return fallbackResult(rawQuery, modelUsed)
                }
                set.add(mode)
            }
            set
        }

        val clarificationEn = readOptionalString(obj, "clarificationPromptEn") {
            return fallbackResult(rawQuery, modelUsed)
        }
        val clarificationMr = readOptionalString(obj, "clarificationPromptMr") {
            return fallbackResult(rawQuery, modelUsed)
        }

        val originAmbiguous = originCandidates.size > 1 || (originPlaceId == null && originCandidates.isNotEmpty())
        val destAmbiguous = destinationCandidates.size > 1 || (destinationPlaceId == null && destinationCandidates.isNotEmpty())

        if (needsClarification || originAmbiguous || destAmbiguous) {
            return AiParseResult(
                request = null,
                rawTranscript = rawQuery,
                originCandidates = originCandidates,
                destinationCandidates = destinationCandidates,
                clarificationPromptEn = clarificationEn ?: defaultClarificationEn(originAmbiguous, destAmbiguous),
                clarificationPromptMr = clarificationMr ?: defaultClarificationMr(originAmbiguous, destAmbiguous),
                usedAi = true,
                modelUsed = modelUsed
            )
        }

        val resolvedOrigin = originPlaceId?.let { placesById[it] }
            ?: baseRequest.originPlaceId?.let { placesById[it] }
        val resolvedDestination = destinationPlaceId?.let { placesById[it] }
            ?: baseRequest.destinationPlaceId?.let { placesById[it] }

        if (resolvedOrigin == null || resolvedDestination == null) {
            return AiParseResult(
                request = null,
                rawTranscript = rawQuery,
                clarificationPromptEn = clarificationEn ?: "Please select both origin and destination places.",
                clarificationPromptMr = clarificationMr ?: "कृपया सुरुवात आणि अंतिम ठिकाण दोन्ही निवडा.",
                usedAi = true,
                modelUsed = modelUsed
            )
        }

        val mergedRequest = baseRequest.copy(
            originPlaceId = resolvedOrigin.id,
            destinationPlaceId = resolvedDestination.id,
            originLabel = resolvedOrigin.nameEn,
            destinationLabel = resolvedDestination.nameEn,
            timeMode = parsedTimeMode ?: baseRequest.timeMode,
            timeMinutesOfDay = parsedTimeMinutes ?: baseRequest.timeMinutesOfDay,
            language = parsedLanguage ?: baseRequest.language,
            maxFareInr = if (hasMaxFare) parsedMaxFare else baseRequest.maxFareInr,
            maxWalkMeters = if (hasMaxWalk) parsedMaxWalk else baseRequest.maxWalkMeters,
            maxTransfers = if (hasMaxTransfers) parsedMaxTransfers else baseRequest.maxTransfers,
            wheelchairRequired = parsedWheelchair ?: baseRequest.wheelchairRequired,
            objective = parsedObjective ?: baseRequest.objective,
            allowedModes = parsedModes ?: baseRequest.allowedModes,
            studentConcession = parsedStudent ?: baseRequest.studentConcession
        )

        return AiParseResult(
            request = mergedRequest,
            rawTranscript = rawQuery,
            usedAi = true,
            modelUsed = modelUsed
        )
    }

    fun validateExplanation(
        rawJson: String,
        candidateJourneys: List<Journey>,
        modelUsed: String
    ): AiExplanation? {
        if (candidateJourneys.isEmpty()) return null
        val obj = parseJsonObject(rawJson) ?: return null

        val validIds = candidateJourneys.map { it.id }.toSet()
        val recommendedId = readRequiredText(obj, "recommendedJourneyId", 120) ?: return null
        if (recommendedId !in validIds) return null

        val headlineEn = readRequiredText(obj, "headlineEn", MAX_EXPLANATION_LEN)
            ?.let(::sanitizeExplanationText)
            ?.takeIf { it.isNotEmpty() } ?: return null
        val headlineMr = readRequiredText(obj, "headlineMr", MAX_EXPLANATION_LEN)
            ?.let(::sanitizeExplanationText)
            ?.takeIf { it.isNotEmpty() } ?: return null
        val tradeoffNoteEn = readRequiredText(obj, "tradeoffNoteEn", MAX_EXPLANATION_LEN)
            ?.let(::sanitizeExplanationText)
            ?.takeIf { it.isNotEmpty() } ?: return null
        val tradeoffNoteMr = readRequiredText(obj, "tradeoffNoteMr", MAX_EXPLANATION_LEN)
            ?.let(::sanitizeExplanationText)
            ?.takeIf { it.isNotEmpty() } ?: return null

        return AiExplanation(
            recommendedJourneyId = recommendedId,
            headlineEn = headlineEn,
            headlineMr = headlineMr,
            tradeoffNoteEn = tradeoffNoteEn,
            tradeoffNoteMr = tradeoffNoteMr,
            modelUsed = modelUsed
        )
    }

    internal fun sanitizeExplanationText(text: String): String =
        text
            .replace(PAREN_JOURNEY_ID_REGEX, "")
            .replace(BARE_JOURNEY_ID_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
            .trim()

    private fun parseJsonObject(raw: String): JsonObject? {
        val cleaned = stripCodeFences(raw)
        if (cleaned.isEmpty()) return null
        return try {
            json.parseToJsonElement(cleaned) as? JsonObject
        } catch (_: Throwable) {
            null
        }
    }

    private fun stripCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline == -1) return trimmed
        val withoutOpen = trimmed.substring(firstNewline + 1)
        val closeIdx = withoutOpen.lastIndexOf("```")
        return if (closeIdx >= 0) withoutOpen.substring(0, closeIdx).trim() else withoutOpen.trim()
    }

    private fun hasNonNullField(obj: JsonObject, key: String): Boolean {
        val el = obj[key] ?: return false
        return el !is JsonNull
    }

    private inline fun readOptionalString(
        obj: JsonObject,
        key: String,
        onInvalid: () -> Nothing
    ): String? {
        val el: JsonElement = obj[key] ?: return null
        if (el is JsonNull) return null
        val prim = el as? JsonPrimitive ?: onInvalid()
        if (!prim.isString) onInvalid()
        return prim.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }

    private inline fun readOptionalInt(
        obj: JsonObject,
        key: String,
        onInvalid: () -> Nothing
    ): Int? {
        val el: JsonElement = obj[key] ?: return null
        if (el is JsonNull) return null
        val prim = el as? JsonPrimitive ?: onInvalid()
        if (prim.isString) onInvalid()
        return prim.intOrNull ?: onInvalid()
    }

    private inline fun readOptionalBoolean(
        obj: JsonObject,
        key: String,
        onInvalid: () -> Nothing
    ): Boolean? {
        val el: JsonElement = obj[key] ?: return null
        if (el is JsonNull) return null
        val prim = el as? JsonPrimitive ?: onInvalid()
        if (prim.isString) onInvalid()
        return prim.booleanOrNull ?: onInvalid()
    }

    private inline fun readOptionalStringList(
        obj: JsonObject,
        key: String,
        onInvalid: () -> Nothing
    ): List<String> {
        val el: JsonElement = obj[key] ?: return emptyList()
        if (el is JsonNull) return emptyList()
        val arr = el as? JsonArray ?: onInvalid()
        val out = ArrayList<String>(arr.size)
        for (item in arr) {
            val prim = item as? JsonPrimitive ?: onInvalid()
            if (!prim.isString) onInvalid()
            val v = prim.content.trim()
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }

    private fun readRequiredText(obj: JsonObject, key: String, maxLen: Int): String? {
        val prim = obj[key] as? JsonPrimitive ?: return null
        if (!prim.isString) return null
        val text = prim.content.trim()
        if (text.isEmpty() || text.length > maxLen) return null
        return text
    }

    private fun defaultClarificationEn(originAmbiguous: Boolean, destAmbiguous: Boolean): String =
        when {
            originAmbiguous && destAmbiguous -> "Please clarify both your starting place and destination."
            originAmbiguous -> "Multiple starting places matched. Please pick one."
            destAmbiguous -> "Multiple destinations matched. Please pick one."
            else -> "Please clarify your trip details."
        }

    private fun defaultClarificationMr(originAmbiguous: Boolean, destAmbiguous: Boolean): String =
        when {
            originAmbiguous && destAmbiguous -> "कृपया सुरुवात आणि अंतिम ठिकाण दोन्ही स्पष्ट करा."
            originAmbiguous -> "सुरुवातीसाठी अनेक ठिकाणे सापडली. कृपया एक निवडा."
            destAmbiguous -> "अंतिम ठिकाणासाठी अनेक पर्याय सापडले. कृपया एक निवडा."
            else -> "कृपया प्रवासाचा तपशील स्पष्ट करा."
        }

    private fun fallbackResult(rawQuery: String, modelUsed: String): AiParseResult =
        AiParseResult(
            request = null,
            rawTranscript = rawQuery,
            usedAi = false,
            modelUsed = modelUsed,
            fallbackMessageEn = FALLBACK_MESSAGE_EN,
            fallbackMessageMr = FALLBACK_MESSAGE_MR
        )
}
