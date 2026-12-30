package com.logix.transit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.logix.transit.ai.ApiKeyStore
import com.logix.transit.ai.GeminiTransitService
import com.logix.transit.data.AccessibilityPrefs
import com.logix.transit.data.AccessibilityPrefsStore
import com.logix.transit.data.PlaceIndex
import com.logix.transit.data.RouteHistoryEntry
import com.logix.transit.data.RouteHistoryStore
import com.logix.transit.data.SavedTrip
import com.logix.transit.data.SavedTripsStore
import com.logix.transit.data.TransitRepository
import com.logix.transit.data.UserVehicleStore
import com.logix.transit.domain.AiExplanation
import com.logix.transit.domain.AiParseResult
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CrowdContext
import com.logix.transit.domain.CrowdHotspot
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.JourneyPlanner
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.LatLon
import com.logix.transit.domain.LocalQueryParser
import com.logix.transit.domain.Place
import com.logix.transit.domain.PlanResult
import com.logix.transit.domain.RideAndFuelComparator
import com.logix.transit.domain.RideQuoteOption
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.TransitMode
import com.logix.transit.domain.UserVehicleProfile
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

enum class AppTab { PLAN, LINES, TRIPS }

data class TransitUiState(
    val loading: Boolean = true,
    val planning: Boolean = false,
    val activeTab: AppTab = AppTab.PLAN,
    val dataset: TransitDataset? = null,
    val savedTrips: List<SavedTrip> = emptyList(),
    val routeHistory: List<RouteHistoryEntry> = emptyList(),
    val accessibilityPrefs: AccessibilityPrefs = AccessibilityPrefs(),
    val userVehicle: UserVehicleProfile = UserVehicleProfile(),
    val rideComparisons: List<RideQuoteOption> = emptyList(),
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
    val pickTarget: PickTarget = PickTarget.NONE
)

class TransitViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(TransitUiState())
    val state: StateFlow<TransitUiState> = _state.asStateFlow()

    val speech = SpeechController(app)
    private val keyStore = ApiKeyStore(app)
    private val savedTripsStore = SavedTripsStore(app)
    private val historyStore = RouteHistoryStore(app)
    private val accessibilityStore = AccessibilityPrefsStore(app)
    private val vehicleStore = UserVehicleStore(app)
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

    private data class InitBundle(
        val dataset: TransitDataset,
        val hasKey: Boolean,
        val saved: List<SavedTrip>,
        val history: List<RouteHistoryEntry>,
        val accessibility: AccessibilityPrefs,
        val vehicle: UserVehicleProfile
    )

    init {
        viewModelScope.launch {
            val initData = withContext(Dispatchers.IO) {
                InitBundle(
                    dataset = TransitRepository.loadFromAssets(getApplication()),
                    hasKey = keyStore.hasApiKey(),
                    saved = savedTripsStore.getSaved(),
                    history = historyStore.getHistory(),
                    accessibility = accessibilityStore.getPrefs(),
                    vehicle = vehicleStore.getProfile()
                )
            }
            val ds = initData.dataset
            _state.update {
                it.copy(
                    hasApiKey = initData.hasKey,
                    savedTrips = initData.saved,
                    routeHistory = initData.history,
                    accessibilityPrefs = initData.accessibility,
                    userVehicle = initData.vehicle
                )
            }
            val loaded = withContext(Dispatchers.Default) {
                val idx = PlaceIndex(ds.places, ds.stops)
                LoadedTransit(
                    index = idx,
                    planner = JourneyPlanner(ds),
                    parser = LocalQueryParser(ds.places),
                    origin = idx.resolveBest("Railway Station").firstOrNull(),
                    destination = idx.resolveBest("Prozone Mall").firstOrNull()
                )
            }
            index = loaded.index
            planner = loaded.planner
            parser = loaded.parser
            val o = loaded.origin
            val d = loaded.destination
            val req = JourneyRequest(
                originPlaceId = o?.id, destinationPlaceId = d?.id,
                originLabel = o?.nameEn ?: "", destinationLabel = d?.nameEn ?: "",
                timeMinutesOfDay = 540,
                objective = RouteObjective.CHEAPEST,
                maxTransfers = if (initData.accessibility.preferDirectOnly) 0 else null
            )
            _state.update {
                it.copy(
                    loading = false, dataset = ds, request = req,
                    originText = o?.displayName(req.language) ?: "",
                    destinationText = d?.displayName(req.language) ?: ""
                )
            }
            replan()
        }
    }

    private val lang get() = _state.value.request.language

    // ---------- Tabs & saved trips ----------
    fun selectTab(tab: AppTab) {
        if (tab != AppTab.PLAN) speech.stopSpeaking()
        _state.update { it.copy(activeTab = tab, detailJourneyId = if (tab != AppTab.PLAN) null else it.detailJourneyId) }
    }

    fun toggleSaveCurrentTrip() {
        val st = _state.value
        val o = index?.findById(st.request.originPlaceId) ?: return
        val d = index?.findById(st.request.destinationPlaceId) ?: return
        if (o.id == d.id) return
        val updated = savedTripsStore.toggle(
            SavedTrip(o.id, d.id, o.nameEn, o.nameMr, d.nameEn, d.nameMr)
        )
        _state.update { it.copy(savedTrips = updated) }
    }

    fun removeSavedTrip(trip: SavedTrip) {
        val updated = savedTripsStore.remove(trip.originId, trip.destinationId)
        _state.update { it.copy(savedTrips = updated) }
    }

    fun setUserVehicle(profile: UserVehicleProfile) {
        vehicleStore.saveProfile(profile)
        _state.update { it.copy(userVehicle = profile) }
        refreshRideComparisons()
    }

    fun setAccessibilityPrefs(prefs: AccessibilityPrefs) {
        accessibilityStore.savePrefs(prefs)
        val transferChanged = prefs.preferDirectOnly != _state.value.accessibilityPrefs.preferDirectOnly
        _state.update {
            it.copy(
                accessibilityPrefs = prefs,
                request = if (transferChanged) {
                    it.request.copy(maxTransfers = if (prefs.preferDirectOnly) 0 else null)
                } else it.request
            )
        }
        if (transferChanged) replan()
    }

    fun openHistoryEntry(entry: RouteHistoryEntry) {
        openSavedTrip(
            SavedTrip(
                entry.originId, entry.destinationId,
                entry.originNameEn, entry.originNameMr,
                entry.destNameEn, entry.destNameMr
            )
        )
    }

    fun clearRouteHistory() {
        val cleared = historyStore.clear()
        _state.update { it.copy(routeHistory = cleared) }
    }

    private fun refreshRideComparisons() {
        val st = _state.value
        val ds = st.dataset ?: return
        val o = ds.placesById[st.request.originPlaceId] ?: return
        val d = ds.placesById[st.request.destinationPlaceId] ?: return
        val busJourneys = st.planResult?.journeys.orEmpty()
            .filter { j -> j.legs.any { it is JourneyLeg.BusLeg } && !j.usesAutoEstimate }
        val cheapestBus = busJourneys.minByOrNull { it.fareMinInr }
        val quotes = RideAndFuelComparator.compare(
            origin = o,
            dest = d,
            cheapestBusFareInr = cheapestBus?.fareMinInr,
            cheapestBusMinutes = cheapestBus?.totalDurationMinutes,
            vehicle = st.userVehicle
        )
        _state.update { it.copy(rideComparisons = quotes) }
    }

    fun openSavedTrip(trip: SavedTrip) {
        val o = index?.findById(trip.originId) ?: return
        val d = index?.findById(trip.destinationId) ?: return
        val l = _state.value.request.language
        _state.update {
            it.copy(
                activeTab = AppTab.PLAN,
                detailJourneyId = null,
                request = it.request.copy(
                    originPlaceId = o.id, destinationPlaceId = d.id,
                    originLabel = o.nameEn, destinationLabel = d.nameEn
                ),
                originText = o.displayName(l),
                destinationText = d.displayName(l)
            )
        }
        replan()
    }

    fun planBetweenStops(fromStopId: String, toStopId: String) {
        val ds = _state.value.dataset ?: return
        val idx = index ?: return
        val fromStop = ds.stopsById[fromStopId] ?: return
        val toStop = ds.stopsById[toStopId] ?: return
        val o = ds.places.firstOrNull { fromStopId in it.nearestStopIds } ?: idx.nearestPlace(fromStop.point) ?: return
        val d = ds.places.firstOrNull { toStopId in it.nearestStopIds } ?: idx.nearestPlace(toStop.point) ?: return
        val l = _state.value.request.language
        _state.update {
            it.copy(
                activeTab = AppTab.PLAN,
                detailJourneyId = null,
                request = it.request.copy(
                    originPlaceId = o.id, destinationPlaceId = d.id,
                    originLabel = o.nameEn, destinationLabel = d.nameEn
                ),
                originText = o.displayName(l),
                destinationText = d.displayName(l)
            )
        }
        replan()
    }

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
                destinationCandidates = emptyList(), pickTarget = PickTarget.NONE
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

    // ---------- Selection / map ----------
    fun selectJourney(id: String) = _state.update { it.copy(selectedJourneyId = id) }
    fun openDetail(id: String) = _state.update { it.copy(selectedJourneyId = id, detailJourneyId = id) }
    fun closeDetail() {
        speech.stopSpeaking()
        _state.update { it.copy(detailJourneyId = null) }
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
        _state.update {
            it.copy(
                request = merged,
                originText = idx?.findById(merged.originPlaceId)?.displayName(l) ?: it.originText,
                destinationText = idx?.findById(merged.destinationPlaceId)?.displayName(l) ?: it.destinationText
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
        refreshRideComparisons()
        val oPlace = pl.dataset.placesById[req.originPlaceId]
        val dPlace = pl.dataset.placesById[req.destinationPlaceId]
        val topJourney = result.journeys.firstOrNull()
        if (oPlace != null && dPlace != null && oPlace.id != dPlace.id && topJourney != null) {
            val fareText = if (topJourney.fareMinInr == topJourney.fareMaxInr) "₹${topJourney.fareMinInr}" else "₹${topJourney.fareMinInr}–${topJourney.fareMaxInr}"
            val updatedHist = withContext(Dispatchers.IO) {
                historyStore.record(
                    RouteHistoryEntry(
                        originId = oPlace.id,
                        destinationId = dPlace.id,
                        originNameEn = oPlace.nameEn,
                        originNameMr = oPlace.nameMr,
                        destNameEn = dPlace.nameEn,
                        destNameMr = dPlace.nameMr,
                        fareSummary = fareText,
                        durationMinutes = topJourney.totalDurationMinutes,
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }
            _state.update { it.copy(routeHistory = updatedHist) }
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
