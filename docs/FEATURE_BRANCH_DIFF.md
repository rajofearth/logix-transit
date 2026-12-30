# Branch Diff Summary: `ui/production-redesign` (ahead of `main` @ `02f161c`)

> **Audience:** Teammates & Hackathon Judges  
> **Branch:** `ui/production-redesign`  
> **Base Commit:** `02f161c` (`main` — full-bleed map & floating pill baseline)  
> **Scope:** Production multi-screen UX, honest multi-modal fare & fuel comparison with direct ride-hailing deep links, vehicle mileage tracking, local route history & saved commutes, and dedicated accessibility controls. All features run **100% locally / offline-first** with zero paid or scraped APIs.

---

## 1. Multi-Screen Production UX & Motion

**Files:** `HomeScreen.kt`, `LinesScreen.kt`, `TripsAndBookingScreen.kt`, `JourneyDetailScreen.kt`, `MainActivity.kt`, `TransitViewModel.kt`

- **Full-Bleed Edge-to-Edge MapLibre Canvas:**
  - `MainActivity.enableEdgeToEdge()` renders `TransitMapView` under transparent system bars with spring-animated map height (`37%` expanded / `23%` collapsed, `24.dp` sheet overlap).
  - Minimal `38.dp` translucent `FloatingMapCircle` controls (each wrapped in a `48.dp` touch target):
    - Top-right: 1-tap `म` / `EN` language switch and Gemini API Key trigger (with live green/grey active status dot).
    - Bottom-right: `3D` / `2D` tilt toggle and `Recenter` camera button.
- **Unified `56.dp` Route + Voice + AI Hero Pill (`UnifiedRouteVoiceBar`):**
  - Displays origin → destination dot connector, inline `44.dp` Voice Mic and Swap controls, and expands smoothly (`AnimatedVisibility` spring) on tap to reveal natural-language AI search, From/To autocomplete with map-pin picking (`PickTarget`), local quick-hub chips, 1-tap route bookmarking, and `Done`.
- **Non-Clipping Apple-Style 3-Segment Objective Bar + Quick Controls:**
  - Equal-weight 3-segment track (`Cheapest` | `Fastest` | `Least walk`) using `ObjectiveSegment` inside a `42.dp` pill container — never clips or requires horizontal scrolling in EN or Marathi.
  - Adjacent `42.dp` **Clock** button (`TimeDialog` with `Depart at` / `Arrive by` toggle, 7 quick time presets, and 24-hour `TimeInput`) and **Options/Sliders** button (teal active-filter dot + expandable preferences drawer for modes, step-free, student `-67%`, crowd avoidance, budget, and max walk).
- **Floating Dark Pill Navigation Dock & Motion (`BottomNavBar`):**
  - Dedicated non-overlapping bottom slot (`Plan` · `Lines` · `Book`, with saved-commutes count badge) using dark ink pill styling, `AnimatedContent` directional slide+fade transitions across tabs and journey details, and tactile press-scale spring feedback (`0.98f` on `JourneyCard`, `0.96f` on dock tabs).
- **Dedicated Secondary Screens:**
  - `LinesScreen`: Searchable ASCDCL bus corridor directory (route number, stop name, alias filtering) with expandable stop timelines and 1-tap route planning (`planBetweenStops`).
  - `JourneyDetailScreen`: Sticky summary header, vertical canvas transit timeline (`Walk`, `Bus`, `Auto`, `Arrival`), inline Read-Aloud TTS controls, contextual partner booking strip, and data-trust footer.
  - `TripsAndBookingScreen`: Saved commutes (with 3 built-in Chhatrapati Sambhajinagar quick commutes when empty), 2-column partner booking grid, vehicle/accessibility/AI preferences, and expandable ASCDCL fare slabs (`₹5` / `₹10` / `₹15`) & helpline card.

---

## 2. Ola / Uber / Rapido Fare Comparison & Direct App Deep Links

**Files:** `domain/RideAndFuelComparator.kt`, `data/BookingHandoffs.kt`, `test/.../domain/RideAndFuelComparatorTest.kt`

- **Pure-Domain Cheapest-First Comparator (`RideAndFuelComparator.compare()`):**
  - Zero Android imports; deterministic unit-tested logic (`RideAndFuelComparatorTest`).
  - Computes road distance via `GeoMath.estimatedRoadMeters()` and compares up to **7 options**, sorted ascending by `(minFareInr, maxFareInr, etaMinutes)`:
    1. **Smart City Bus** — Official ASCDCL stage fare band (`isEstimate = false`)
    2. **Own Vehicle** — Personalized petrol or EV trip cost (included when a vehicle preset is selected)
    3. **Rapido Bike (Est.)** — Bike taxi range
    4. **Rapido Auto (Est.)** — Auto-rickshaw range
    5. **Uber Auto (Est.)** — Auto-rickshaw range
    6. **Ola Auto (Est.)** — Auto-rickshaw range
    7. **Uber / Ola Cab (Est.)** — Cab range
  - **Strict Honesty Guarantee:** Every ride-hailing option sets `isEstimate = true` and displays `"Est. · check live fare in app"` (EN) / `"अंदाजे · अ‍ॅपमध्ये थेट दर तपासा"` (MR). No scraped or paid fare APIs are used.
