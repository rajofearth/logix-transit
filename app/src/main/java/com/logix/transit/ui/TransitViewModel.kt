package com.logix.transit.ui

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.logix.transit.ai.ApiKeyStore
import com.logix.transit.ai.GeminiTransitService
import com.logix.transit.data.AccessibilityPrefs
import com.logix.transit.data.AccessibilityPrefsStore
import com.logix.transit.data.PlaceIndex
import com.logix.transit.data.RouteHistoryEntry
import com.logix.transit.data.RouteHistoryStore
import com.logix.transit.data.TransitRepository
import com.logix.transit.data.UserProfile
import com.logix.transit.data.UserSessionStore
import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.UserVehicleStore
import com.logix.transit.domain.Journey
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
import com.logix.transit.domain.RideComparisonOption
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.TransitMode
import com.logix.transit.speech.SpeechController
import com.logix.transit.speech.VoiceLanguage
import com.logix.transit.speech.VoiceLanguageStore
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
enum class MapStyleMode { STANDARD, SATELLITE, THREE_D }

enum class PresentationScenario(
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String
) {
    AIFF_FESTIVAL(
        "AIFF Film Festival · Prozone Mall",
        "AIFF चित्रपट महोत्सव · प्रोझोन मॉल",
        "Jan 21, 2027 · 3 travellers · Scheduled event advisory",
        "२१ जाने २०२७ · ३ प्रवासी · नियोजित कार्यक्रम सूचना"
    ),
    SHIV_JAYANTI(
        "Shiv Jayanti · Kranti Chowk",
        "शिवजयंती · क्रांती चौक",
        "Feb 19, 2027 · Fewer event hotspots active",
        "१९ फेब्रु २०२७ · कमी गर्दीचे मार्ग प्राधान्य"
    ),
    AMBEDKAR_JAYANTI(
        "Ambedkar Jayanti · 2 Hotspots",
        "आंबेडकर जयंती · २ गर्दीची ठिकाणे",
        "Apr 14, 2027 · Kranti Chowk & Aurangpura",
        "१४ एप्रिल २०२७ · क्रांती चौक व औरंगपुरा"
    ),
    DIWALI_SHOPPING(
        "Diwali Shopping · Paithan Gate",
        "दिवाळी खरेदी · पैठण गेट",
        "Oct 29, 2027 · Market rush prior",
        "२९ ऑक्टो २०२७ · बाजारपेठ गर्दी अंदाज"
    ),
    NORMAL_DAY(
        "Normal Day (Reset)",
        "सामान्य दिवस (रीसेट)",
        "Today · 1 traveller · No festival alerts",
        "आज · १ प्रवासी · कोणतीही सण सूचना नाही"
    )
}

data class TransitUiState(
    val loading: Boolean = true,
    val planning: Boolean = false,
    val dataset: TransitDataset? = null,
    val request: JourneyRequest = JourneyRequest(),
    val queryText: String = "",
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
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
    val personalJourney: com.logix.transit.domain.Journey? = null,
    val detailJourneyId: String? = null,
    val explanation: AiExplanation? = null,
    val fallbackMessage: Boolean = false,
    val fallbackText: String? = null,
    val hasApiKey: Boolean = false,
    val is3dEnabled: Boolean = true,
    val mapStyleMode: MapStyleMode = MapStyleMode.THREE_D,
    val recenterTick: Int = 0,
    val pickTarget: PickTarget = PickTarget.NONE,
    val page: AppPage = AppPage.LOGIN,
    /** False until the saved session is read, so the login page never flashes for signed-in users. */
    val sessionReady: Boolean = false,
    val flowStep: HomeFlowStep = HomeFlowStep.SEARCH,
    val userProfile: UserProfile = UserProfile(),
    val showFlightCard: Boolean = false,
    val userVehicle: UserVehicleProfile = UserVehicleProfile(),
    val rideComparisons: List<RideComparisonOption> = emptyList(),
    val routeHistory: List<RouteHistoryEntry> = emptyList(),
    val accessibilityPrefs: AccessibilityPrefs = AccessibilityPrefs()
)

