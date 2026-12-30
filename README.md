# Logix Transit — Chhatrapati Sambhajinagar

Commuter-first native Android journey planner for **Chhatrapati Sambhajinagar**, built with **Kotlin**, **Jetpack Compose**, **MapLibre OpenGL ES (2D/3D OpenFreeMap)**, and the **Google GenAI Java SDK** (`com.google.genai`).

Designed to be simple enough for any rider—from daily students to first-time smartphone users—combining a clean **3-page mobility workflow** with a deterministic local routing engine and bounded Gemini AI.

---

## What We're Cooking (3-Page Commuter Workflow)

1. **Quick Demo Login (`LoginScreen`)**
   - Clean zero-clutter entry with pre-filled editable demo credentials (`Rushi` / `+91 9876543210`), brief signing-in transition, EN / मराठी toggle, and local on-device session storage (no backend required).
2. **Full-Screen Map, Voice & Guided Trip Flow (`HomeScreen` + `JourneyDetailScreen`)**
   - **Voice-First & Icon-First Search:** Tap the mic or type naturally in English, Hinglish, or Marathi (e.g., *"I want to go from my location to Prozone Mall"* — including phonetic aliases like *"Frozen Mall"* and *"aeroplane / flight"* for IXU Airport), or pick from quick mode tiles (**Bus · Auto/Cab · Walk · Flight IXU**) and popular places.
   - **Simple Tradeoff Filters:** Segmented **Cheapest**, **Comfortable** (least walking), and **Fastest** controls, plus an expandable **More** drawer for travel date, group size (`1–20`), student concession (`66.67%` slab), step-free check, budget, walk limit, and event-hotspot preference.
   - **Start Trip or Direct App Redirects:** Tap **Start Trip** for visual step-by-step guidance with Android `TextToSpeech` (**Read Aloud** in EN / मराठी), or jump straight into **Ola**, **Rapido**, **Uber**, **Google Maps**, or **Google Flights (IXU)** with pickup & drop pre-populated.
   - **Clean Corridor Polylines:** All 24 directional demo bus corridors cleaned of OSRM U-turn loops and spurs with continuous segment-projection slicing and 1-tap 2D/3D MapLibre buildings.
3. **Minimal Profile (`ProfileScreen`)**
   - Quick saved places, default "My Location" hub selector, auto-read-aloud toggle, Student / Step-free toggles, runtime Gemini AI key dialog (stored only in local `SharedPreferences`), 1-tap ASCDCL helpline call (`7507953828`), and Log out.

---

## Bounded Gemini Intelligence & Honest Trust Model

- **Zero Hallucinated Fares or Routes:** Gemini parses natural language into schema-validated JSON and recommends from engine-calculated options only. All ETAs, fares, walking distances, stops, and transfers come strictly from the local offline Kotlin engine (`JourneyPlanner` + `JourneyRanker`).
- **100% Offline Continuity:** Works without an API key or network via `LocalQueryParser` and bundled JSON assets (`app/src/main/assets/transit/`).
- **Honest Framing (Never Faked):**
  - Bus routes (`Bus X (demo)`) and wait times are offline prototype estimates—confirm actual numbers/stops with Chalo or the operator.
  - Auto fares are explicitly labelled estimates; external **Ola / Rapido / Uber / Flights (IXU)** buttons open the respective apps/search for live pricing and booking.
  - **Step-free accessibility:** 0/52 OSM stops carry verified wheelchair tags, so enabling **Step-free** refuses unverified routes and surfaces the ASCDCL helpline (`7507953828`).
  - **Offline Event Advisories:** Date-aware source-backed notices (e.g., 12th AIFF at Prozone Mall, Jan 20–24, 2027) without fabricating live crowd density or road closures. See [docs/transit-data-verification.md](docs/transit-data-verification.md) and [docs/event-intelligence.md](docs/event-intelligence.md).

---

## Build, Test & Run

Requirements: JDK 17+, Android SDK (`compileSdk 37`, `minSdk 26`).

```bash
# Run all 44 unit & integration tests (routing, Gemini validation, voice queries, geometry integrity)
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Install & verify on a connected Android device over ADB
./scripts/verify_full_workflow_adb.ps1
```

- **Verified Test Suite:** **44 / 44 passing** (`RealDatasetIntegrationTest`, `GeminiValidationTest`, `JourneyPlannerTest`, `CrowdContextTest`, `VoiceWorkflowQueryTest`, `RouteGeometryIntegrityTest`, `WorkflowOptionsTest`).
- **Demo Walkthrough:** See [DEMO_SCRIPT.md](DEMO_SCRIPT.md).