- **Direct Pre-Filled Deep Links & Partner Handoffs (`BookingHandoffs`):**
  - `launchRideDeepLink()` checks installed package availability (`isInstalled()`), launches pre-filled native deep links when installed, falls back to app launcher, and cleanly falls back to mobile web URLs when uninstalled.
  - `openPlayStore()` provides a 1-tap `market://details?id=<pkg>` helper with Play Store web fallback (`https://play.google.com/store/apps/details?id=<pkg>`).
  - `forJourney()` surfaces context-relevant partners automatically (e.g., IRCTC/UTS for Railway Station routes, MSRTC for CBS/CIDCO hubs, Chalo for bus legs, Ola/Uber/Rapido for auto legs).

| Partner | Package Name | Pre-Filled Deep Link / Launch Target | Fallback Web URL |
|---|---|---|---|
| **Uber** | `com.ubercab` | `https://m.uber.com/ul/?action=setPickup&pickup[latitude]=...&pickup[longitude]=...&dropoff[latitude]=...&dropoff[longitude]=...` | Same Universal Link |
| **Ola** | `com.olacabs.customer` | `olacabs://app/launch?lat=...&lng=...&drop_lat=...&drop_lng=...&landing_page=bk` | `https://book.olacabs.com/` |
| **Rapido** | `com.rapido.passenger` | Native app launch | `https://www.rapido.bike/` |
| **Chalo** | `app.zophop` | Native app launch | `https://chalo.com/cities` |
| **IRCTC Rail Connect** | `cris.org.in.prs.ima` | Native app launch | `https://www.irctc.co.in/` |
| **UTS / RailOne** | `org.cris.aikyam` | Native app launch | `https://www.utsonmobile.indianrail.gov.in/` |
| **MSRTC ST Bus** | `com.itms_consumer.msrtc.msrtc` | Native app launch | `https://npublic.msrtcors.com/` |
| **Google Maps** | `com.google.android.apps.maps` | `https://www.google.com/maps/dir/?api=1&origin=...&destination=...&travelmode=transit` | Same URL |

---

## 3. Personalized Vehicle Mileage & Fuel Cost Tracker

**Files:** `data/UserVehicleStore.kt`, `domain/RideAndFuelComparator.kt`, `ui/TransitViewModel.kt`

- **Local Persistence (`UserVehicleStore`):** Stores `UserVehicleProfile` (`preset`, `customName`, `kmPerLitre`, `fuelPriceInrPerLitre` defaulting to `₹104/L`) as JSON in `SharedPreferences` (`logix_user_vehicle`).
- **7 Built-In `VehiclePreset` Profiles:**
  1. `COMMUTER_BIKE` — Commuter Bike / Scooter (`~58 km/L`)
  2. `MOTORCYCLE_150` — 150–250cc Motorcycle (`~38 km/L`)
  3. `HEAVY_BIKE` — Performance / Heavy Bike (`~14 km/L`)
  4. `CAR_HATCHBACK` — Hatchback / Sedan Car (`~16 km/L`)
  5. `SUV_V8` — SUV / Heavy V8 (`~8 km/L`)
  6. `EV_SCOOTER` — EV Scooter / Bike (`~₹0.35/km` electricity est.)
  7. `NONE` — No personal vehicle (hides Own Vehicle row from comparison)
- **Custom `km/L` Stepper & Bus Savings Comparison:**
  - Users can fine-tune their exact mileage (`kmPerLitre`) or custom vehicle name; updating calls `TransitViewModel.setUserVehicle()` and immediately recomputes `rideComparisons`.
  - Automatically computes petrol litres (`distKm / kmPerLitre`) or EV electricity cost and appends an explicit bilingual savings delta against the cheapest Smart City Bus option (e.g., `"0.86 L petrol at 8 km/L — Bus saves ₹69"` / `"— Saves ₹X vs Bus"`).

---

## 4. Routing History & Saved Commutes

**Files:** `data/RouteHistoryStore.kt`, `data/SavedTripsStore.kt`, `ui/TransitViewModel.kt`, `ui/TripsAndBookingScreen.kt`

- **Automatic Local Routing History (`RouteHistoryStore`):**
  - Persists up to `15` deduplicated `RouteHistoryEntry` records in `SharedPreferences` (`logix_route_history`), storing `originId`, `destinationId`, EN/MR place names, `fareSummary`, `durationMinutes`, and `timestampMs`.
  - Re-planning an existing corridor promotes it to the top without creating duplicates; supports 1-tap re-plan and `clear()`.
