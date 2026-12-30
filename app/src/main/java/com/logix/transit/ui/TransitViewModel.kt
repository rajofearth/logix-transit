package com.logix.transit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.logix.transit.ai.ApiKeyStore
import com.logix.transit.ai.GeminiTransitService
import com.logix.transit.data.PlaceIndex
import com.logix.transit.data.TransitRepository
import com.logix.transit.data.UserProfile
import com.logix.transit.data.UserSessionStore
import com.logix.transit.domain.AiExplanation
import com.logix.transit.domain.AiParseResult
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CrowdContext
import com.logix.transit.domain.CrowdHotspot
import com.logix.transit.domain.JourneyPlanner
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.LatLon
import com.logix.transit.domain.LocalQueryParser
import com.logix.transit.domain.Place
import com.logix.transit.domain.PlanResult
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.TransitMode
import com.logix.transit.speech.SpeechController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PickTarget { NONE, ORIGIN, DESTINATION }
enum class AppPage { LOGIN, HOME, PROFILE }
enum class HomeFlowStep { SEARCH, OPTIONS, ACTIVE_TRIP }

data class TransitUiState(
    val loading: Boolean = true,
    val planning: Boolean = false,
    val dataset: TransitDataset? = null,
    val request: JourneyRequest = JourneyRequest(),
    val queryText: String = "",
    val originText: String = "",
    val destinationText: String = "",
    val originSuggestions: List<Place> = emptyList(),
    val destinationSuggestions: List<Place> = emptyList(),
    val originCandidates: List<Place> = emptyList(),
    val destinationCandidates: List<Place> = emptyList(),
    val clarificationEn: String? = null,
    val clarificationMr: String? = null,
    val planResult: PlanResult? = null,
    val crowdHotspots: List<CrowdHotspot> = emptyList(),
    val selectedJourneyId: String? = null,
    val detailJourneyId: String? = null,
    val explanation: AiExplanation? = null,
    val fallbackMessage: Boolean = false,
    val fallbackText: String? = null,
    val hasApiKey: Boolean = false,
    val is3dEnabled: Boolean = false,
    val recenterTick: Int = 0,
    val pickTarget: PickTarget = PickTarget.NONE,
    val page: AppPage = AppPage.LOGIN,
    val flowStep: HomeFlowStep = HomeFlowStep.SEARCH,
    val userProfile: UserProfile = UserProfile(),
    val showFlightCard: Boolean = false
)

class TransitViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(TransitUiState())
    val state: StateFlow<TransitUiState> = _state.asStateFlow()

    val speech = SpeechController(app)
    private val keyStore = ApiKeyStore(app)
    private val sessionStore = UserSessionStore(app)
    private val gemini = GeminiTransitService { keyStore.getApiKey() }

    private var index: PlaceIndex? = null
    private var planner: JourneyPlanner? = null
    private var parser: LocalQueryParser? = null
    private var planJob: Job? = null

    private data class LoadedTransit(
        val index: PlaceIndex,
        val planner: JourneyPlanner,
        val parser: LocalQueryParser,
        val origin: Place?,
        val destination: Place?
    )

    init {
        viewModelScope.launch {
            val (ds, hasKey, savedProfile) = withContext(Dispatchers.IO) {
                Triple(
                    TransitRepository.loadFromAssets(getApplication()),
                    keyStore.hasApiKey(),
                    sessionStore.load()
                )
            }
            _state.update {
                val activeProfile = if (it.userProfile.isLoggedIn) it.userProfile else savedProfile
                it.copy(
                    hasApiKey = hasKey,
                    userProfile = activeProfile,
                    page = if (activeProfile.isLoggedIn) AppPage.HOME else AppPage.LOGIN,
                    flowStep = if (it.userProfile.isLoggedIn) it.flowStep else HomeFlowStep.SEARCH
                )
            }
            val loaded = withContext(Dispatchers.Default) {
                val idx = PlaceIndex(ds.places, ds.stops)
                LoadedTransit(
                    index = idx,
                    planner = JourneyPlanner(ds),
                    parser = LocalQueryParser(ds.places),
                    origin = idx.findById(savedProfile.defaultOriginPlaceId)
                        ?: idx.resolveBest("Railway Station").firstOrNull(),
                    destination = idx.resolveBest("Prozone Mall").firstOrNull()
                )
            }
            index = loaded.index
            planner = loaded.planner
            parser = loaded.parser
            val o = loaded.origin
            val d = loaded.destination
            val req = _state.value.request.copy(
                originPlaceId = o?.id,
                destinationPlaceId = d?.id,
                originLabel = o?.nameEn ?: "",
                destinationLabel = d?.nameEn ?: "",
                timeMinutesOfDay = 540,
                objective = RouteObjective.CHEAPEST
            )
            _state.update {
                it.copy(
                    loading = false,
                    dataset = ds,
                    request = req,
                    originText = o?.displayName(req.language) ?: "",
                    destinationText = d?.displayName(req.language) ?: ""
                )
            }
            replan()
        }
    }

    private val lang get() = _state.value.request.language

    // ---------- Language / key ----------
    fun setLanguage(l: AppLanguage) {
        val ds = _state.value
        val idx = index
        _state.update {
            val o = idx?.findById(it.request.originPlaceId)
            val d = idx?.findById(it.request.destinationPlaceId)
            it.copy(
                request = it.request.copy(language = l),
                originText = o?.displayName(l) ?: it.originText,
                destinationText = d?.displayName(l) ?: it.destinationText
            )
        }
        if (ds.planResult != null) replan()
    }

    fun saveApiKey(key: String) {
        if (key.isBlank()) keyStore.clearApiKey() else keyStore.saveApiKey(key.trim())
        _state.update { it.copy(hasApiKey = keyStore.hasApiKey(), explanation = null) }
    }

    fun clearApiKey() {
        keyStore.clearApiKey()
        _state.update { it.copy(hasApiKey = false, explanation = null) }
    }

    // ---------- Form editing ----------
    fun onQueryChange(t: String) = _state.update { it.copy(queryText = t) }

    fun onOriginTextChange(t: String) {
        val s = index?.search(t) ?: emptyList()
        _state.update { it.copy(originText = t, originSuggestions = if (t.isBlank()) emptyList() else s) }
    }

    fun onDestinationTextChange(t: String) {
        val s = index?.search(t) ?: emptyList()
        _state.update { it.copy(destinationText = t, destinationSuggestions = if (t.isBlank()) emptyList() else s) }
    }

    fun selectOrigin(p: Place) {
        _state.update {
            it.copy(
                request = it.request.copy(originPlaceId = p.id, originLabel = p.nameEn),
                originText = p.displayName(it.request.language), originSuggestions = emptyList(),
                originCandidates = emptyList(), pickTarget = PickTarget.NONE
            )
        }
        replan()
    }

    fun selectDestination(p: Place) {
        _state.update {
            it.copy(
                request = it.request.copy(destinationPlaceId = p.id, destinationLabel = p.nameEn),
                destinationText = p.displayName(it.request.language), destinationSuggestions = emptyList(),
                destinationCandidates = emptyList(), pickTarget = PickTarget.NONE,
                detailJourneyId = null,
                flowStep = HomeFlowStep.OPTIONS,
                showFlightCard = (p.id == "place_airport")
            )
        }
        replan()
    }

    fun selectHub(query: String, asOrigin: Boolean) {
        val p = index?.resolveBest(query)?.firstOrNull() ?: index?.search(query, 1)?.firstOrNull() ?: return
        if (asOrigin) selectOrigin(p) else selectDestination(p)
    }

    fun swap() {
        _state.update {
            val r = it.request
            it.copy(
                request = r.copy(
                    originPlaceId = r.destinationPlaceId, destinationPlaceId = r.originPlaceId,
                    originLabel = r.destinationLabel, destinationLabel = r.originLabel
                ),
                originText = it.destinationText, destinationText = it.originText,
                originSuggestions = emptyList(), destinationSuggestions = emptyList()
            )
        }
        replan()
    }

    fun setPickTarget(t: PickTarget) = _state.update { it.copy(pickTarget = if (it.pickTarget == t) PickTarget.NONE else t) }

    fun onMapPicked(p: LatLon) {
        val target = _state.value.pickTarget
        if (target == PickTarget.NONE) return
        val place = index?.nearestPlace(p) ?: return
        if (target == PickTarget.ORIGIN) selectOrigin(place) else selectDestination(place)
    }

    fun updateRequest(block: (JourneyRequest) -> JourneyRequest) {
        _state.update { it.copy(request = block(it.request)) }
        replan()
    }

    fun setTimeMode(m: TimeMode) = updateRequest { it.copy(timeMode = m) }
    fun setTime(minutes: Int) = updateRequest { it.copy(timeMinutesOfDay = minutes) }
    fun setObjective(o: RouteObjective) = updateRequest { it.copy(objective = o) }
    fun toggleMode(m: TransitMode) = updateRequest {
        val cur = it.allowedModes
        val next = if (m in cur) cur - m else cur + m
        if (next.isEmpty()) it else it.copy(allowedModes = next)
    }
    fun setStepFree(v: Boolean) = updateRequest { it.copy(wheelchairRequired = v) }
    fun setStudent(v: Boolean) = updateRequest { it.copy(studentConcession = v) }
    fun setPartySize(v: Int) = updateRequest { it.copy(partySize = v.coerceIn(1, 20)) }
    fun setTravelDate(v: String) = updateRequest { it.copy(travelDate = v) }
    fun setPreferLessCrowding(v: Boolean) = updateRequest { it.copy(preferLessCrowding = v) }
    fun setBudget(v: Int?) = updateRequest { it.copy(maxFareInr = v) }
    fun setMaxWalk(v: Int?) = updateRequest { it.copy(maxWalkMeters = v) }

    // ---------- Session / navigation / flow ----------
    fun login(name: String, phone: String) {
        val updated = sessionStore.login(name, phone)
        _state.update {
            it.copy(
                userProfile = updated,
                page = AppPage.HOME,
                flowStep = HomeFlowStep.SEARCH
            )
        }
    }

    fun logout() {
        speech.stopSpeaking()
        speech.cancelListening()
        val updated = sessionStore.logout()
        _state.update {
            it.copy(
                userProfile = updated,
                page = AppPage.LOGIN,
                flowStep = HomeFlowStep.SEARCH,
                detailJourneyId = null,
                showFlightCard = false
            )
        }
    }

    fun openProfile() = _state.update { it.copy(page = AppPage.PROFILE) }

    fun closeProfile() = _state.update { it.copy(page = AppPage.HOME) }

    fun setAutoReadAloud(enabled: Boolean) {
        val updated = sessionStore.updatePreferences(autoReadAloud = enabled)
        _state.update { it.copy(userProfile = updated) }
    }

    fun setDefaultOrigin(place: Place) {
        val updated = sessionStore.updatePreferences(defaultOriginPlaceId = place.id)
        _state.update {
            it.copy(
                userProfile = updated,
                request = it.request.copy(originPlaceId = place.id, originLabel = place.nameEn),
                originText = place.displayName(it.request.language),
                originSuggestions = emptyList(),
                originCandidates = emptyList(),
                pickTarget = PickTarget.NONE
            )
        }
        replan()
    }

    fun setMyLocationAsOrigin() {
        val idx = index ?: return
        val place = idx.findById(_state.value.userProfile.defaultOriginPlaceId)
            ?: idx.resolveBest("Railway Station").firstOrNull()
            ?: return
        selectOrigin(place)
        recenter()
    }

    fun openDestinationFromQuickPick(query: String, highlightFlights: Boolean = false) {
        val idx = index ?: return
        val place = idx.findById(query)
            ?: idx.resolveBest(query).firstOrNull()
            ?: idx.search(query, 1).firstOrNull()
            ?: return
        _state.update {
            it.copy(
                request = it.request.copy(destinationPlaceId = place.id, destinationLabel = place.nameEn),
                destinationText = place.displayName(it.request.language),
                destinationSuggestions = emptyList(),
                destinationCandidates = emptyList(),
                pickTarget = PickTarget.NONE,
                detailJourneyId = null,
                page = AppPage.HOME,
                flowStep = HomeFlowStep.OPTIONS,
                showFlightCard = highlightFlights || place.id == "place_airport"
            )
        }
        replan()
    }

    fun backToSearch() {
        speech.stopSpeaking()
        _state.update {
            it.copy(
                flowStep = HomeFlowStep.SEARCH,
                detailJourneyId = null,
                showFlightCard = false
            )
        }
    }

    fun showOptions() {
        speech.stopSpeaking()
        _state.update {
            it.copy(
                flowStep = HomeFlowStep.OPTIONS,
                detailJourneyId = null
            )
        }
    }

    fun startSelectedTrip() {
        val current = _state.value
        val journeys = current.planResult?.journeys.orEmpty()
        val journey = journeys.firstOrNull { it.id == current.selectedJourneyId }
            ?: journeys.firstOrNull()
            ?: return
        _state.update {
            it.copy(
                selectedJourneyId = journey.id,
                detailJourneyId = journey.id,
                flowStep = HomeFlowStep.ACTIVE_TRIP
            )
        }
        if (current.userProfile.autoReadAloud) {
            speech.speakJourney(journey, lang)
        }
    }

    fun endTrip() {
        speech.stopSpeaking()
        _state.update {
            it.copy(
                detailJourneyId = null,
                flowStep = HomeFlowStep.OPTIONS
            )
        }
    }

    fun currentOriginPlace(): Place? = index?.findById(_state.value.request.originPlaceId)

    fun currentDestinationPlace(): Place? = index?.findById(_state.value.request.destinationPlaceId)

    // ---------- Selection / map ----------
    fun selectJourney(id: String) = _state.update { it.copy(selectedJourneyId = id) }
    fun openDetail(id: String) = _state.update {
        it.copy(
            selectedJourneyId = id,
            detailJourneyId = id,
            flowStep = HomeFlowStep.ACTIVE_TRIP
        )
    }
    fun closeDetail() {
        speech.stopSpeaking()
        _state.update {
            it.copy(
                detailJourneyId = null,
                flowStep = HomeFlowStep.OPTIONS
            )
        }
    }
    fun toggle3d() = _state.update { it.copy(is3dEnabled = !it.is3dEnabled) }
    fun recenter() = _state.update { it.copy(recenterTick = it.recenterTick + 1) }

    // ---------- Voice ----------
    fun startVoice() {
        speech.startListening(lang) { text ->
            _state.update { it.copy(queryText = text) }
            submitQuery()
        }
    }

    // ---------- Natural language ----------
    fun submitQuery() {
        val q = _state.value.queryText.trim()
        if (q.isEmpty()) return
        planJob?.cancel()
        planJob = viewModelScope.launch {
            _state.update { it.copy(planning = true, fallbackMessage = false, fallbackText = null) }
            val base = _state.value.request
            val places = _state.value.dataset?.places ?: emptyList()
            var fallback: String? = null
            var parsed: AiParseResult? = null
            if (keyStore.hasApiKey()) {
                parsed = try {
                    gemini.parseQuery(q, base, places)
                } catch (e: Exception) {
                    null
                }
                if (parsed == null || !parsed.usedAi) {
                    fallback = parsed?.let { if (base.language == AppLanguage.MR) it.fallbackMessageMr else it.fallbackMessageEn }
                        ?: Strings(base.language).aiUnavailable
                }
            }
            if (parsed == null || !parsed.usedAi) {
                parsed = withContext(Dispatchers.Default) { parser?.parse(q, base) }
                    ?: AiParseResult(null, q)
            }
            applyParse(parsed, fallback)
        }
    }

    private suspend fun applyParse(p: AiParseResult, fallback: String?) {
        val req = p.request
        val l = _state.value.request.language
        val prompt = if (l == AppLanguage.MR) p.clarificationPromptMr else p.clarificationPromptEn
        _state.update {
            it.copy(
                originCandidates = p.originCandidates,
                destinationCandidates = p.destinationCandidates,
                clarificationEn = p.clarificationPromptEn, clarificationMr = p.clarificationPromptMr,
                fallbackMessage = fallback != null, fallbackText = fallback ?: prompt
            )
        }
        if (req == null) {
            _state.update { it.copy(planning = false) }
            return
        }
        val idx = index
        // AI parsing does not receive or override local group/date/crowd controls.
        val current = _state.value.request
        val merged = req.copy(language = l, partySize = current.partySize,
            travelDate = current.travelDate, preferLessCrowding = current.preferLessCrowding)
        val hasDestination = merged.destinationPlaceId != null
        _state.update {
            it.copy(
                request = merged,
                originText = idx?.findById(merged.originPlaceId)?.displayName(l) ?: it.originText,
                destinationText = idx?.findById(merged.destinationPlaceId)?.displayName(l) ?: it.destinationText,
                detailJourneyId = if (hasDestination) null else it.detailJourneyId,
                flowStep = if (hasDestination) HomeFlowStep.OPTIONS else it.flowStep,
                showFlightCard = if (hasDestination) (merged.destinationPlaceId == "place_airport") else it.showFlightCard
            )
        }
        doPlan(explain = true)
    }

    // ---------- Planning ----------
    fun replan() {
        planJob?.cancel()
        planJob = viewModelScope.launch { doPlan(explain = false) }
    }

    private suspend fun doPlan(explain: Boolean) {
        val pl = planner ?: return
        val req = _state.value.request
        _state.update { it.copy(planning = true) }
        val (result, hotspots) = withContext(Dispatchers.Default) {
            pl.plan(req) to CrowdContext.hotspots(req, pl.dataset)
        }
        val keep = _state.value.selectedJourneyId
        val sel = result.journeys.firstOrNull { it.id == keep }?.id ?: result.journeys.firstOrNull()?.id
        _state.update {
            it.copy(
                planResult = result, crowdHotspots = hotspots, selectedJourneyId = sel, planning = false, explanation = null,
                detailJourneyId = it.detailJourneyId?.takeIf { d -> result.journeys.any { j -> j.id == d } }
            )
        }
        // Context advisories are generated locally. Do not let a model invent traffic
        // facts or countermand a local crowd preference in its recommendation.
        if (explain && keyStore.hasApiKey() && result.journeys.isNotEmpty() &&
            !req.preferLessCrowding && result.journeys.none { it.crowdAdvisories.isNotEmpty() }) {
            val ex = try { gemini.explainJourneys(req, result.journeys) } catch (e: Exception) { null }
            if (ex != null && result.journeys.any { it.id == ex.recommendedJourneyId }) {
                _state.update { it.copy(explanation = ex) }
            }
        }
    }

    override fun onCleared() {
        speech.release()
        super.onCleared()
    }
}
