# Logix Transit — 3-Minute Judge Demo Script

**Event:** AI Build Day 2026 (Chhatrapati Sambhajinagar)  
**Targets:** Best Overall Solution & Best Use of the Google Gemini API  
**App:** `Logix Transit` (`com.logix.transit`) — Kotlin, Jetpack Compose, MapLibre OpenGL ES, `com.google.genai` SDK

---

## Pre-Demo Checklist (T-2 min)

- Phone unlocked, brightness up, Do Not Disturb on.
- App installed and cold-launched once; map cached/loaded on **2D** mode.
- Language set to **EN** (`EN` / `मराठी` toggle visible).
- Free Google AI Studio API key pasted into **Gemini API key** dialog and saved (`AI key saved. AI planning on.`).
- Keep backup offline form ready in case venue Wi-Fi drops.

---

## Timed Live Demo (3:00 Total)

### 0:00 – 0:15 | Hook
> "Every commuter app in Chhatrapati Sambhajinagar either fakes live bus dots or gives you one route with no real constraints. Logix Transit runs a deterministic local routing engine with bounded Gemini intelligence on top—so the AI understands how people actually talk, without ever inventing a fare, stop, or route."

- Point to the live MapLibre 2D map and dataset honesty badge (`"Demo corridor estimates. Confirm bus numbers, stops and times with Chalo or the operator."` — zero simulated live GPS dots).

---

### 0:15 – 0:45 | 1. Natural-Language Gemini Query (English / Hinglish / Marathi)
**Say:** "I'll ask in natural Hinglish—or English or Marathi—using a free runtime AI Studio key entered inside the app. Zero hardcoded secrets, no Firebase, no billed backend."

**Tap sequence:**
1. Tap **"Where do you want to go?"** (or the mic icon **"Speak your trip"** for push-to-talk).
2. Type (or speak): `station se prozone mall student bus sasta`  
   *(alt Marathi: `रेल्वे स्टेशन ते प्रोझोन मॉल स्वस्त विद्यार्थी बस`)*
3. Tap **"Ask AI / Plan"**.
4. Point out:
   - Gemini returns **structured JSON** (validated locally for types, bounds, and place IDs; unknown constraints stay `null`).
   - Our local Kotlin engine computes the feasible routes.
   - The **"AI insight (based on calculated options)"** card picks a `recommendedJourneyId` strictly from the engine's calculated candidates.

---

### 0:45 – 1:10 | 2. Same-City Tradeoff: Student Budget vs. Least Walk
**Say:** "Same origin and destination—Railway Station to Prozone Mall—different commuter priorities. We never hide tradeoffs inside a magic score."

**Tap sequence:**
1. Keep **From:** `Railway Station` → **To:** `Prozone Mall`.
2. Ensure **Cheapest** + **Student** (published **66.67%** concession slab; effective date unconfirmed) are active → show the bus fare estimate (**Official slab est.**) and honest `Bus X (demo)` corridor badge.
3. Tap **Least walk** (with **Auto (est.)** enabled) → compare the **Bus + Auto** option.
4. Point out the explicit label **"Auto est."** and note: "Auto fares and durations are clearly marked as estimates, never fake metered quotes."

---

### 1:10 – 1:40 | 3. Group Travel + Date-Aware Event Advisory (12th AIFF at Prozone Mall)
**Say:** "Planning a group outing on a festival date? Our offline event layer warns on dated public announcements without fabricating live crowds."

**Tap sequence:**
1. Keep **From:** `Railway Station` → **To:** `Prozone Mall`, set **Travellers** to `3` (supports `1–20`) and check **Travel date** `2026-12-30` → tap **"Plan"** → note **no event alert** on an unrelated date, plus the honest per-person group fare estimate and **unverified seating** note (and unknown auto capacity/group cost when Auto is included).
2. Change **Travel date** to `2027-01-21` → tap **"Plan"** → show the **12th AIFF at Prozone Mall (Jan 20–24, 2027)** forecast advisory and qualitative amber map marker.
3. Open details to show the clickable **MGM University** organizer announcement link and honest notice: **no live density, road-closure, or arrival-time guarantee**, and **no seat availability claim**.

---

### 1:40 – 2:05 | 4. Transfer Corridor + MapLibre Live Polyline + 1-Tap 3D Buildings
**Say:** "Now a cross-city industrial transfer: Waluj or Ranjangaon to Chikalthana Airport via CIDCO."

**Tap sequence:**
1. Set **From:** `Waluj` (or `Ranjangaon`) → **To:** `Airport`.
2. Tap **"Plan"** → show the direct/transfer legs (e.g., `Bus 19 (demo)` + `Bus 43 (demo)` via CIDCO, explicitly labelled as demo corridor estimates).
3. Tap a journey card to highlight the animated corridor polyline on the native MapLibre map.
4. Tap **"3D"** toggle → show **OpenFreeMap** 3D extruded buildings with 48° camera tilt.
5. Mention: "It boots in lightweight 2D mode on low-end phones, then switches to 3D in one tap."

---

### 2:05 – 2:20 | 5. Honest Accessibility Refusal
**Say:** "Most hackathon apps mark routes wheelchair-friendly with no proof. We checked OpenStreetMap: 0 of 52 stops in Chhatrapati Sambhajinagar carry verified wheelchair tags."

**Tap sequence:**
1. Toggle **"Step-free"** ON.
2. Tap **"Plan"**.
3. Show the refusal: **"No verified step-free journey"** + **ASCDCL helpline `7507953828`** + prompt **"Turn off Step-free filter to view unverified routes"**.
4. Toggle **"Step-free"** back OFF.