- **Manual Saved Commutes (`SavedTripsStore`):**
  - Persists bookmarked `SavedTrip` pairs in `SharedPreferences` (`logix_saved_trips`) with `toggle()`, `remove()`, and `isSaved()`.
  - Accessible directly from `UnifiedRouteVoiceBar` (bookmark toggle) and `TripsAndBookingScreen` (list with 1-tap launch/remove + quick local defaults), with live saved-trip count reflected in the `Book` dock pill.

---

## 5. Accessibility Enhancements

**Files:** `data/AccessibilityPrefsStore.kt`, `ui/theme/Theme.kt`, `ui/HomeScreen.kt`, `ui/JourneyDetailScreen.kt`

- **Dedicated Accessibility Preferences (`AccessibilityPrefsStore` / `AccessibilityPrefs`):**
  - Stored locally in `SharedPreferences` (`logix_accessibility_prefs`) with 4 user-controlled toggles:
    - **`largeText`:** Applies `1.18×` typography scaling cleanly across the app (paired with `PlatformTextStyle(includeFontPadding = true)` for Devanagari/Marathi legibility and `tnum` tabular numerals).
    - **`highContrast`:** Boosts card/control borders and high-contrast ink separation on top of the WCAG AAA (`≥ 7:1`) daylight palette in `TransitColors`.
    - **`autoReadSteps`:** Automatically invokes Android TTS (`SpeechController.speakJourney`) to read step-by-step directions aloud upon opening `JourneyDetailScreen`.
    - **`preferDirectOnly`:** Prioritizes direct / zero-transfer routes for commuters who want simpler boarding without interchanges.
- **Honest Step-Free Refusal & Inclusive Guardrails:**
  - When `wheelchairRequired` is enabled and no verified step-free corridor exists, `HonestEmptyStateCard` strictly refuses to fabricate accessibility (`NoJourneyReason.NO_VERIFIED_STEP_FREE`), surfaces the ASCDCL Smart City Bus helpline **`7507953828`** (1-tap dialer in `TripsAndBookingScreen`), and offers a 1-tap `"Turn off step-free"` recovery button.
  - All primary actions meet `48.dp` minimum touch-target sizing, and route cards use `semantics(mergeDescendants = true)` for clean TalkBack announcements.

---

## 6. How to Merge Safely with `main`

To integrate this branch without overwriting a teammate's UI tweaks or Markdown docs (`README.md`, `DEMO_SCRIPT.md`, etc.) on `main`:

### A. Zero-Conflict New Files (Safe to Add Directly)
These files are **100% new** on `ui/production-redesign` and will never conflict with `main`:
- `app/src/main/java/com/logix/transit/domain/RideAndFuelComparator.kt`
- `app/src/main/java/com/logix/transit/data/UserVehicleStore.kt`
- `app/src/main/java/com/logix/transit/data/RouteHistoryStore.kt`
- `app/src/main/java/com/logix/transit/data/AccessibilityPrefsStore.kt`
- `app/src/test/java/com/logix/transit/domain/RideAndFuelComparatorTest.kt`
- `docs/FEATURE_BRANCH_DIFF.md`

### B. Modified Shared Files (Review Diff Carefully During Merge)
- `app/src/main/java/com/logix/transit/data/BookingHandoffs.kt` — additive (`launchRideDeepLink`, `openPlayStore`)
- `app/src/main/java/com/logix/transit/ui/TransitViewModel.kt` — adds `userVehicle`, `rideComparisons`, history, and accessibility state wiring
- `app/src/main/java/com/logix/transit/ui/HomeScreen.kt` — full-bleed map chrome, unified hero pill, segmented objective bar, floating pill dock, accessibility hooks
- `app/src/main/java/com/logix/transit/ui/LinesScreen.kt` — soft-surface corridor cards & search polish
- `app/src/main/java/com/logix/transit/ui/TripsAndBookingScreen.kt` — vehicle/history/accessibility/booking sections
- `app/src/main/java/com/logix/transit/ui/JourneyDetailScreen.kt` & `ui/theme/Theme.kt` — auto-read TTS, large text (`1.18×`), high-contrast styling

### C. Untouched Core & Doc Files (Zero Risk to Teammate Work)
- `README.md`, `DEMO_SCRIPT.md`, `app/src/main/assets/transit/*`, `domain/JourneyPlanner.kt`, `domain/JourneyRanker.kt`, `domain/LocalQueryParser.kt`, `ai/GeminiTransitService.kt` are **not modified** ahead of `02f161c`.

### D. Recommended Safe Merge Commands
```bash
# 1. Fetch latest main without touching your working branch
git fetch origin main

# 2. Rebase or merge origin/main into ui/production-redesign first (never force-push main)
git checkout ui/production-redesign
git merge --no-ff origin/main

# 3. If a teammate edited README.md or any .md file on main, keep theirs cleanly:
# git checkout --ours ... / git checkout --theirs README.md

# 4. Verify unit tests & debug APK build before opening PR into main
./gradlew testDebugUnitTest assembleDebug
```