class TransitViewModel(app: Application) : AndroidViewModel(app) {
    private val voiceStore = VoiceLanguageStore(app)
    private val _state = MutableStateFlow(
        TransitUiState().let { it.copy(voiceLanguage = voiceStore.load() ?: VoiceLanguage.matching(it.request.language)) }
    )
    val state: StateFlow<TransitUiState> = _state.asStateFlow()

    val speech = SpeechController(app)
    private val keyStore = ApiKeyStore(app)
    private val sessionStore = UserSessionStore(app)
    private val vehicleStore = UserVehicleStore(app)
    private val historyStore = RouteHistoryStore(app)
    private val accessibilityStore = AccessibilityPrefsStore(app)
    private val gemini = GeminiTransitService { keyStore.getApiKey() }

    private var index: PlaceIndex? = null
    private var planner: JourneyPlanner? = null
    private var parser: LocalQueryParser? = null
    private var liveTime = true
    private fun nowMinutes() = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kolkata")).let {
        it.hour * 60 + it.minute
    }
    fun departNow() {
        liveTime = true
        replan()
    }

    fun refreshClock() {
        val st = _state.value
        if (st.flowStep == HomeFlowStep.OPTIONS && !st.planning && liveTime &&
            (st.request.timeMinutesOfDay != nowMinutes() || st.request.travelDate != CrowdContext.todayIso())) replan()
    }
    private var planJob: Job? = null

    private data class LoadedTransit(
        val index: PlaceIndex,
        val planner: JourneyPlanner,
        val parser: LocalQueryParser,
        val origin: Place?,
        val destination: Place?
    )

    private data class InitialStoreData(
        val dataset: TransitDataset,
        val hasApiKey: Boolean,
        val userProfile: UserProfile,
        val userVehicle: UserVehicleProfile,
        val routeHistory: List<RouteHistoryEntry>,
        val accessibilityPrefs: AccessibilityPrefs
    )

    init {
        viewModelScope.launch {
            val initial = withContext(Dispatchers.IO) {
                InitialStoreData(
                    dataset = TransitRepository.loadFromAssets(getApplication()),
                    hasApiKey = keyStore.hasApiKey(),
                    userProfile = sessionStore.load(),
                    userVehicle = vehicleStore.load(),
                    routeHistory = historyStore.load(),
                    accessibilityPrefs = accessibilityStore.load()
                )
            }
            val ds = initial.dataset
            val hasKey = initial.hasApiKey
            val savedProfile = initial.userProfile
            val savedAccessibility = initial.accessibilityPrefs
            _state.update {
                val baseProfile = if (it.userProfile.isLoggedIn) it.userProfile else savedProfile
                val activeProfile = if (savedAccessibility.autoReadSteps && !baseProfile.autoReadAloud) {
                    baseProfile.copy(autoReadAloud = true)
                } else {
                    baseProfile
                }
                it.copy(
                    hasApiKey = hasKey,
                    userProfile = activeProfile,
                    userVehicle = initial.userVehicle,
                    routeHistory = initial.routeHistory,
                    accessibilityPrefs = savedAccessibility,
                    page = if (activeProfile.isLoggedIn) AppPage.HOME else AppPage.LOGIN,
                    sessionReady = true,
                    flowStep = if (it.userProfile.isLoggedIn) it.flowStep else HomeFlowStep.SEARCH
                )
            }
            val loaded = withContext(Dispatchers.Default) {
                val idx = PlaceIndex(ds.places, ds.stops)
                LoadedTransit(
                    index = idx,
                    planner = JourneyPlanner(ds),
                    parser = LocalQueryParser(ds.places),
                    origin = null,
                    destination = null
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
                timeMinutesOfDay = nowMinutes(),
                objective = RouteObjective.CHEAPEST,
                maxTransfers = if (savedAccessibility.preferDirectOnly) 0 else _state.value.request.maxTransfers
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
        // Hindi speakers keep Hindi voice whichever screen language they use.
        if (_state.value.voiceLanguage != VoiceLanguage.HINDI) rememberVoiceLanguage(VoiceLanguage.matching(l))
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
                personalJourney = null,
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
        val ds = _state.value.dataset ?: return
        val place = Place("pin_$target", "Map pin", "नकाशावरील ठिकाण", emptyList(),
            "pin", p.lat, p.lon, emptyList(), "Map", CrowdContext.todayIso())
        installPoint(ds, place)
        if (target == PickTarget.ORIGIN) selectOrigin(place) else selectDestination(place)
    }

    fun updateRequest(block: (JourneyRequest) -> JourneyRequest) {
        val old = _state.value.request
        val next = block(old)
        if (next.timeMinutesOfDay != old.timeMinutesOfDay || next.timeMode != old.timeMode || next.travelDate != old.travelDate)
            liveTime = false
        _state.update { it.copy(request = next) }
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
                personalJourney = null,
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

    fun setUserVehicle(profile: UserVehicleProfile) {
        vehicleStore.save(profile)
        val cur = _state.value
        val origin = index?.findById(cur.request.originPlaceId)
        val dest = index?.findById(cur.request.destinationPlaceId)
        val farePolicy = planner?.dataset?.farePolicy ?: cur.dataset?.farePolicy
        val cheapestBus = cur.planResult?.journeys
            ?.filter { j -> !j.usesAutoEstimate && j.legs.any { it is JourneyLeg.BusLeg } }
            ?.minByOrNull { it.fareMinInr }
        val comparisons = if (origin != null && dest != null && origin.id != dest.id && farePolicy != null) {
            RideAndFuelComparator.compare(
                origin = origin.point,
                destination = dest.point,
                farePolicy = farePolicy,
                vehicle = profile,
                cheapestBusFareInr = cheapestBus?.fareMinInr,
                cheapestBusDurationMin = cheapestBus?.totalDurationMinutes,
                partySize = cur.request.partySize,
                roadMeters = requireNotNull(planner).roadDistance(origin, dest),
                includeBus = cheapestBus != null
            ).filter { option ->
                (option.kind == com.logix.transit.domain.RideOptionKind.SMART_CITY_BUS ||
                    TransitMode.AUTO_RICKSHAW in cur.request.allowedModes) &&
                    option.minFareInr <= (cur.request.maxFareInr ?: Int.MAX_VALUE)
            }
        } else {
            cur.rideComparisons
        }
        _state.update {
            it.copy(
                userVehicle = profile,
                rideComparisons = comparisons
            )
        }
    }

    fun setAccessibilityPrefs(prefs: AccessibilityPrefs) {
        accessibilityStore.save(prefs)
        setAutoReadAloud(prefs.autoReadSteps)
        _state.update {
            it.copy(
                accessibilityPrefs = prefs,
                request = it.request.copy(
                    maxTransfers = if (prefs.preferDirectOnly) 0 else null
                )
            )
        }
        replan()
    }

    fun clearRouteHistory() {
        historyStore.clear()
        _state.update { it.copy(routeHistory = emptyList()) }
    }

    fun replayHistory(entry: RouteHistoryEntry) {
        liveTime = true
        val idx = index ?: return
        val origin = idx.findById(entry.originId) ?: return
        val dest = idx.findById(entry.destinationId) ?: return
        _state.update {
            val l = it.request.language
            it.copy(
                request = it.request.copy(
                    originPlaceId = origin.id,
                    destinationPlaceId = dest.id,
                    originLabel = origin.nameEn,
                    destinationLabel = dest.nameEn
                ),
                originText = origin.displayName(l),
                destinationText = dest.displayName(l),
                originSuggestions = emptyList(),
                destinationSuggestions = emptyList(),
                originCandidates = emptyList(),
                destinationCandidates = emptyList(),
                pickTarget = PickTarget.NONE,
                personalJourney = null,
                detailJourneyId = null,
                page = AppPage.HOME,
                flowStep = HomeFlowStep.OPTIONS,
                showFlightCard = (dest.id == "place_airport")
            )
        }
        replan()
    }

    fun selectBestBusJourneyAndStart() {
        val journeys = _state.value.planResult?.journeys.orEmpty()
        val bestBus = journeys
            .filter { j -> !j.usesAutoEstimate && j.legs.any { it is JourneyLeg.BusLeg } }
            .minByOrNull { it.fareMinInr }
            ?: return
        selectJourney(bestBus.id)
        startSelectedTrip()
    }

    fun selectOwnVehicleAndStart() {
        val current = _state.value
        val option = current.rideComparisons.firstOrNull {
            it.kind == com.logix.transit.domain.RideOptionKind.OWN_VEHICLE
        } ?: return
        val trip = planner?.personalTrip(current.request, option) ?: return
        _state.update { it.copy(personalJourney = trip, detailJourneyId = trip.id, flowStep = HomeFlowStep.ACTIVE_TRIP) }
        if (current.userProfile.autoReadAloud) speech.speakJourney(trip, lang)
    }

    /** 1-tap presentation/judge demo trigger for seasonal festival routing vs normal days. */
    fun launchPresentationScenario(scenario: PresentationScenario) {
        liveTime = scenario == PresentationScenario.NORMAL_DAY
        val idx = index ?: return
        val originId: String
        val destId: String
        val travelDate: String
        val partySize: Int
        val preferLessCrowding: Boolean
        when (scenario) {
            PresentationScenario.AIFF_FESTIVAL -> {
                originId = "place_railway_station"
                destId = "place_prozone_mall"
                travelDate = "2027-01-21"
                partySize = 3
                preferLessCrowding = true
            }
            PresentationScenario.SHIV_JAYANTI -> {
                originId = "place_railway_station"
                destId = "place_cidco"
                travelDate = "2027-02-19"
                partySize = 1
                preferLessCrowding = true
            }
            PresentationScenario.AMBEDKAR_JAYANTI -> {
                originId = "place_railway_station"
                destId = "place_cbs"
                travelDate = "2027-04-14"
                partySize = 2
                preferLessCrowding = true
            }
            PresentationScenario.DIWALI_SHOPPING -> {
                originId = "place_railway_station"
                destId = "place_cbs"
                travelDate = "2027-10-29"
                partySize = 2
                preferLessCrowding = true
            }
            PresentationScenario.NORMAL_DAY -> {
                originId = "place_railway_station"
                destId = "place_prozone_mall"
                travelDate = CrowdContext.todayIso()
                partySize = 1
                preferLessCrowding = false
            }
        }
        val origin = idx.findById(originId) ?: idx.resolveBest("Railway Station").firstOrNull() ?: return
        val dest = idx.findById(destId) ?: idx.resolveBest("Prozone Mall").firstOrNull() ?: return
        _state.update {
            val l = it.request.language
            it.copy(
                request = it.request.copy(
                    originPlaceId = origin.id,
                    destinationPlaceId = dest.id,
                    originLabel = origin.nameEn,
                    destinationLabel = dest.nameEn,
                    travelDate = travelDate,
                    partySize = partySize,
                    preferLessCrowding = preferLessCrowding,
                    timeMode = TimeMode.DEPART_AT,
                    timeMinutesOfDay = nowMinutes(),
                    wheelchairRequired = false
                ),
                originText = origin.displayName(l),
                destinationText = dest.displayName(l),
                originSuggestions = emptyList(),
                destinationSuggestions = emptyList(),
                originCandidates = emptyList(),
                destinationCandidates = emptyList(),
                pickTarget = PickTarget.NONE,
                personalJourney = null,
                detailJourneyId = null,
                page = AppPage.HOME,
                flowStep = HomeFlowStep.OPTIONS,
                showFlightCard = false
            )
        }
        replan()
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

    fun setDeviceLocation(point: LatLon) {
        val ds = _state.value.dataset ?: return
        val place = Place("device_location", "Current location", "सध्याचे ठिकाण", emptyList(),
            "location", point.lat, point.lon, emptyList(), "Device", CrowdContext.todayIso())
        installPoint(ds, place)
        selectOrigin(place)
        recenter()
    }

    private fun installPoint(ds: TransitDataset, place: Place) {
        val updated = ds.copy(places = ds.places.filterNot { it.id == place.id } + place)
        index = PlaceIndex(updated.places, updated.stops)
        planner = JourneyPlanner(updated)
        _state.update { it.copy(dataset = updated) }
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
                personalJourney = null,
                detailJourneyId = null,
                page = AppPage.HOME,
                flowStep = HomeFlowStep.OPTIONS,
                showFlightCard = highlightFlights || place.id == "place_airport"
            )
        }
        replan()
    }

    fun backToSearch() {
        liveTime = true
        _state.update { it.copy(request = it.request.copy(allowedModes = TransitMode.entries.toSet(),
            timeMode = TimeMode.DEPART_AT, travelDate = CrowdContext.todayIso(), timeMinutesOfDay = nowMinutes())) }
        speech.stopSpeaking()
        _state.update {
            it.copy(
                flowStep = HomeFlowStep.SEARCH,
                personalJourney = null,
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

    /** Request behind the current plan. Only a clock change keeps the rider's selected trip. */
    private var plannedRequest: JourneyRequest? = null

    private fun sameTrip(a: Journey, b: Journey): Boolean =
        a.usesAutoEstimate == b.usesAutoEstimate &&
            a.legs.filterIsInstance<JourneyLeg.BusLeg>().map { it.routeId } ==
            b.legs.filterIsInstance<JourneyLeg.BusLeg>().map { it.routeId }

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
                personalJourney = null,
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
                personalJourney = null,
                detailJourneyId = null,
                flowStep = HomeFlowStep.OPTIONS
            )
        }
    }
    fun toggle3d() = _state.update {
        val next3d = !it.is3dEnabled
        it.copy(
            is3dEnabled = next3d,
            mapStyleMode = if (next3d) MapStyleMode.THREE_D else MapStyleMode.STANDARD
        )
    }

    fun setMapStyleMode(mode: MapStyleMode) = _state.update {
        it.copy(
            mapStyleMode = mode,
            is3dEnabled = (mode == MapStyleMode.THREE_D)
        )
    }

    fun cycleMapStyleMode() = _state.update {
        val next = when (it.mapStyleMode) {
            MapStyleMode.STANDARD -> MapStyleMode.SATELLITE
            MapStyleMode.SATELLITE -> MapStyleMode.THREE_D
            MapStyleMode.THREE_D -> MapStyleMode.STANDARD
        }
        it.copy(
            mapStyleMode = next,
            is3dEnabled = (next == MapStyleMode.THREE_D)
        )
    }

    fun recenter() = _state.update { it.copy(recenterTick = it.recenterTick + 1) }

    // ---------- Voice ----------
    private var usePhoneRecognizer = false

    private fun isOnline(): Boolean {
        val network = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return false
        return network.getNetworkCapabilities(network.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** The phone's recogniser needs one language up front, so offline it reuses the last one heard. */
    private fun rememberVoiceLanguage(language: VoiceLanguage) {
        voiceStore.save(language)
        _state.update { it.copy(voiceLanguage = language) }
    }

    fun startVoice() {
        // Speech replaces the last query: drop its text and results, and stop a search still running for it.
        planJob?.cancel()
        _state.update {
            it.copy(
                queryText = "", planning = false,
                originCandidates = emptyList(), destinationCandidates = emptyList(),
                clarificationEn = null, clarificationMr = null,
                fallbackMessage = false, fallbackText = null
            )
        }
        val onText: (String) -> Unit = { text ->
            _state.update { it.copy(queryText = text) }
            submitQuery()
        }
        if (keyStore.hasApiKey() && isOnline() && !usePhoneRecognizer) {
            val places = _state.value.dataset?.places.orEmpty()
            speech.startAutoLanguage(
                language = lang,
                transcribe = { audio ->
                    gemini.transcribe(audio, places).also { heard ->
                        // If AI can't be reached, the next try uses the phone's recogniser.
                        usePhoneRecognizer = heard == null
                        heard?.language?.let(::rememberVoiceLanguage)
                    }?.text
                },
                onFinalResult = onText
            )
        } else {
            usePhoneRecognizer = false
            speech.startListening(lang, _state.value.voiceLanguage, onText)
        }
    }

    // ---------- Natural language ----------
    fun submitQuery() {
        val q = _state.value.queryText.trim()
        if (q.isEmpty()) return
        planJob?.cancel()
        planJob = viewModelScope.launch {
            _state.update { it.copy(planning = true, fallbackMessage = false, fallbackText = null) }
            val base = _state.value.request.let { if (liveTime) it.copy(timeMinutesOfDay = nowMinutes()) else it }
            _state.update { it.copy(request = base) }
            val places = _state.value.dataset?.places.orEmpty().filterNot { it.id == "device_location" || it.category == "pin" }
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
            } else {
                val ai = parsed
                parsed = withContext(Dispatchers.Default) { parser?.fillMissedPlaces(ai, q, base) } ?: ai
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
        if (req.timeMinutesOfDay != current.timeMinutesOfDay || req.timeMode != current.timeMode) liveTime = false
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
        val original = _state.value.request
        if (original.travelDate < CrowdContext.todayIso() ||
            (original.travelDate == CrowdContext.todayIso() && original.timeMinutesOfDay < nowMinutes())) liveTime = true
        val req = if (liveTime) original.copy(timeMode = TimeMode.DEPART_AT,
            timeMinutesOfDay = nowMinutes(), travelDate = CrowdContext.todayIso()) else original
        val before = _state.value
        val keep = before.planResult?.journeys?.firstOrNull { it.id == before.selectedJourneyId }?.takeIf {
            plannedRequest?.copy(timeMinutesOfDay = req.timeMinutesOfDay) == req
        }
        plannedRequest = req
        _state.update { it.copy(request = req, planning = true, planResult = null, rideComparisons = emptyList()) }
        val (result, hotspots) = withContext(Dispatchers.Default) {
            pl.plan(req) to CrowdContext.hotspots(req, pl.dataset)
        }
        val origin = index?.findById(req.originPlaceId)
        val dest = index?.findById(req.destinationPlaceId)
        val cheapestBus = result.journeys
            .filter { j -> !j.usesAutoEstimate && j.legs.any { it is JourneyLeg.BusLeg } }
            .minByOrNull { it.fareMinInr }
        val comparisons = if (origin != null && dest != null && origin.id != dest.id && result.noJourneyReason != com.logix.transit.domain.NoJourneyReason.SAME_ORIGIN_DESTINATION && !req.wheelchairRequired) {
            RideAndFuelComparator.compare(
                origin = origin.point,
                destination = dest.point,
                farePolicy = pl.dataset.farePolicy,
                vehicle = _state.value.userVehicle,
                cheapestBusFareInr = cheapestBus?.fareMinInr,
                cheapestBusDurationMin = cheapestBus?.totalDurationMinutes,
                partySize = req.partySize,
                roadMeters = requireNotNull(planner).roadDistance(origin, dest),
                includeBus = cheapestBus != null
            ).filter { option ->
                (option.kind == com.logix.transit.domain.RideOptionKind.SMART_CITY_BUS ||
                    TransitMode.AUTO_RICKSHAW in req.allowedModes) &&
                    option.minFareInr <= (req.maxFareInr ?: Int.MAX_VALUE)
            }
        } else {
            emptyList()
        }
        // The clock replans every minute. Keep the rider's choice when the same trip is still offered.
        val sel = (keep?.let { k -> result.journeys.firstOrNull { sameTrip(it, k) } } ?: result.journeys.firstOrNull())?.id
        _state.update {
            it.copy(
                planResult = result,
                crowdHotspots = hotspots,
                rideComparisons = comparisons,
                selectedJourneyId = sel,
                planning = false,
                explanation = null,
                detailJourneyId = it.detailJourneyId?.takeIf { d -> result.journeys.any { j -> j.id == d } }
            )
        }
        if (!explain && _state.value.flowStep == HomeFlowStep.OPTIONS && result.journeys.isNotEmpty() && origin != null && dest != null && origin.id != dest.id) {
            val best = cheapestBus ?: result.journeys.first()
            val fareSummary = if (best.fareMinInr == best.fareMaxInr) {
                "₹${best.fareMinInr}"
            } else {
                "₹${best.fareMinInr}–₹${best.fareMaxInr}"
            }
            val entry = RouteHistoryEntry(
                originId = origin.id,
                destinationId = dest.id,
                originNameEn = origin.nameEn,
                originNameMr = origin.nameMr,
                destNameEn = dest.nameEn,
                destNameMr = dest.nameMr,
                fareSummary = fareSummary,
                durationMinutes = best.totalDurationMinutes,
                timestampMs = System.currentTimeMillis()
            )
            val updatedHistory = withContext(Dispatchers.IO) { historyStore.record(entry) }
            _state.update { it.copy(routeHistory = updatedHistory) }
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