---

### 2:20 – 2:35 | 6. Hard Constraints Refusal (Budget + Late Night)
**Say:** "Hard constraints are actually hard."

**Tap sequence:**
1. Set **Budget** to `₹5` on a multi-stage trip → tap **"Plan"** → honest **"No journey found"** budget rejection.
2. Clear Budget; tap **"Depart at"** → **"Choose time"** → **"Custom time"** → `23:30` → tap **"Plan"** → honest after-hours refusal.

---

### 2:35 – 3:00 | 7. Offline / Quota Fallback + Android TTS Read Aloud
**Say:** "No key, dead Wi-Fi, or exhausted quota? The planner never breaks."

**Tap sequence:**
1. Open the **Gemini API key** dialog → tap **"Clear key"**.
2. Tap **"Ask AI / Plan"** → show **"AI unavailable. Plan using the form."**
3. Tap **"Plan"** (runs 100% offline with the local Kotlin engine).
4. Tap **"Steps & Audio"** → tap **"Read aloud"** → let Android `TextToSpeech` speak the upfront **audio disclaimer** (demo corridor estimates—confirm bus numbers, stops and times with Chalo or the operator) before the estimated step-by-step instructions (stop after 1 sentence with **"Stop reading"**).

**Close:**
> "Honest prototype framing, bounded Gemini intelligence, offline date-aware advisories, zero hardcoded secrets, and full offline continuity."

---

## Judge Q&A Cheat Sheet

| Question | Crisp Answer |
| --- | --- |
| **Why do you call the bus network a prototype / demo estimate instead of a live timetable?** | See `docs/transit-data-verification.md`: this is an offline functional prototype, not a verified current timetable. The 12 corridor pairs (24 directions) are illustrative route and service-window assumptions using headway estimates (exact departure arrays were removed), labelled `Bus X (demo)` in the UI with `"Demo corridor estimates. Confirm bus numbers, stops and times with Chalo or the operator."` Sources are reconciled honestly: the Aug 15, 2022 municipal PDF (`aurangabadmahapalika.org`) provides historical stop orders/terminal times that do not safely join by route number to the prototype; the undated ASCDCL portal (`aurangabadsmartcity.in/sb112522820`) supplies the 25-stage adult/child fare table (we fixed 6 bundled child bands) and published concessions (Student 66.67%, PwD 75%, Escort 50%, effective date unconfirmed); and the Dec 9, 2026 *Maharashtra Times* article reports a planned new-year expansion (e.g., 10-min CIDCO–Ranjangaon vs older 74-min baseline) not confirmed operating. We disclose the oldest source date in the UI and flag intermediate timings as estimates. |
| **How does the event advisory & group-size layer stay honest?** | See `docs/event-intelligence.md`: `crowd-events.json` runs 100% offline and deterministically with 5 forecast signals (scheduled 12th AIFF at Prozone Mall Jan 20–24, 2027 corroborated by MGM University's organizer announcement + 4 Maharashtra 2027 public-holiday calendar-plus-past-evidence priors) and 4 historical-only records (never surfaced as current alerts). Map markers are qualitative location symbols only—no measured crowd density, road-closure inference, ETA alteration, or seat-availability claim. For 1–20 travellers, bus itineraries show per-person fare estimates (not bookings; unverified seating) and auto itineraries explicitly flag unknown vehicle capacity/group cost. No raw text, medical info, or location is sent to a model. |
| **How do you guarantee Gemini never hallucinates routes or fares?** | Using `com.google.genai:google-genai:2.12.0`, Gemini runs in two bounded stages only: (1) structured JSON query parsing (`responseMimeType = "application/json"` + `Schema`) validated locally before routing, and (2) choosing `recommendedJourneyId` from compact calculated candidate summaries (`"AI insight (based on calculated options)"`). Every ETA, fare, walk distance, transfer count, and stop name displayed to the user comes strictly from the deterministic Kotlin engine (`JourneyPlanner` + `JourneyRanker`). |
| **How do you keep it fast on low-end Android phones?** | MapLibre Native Android runs on OpenGL ES with lightweight OpenFreeMap `liberty` vector tiles, starting in **2D** mode by default to save GPU/RAM. 3D buildings and 48° tilt are opt-in via a 1-tap toggle. Routing runs on-device in pure Kotlin over compact JSON assets in `app/src/main/assets/transit/`. Verified on a Realme RMX3868: **683 ms** cold start, **109.3 MB** Total PSS, and **24.1 MB** R8 release APK (reproducible via `scripts/verify_on_device.ps1`). |
| **What code was reused from prior work (`logix`)?** | Architectural reference only from our prior TypeScript/Next.js freight repo (`rajofearth/logix`): Haversine math concept, candidate-leg presentation, and casing+fill route highlighting. 100% of this Android app (Kotlin domain models, passenger routing engine, Pareto ranker, city dataset, GenAI SDK integration, MapLibre 3D integration, Compose UI, EN/मराठी localization, TTS/Speech, tests) was written fresh for this event. All freight/cargo logic and arbitrary weights were discarded. |
| **Are API keys safe?** | Yes. No API key is bundled in code, assets, or `BuildConfig`. Users paste their own free Google AI Studio key at runtime; it is stored only in local on-device `SharedPreferences` and can be cleared in one tap. |
| **Why don't you show live bus GPS dots?** | Chhatrapati Sambhajinagar does not expose a verified public real-time GTFS-RT feed (and we do not consume a Chalo feed). Rather than fabricate motion, wait times use demo headway estimates and the UI prompts commuters to confirm bus numbers, stops and times with Chalo or the operator. |
