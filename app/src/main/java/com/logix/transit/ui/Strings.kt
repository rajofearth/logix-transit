package com.logix.transit.ui

import com.logix.transit.domain.AppLanguage

/** Bilingual UI strings (English / Marathi). */
class Strings(val lang: AppLanguage) {
    private val mr get() = lang == AppLanguage.MR
    private fun t(en: String, m: String) = if (mr) m else en

    val appName get() = "Logix Transit"
    val splashTagline get() = t("Every way across the city", "शहरात कुठेही, योग्य मार्गाने")
    val citySubtitle get() = t("Chhatrapati Sambhajinagar", "छत्रपती संभाजीनगर")
    val langEn get() = "EN"
    val langMr get() = "मराठी"
    val switchLanguage get() = t("Switch language to Marathi", "भाषा इंग्रजीत बदला")
    val apiKeySaved get() = t("AI key saved. AI planning on.", "AI की जतन केली. AI नियोजन सुरू.")
    val apiKeyMissing get() = t("No AI key. Offline planner.", "AI की नाही. ऑफलाइन नियोजक.")
    val searchHint get() = t("Where do you want to go?", "तुम्हाला कुठे जायचे आहे?")
    val mic get() = t("Speak your trip", "बोलून सांगा")
    val askAi get() = t("Ask AI / Plan", "AI ला विचारा / योजना")
    val plan get() = t("Plan", "योजना")
    val speakAnyLanguage get() = t("Speak in Hindi, Marathi or English", "मराठी, हिंदी किंवा इंग्रजीत बोला")
    val understanding get() = t("Understanding…", "समजून घेत आहे…")
    val listening get() = t("Listening…", "ऐकत आहे…")
    val stop get() = t("Stop", "थांबवा")
    val cancel get() = t("Cancel", "रद्द करा")
    val micPermissionDenied get() = t("Microphone permission denied. Type your trip instead.", "मायक्रोफोन परवानगी नाकारली. प्रवास टाइप करा.")
    val aiUnavailable get() = t("AI unavailable. Plan using the form.", "AI उपलब्ध नाही. फॉर्म वापरून योजना करा.")
    val origin get() = t("From", "कुठून")
    val destination get() = t("To", "कुठे")
    val swap get() = t("Swap origin and destination", "सुरुवात आणि गंतव्य बदला")
    val clarify get() = t("Which one did you mean?", "तुम्हाला कोणते म्हणायचे आहे?")
    val departAt get() = t("Depart at", "निघण्याची वेळ")
    val arriveBy get() = t("Arrive by", "पोहोचण्याची वेळ")
    val pickTime get() = t("Choose time", "वेळ निवडा")
    val ok get() = t("Set time", "वेळ ठरवा")
    val customTime get() = t("Custom time", "इतर वेळ")
    val bus get() = t("Bus", "बस")
    val walk get() = t("Walk", "चालणे")
    val autoEst get() = t("Auto (est.)", "ऑटो (अंदाजे)")
    val fastest get() = t("Fastest", "जलद")
    val cheapest get() = t("Cheapest", "स्वस्त")
    val leastWalk get() = t("Least walk", "कमी चालणे")
    val stepFree get() = t("Step-free", "पायऱ्यांशिवाय")
    val student get() = t("Student", "विद्यार्थी")
    val any get() = t("Any", "कोणतेही")
    val budget get() = t("Budget", "बजेट")
    val maxWalk get() = t("Max walk", "कमाल चालणे")
    val pickOnMap get() = t("Pick on map", "नकाशावर निवडा")
    val tapMapToPick get() = t("Tap the map to choose a point", "बिंदू निवडण्यासाठी नकाशावर टॅप करा")
    val mapPoint get() = t("Map point", "नकाशावरील बिंदू")
    val map3d get() = "3D"
    val map2d get() = "2D"
    val mapStandard get() = t("Map", "नकाशा")
    val mapSatellite get() = t("Satellite", "सॅटेलाइट")
    val switchMapStyle get() = t("Switch map style", "नकाशा प्रकार बदला")
    val toggle3dDesc get() = t("Toggle 3D buildings and tilt", "3D इमारती आणि झुकाव बदला")
    val recenter get() = t("Recenter map", "नकाशा मध्यभागी आणा")
    val collapseMap get() = t("Collapse map", "नकाशा लहान करा")
    val expandMap get() = t("Expand map", "नकाशा मोठा करा")
    val attribution get() = "© OpenStreetMap / OpenFreeMap"
    val mapAttributionSat get() = "© Esri, Maxar · OpenStreetMap"
    val loading get() = t("Loading transit data…", "परिवहन माहिती लोड होत आहे…")
    val planning get() = t("Planning…", "योजना तयार होत आहे…")
    val results get() = t("Journey options", "प्रवास पर्याय")
    val stepsAudio get() = t("Steps & Audio", "टप्पे आणि ऑडिओ")
    val transfers get() = t("transfers", "बदल")
    val transfer get() = t("transfer", "बदल")
    val walkWord get() = t("walk", "चालणे")
    val est get() = t("Est.", "अंदाजे")
    val autoEstFare get() = t("Auto est.", "ऑटो अंदाजे")
    val officialSlab get() = t("Official slab est.", "अधिकृत स्लॅब अंदाजे")
    val accessUnverified get() = t("Accessibility: Unverified", "सुलभता: पडताळलेली नाही")
    val accessConfirmed get() = t("Accessibility: Confirmed", "सुलभता: पुष्टी")
    val accessNo get() = t("Accessibility: Not accessible", "सुलभता: सुलभ नाही")
    val source get() = t("Source", "स्रोत")
    val verified get() = t("Source checked", "स्रोत तपासला")
    val aiInsight get() = t("AI insight (based on calculated options)", "AI सूचना (गणना केलेल्या पर्यायांवर आधारित)")
    val recommends get() = t("Recommended option", "शिफारस केलेला पर्याय")
    val noJourney get() = t("No journey found", "प्रवास सापडला नाही")
    val helpline get() = t("ASCDCL helpline", "ASCDCL हेल्पलाइन")
    val helplineNumber get() = "7507953828"
    val turnOffStepFree get() = t("Show unverified routes", "पडताळलेले नसलेले मार्ग दाखवा")
    val back get() = t("Back", "मागे")
    val journeyDetails get() = t("Journey steps", "प्रवासाचे टप्पे")
    val readAloud get() = t("Read aloud", "वाचून दाखवा")
    val stopReading get() = t("Stop reading", "वाचन थांबवा")
    val boardAt get() = t("Suggested stop (check)", "सुचवलेला थांबा (तपासा)")
    val getOffAt get() = t("Suggested exit (check)", "सुचवलेले उतरण्याचे ठिकाण (तपासा)")
    val toward get() = t("towards", "दिशा")
    val intermediateStops get() = t("intermediate stops", "मधले थांबे")
    val showStops get() = t("Show stops", "थांबे दाखवा")
    val hideStops get() = t("Hide stops", "थांबे लपवा")
    val wait get() = t("Wait", "प्रतीक्षा")
    val min get() = t("min", "मि.")
    val fare get() = t("Fare", "भाडे")
    val autoWarning get() = t("Estimated fare & time. Negotiate or use meter.", "अंदाजे भाडे आणि वेळ. मीटर किंवा ठरवून घ्या.")
    val walkFrom get() = t("Walk from", "इथून चाला")
    val walkTo get() = t("to", "इथे")
    val autoFrom get() = t("Auto-rickshaw from", "ऑटो इथून")
    val trustTitle get() = t("Data trust & accessibility", "डेटा विश्वास आणि सुलभता")
    val trustNoLive get() = t("Demo corridor estimates. Confirm bus numbers, stops and times with Chalo or the operator.", "नमुना मार्गांचे अंदाज. बस क्रमांक, थांबे व वेळा Chalo किंवा चालकाकडून तपासा.")
    val trustOsm get() = t("Map data © OpenStreetMap contributors (ODbL).", "नकाशा डेटा © OpenStreetMap योगदानकर्ते (ODbL).")
    val datasetDate get() = t("Dataset date", "डेटा तारीख")
    val oldestVerified get() = t("Oldest source date", "सर्वात जुनी स्रोत तारीख")
    val apiKeyTitle get() = t("Gemini API key", "Gemini API की")
    val apiKeyLabel get() = t("Google AI Studio API key", "Google AI Studio API की")
    val apiKeyNote get() = t("A key you add is saved only on this phone. Judge builds include a demo key. Offline planning works without one.", "तुम्ही जोडलेली की फक्त या फोनवर साठवली जाते. परीक्षक आवृत्तीत डेमो की आहे. की शिवायही ऑफलाइन नियोजन चालते.")
    val save get() = t("Save key", "की जतन करा")
    val clear get() = t("Remove key", "की काढा")
    val showKey get() = t("Show key", "की दाखवा")
    val hideKey get() = t("Hide key", "की लपवा")
    val close get() = t("Close", "बंद करा")

