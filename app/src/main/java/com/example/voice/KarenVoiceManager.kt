package com.example.voice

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
import android.speech.tts.Voice
import android.util.Log
import com.example.model.VoiceProfileOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "KarenVoiceManager"

class KarenVoiceManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceProfileOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceProfileOption>> = _availableVoices.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var selectedVoiceId: String = ""

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = textToSpeech?.setLanguage(Locale.US)
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    refreshAvailableVoices()
                    applySelectedOrBestVoice()
                    textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = true
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                                val cb = onSpeechFinishedCallback
                                onSpeechFinishedCallback = null
                                cb?.invoke()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                                onSpeechFinishedCallback = null
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                _audioLevel.value = 0f
                                onSpeechFinishedCallback = null
                            }
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun startListening(onResult: (String) -> Unit) {
        mainHandler.post {
            _voiceError.value = null
            if (!isSpeechRecognitionAvailable) {
                _voiceError.value = "Speech recognition service unavailable on this device. Use the command bar below."
                return@post
            }

            stopSpeakingInternal()
            onFinalTranscript = onResult
            _partialTranscript.value = ""

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createRecognitionListener())
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _isListening.value = true
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _voiceError.value = "Microphone capture failed: ${e.localizedMessage ?: "unknown error"}"
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping speech recognizer", e)
            }
            _isListening.value = false
            _audioLevel.value = 0f
        }
    }

    fun setVoiceProfile(voiceId: String) {
        selectedVoiceId = voiceId
        mainHandler.post { applySelectedOrBestVoice() }
    }

    private fun refreshAvailableVoices() {
        val rawVoices = runCatching { textToSpeech?.voices }.getOrNull().orEmpty()
        val english = rawVoices
            .filter { it.locale.language.equals("en", ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenByDescending { it.locale.country == "US" }
                    .thenBy { it.name },
            )
            .take(10)
            .mapIndexed { idx, v ->
                val isHigh = v.quality >= Voice.QUALITY_HIGH
                val tag = if (isHigh) "HD Neural" else "Standard"
                val region = v.locale.country.ifBlank { "EN" }
                VoiceProfileOption(
                    id = v.name,
                    label = "Voice ${idx + 1} ($region • $tag)",
                    isNeuralOrHighQuality = isHigh,
                )
            }
        _availableVoices.value = english
    }

    private fun applySelectedOrBestVoice() {
        val tts = textToSpeech ?: return
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) return

        val chosen = if (selectedVoiceId.isNotBlank()) {
            voices.firstOrNull { it.name == selectedVoiceId }
        } else {
            null
        } ?: voices
            .filter { it.locale.language.equals("en", ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenByDescending { it.locale.country == "US" }
                    .thenByDescending {
                        val lower = it.name.lowercase()
                        "tpf" in lower || "sfg" in lower || "iom" in lower || "neural" in lower
                    },
            )
            .firstOrNull()

        if (chosen != null) {
            runCatching { tts.voice = chosen }
        }
    }

    fun speak(
        rawText: String,
        pitch: Float,
        rate: Float,
        onComplete: (() -> Unit)? = null,
    ) {
        mainHandler.post {
            if (!ttsReady || textToSpeech == null) {
                onComplete?.invoke()
                return@post
            }
            val cleanText = rawText
                .replace("[Sample Offline Response]", "")
                .replace("youniverse://", "universe path ")
                .replace("//", ", ")
                .replace("_", " ")
                .replace("->", " to ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleanText.isBlank()) {
                onComplete?.invoke()
                return@post
            }
            applySelectedOrBestVoice()
            onSpeechFinishedCallback = onComplete
            textToSpeech?.setPitch(pitch.coerceIn(0.65f, 1.45f))
            textToSpeech?.setSpeechRate(rate.coerceIn(0.70f, 1.45f))
            val utteranceId = UUID.randomUUID().toString()
            val params = Bundle()
            textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    private fun stopSpeakingInternal() {
        onSpeechFinishedCallback = null
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _isSpeaking.value = false
        _audioLevel.value = 0f
    }

    fun clearError() {
        _voiceError.value = null
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
            _voiceError.value = null
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
        }

        override fun onRmsChanged(rmsdB: Float) {
            // SpeechRecognizer rmsdB typically spans -2f..10f
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            _audioLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _isListening.value = false
            _audioLevel.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_CLIENT -> null
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Voice recognition network unavailable. Try typing below."
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch any actual words. Speak clearer."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Try again."
                SpeechRecognizer.ERROR_SERVER -> "Speech service error. Try typing below."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Silence detected. Even I get tired of waiting."
                else -> "Voice input error ($error)."
            }
            if (message != null) {
                _voiceError.value = message
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _audioLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            _partialTranscript.value = ""
            if (transcript.isNotEmpty()) {
                onFinalTranscript?.invoke(transcript)
            } else {
                _voiceError.value = "Didn't catch that. Try again or type your command."
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _partialTranscript.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun shutdown() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
                textToSpeech?.stop()
                textToSpeech?.shutdown()
                textToSpeech = null
            } catch (e: Exception) {
                Log.w(TAG, "Error during shutdown", e)
            }
        }
    }
}
