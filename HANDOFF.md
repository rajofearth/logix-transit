# Logix Transit — Handoff

Continue from here. This supersedes older swarm notes in the previous thread.

## Repo / branch state

- Local branch: `main`, tracking `origin/rushi/commuter-ui` (pushes go to `rushi/commuter-ui`, **not** `origin/main`).
- Last pushed commits: `bc6de50` (visible ride-quote comparison), `b59c71d` (remove synthetic quotes), `e180a7a` (device location/clock), `e2d13e5` (modern UI + route U-turn fixes).
- This handoff commit also includes the in-progress `RideQuotePanel.kt` UI rewrite that was dirty in the working tree. It was committed **unverified** at the user's request ("don't run anything, just commit and push") — run tests first thing (see Next steps).
- `origin/main` has separate work from `rajofearth` (`79fa164..02f161c`, incl. `ui/production-redesign` line). Do **not** merge/rebase unless the user asks.

## What the app is

Android (Kotlin/Compose/MapLibre) trip planner for Chhatrapati Sambhajinagar (CSN). 3 pages: Home (map + draggable sheet), Active Trip, Profile. Login is a local demo with autofilled dummy data (`Rushi` / `+91 9876543210`) and a short "Signing in…" hold.

## Already done (verify, don't redo)

- Route polyline U-turn/loop bug fixed: all 24 corridors cleaned in `app/src/main/assets/transit/routes.json`; `JourneyPlanner` uses continuous segment-projection slicing. Route geometry tests exist.
- Actual device location (GPS pickup) and current device time — no hardcoded 9 AM / Railway Station default.
- CSN bus data: 56 published directional timetable entries from ASCDCL; only endpoint-matching corridors used for planning. Intermediate stops/times and ride prices are clearly labelled estimates. No live bus feed exists.
- Satellite view (Esri imagery under route lines) + 3D buildings toggle in `TransitMapView.kt`.
- Unified premium palette (Obsidian + Porcelain + Signature Teal), custom `CommuterAvatar`, `ProviderLogos.kt` (Smart City Bus, Ola Auto, Rapido, Uber, Walk, Flight IXU) shown next to prices.
- Bottom sheet is finger-draggable with detents (Expanded / Balanced / Full-Map).
- No Google Maps external redirect. Everything stays in-app; external opens only for Ola/Rapido/Uber/Flights.
- Local road routing: offline OSM-derived graph, turn-penalised A* (`RoadNetworkRouter`), Douglas-Peucker + corner rounding so Walk/Auto/vehicle legs follow real streets instead of squiggles.
- `RideAndFuelComparator`: Smart City Bus vs own vehicle (petrol/EV fuel cost) vs Rapido vs Uber Auto vs Ola Auto vs Cab, cheapest-first with duration ranges. `UserVehicleStore`, `RouteHistoryStore`, `AccessibilityPrefsStore` exist.
- Onboarding: interactive 2-step MVP explainer + Maharashtra vehicle picker during login/onboarding. If no personal vehicle registered, app behaves as before.
- Gemini: raw journey IDs stripped from prose; Gemini only parses language and picks among locally calculated options — it never invents fares/routes.
- Festival/event layer: dated advisories (e.g. 12th AIFF at Prozone Mall, Jan 20–24 2027) shown qualitatively; no fabricated closures/crowd data. See `DEMO_SCRIPT.md` and `docs/event-intelligence.md`.
- Voice: Android TTS read-aloud exists; speech-to-text via recognizer. A Gemini API key was pasted in the old thread — **never commit it; advise the user to rotate it**. Keys are entered on-device only (`SharedPreferences`).

## USP: live ride-price comparison (the fragile part)

- There is **no provider API access** (Ola deep links need a partner token; Uber/Rapido expose no public fare API). Fabricated prices were removed — do not re-add invented fares/ETAs.
- Working approach: one-time Android Accessibility service ("Logix ride comparison", must be enabled by user under Downloaded apps/Installed services). Tap **Compare rides/now** → Logix opens Uber, Rapido, Ola in sequence with pickup+destination (Uber/Ola both endpoints; Rapido destination only, it picks pickup), reads **visible** fare text locally in memory, never books, never saves screenshots, never sends text to a server. Quotes expire after 2 minutes.
- Verified on the user's Realme RMX3868: Uber and Rapido listings readable with real fares/waits/trip times. Ola opened but did not produce a quote in the last check (stopped at its "Confirm Location" pickup screen — needs the flow to handle that screen).
- Unverified quotes (pickup/destination not confirmed in that app) must stay visually separate from route-verified ones. Never rank unverified fares as if matched.

## Immediate next steps (user's last complaints, in order)

1. **Run tests/build first** — `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` (JDK 17). Last known good at `bc6de50`: 63 tests passed. The dirty `RideQuotePanel.kt` rewrite bundled in this commit is unverified.
2. **Fix the Home UI regression** — user rejected the current look: "the previous UI was great, you could have just modified it a little." Restore the compact route-card design from before the comparison panel changes; keep the comparison on top of the sheet (USP must be visible without scrolling) but styled like the old cards, not a text-heavy debug list.
3. **Remove debug-sounding UI** — no "Confirm" / "Confirm wrong" / route-match-check dialogs in the production UI. The uncommitted `RideQuotePanel` rewrite already deletes the old confirm dialog; finish that direction (unverified fares labelled plainly, e.g. "Pickup may differ").
4. **Departure-time / bus-times design** — vague text buttons are not acceptable. Show, per bus option: next departure time, boarding stop (reachable from user's actual location), arrival at destination. If no bus is reachable in time, don't offer it. Bus 23 was appearing repeated 3× on one screen — dedupe options.
5. **Finish the 3-app scan check on device** — user enabled Accessibility. Re-run: Railway Station → Prozone Mall (and GPS pickup → Prozone). Ola must either return a fare or show "Fare unavailable" honestly. Rapido pickup is unconfirmed by design — keep labelled.
6. **Information hierarchy** — comparison/prices at top of sheet; selected bus + pickup stop + departure above the details, not buried below.

## Pending approvals (asked user, no answer yet)

From `origin/ui/production-redesign`, **not yet migrated** — migrate only with user approval:

1. `SavedTripsStore` — manual starred/bookmarked From→To trips in Profile.
2. Extra handoffs: Chalo, IRCTC/UTS, MSRTC ST Bus.
3. ASCDCL fare-slab reference card (₹5/₹10/₹15) in Profile.
4. `LinesScreen` — searchable directory of all 24 corridors (as sheet/modal, keep 3-page limit).

## Hard rules

- No hallucinated prices, ETAs, waits, timetables, or live bus positions. Unavailable = say unavailable.
- Actual device location and clock only. No simulated/hardcoded defaults.
- No Google Maps redirect; navigation stays in-app. External opens only for ride/flight providers.
- Never commit API keys or secrets.
- Keep committing/pushing incrementally so work is visible from other computers.
- Build: `.\gradlew.bat :app:assembleDebug`; install on device with `adb install`. Device: Realme RMX3868.