    // Login screen
    val loginWelcome get() = t("Welcome to Logix", "लॉजिक्स मध्ये स्वागत")
    val loginSubtitle get() = t("Simple buses, autos & walks in Chhatrapati Sambhajinagar", "छत्रपती संभाजीनगरसाठी सोपा बस, ऑटो आणि पायी प्रवास")
    val loginNameLabel get() = t("Your name", "तुमचे नाव")
    val loginPhoneLabel get() = t("Mobile number (optional)", "मोबाईल नंबर (ऐच्छिक)")
    val loginContinue get() = t("Continue", "पुढे चला")
    val loginQuickGuest get() = t("Quick Demo Login", "झटपट डेमो लॉगिन")
    val loginDemoNote get() = t("Demo login · Saved only on this phone", "डेमो लॉगिन · फक्त या फोनवर जतन")

    // Map Home & Voice-first workflow
    val whereToBig get() = t("Where do you want to go?", "कुठे जायचे आहे?")
    val speakHint get() = t("Tap mic & say \"My location to Prozone Mall\"", "माइक दाबा आणि बोला \"प्रोझोन मॉलला जायचे\"")
    val tapToSpeak get() = t("Speak", "बोला")
    val myLocationLabel get() = t("My Location", "माझे ठिकाण")
    val pickupLabel get() = t("Pickup", "सुरुवात")
    val dropLabel get() = t("Drop", "गंतव्य")
    val quickDestinations get() = t("Popular places", "लोकप्रिय ठिकाणे")
    val chooseYourRide get() = t("Choose how to go", "प्रवास पर्याय निवडा")
    val comfortable get() = t("Comfortable", "आरामदायी")
    val allOptions get() = t("All options", "सर्व पर्याय")
    val moreFilters get() = t("More", "अधिक")
    val startTrip get() = t("Start Trip", "प्रवास सुरू करा")
    val changePlace get() = t("Change", "बदला")
    val bookOnOla get() = t("Book on Ola", "ओला बुक करा")
    val bookOnUber get() = t("Book on Uber", "उबर बुक करा")
    val bookOnRapido get() = t("Book on Rapido", "रॅपिडो बुक करा")
    val openInMaps get() = t("Google Maps", "गुगल मॅप्स")
    val externalRideTitle get() = t("Direct Cab / Auto Booking", "थेट कॅब / ऑटो बुकिंग")
    val externalRideSubtitle get() = t("Opens Ola or Uber with your pickup & drop filled in", "तुमच्या ठिकाणासह ओला किंवा उबर अॅप उघडेल")
    val endTrip get() = t("End Trip", "प्रवास संपवा")
    val activeTripBanner get() = t("Trip started · Follow steps below", "प्रवास सुरू · खालील टप्पे पाळा")
    val stepByStepGuide get() = t("Step-by-step guide", "टप्प्याटप्प्याने मार्गदर्शन")
    val flightOption get() = t("Flight (IXU)", "विमान (IXU)")
    val flightsFromIxu get() = t("Flights from Sambhajinagar (IXU)", "संभाजीनगर (IXU) येथून विमाने")
    val flightsSubtitle get() = t("Airport transfer + live flight search from Chhatrapati Sambhajinagar (IXU)", "विमानतळ प्रवास + छत्रपती संभाजीनगर (IXU) थेट विमान शोध")
    val openFlights get() = t("Search Flights", "विमान शोधा")
    val airportTransferLabel get() = t("Get to IXU Airport", "IXU विमानतळावर जा")

