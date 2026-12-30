# Logix Transit — Chhatrapati Sambhajinagar

Commuter-first native Android journey planner for Chhatrapati Sambhajinagar (formerly Aurangabad), built with Kotlin, Jetpack Compose, MapLibre Native Android, and the Google GenAI Java SDK (`com.google.genai:google-genai`).

## What It Does
- Turns natural-language travel requests (English, Marathi, or Hinglish; typed or push-to-talk speech) into **2–3 distinct feasible journeys** across Smart City Bus, Walking, and estimated Auto-rickshaw feeders.
- Lets commuters choose their own allowed modes (`Bus`, `Walk`, `Auto`), objective (`Fastest`, `Cheapest`, `Least walk`), departure or arrive-by time, **Travel date**, **Travellers (party size 1–20)** with honest group-fare estimates and an unverified-seating notice (unknown vehicle capacity/group cost when Auto is included; per-person budget limits), walking limit, student concession (published 66.67% slab), step-free accessibility requirement, and an optional preference for routes with fewer matched event signals.
- Surfaces offline **date-aware event advisories** from `crowd-events.json` (e.g., the 12th AIFF at Prozone Mall on Jan 20–24, 2027 corroborated by MGM University's announcement, plus Maharashtra 2027 holiday gazette priors) with qualitative amber map markers, clickable source links, and explicit no-live-density / no-road-closure / no-ETA-guarantee framing.
- Renders selected and alternative corridors on a native **MapLibre OpenGL ES** map backed by free OpenFreeMap `liberty` vector tiles, starting in fast 2D mode for low-end devices with a **1-tap 3D buildings + 48° tilt** toggle.
- Reads an upfront prototype-estimate audio disclaimer followed by estimated step-by-step engine instructions aloud via Android `TextToSpeech` (English / Marathi).
- Works **100% offline** when Gemini is unavailable or no API key is entered (`"AI unavailable. Plan using the form."`).

## Gemini Bounded Intelligence Architecture
- Uses the official **Google GenAI Java SDK** (`com.google.genai:google-genai:2.12.0`) directly from Kotlin (no Firebase, no paid fallback, no embedded API keys).
- Users enter their own free Google AI Studio key at runtime inside the in-app **AI Key** dialog (stored only in local `SharedPreferences` on device, clearable anytime, never committed or packaged).
- **Strict grounding:**
  1. Gemini parses natural-language queries using structured JSON output (`responseMimeType = "application/json"` + `Schema`). Every field (types, numeric bounds, place IDs) is validated locally before reaching the router; unknown constraints remain `null`.
  2. The deterministic local Kotlin engine (`JourneyPlanner` + `JourneyRanker`) computes feasible, causal routes, enforces hard limits (budget, walk, transfers, deadline, verified accessibility), prunes dominated alternatives, and sorts lexicographically without arbitrary minute-vs-rupee blends.
  3. Gemini receives only compact calculated candidate summaries and chooses a `recommendedJourneyId` from that set with a concise tradeoff note. All displayed numbers (ETAs, fares, walk meters, transfers, stop names) come strictly from the deterministic engine.

## Dataset, Sources & Honest Trust Model
Shipped compactly in `app/src/main/assets/transit/` (`stops.json`, `routes.json`, `journey-times.json`, `fares.json`, `places.json`, `crowd-events.json`). See [docs/transit-data-verification.md](docs/transit-data-verification.md) and [docs/event-intelligence.md](docs/event-intelligence.md) for full evidence reconciliation and event-layer rules.
- **12 connected Chhatrapati Sambhajinagar Smart City Bus corridors (24 directional routes):** Prototype corridors `Bus 3 (demo)` through `Bus 43 (demo)` (3, 4, 5, 8, 10, 16, 17, 19, 35, 36, 41, 43) linking Railway Station, CBS, CIDCO, Prozone Mall, Chikalthana Airport, Dr. BAMU, Bibi Ka Maqbara, Aurangabad Caves, Ghati Hospital, MGM/Seven Hill, Aurangpura, Harsul T-Point, Waluj MIDC, Ranjangaon, Daulatabad, and Shendra MIDC.
- **Primary sources & dates:**
  - Municipal Smart City Bus Timetable PDF (15 Aug 2022, `aurangabadmahapalika.org`): historical reference; the prototype route numbers, stop orders and departures do not match this publication and are not verified.
  - Official ASCDCL Smart City Bus portal (`aurangabadsmartcity.in/sb112522820`): distance-based 25-stage fare table (₹5 for 0–2 km, ₹10 for 2.1–8 km, ₹15 for 8.1–14 km, etc.) and published concessions (effective date unconfirmed; Student 66.67%, PwD 75%, Escort 50%). Prototype wait times use separate demo headway assumptions rather than confirmed current timetables.
  - *Maharashtra Times* route update (9 Dec 2026): reported planned new-year network (CIDCO–Ranjangaon 10 min, Phulambri–Bidkin 20 min); not verified current operations.
  - Event advisory sources (`crowd-events.json`): MGM University organizer announcement for the 12th AIFF at Prozone Mall (Jan 20–24, 2027), plus Maharashtra 2027 public-holiday gazette dates paired with historical evidence priors (5 forecast signals + 4 historical-only records that never surface as current alerts).
  - OpenStreetMap (© OpenStreetMap contributors, ODbL) via Overpass/OpenFreeMap: stop and landmark coordinates, shelter tags, and vector map tiles with 3D building heights.
- **Explicit data limitations (never fabricated in UI):**
  - **No simulated live vehicle locations.** Bus wait times are computed from demo headway assumptions; route identifiers, stop sequences, operating windows and frequencies are not confirmed current data (`"Demo corridor estimates. Confirm bus numbers, stops and times with Chalo or the operator."`).
  - **Date-aware event advisories & group travel:** Event markers are qualitative location symbols only—no measured crowd density, road-closure inference, ETA alteration, or guaranteed crowd-free route. Group size (`1–20`) shows per-person bus fare estimates (not bookings; unverified seat availability) and flags unknown vehicle capacity/group cost whenever an Auto leg is included.
  - **Stop-to-stop intermediate timings** are road-distance estimates (~20 km/h urban bus speed) not calibrated to verified current timetables and explicitly flagged `estimated = true`.
  - **Auto-rickshaw fares & durations** are explicitly labelled estimates (not live metered or aggregator quotes).
  - **Wheelchair / step-free accessibility:** 0/52 OSM stops in Chhatrapati Sambhajinagar carry verified `wheelchair` tags and municipal timetables do not guarantee step-free ramp availability per route. Every stop and vehicle is honestly marked `UNKNOWN`. When a commuter enables **Step-free**, the planner refuses to silently pass unverified routes and displays **"No verified step-free journey"** with manual verification guidance (Smart City Bus helpline `7507953828`).

## Prior Work & Code Reuse Disclosure
- Architectural reference only: inspected our prior TypeScript/Next.js freight repository (`rajofearth/logix`) for geographic Haversine helpers, candidate-leg presentation, and casing+fill route map highlighting patterns.
- **Built fresh during this event (100% new Kotlin/Android implementation):** all Kotlin domain models, pure-JVM passenger transit routing engine, Pareto non-dominated ranker, Chhatrapati Sambhajinagar dataset, Google GenAI SDK integration & schema validator, MapLibre OpenGL ES integration with OpenFreeMap 3D buildings, Jetpack Compose UI, bilingual EN/मराठी localization, Android SpeechRecognizer/TextToSpeech, and unit tests. All freight, cargo, fuel, air/train cargo, and arbitrary linear scoring weights were discarded.

## Build, Run & Verified Metrics
Requirements: JDK 17 or 21, Android SDK (`compileSdk 37`, `minSdk 26`).

- **Verified metrics:** 31 unit/integration tests passing, **24.1 MB** R8 release APK, **683 ms** cold start and **109.3 MB** Total PSS measured on Realme RMX3868.

```bash
# Run pure-Kotlin routing & Gemini validation unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Install to connected Android device over ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Judge Demo Scenarios
1. **Student budget vs. reduced walking tradeoff:** Railway Station → Prozone Mall (compare `Cheapest` + `Student` bus option vs `Least walk` Bus + Auto estimate).
2. **Direct bus:** Railway Station → CIDCO (Route 4) or CBS → Airport (Route 43).
3. **Transfer journey:** Waluj / Ranjangaon → Airport (Route 19 + Route 43 via CIDCO).
4. **Budget limit:** Tight `₹5` cap on a multi-stage trip → honest budget rejection.
5. **Late arrival / after service hours:** Depart at `23:30` or tight `Arrive by` deadline → honest no-connection result.
6. **Wheelchair / step-free required:** Toggle `Step-free` → honest `"No verified step-free journey"` with helpline `7507953828`.
7. **Gemini parsing & offline fallback:** Enter a natural-language query with a free AI Studio key to see structured parsing + grounded journey ID recommendation (`"AI insight (based on calculated options)"`); clear/invalidate key to verify `"AI unavailable. Plan using the form."` offline continuity.
8. **Date-aware event advisory & group travel:** Plan Railway Station → Prozone Mall with `3` travellers on `2027-01-21` to see the 12th AIFF forecast advisory, qualitative amber marker, MGM University source link, and honest group-fare/unverified-seating notice; switch the travel date to an unrelated date (`2026-12-30`) to verify no event alert is shown.
