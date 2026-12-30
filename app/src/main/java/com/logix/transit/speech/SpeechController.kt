package com.logix.transit.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.formatMinutesOfDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class SpeechUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialText: String = "",
    val errorMessage: String? = null
)

class SpeechController(context: Context) {
    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(SpeechUiState())
    val state: StateFlow<SpeechUiState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var activeCallback: ((String) -> Unit)? = null
    private var activeLanguage: AppLanguage = AppLanguage.EN
    private var released: Boolean = false

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeech: Pair<String, AppLanguage>? = null

    fun startListening(language: AppLanguage, onFinalResult: (String) -> Unit) {
        runOnMain {
            if (released) return@runOnMain
            stopSpeakingInternal()
            activeLanguage = language
            activeCallback = onFinalResult

            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.update {
                    it.copy(
                        isListening = false,
                        partialText = "",
                        errorMessage = if (language == AppLanguage.MR) {
                            "या डिव्हाइसवर व्हॉइस इनपुट उपलब्ध नाही."
                        } else {
                            "Voice recognition is not available on this device."
                        }
                    )
                }
                return@runOnMain
            }

            try {
                destroyRecognizerInternal()
                val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
                sr.setRecognitionListener(createListener())
                recognizer = sr

                val localeTag = if (language == AppLanguage.MR) "mr-IN" else "en-IN"
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }

                _state.update {
                    it.copy(
                        isListening = true,
                        partialText = "",
                        errorMessage = null
                    )
                }
                sr.startListening(intent)
            } catch (_: Throwable) {
                _state.update {
                    it.copy(
                        isListening = false,
                        errorMessage = if (language == AppLanguage.MR) {
                            "व्हॉइस इनपुट सुरू करता आले नाही."
                        } else {
                            "Unable to start voice input."
                        }
                    )
                }
            }
        }
    }

    fun stopListening() {
        runOnMain {
            try {
                recognizer?.stopListening()
            } catch (_: Throwable) {
                // Ignore stop errors
            }
            _state.update { it.copy(isListening = false) }
        }
    }

    fun cancelListening() {
        runOnMain {
            activeCallback = null
            try {
                recognizer?.cancel()
            } catch (_: Throwable) {
                // Ignore cancel errors
            }
            _state.update {
                it.copy(
                    isListening = false,
                    partialText = "",
                    errorMessage = null
                )
            }
        }
    }

    fun speakJourney(journey: Journey, language: AppLanguage) {
        val script = buildJourneySpeechScript(journey, language)
        runOnMain {
            if (released) return@runOnMain
            if (_state.value.isListening) {
                cancelListening()
            }
            val engine = tts
            if (engine != null && ttsReady) {
                speakInternal(engine, script, language)
            } else {
                pendingSpeech = script to language
                initTtsIfNeeded()
            }
        }
    }

    fun stopSpeaking() {
        runOnMain {
            stopSpeakingInternal()
        }
    }

    fun release() {
        runOnMain {
            released = true
            activeCallback = null
            pendingSpeech = null
            destroyRecognizerInternal()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Throwable) {
                // Ignore TTS shutdown failures
            }
            tts = null
            ttsReady = false
            _state.value = SpeechUiState()
        }
    }

    private fun initTtsIfNeeded() {
        if (tts != null || released) return
        try {
            tts = TextToSpeech(appContext) { status ->
                runOnMain {
                    if (released) return@runOnMain
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.update { it.copy(isSpeaking = true, errorMessage = null) }
                            }

                            override fun onDone(utteranceId: String?) {
                                _state.update { it.copy(isSpeaking = false) }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.update { it.copy(isSpeaking = false) }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _state.update { it.copy(isSpeaking = false) }
                            }
                        })
                        val pending = pendingSpeech
                        pendingSpeech = null
                        val engine = tts
                        if (pending != null && engine != null) {
                            speakInternal(engine, pending.first, pending.second)
                        }
                    } else {
                        val lang = pendingSpeech?.second ?: activeLanguage
                        ttsReady = false
                        pendingSpeech = null
                        _state.update {
                            it.copy(
                                isSpeaking = false,
                                errorMessage = if (lang == AppLanguage.MR) {
                                    "टेक्स्ट-टू-स्पीच उपलब्ध नाही."
                                } else {
                                    "Text-to-speech unavailable."
                                }
                            )
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            val lang = pendingSpeech?.second ?: activeLanguage
            ttsReady = false
            pendingSpeech = null
            _state.update {
                it.copy(
                    isSpeaking = false,
                    errorMessage = if (lang == AppLanguage.MR) {
                        "टेक्स्ट-टू-स्पीच उपलब्ध नाही."
                    } else {
                        "Text-to-speech unavailable."
                    }
                )
            }
        }
    }

    private fun speakInternal(engine: TextToSpeech, text: String, language: AppLanguage) {
        val locale = if (language == AppLanguage.MR) Locale.forLanguageTag("mr-IN") else Locale.forLanguageTag("en-IN")
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.ENGLISH)
        }
        val utteranceId = "journey-${UUID.randomUUID()}"
        _state.update { it.copy(isSpeaking = true, errorMessage = null) }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun stopSpeakingInternal() {
        pendingSpeech = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
            // Ignore TTS stop failures
        }
        _state.update { it.copy(isSpeaking = false) }
    }

    private fun destroyRecognizerInternal() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Throwable) {
            // Ignore destroy errors
        }
        recognizer = null
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.update { it.copy(isListening = true, errorMessage = null) }
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.update { it.copy(isListening = false) }
        }

        override fun onError(error: Int) {
            val lang = activeLanguage
            activeCallback = null
            val message = when (error) {
                SpeechRecognizer.ERROR_CLIENT -> null
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> if (lang == AppLanguage.MR) {
                    "आवाज ऐकू आला नाही. पुन्हा प्रयत्न करा."
                } else {
                    "Didn't catch that. Please tap mic and try again."
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (lang == AppLanguage.MR) {
                    "मायक्रोफोन परवानगी आवश्यक आहे."
                } else {
                    "Microphone permission is required."
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> if (lang == AppLanguage.MR) {
                    "व्हॉइस ओळखण्यासाठी नेटवर्क त्रुटी आली."
                } else {
                    "Network error during speech recognition."
                }
                else -> if (lang == AppLanguage.MR) {
                    "व्हॉइस इनपुट त्रुटी आली."
                } else {
                    "Speech recognition error."
                }
            }
            _state.update {
                it.copy(
                    isListening = false,
                    errorMessage = message
                )
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            val callback = activeCallback
            activeCallback = null
            _state.update {
                it.copy(
                    isListening = false,
                    partialText = best,
                    errorMessage = null
                )
            }
            if (best.isNotEmpty()) {
                callback?.invoke(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _state.update { it.copy(partialText = partial) }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun buildJourneySpeechScript(journey: Journey, language: AppLanguage): String {
        val sb = StringBuilder()
        if (language == AppLanguage.MR) {
            val fareText = if (journey.fareMinInr == journey.fareMaxInr) {
                "${journey.fareMinInr} रुपये"
            } else {
                "${journey.fareMinInr} ते ${journey.fareMaxInr} रुपये"
            }
            sb.append("हा नमुना अंदाज आहे. बस क्रमांक, थांबे आणि वेळा प्रवासापूर्वी तपासा. ${journey.badgeLabelMr}. ")
            sb.append("सुटण्याची अंदाजित वेळ ${formatMinutesOfDay(journey.departMinutes)}, पोहोचण्याची अंदाजित वेळ ${formatMinutesOfDay(journey.arriveMinutes)}. ")
            sb.append("अंदाजित एकूण वेळ ${journey.totalDurationMinutes} मिनिटे, अंदाजित भाडे $fareText. ")
            journey.legs.forEachIndexed { idx, leg ->
                val stepNum = idx + 1
                when (leg) {
                    is JourneyLeg.WalkLeg -> {
                        val from = leg.fromNameMr.ifBlank { leg.fromNameEn }
                        val to = leg.toNameMr.ifBlank { leg.toNameEn }
                        sb.append("टप्पा $stepNum: $from पासून $to पर्यंत ${leg.distanceMeters} मीटर चाला, सुमारे ${leg.durationMinutes} मिनिटे. ")
                    }
                    is JourneyLeg.BusLeg -> {
                        val board = leg.boardStopNameMr.ifBlank { leg.boardStopNameEn }
                        val alight = leg.alightStopNameMr.ifBlank { leg.alightStopNameEn }
                        sb.append("टप्पा $stepNum: संभाव्य नमुना बस मार्ग ${leg.routeNumber}, $board ते $alight. प्रत्यक्ष बस क्रमांक आणि थांबे तपासा. सुमारे ${leg.inVehicleMinutes} मिनिटे, अंदाजित भाडे ${leg.fareInr} रुपये. ")
                    }
                    is JourneyLeg.AutoLeg -> {
                        val from = leg.fromNameMr.ifBlank { leg.fromNameEn }
                        val to = leg.toNameMr.ifBlank { leg.toNameEn }
                        sb.append("टप्पा $stepNum: $from पासून $to पर्यंत ऑटोरिक्षा, ${leg.durationMinutes} मिनिटे, अंदाजे भाडे ${leg.estimatedFareMinInr} ते ${leg.estimatedFareMaxInr} रुपये. ")
                    }
                }
            }
        } else {
            val fareText = if (journey.fareMinInr == journey.fareMaxInr) {
                "${journey.fareMinInr} rupees"
            } else {
                "${journey.fareMinInr} to ${journey.fareMaxInr} rupees"
            }
            sb.append("This is a prototype estimate. Confirm actual route numbers, stops and times before travel. ${journey.badgeLabelEn}. ")
            sb.append("Estimated departure ${formatMinutesOfDay(journey.departMinutes)}, estimated arrival ${formatMinutesOfDay(journey.arriveMinutes)}. ")
            sb.append("Estimated total duration ${journey.totalDurationMinutes} minutes, estimated fare $fareText. ")
            journey.legs.forEachIndexed { idx, leg ->
                val stepNum = idx + 1
                when (leg) {
                    is JourneyLeg.WalkLeg -> {
                        sb.append("Step $stepNum: Walk ${leg.distanceMeters} meters from ${leg.fromNameEn} to ${leg.toNameEn}, about ${leg.durationMinutes} minutes. ")
                    }
                    is JourneyLeg.BusLeg -> {
                        sb.append("Step $stepNum: Possible demo bus corridor ${leg.routeNumber} from ${leg.boardStopNameEn} to ${leg.alightStopNameEn}; confirm the actual bus number and stops. About ${leg.inVehicleMinutes} minutes, estimated fare ${leg.fareInr} rupees. ")
                    }
                    is JourneyLeg.AutoLeg -> {
                        sb.append("Step $stepNum: Take an auto rickshaw from ${leg.fromNameEn} to ${leg.toNameEn}, ${leg.durationMinutes} minutes, estimated fare ${leg.estimatedFareMinInr} to ${leg.estimatedFareMaxInr} rupees. ")
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }
}
