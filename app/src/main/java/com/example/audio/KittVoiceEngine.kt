package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import kotlin.math.min

private const val TAG = "KittVoiceEngine"

data class TtsVoiceOption(
    val name: String,
    val label: String
)

class KittVoiceEngine(
    context: Context,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onListeningEnded: (hadResult: Boolean, errorMessage: String?) -> Unit,
    private val onSpeechStarted: () -> Unit,
    private val onSpeechFinished: () -> Unit
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var activeUtteranceId: String? = null
    private var isListeningActive = false
    private var currentSensitivity = 1.25f
    private var currentNoiseGate = 0.08f

    private val _rawMicLevel = MutableStateFlow(0f)
    val rawMicLevel: StateFlow<Float> = _rawMicLevel.asStateFlow()

    private val _ttsPulseTarget = MutableStateFlow(0f)
    val ttsPulseTarget: StateFlow<Float> = _ttsPulseTarget.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _isSpeechAvailable = MutableStateFlow(
        SpeechRecognizer.isRecognitionAvailable(appContext)
    )
    val isSpeechAvailable: StateFlow<Boolean> = _isSpeechAvailable.asStateFlow()

    init {
        textToSpeech = TextToSpeech(appContext, this)
    }

    fun updateAudioParams(sensitivity: Float, noiseGate: Float) {
        currentSensitivity = sensitivity
        currentNoiseGate = noiseGate
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech initialization failed with status=$status")
            isTtsReady = false
            return
        }
        val tts = textToSpeech ?: return
        isTtsReady = true
        val langResult = tts.setLanguage(Locale.US)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.getDefault())
        }

        val voices = runCatching {
            tts.voices
                ?.filter { it.locale.language.equals("en", ignoreCase = true) }
                ?.sortedWith(compareBy<android.speech.tts.Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })
                ?.take(12)
                ?.mapIndexed { idx, voice ->
                    val localeTag = voice.locale.toLanguageTag()
                    val modeTag = if (voice.isNetworkConnectionRequired) "NET" else "LOCAL"
                    TtsVoiceOption(
                        name = voice.name,
                        label = "VOICE ${idx + 1} · $localeTag ($modeTag)"
                    )
                }
                .orEmpty()
        }.getOrDefault(emptyList())
        _availableVoices.value = voices

        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    _ttsPulseTarget.value = 0.72f
                    mainHandler.post { onSpeechStarted() }
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId == activeUtteranceId) {
                    val wordLen = (end - start).coerceIn(1, 14)
                    val energy = (0.48f + (wordLen / 14f) * 0.48f).coerceIn(0.45f, 1.0f)
                    _ttsPulseTarget.value = energy
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _ttsPulseTarget.value = 0f
                    mainHandler.post { onSpeechFinished() }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _ttsPulseTarget.value = 0f
                    mainHandler.post { onSpeechFinished() }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId == activeUtteranceId) {
                    activeUtteranceId = null
                    _ttsPulseTarget.value = 0f
                    mainHandler.post { onSpeechFinished() }
                }
            }
        })
    }

    fun startListening() {
        mainHandler.post {
            stopSpeakingInternal()
            val available = SpeechRecognizer.isRecognitionAvailable(appContext)
            _isSpeechAvailable.value = available
            if (!available) {
                onListeningEnded(false, "Speech recognition unavailable on this device. Use the command bar below.")
                return@post
            }
            if (isListeningActive) {
                return@post
            }
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = createRecognizer()
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
                }
                isListeningActive = true
                _rawMicLevel.value = 0f
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                isListeningActive = false
                _rawMicLevel.value = 0f
                onListeningEnded(false, "Unable to open microphone recognizer: ${e.localizedMessage}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            if (!isListeningActive) return@post
            isListeningActive = false
            _rawMicLevel.value = 0f
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            isListeningActive = false
            _rawMicLevel.value = 0f
            runCatching { speechRecognizer?.cancel() }
        }
    }

    fun speak(text: String, pitch: Float, rate: Float, voiceName: String) {
        mainHandler.post {
            if (!isTtsReady || text.isBlank()) {
                onSpeechFinished()
                return@post
            }
            val tts = textToSpeech ?: return@post
            if (voiceName.isNotBlank()) {
                val match = runCatching { tts.voices?.firstOrNull { it.name == voiceName } }.getOrNull()
                if (match != null) {
                    runCatching { tts.voice = match }
                }
            }
            tts.setPitch(pitch.coerceIn(0.5f, 1.3f))
            tts.setSpeechRate(rate.coerceIn(0.6f, 1.5f))

            val utteranceId = UUID.randomUUID().toString()
            activeUtteranceId = utteranceId
            val params = Bundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
            }
            val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                activeUtteranceId = null
                _ttsPulseTarget.value = 0f
                onSpeechFinished()
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    private fun stopSpeakingInternal() {
        activeUtteranceId = null
        _ttsPulseTarget.value = 0f
        runCatching { textToSpeech?.stop() }
    }

    private fun createRecognizer(): SpeechRecognizer {
        return SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _rawMicLevel.value = 0.05f
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    if (!isListeningActive) return
                    val normalized = ((rmsdB + 2f) / 11.5f).coerceIn(0f, 1f)
                    val gated = if (normalized <= currentNoiseGate) {
                        0f
                    } else {
                        ((normalized - currentNoiseGate) / (1f - currentNoiseGate).coerceAtLeast(0.1f))
                    }
                    _rawMicLevel.value = min(1f, gated * currentSensitivity)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _rawMicLevel.value = 0f
                }

                override fun onError(error: Int) {
                    isListeningActive = false
                    _rawMicLevel.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission required for voice input."
                        SpeechRecognizer.ERROR_AUDIO ->
                            "Audio input error. Check microphone availability."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech service network error."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "Recognizer busy. Please wait a moment."
                        else -> "Voice input ended (code $error)."
                    }
                    onListeningEnded(false, msg)
                }

                override fun onResults(results: Bundle?) {
                    isListeningActive = false
                    _rawMicLevel.value = 0f
                    val best = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (best.isNotEmpty()) {
                        onFinalTranscript(best)
                        onListeningEnded(true, null)
                    } else {
                        onListeningEnded(false, null)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val best = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (best.isNotEmpty()) {
                        onPartialTranscript(best)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    fun release() {
        mainHandler.post {
            isListeningActive = false
            activeUtteranceId = null
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            }
            textToSpeech = null
        }
    }
}
