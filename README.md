# Logix Transit

Android trip planner for Chhatrapati Sambhajinagar. Choose a pickup or allow location, then type or speak a destination. Compare travel time and estimated cost, including fuel for a vehicle you add in Profile. Tap Bus times to search the timetable.

The [ASCDCL timetable](https://aurangabadsmartcity.in/sb112522820) supplies first and last terminal departures and service intervals. Only matching local corridors are used for planning. Intermediate stops, travel times and ride prices are estimates. The app has no live bus or provider fare feed. Road routing uses a limited local graph derived from OpenStreetMap contributors (ODbL). Satellite imagery needs internet.

Run `.\gradlew.bat :app:assembleDebug` with JDK 17 and the Android SDK. Gemini is optional. Enter a personal key on the device for development only. The login is a local demo.

## Compare ride fares

Choose a route, tap **Set up fare comparison**, review the disclosure and enable **Logix ride comparison** in Android Accessibility. Tap **Compare now** to open installed Uber, Rapido and Ola apps in sequence. The service reads visible text during the scan. It never presses booking buttons, saves screenshots or sends extracted text to a server.

Uber and Ola receive both endpoints. Rapido receives the destination and may use your current pickup. Ola booking links require a partner identifier. Only rank offers after checking both endpoints. Times appear only when explicitly labeled. Quotes expire after two minutes. An app may require login or hide the listing. The feature needs on-device validation and Google Play accessibility declaration review before distribution.