    // Profile screen
    val profileTitle get() = t("Profile", "प्रोफाइल")
    val savedPlaces get() = t("Quick places", "जतन केलेली ठिकाणे")
    val preferences get() = t("Trip settings", "प्रवास सेटिंग्ज")
    val autoReadAloud get() = t("Speak steps automatically", "टप्पे आपोआप वाचून दाखवा")
    val autoReadAloudDesc get() = t("Reads directions aloud when you tap Start", "सुरू केल्यावर लगेच आवाजात मार्गदर्शन देते")
    val defaultPickup get() = t("Saved pickup", "नेहमीचे सुरुवातीचे ठिकाण")
    val callHelpline get() = t("Call Smart City Bus Helpline", "स्मार्ट सिटी बस हेल्पलाइन कॉल करा")
    val logout get() = t("Log out", "लॉग आउट")
    val demoCommuter get() = t("City Commuter", "शहर प्रवासी")

    val hubs: List<Pair<String, String>> get() = listOf(
        "Railway Station" to t("Railway Station", "रेल्वे स्टेशन"),
        "CBS" to t("CBS", "सीबीएस"),
        "CIDCO" to t("CIDCO", "सिडको"),
        "Prozone Mall" to t("Prozone Mall", "प्रोझोन मॉल"),
        "Airport" to t("Airport", "विमानतळ"),
        "Dr. BAMU" to t("Dr. BAMU", "डॉ. बामू"),
        "Ghati Hospital" to t("Ghati Hospital", "घाटी रुग्णालय"),
        "Waluj" to t("Waluj", "वाळूज")
    )

