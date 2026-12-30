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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class SpeechUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isTranscribing: Boolean = false,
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
    private val scope = MainScope()
    private val recorder = VoiceRecorder()
    private var autoJob: Job? = null

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var currentUtterance: String? = null
    private var pendingSpeech: Pair<String, AppLanguage>? = null

    /**
     * Records speech in any language and hands it to [transcribe], which returns null if it could not
     * be reached and blank text if it heard no words.
     */
    fun startAutoLanguage(
        language: AppLanguage,
        transcribe: suspend (ByteArray) -> String?,
        onFinalResult: (String) -> Unit
    ) = runOnMain {
        if (released) return@runOnMain
        stopSpeakingInternal()
        destroyRecognizerInternal()
        activeLanguage = language
        _state.update { it.copy(isListening = true, isTranscribing = false, partialText = "", errorMessage = null) }
        autoJob = scope.launch {
            val marathi = language == AppLanguage.MR
            var text = ""
            val error = try {
                val audio = recorder.record()
                _state.update { it.copy(isListening = false, isTranscribing = audio != null) }
                val heard = if (audio == null) "" else transcribe(audio)
                text = heard.orEmpty().trim()
                when {
                    heard == null -> if (marathi) "आवाज समजला नाही. पुन्हा बोला." else "Couldn't reach voice AI. Tap the mic and say it again."
                    text.isEmpty() -> if (marathi) "आवाज ऐकू आला नाही. पुन्हा प्रयत्न करा." else "Didn't catch that. Please tap mic and try again."
                    else -> null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (marathi) "मायक्रोफोन सुरू करता आला नाही." else "Unable to start voice input."
            }
            autoJob = null
            _state.update { it.copy(isListening = false, isTranscribing = false, errorMessage = error) }
            if (text.isNotEmpty()) onFinalResult(text)
        }
    }

    fun startListening(language: AppLanguage, voice: VoiceLanguage, onFinalResult: (String) -> Unit) =
        listen(language, voice, canRetry = true, onFinalResult)

    private fun listen(language: AppLanguage, voice: VoiceLanguage, canRetry: Boolean, onFinalResult: (String) -> Unit) {
        runOnMain {
            if (released) return@runOnMain
            stopSpeakingInternal()
            destroyRecognizerInternal()
            activeLanguage = language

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
                val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
                recognizer = sr
                activeCallback = onFinalResult
                sr.setRecognitionListener(createListener(sr) { error ->
                    // Short-lived service failures: still closing the last session, or a dropped connection.
                    val retry = canRetry && error in TRANSIENT_ERRORS
                    if (retry) mainHandler.postDelayed({
                        if (recognizer === sr && activeCallback != null) listen(language, voice, canRetry = false, onFinalResult)
                    }, 350)
                    retry
                })

                val localeTag = voice.tag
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
                destroyRecognizerInternal()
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
            if (autoJob != null) {
                recorder.stop()
                return@runOnMain
            }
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
            destroyRecognizerInternal()
            _state.update {
                it.copy(
                    isListening = false,
                    isTranscribing = false,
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
            if (activeCallback != null || autoJob != null) {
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
            currentUtterance = null
            activeCallback = null
            pendingSpeech = null
            destroyRecognizerInternal()
            scope.cancel()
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
                mainHandler.post {
                    if (released) return@post
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit

                            override fun onDone(utteranceId: String?) {
                                finishSpeech(utteranceId)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                finishSpeech(utteranceId, failed = true)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                finishSpeech(utteranceId, failed = true)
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
                        runCatching { tts?.shutdown() }
                        tts = null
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
        val utteranceId = "journey-${UUID.randomUUID()}"
        currentUtterance = utteranceId
        activeLanguage = language
        _state.update { it.copy(isSpeaking = true, errorMessage = null) }
        val started = runCatching {
            val supported = engine.setLanguage(locale) >= 0 ||
                (language == AppLanguage.EN && engine.setLanguage(Locale.ENGLISH) >= 0)
            supported && engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS
        }.getOrDefault(false)
        if (!started) finishSpeech(utteranceId, failed = true)
    }

    private fun finishSpeech(id: String?, failed: Boolean = false) = runOnMain {
        if (id == null || id != currentUtterance) return@runOnMain
        currentUtterance = null
        val error = when {
            !failed -> null
            activeLanguage == AppLanguage.MR -> "मराठी आवाज उपलब्ध नाही. फोनच्या आवाज सेटिंग्ज तपासा."
            else -> "Couldn’t read the trip. Check your phone’s text-to-speech settings."
        }
        _state.update { it.copy(isSpeaking = false, errorMessage = error) }
    }

    private fun stopSpeakingInternal() {
        currentUtterance = null
        pendingSpeech = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
            // Ignore TTS stop failures
        }
        _state.update { it.copy(isSpeaking = false) }
    }

    private fun destroyRecognizerInternal() {
        autoJob?.cancel()
        autoJob = null
        val previous = recognizer
        recognizer = null
        activeCallback = null
        runCatching { previous?.cancel() }
        runCatching { previous?.destroy() }
    }

    private fun createListener(source: SpeechRecognizer, retry: (Int) -> Boolean): RecognitionListener = object : RecognitionListener {
        private fun isCurrent() = recognizer === source && activeCallback != null

        override fun onReadyForSpeech(params: Bundle?) {
            if (!isCurrent()) return
            _state.update { it.copy(isListening = true, errorMessage = null) }
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (!isCurrent()) return
            _state.update { it.copy(isListening = false) }
        }

        override fun onError(error: Int) {
            if (!isCurrent() || retry(error)) return
            val lang = activeLanguage
            activeCallback = null
            val message = when (error) {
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
                ERROR_LANGUAGE_UNSUPPORTED, ERROR_LANGUAGE_MISSING -> if (lang == AppLanguage.MR) {
                    "या फोनवर ही भाषा बोलून वापरता येत नाही. दुसरी भाषा निवडा."
                } else {
                    "This phone can't listen in that language right now. Try another one."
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
                    partialText = "",
                    errorMessage = message
                )
            }
        }

        override fun onResults(results: Bundle?) {
            if (!isCurrent()) return
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull { it.isNotBlank() }?.trim()
                ?: return onError(SpeechRecognizer.ERROR_NO_MATCH)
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
            if (!isCurrent()) return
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
        val drive = journey.legs.singleOrNull() as? JourneyLeg.AutoLeg
        if (journey.id == "own_vehicle" && drive != null) {
            val distance = "%.1f".format(drive.distanceMeters / 1000.0)
            return if (language == AppLanguage.MR) {
                "तुमच्या वाहनाने ${drive.toNameMr.ifBlank { drive.toNameEn }} पर्यंत $distance किलोमीटर. अंदाजे ${journey.totalDurationMinutes} मिनिटे. इंधन खर्च सुमारे ${journey.fareMinInr} रुपये."
            } else {
                "Your trip to ${drive.toNameEn} is $distance kilometres and takes about ${journey.totalDurationMinutes} minutes. Estimated fuel cost is ${journey.fareMinInr} rupees."
            }
        }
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
                        val toward = leg.headsignMr.ifBlank { leg.headsignEn }
                        sb.append("टप्पा $stepNum: $board येथे अंदाजे ${formatMinutesOfDay(leg.departMinutes)} वाजता $toward कडे जाणाऱ्या ${leg.routeNumber} क्रमांकाच्या बसमध्ये चढा. ${leg.stopCount} थांब्यांनंतर अंदाजे ${formatMinutesOfDay(leg.arriveMinutes)} वाजता $alight येथे उतरा. अंदाजित भाडे ${leg.fareInr} रुपये. ")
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
                        val nextBus = journey.legs.getOrNull(idx + 1) as? JourneyLeg.BusLeg
                        val target = nextBus?.let { "the bus stop at ${it.boardStopNameEn}" } ?: leg.toNameEn
                        sb.append("Step $stepNum: Walk ${leg.distanceMeters} meters from ${leg.fromNameEn} to $target, about ${leg.durationMinutes} minutes. ")
                    }
                    is JourneyLeg.BusLeg -> {
                        val stops = if (leg.stopCount == 1) "one stop" else "${leg.stopCount} stops"
                        sb.append("Step $stepNum: At ${leg.boardStopNameEn}, board bus ${leg.routeNumber} toward ${leg.headsignEn} around ${formatMinutesOfDay(leg.departMinutes)}. Ride $stops and get off at ${leg.alightStopNameEn} around ${formatMinutesOfDay(leg.arriveMinutes)}. Estimated fare ${leg.fareInr} rupees. ")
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

    private companion object {
        // SpeechRecognizer constants added in API 31; literals keep minSdk 26.
        const val ERROR_DISCONNECTED = 11
        const val ERROR_LANGUAGE_UNSUPPORTED = 12
        const val ERROR_LANGUAGE_MISSING = 13
        val TRANSIENT_ERRORS = setOf(
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
            SpeechRecognizer.ERROR_CLIENT,
            SpeechRecognizer.ERROR_SERVER,
            ERROR_DISCONNECTED
        )
    }
}
