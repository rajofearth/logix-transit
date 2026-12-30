package com.logix.transit.ui

import com.logix.transit.domain.AppLanguage

/** Bilingual UI strings (English / Marathi). */
class Strings(val lang: AppLanguage) {
    private val mr get() = lang == AppLanguage.MR
    private fun t(en: String, m: String) = if (mr) m else en

    val appName get() = "Logix Transit"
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
    val ok get() = t("OK", "ठीक आहे")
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
    val toggle3dDesc get() = t("Toggle 3D buildings and tilt", "3D इमारती आणि झुकाव बदला")
    val recenter get() = t("Recenter map", "नकाशा मध्यभागी आणा")
    val collapseMap get() = t("Collapse map", "नकाशा लहान करा")
    val expandMap get() = t("Expand map", "नकाशा मोठा करा")
    val attribution get() = "© OpenStreetMap / OpenFreeMap"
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
    val turnOffStepFree get() = t("Turn off Step-free filter to view unverified routes", "पडताळलेले नसलेले मार्ग पाहण्यासाठी पायऱ्यांशिवाय फिल्टर बंद करा")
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
    val apiKeyNote get() = t("Stored only on this device. Never bundled or billed. Leave blank for offline planner.", "फक्त या डिव्हाइसवर साठवली जाते. अॅपमध्ये समाविष्ट नाही, बिल नाही. ऑफलाइन नियोजकासाठी रिकामे ठेवा.")
    val save get() = t("Save", "जतन करा")
    val clear get() = t("Clear key", "की काढा")
    val showKey get() = t("Show key", "की दाखवा")
    val hideKey get() = t("Hide key", "की लपवा")
    val close get() = t("Close", "बंद करा")

    val hubs: List<Pair<String, String>> get() = listOf(
        "Railway Station" to t("Railway Station", "रेल्वे स्टेशन"),
        "CBS" to "CBS",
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
    fun walkLimitLabel(v: Int?) = if (v == null) any else "${v}m"
}