    fun minutes(n: Int) = if (mr) "$n मि." else "$n min"
    fun meters(n: Int) = if (mr) "$n मी" else "$n m"
    fun stopsCount(n: Int) = if (mr) "$n थांबे" else "$n stops"
    fun transferCount(n: Int) = if (mr) "$n बदल" else if (n == 1) "1 transfer" else "$n transfers"
    fun busLabel(no: String) = if (mr) "बस $no (नमुना)" else "Bus $no (demo)"
    fun budgetLabel(v: Int?) = if (v == null) any else "₹$v"
    fun walkLimitLabel(v: Int?) = if (v == null) any else meters(v)

    // Home options sheet
    val compareRides get() = t("Compare rides", "राइडची तुलना करा")
    val refreshFares get() = t("Refresh fares", "पुन्हा तपासा")
    val pickupMayDiffer get() = t("Pickup may differ", "पिकअप वेगळा असू शकतो")
    val fareUnavailable get() = t("Fare unavailable", "भाडे उपलब्ध नाही")
    val openRideApp get() = t("Open", "उघडा")
    val howFareComparisonWorks get() = t("How fare comparison works", "भाडे कसे तपासले जाते?")
    val openSettings get() = t("Open settings", "सेटिंग्ज उघडा")
    val couldNotOpenSettings get() = t("Couldn’t open settings", "सेटिंग्ज उघडता आल्या नाहीत")
    val fareComparisonDisclosure get() = t(
        "When you tap Compare rides, Logix Transit sends pickup and destination to Uber and Ola, and destination to Rapido. It opens those apps one by one behind a Logix progress screen, then comes back. Rapido chooses the pickup. Tap Cancel or leave to stop. No ride is booked.\n\nThe accessibility service reads visible text on ride screens to find fares and times. Logix Transit processes that text locally in memory only.\n\nIn Accessibility settings, find Logix ride comparison under installed or downloaded apps, enable it once, then return here. You can turn it off there anytime.",
        "तुम्ही तुलना सुरू केल्यावर Logix Transit आपोआप उबर व ओलाला पिकअप आणि गंतव्य पाठवते. रॅपिडोला फक्त गंतव्य पाठवते. ही अ‍ॅप्स Logix च्या प्रगती स्क्रीनमागे एकेक करून उघडतात. थांबवण्यासाठी रद्द करा दाबा. बुकिंग होत नाही.\n\nAccessibility सेवेने राइड अ‍ॅपच्या स्क्रीनवरील मजकूर वाचला जातो. तो फक्त फोनच्या तात्पुरत्या मेमरीत वापरला जातो.\n\nसेटिंग्जमध्ये डाउनलोड केलेल्या सेवांमध्ये Logix ride comparison सुरू करा. परत येऊन तुलना करा. सेवा बंद करण्यासाठी त्याच सेटिंग्ज वापरा."
    )
    val departNow get() = t("Now", "आता")
    val resetToNow get() = t("Reset to now", "आताची वेळ")
    val fullTimetable get() = t("Full timetable", "पूर्ण वेळापत्रक")
    val busOptionsTitle get() = t("Buses", "बस")
    val otherWaysTitle get() = t("Walk or auto", "चालणे किंवा ऑटो")
    val yourVehicleTitle get() = t("Your vehicle", "तुमचे वाहन")
    val estimatedShort get() = t("Est.", "अंदाजे")
    val arriveWord get() = t("Arrive", "आगमन")
    val boardAtStop get() = t("Board", "चढा")
    val atStop get() = t("At the stop", "थांब्यावर")
    val useCurrentLocation get() = t("Use current location", "माझे ठिकाण वापरा")
    val timetableTitle get() = t("Bus timetable", "बस वेळापत्रक")
    val timetableHint get() = t("Scheduled terminal departures only. No live tracking.", "फक्त नियोजित टर्मिनल सुटण्याच्या वेळा. थेट ट्रॅकिंग नाही.")
    val timetableSearch get() = t("Route number or terminal", "मार्ग क्रमांक किंवा टर्मिनल")
    val timetableEmpty get() = t("No buses match this search.", "या शोधाशी जुळणारी बस नाही.")
    val timetableConfirm get() = t("First and last times match. Check service with ASCDCL.", "पहिली आणि शेवटची वेळ एकच आहे. ASCDCL कडून सेवा तपासा.")
    val timetableSource get() = t("Source · ASCDCL bus schedule", "स्रोत · ASCDCL बस वेळापत्रक")
    val firstBus get() = t("First", "पहिली")
    val lastBus get() = t("Last", "शेवटची")
    val everyBus get() = t("Every", "दर")
    fun pickupIn(n: Int) = t("Pickup $n min", "पिकअप $n मि.")
    fun rideIn(n: Int) = t("Ride $n min", "प्रवास $n मि.")
    fun arriveAt(time: String) = t("Arrive $time", "आगमन $time")
    fun showAllFares(n: Int) = t("Show all $n fares", "सर्व $n भाडी दाखवा")
    val showFewer get() = t("Show fewer", "कमी दाखवा")
    val plusAuto get() = t(" + auto", " + ऑटो")
    fun checkingProvider(name: String) = t("Checking $name…", "तपासत आहे · $name")
    fun busNumbers(numbers: List<String>) =
        if (mr) "बस ${numbers.joinToString(" → ")}" else "Bus ${numbers.joinToString(" → ")}"
    fun accessWalk(minutes: Int) = t("Walk $minutes min", "$minutes मि. चालत")
    fun accessAuto(minutes: Int) = t("Auto $minutes min", "$minutes मि. ऑटो")
}
