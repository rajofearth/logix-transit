# Logix Transit

Android trip planner for Chhatrapati Sambhajinagar. Choose a pickup or allow location, then type or speak a destination. Compare travel time and estimated cost, including fuel for a vehicle you add in Profile. Tap Bus times to search the timetable.

The [ASCDCL timetable](https://aurangabadsmartcity.in/sb112522820) supplies first and last terminal departures and service intervals. Only matching local corridors are used for planning. Intermediate stops, travel times and ride prices are estimates. The app has no live bus or provider fare feed. Road routing uses a limited local graph derived from OpenStreetMap contributors (ODbL). Satellite imagery needs internet.

Run `.\gradlew.bat :app:assembleDebug` with JDK 17 and the Android SDK. Gemini is optional. Enter a personal key on the device for development only. The login is a local demo.
