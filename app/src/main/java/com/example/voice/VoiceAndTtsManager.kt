package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsDbLevel: Float = 0f,
    val errorText: String? = null
)

data class TtsUiState(
    val isInitialized: Boolean = false,
    val speakingMessageId: String? = null,
    val isPaused: Boolean = false,
    val currentText: String = "",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f
)

/**
 * Manages real Android SpeechRecognizer (Voice-to-Text) and TextToSpeech (Read Aloud).
 * Designed with clean interfaces so external server TTS/ASR APIs can also be plugged in.
 */
class VoiceAndTtsManager(
    private val context: Context
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _ttsState = MutableStateFlow(TtsUiState())
    val ttsState: StateFlow<TtsUiState> = _ttsState.asStateFlow()

    private var onFinalTranscriptCallback: ((String) -> Unit)? = null

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    _ttsState.value = _ttsState.value.copy(isInitialized = true)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            _ttsState.value = _ttsState.value.copy(speakingMessageId = null, isPaused = false)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _ttsState.value = _ttsState.value.copy(speakingMessageId = null, isPaused = false)
                        }
                    })
                }
            }
        } catch (_: Exception) {
            // Safe in JVM unit tests
        }
    }

    fun startVoiceRecognition(onFinalResult: (String) -> Unit) {
        onFinalTranscriptCallback = onFinalResult
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceState.value = VoiceUiState(
                isListening = false,
                errorText = "Speech recognition service is not available on this device/emulator. You can type directly or retry."
            )
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _voiceState.value = VoiceUiState(isListening = true, errorText = null)
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        _voiceState.value = _voiceState.value.copy(rmsDbLevel = rmsdB.coerceIn(0f, 12f))
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _voiceState.value = _voiceState.value.copy(isListening = false)
                    }
                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap microphone to try again."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
                            else -> "Voice input ended. Tap Retry to speak again."
                        }
                        _voiceState.value = VoiceUiState(isListening = false, errorText = msg)
                    }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty()
                        _voiceState.value = VoiceUiState(isListening = false, partialTranscript = text)
                        if (text.isNotBlank()) {
                            onFinalTranscriptCallback?.invoke(text)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _voiceState.value = _voiceState.value.copy(partialTranscript = partial)
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            _voiceState.value = VoiceUiState(isListening = true, partialTranscript = "Listening…")
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _voiceState.value = VoiceUiState(
                isListening = false,
                errorText = "Unable to start speech recognizer: ${e.localizedMessage ?: "Check mic permission"}"
            )
        }
    }

    fun stopVoiceRecognition() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {}
        _voiceState.value = _voiceState.value.copy(isListening = false)
    }

    fun clearVoiceError() {
        _voiceState.value = _voiceState.value.copy(errorText = null)
    }

    fun speakMessage(messageId: String, rawMarkdownText: String) {
        val cleanText = rawMarkdownText
            .replace(Regex("```[\\s\\S]*?```"), "Code block omitted.")
            .replace(Regex("[#*`_~>|]"), "")
            .trim()
        if (cleanText.isEmpty()) return

        _ttsState.value = _ttsState.value.copy(
            speakingMessageId = messageId,
            isPaused = false,
            currentText = cleanText
        )
        try {
            tts?.setSpeechRate(_ttsState.value.speechRate)
            tts?.setPitch(_ttsState.value.pitch)
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
        } catch (_: Exception) {}
    }

    fun pauseSpeech() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _ttsState.value = _ttsState.value.copy(isPaused = true)
    }

    fun resumeSpeech() {
        val msgId = _ttsState.value.speakingMessageId ?: return
        val text = _ttsState.value.currentText
        if (text.isNotBlank()) {
            speakMessage(msgId, text)
        }
    }

    fun stopSpeech() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _ttsState.value = _ttsState.value.copy(speakingMessageId = null, isPaused = false, currentText = "")
    }

    fun updateSpeechSettings(rate: Float, pitch: Float = 1.0f) {
        val safeRate = rate.coerceIn(0.5f, 2.0f)
        val safePitch = pitch.coerceIn(0.5f, 2.0f)
        _ttsState.value = _ttsState.value.copy(speechRate = safeRate, pitch = safePitch)
        try {
            tts?.setSpeechRate(safeRate)
            tts?.setPitch(safePitch)
        } catch (_: Exception) {}
    }

    fun shutdown() {
        try {
            speechRecognizer?.destroy()
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
    }
}
