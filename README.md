# Logix Transit — Chhatrapati Sambhajinagar

Commuter-first native Android journey planner for Chhatrapati Sambhajinagar (formerly Aurangabad), built with Kotlin, Jetpack Compose, MapLibre Native Android, and the Google GenAI Java SDK (`com.google.genai:google-genai`).

## What It Does
- Turns natural-language travel requests (English, Marathi, or Hinglish; typed or push-to-talk speech) into **2–3 distinct feasible journeys** across Smart City Bus, Walking, and estimated Auto-rickshaw feeders.
- Lets commuters choose their own allowed modes (`Bus`, `Walk`, `Auto`), objective (`Fastest`, `Cheapest`, `Least walk`), departure or arrive-by time, budget cap, walking limit, student concession (official 66.67% slab), and step-free accessibility requirement.
- Renders selected and alternative corridors on a native **MapLibre OpenGL ES** map backed by free OpenFreeMap `liberty` vector tiles, starting in fast 2D mode for low-end devices with a **1-tap 3D buildings + 48° tilt** toggle.
- Reads estimated step-by-step engine instructions aloud via Android `TextToSpeech` (English / Marathi).
- Works **100% offline** when Gemini is unavailable or no API key is entered (`"AI unavailable. Plan using the form."`).

## Gemini Bounded Intelligence Architecture
- Uses the official **Google GenAI Java SDK** (`com.google.genai:google-genai:2.12.0`) directly from Kotlin (no Firebase, no paid fallback, no embedded API keys).
- Users enter their own free Google AI Studio key at runtime inside the in-app **AI Key** dialog (stored only in local `SharedPreferences` on device, clearable anytime, never committed or packaged).
- **Strict grounding:**
  1. Gemini parses natural-language queries using structured JSON output (`responseMimeType = "application/json"` + `Schema`). Every field (types, numeric bounds, place IDs) is validated locally before reaching the router; unknown constraints remain `null`.
  2. The deterministic local Kotlin engine (`JourneyPlanner` + `JourneyRanker`) computes feasible, causal routes, enforces hard limits (budget, walk, transfers, deadline, verified accessibility), prunes dominated alternatives, and sorts lexicographically without arbitrary minute-vs-rupee blends.
  3. Gemini receives only compact calculated candidate summaries and chooses a `recommendedJourneyId` from that set with a concise tradeoff note. All displayed numbers (ETAs, fares, walk meters, transfers, stop names) come strictly from the deterministic engine.

## Dataset, Sources & Honest Trust Model
Shipped compactly in `app/src/main/assets/transit/` (`stops.json`, `routes.json`, `journey-times.json`, `fares.json`, `places.json`):
- **12 connected Chhatrapati Sambhajinagar Smart City Bus corridors (24 directional routes):** Routes 3, 4, 5, 8, 10, 16, 17, 19, 35, 36, 41, and 43 linking Railway Station, CBS, CIDCO, Prozone Mall, Chikalthana Airport, Dr. BAMU, Bibi Ka Maqbara, Aurangabad Caves, Ghati Hospital, MGM/Seven Hill, Aurangpura, Harsul T-Point, Waluj MIDC, Ranjangaon, Daulatabad, and Shendra MIDC.
- **Primary sources & dates:**
  - Municipal Smart City Bus Timetable PDF (15 Aug 2022, `aurangabadmahapalika.org`): historical reference; the prototype route numbers, stop orders and departures do not match this publication and are not verified.
  - Official ASCDCL Smart City Bus portal (`aurangabadsmartcity.in/sb112522820`): distance-based 25-stage fare table (₹5 for 0–2 km, ₹10 for 2.1–8 km, ₹15 for 8.1–14 km, etc.), published concessions (effective date unconfirmed) (Student 66.67%, PwD 75%, Escort 50%), and headways.
  - *Maharashtra Times* route update (9 Dec 2026): reported planned new-year network (CIDCO–Ranjangaon 10 min, Phulambri–Bidkin 20 min); not verified current operations.
  - OpenStreetMap (© OpenStreetMap contributors, ODbL) via Overpass/OpenFreeMap: stop and landmark coordinates, shelter tags, and vector map tiles with 3D building heights.
- **Explicit data limitations (never fabricated in UI):**
  - **No simulated live vehicle locations.** Bus wait times are computed from demo headway assumptions; route identifiers, stop sequences, operating windows and frequencies are not confirmed current data.
  - **Stop-to-stop intermediate timings** are road-distance estimates (~20 km/h urban bus speed) not calibrated to verified current timetables and explicitly flagged `estimated = true`.
  - **Auto-rickshaw fares & durations** are explicitly labelled estimates (not live metered or aggregator quotes).
  - **Wheelchair / step-free accessibility:** 0/52 OSM stops in Chhatrapati Sambhajinagar carry verified `wheelchair` tags and municipal timetables do not guarantee step-free ramp availability per route. Every stop and vehicle is honestly marked `UNKNOWN`. When a commuter enables **Step-free**, the planner refuses to silently pass unverified routes and displays **"No verified step-free journey"** with manual verification guidance (Smart City Bus helpline `7507953828`).

## Prior Work & Code Reuse Disclosure
- Architectural reference only: inspected our prior TypeScript/Next.js freight repository (`rajofearth/logix`) for geographic Haversine helpers, candidate-leg presentation, and casing+fill route map highlighting patterns.
- **Built fresh during this event (100% new Kotlin/Android implementation):** all Kotlin domain models, pure-JVM passenger transit routing engine, Pareto non-dominated ranker, Chhatrapati Sambhajinagar dataset, Google GenAI SDK integration & schema validator, MapLibre OpenGL ES integration with OpenFreeMap 3D buildings, Jetpack Compose UI, bilingual EN/मराठी localization, Android SpeechRecognizer/TextToSpeech, and unit tests. All freight, cargo, fuel, air/train cargo, and arbitrary linear scoring weights were discarded.

## Build & Run
Requirements: JDK 17 or 21, Android SDK (`compileSdk 37`, `minSdk 26`).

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
7. **Gemini parsing & offline fallback:** Enter a natural-language query with a free AI Studio key to see structured parsing + grounded journey ID recommendation; clear/invalidate key to verify `"AI unavailable. Plan using the form."` offline continuity.
