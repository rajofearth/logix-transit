# Transit evidence reconciliation — 30 Dec 2026

**Status:** offline functional prototype, not a verified current timetable. The 12 corridor pairs (24 directions) bundled in the existing Android graph are retained as illustrative route and service-window assumptions. Their original route numbers, ordered stops, first/last departure times and terminal departure arrays cannot be confirmed from available published sources. We removed exact departure arrays and switched to headway estimates; verify the actual service before travelling. No invented live feed or current closure.

## Source checks

- [ASCDCL Smart City Bus portal](https://aurangabadsmartcity.in/sb112522820), 28 route pairs and 25-stage fare table, undated. Its summary and fare maximum conflict with its own tables; use those tables as historical published evidence, not proof of current service.
- [Municipal timetable 15 Aug 2022](https://www.aurangabadmahapalika.org/assets/300/2022/12/mediafiles/SMART_CITY_BUS_TIMETABLE_-_15_Aug_2022_%281%29.pdf): historical stop orders and terminal times; no safe match by route number to current prototype.
- [9 Dec 2026 Maharashtra Times](https://maharashtratimes.com/maharashtra/aurangabad/two-hundred-new-smart-city-buses-to-run-in-chhatrapati-sambhajinagar/articleshow/136580818.cms): reported planned new-year service expansion; not confirmed operating at the time of the hackathon.
- [Chalo city coverage](https://chalo.com/cities): commuters can check service with operator/Chalo where available. This app does not consume a Chalo feed.

Examples: the published portal lists #3 Harsul T Point–Railway Station; prototype calls its corridor #19. Published #19 is Chikalthana–Ranjangaon. Published #35 connects CIDCO–CBS; the prototype uses #35 for CBS–Shendra–Karmad. These are not safe joins. Official route #18's reverse first and last bus both read 08:55, so that direction is ambiguous. The older CIDCO–Ranjangaon baseline is 74-minute frequency; the 9 Dec new-year plan reports 10-minute frequency. Do not overwrite the baseline with a planned and undated service window.

## Verified fare correction

All 25 published adult bands matched; six bundled child values were ₹5 higher than the official table:
- Stages 14–15: ₹15
- Stages 18–19: ₹20
- Stages 24–25: ₹25

Child fare bands are reference data, not a child-specific fare calculator; existing planner computes adult or selected student-concession estimates. Concession and tariff effective dates remain unconfirmed. No group seat availability claim.

## Event context

Five forecast signals (one scheduled AIFF and four calendar-plus-past-evidence forecasts), four historical-only records. Place IDs are matched to the bundled catalogue; approximate POIs corroborated by [ASCDCL EOI](https://aurangabadsmartcity.in/assets/career/Invitation_for_EOI_Final_16Jul2025.pdf#page=4). [MGM University's event announcement](https://mgmu.ac.in/news-list/12th-aiff-announces-indian-competition-selections) confirms 20–24 Jan 2027 festival at Prozone Mall. Forecast radius and weights are heuristics. No measured density, exact traffic delay, live closures or guaranteed safer route. Rank only the candidates the planner generates.

## Verification

Goose's original patch applies cleanly to base 3fa3d995; nine seed records resolve to existing place IDs. Android Gradle test/build could not start in the isolated cloud (Gradle 9.6.0 distribution unavailable; Android SDK absent). Run the full unit suite and assembleDebug on a configured development machine before merging.