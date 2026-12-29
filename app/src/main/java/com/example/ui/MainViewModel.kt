package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthRepository
import com.example.auth.AuthUiState
import com.example.core.security.SecurityManager
import com.example.firebase.FirebaseServiceRepository
import com.google.firebase.firestore.ListenerRegistration
import com.example.data.local.AetherDao
import com.example.data.local.AppDatabase
import com.example.data.local.AttachmentEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.GeneratedImageEntity
import com.example.data.local.GeneratedVideoEntity
import com.example.data.local.MessageEntity
import com.example.data.local.RecentSearchEntity
import com.example.data.local.UsageRecordEntity
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.ApiTestResult
import com.example.domain.model.AppDestination
import com.example.domain.model.AppNotification
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.AuditLog
import com.example.domain.model.ChatDensity
import com.example.domain.model.ChatGenerationMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.Conversation
import com.example.domain.model.CreditBalance
import com.example.domain.model.ExternalApiIntegrationConfig
import com.example.domain.model.FeatureFlag
import com.example.domain.model.GeneratedImageItem
import com.example.domain.model.GeneratedVideoData
import com.example.domain.model.GeneratedVideoItem
import com.example.domain.model.IndosUsageLogEntry
import com.example.domain.model.MessageDeliveryStatus
import com.example.domain.model.MessageRole
import com.example.domain.model.ModelCapability
import com.example.providers.MediaEndpoints
import com.example.domain.model.ModelRoutingConfig
import com.example.domain.model.ModelTier
import com.example.domain.model.NormalizedError
import com.example.domain.model.PaymentVerificationUiState
import com.example.domain.model.PluginDefinition
import com.example.domain.model.ProductCatalogCardItem
import com.example.domain.model.ProviderType
import com.example.domain.model.RequestLifecycleState
import com.example.domain.model.RouterAttemptLog
import com.example.domain.model.ShowcaseImageItem
import com.example.domain.model.ShowcaseTapAction
import com.example.domain.model.ShowcaseVideoItem
import com.example.domain.model.SortOption
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionPlanConfig
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserStorageQuotaInfo
import com.example.domain.model.defaultSubscriptionPlanConfigs
import com.example.domain.model.UsageRecord
import com.example.domain.model.UserProfile
import com.example.domain.model.UserSettings
import com.example.domain.model.WebSourceCardItem
import com.example.domain.model.YouTubeVideoCardItem
import com.example.domain.model.ZapUpiGatewayConfig
import com.example.domain.plugin.BrainMemoryItem
import com.example.domain.plugin.PluginManager
import com.example.firebase.CloudNotificationService
import com.example.firebase.SupabaseDirectRestClient
import com.example.firebase.SupabaseRealtimeManager
import com.example.firebase.SupabaseServiceRepository
import com.example.providers.AIRequestRouter
import com.example.providers.ExternalIntegrationManager
import com.example.providers.ProviderManager
import com.example.providers.RouterRequestException
import com.example.storage.AttachmentAndExportManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class MessageDeliveryState(
    val userMessageId: String,
    val requestId: String = "",
    val lifecycleState: RequestLifecycleState = RequestLifecycleState.PROCESSING,
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.SENDING,
    val errorMessage: String? = null,
    val capability: ModelCapability = ModelCapability.TEXT_GENERATION
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val partialTranscript: String = "",
    val errorText: String? = null
)

data class TtsUiState(
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val speechRate: Float = 1.0f,
    val speakingMessageId: String? = null,
    val currentMessageId: String? = null
)

class VoiceAndTtsController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val routerProvider: () -> AIRequestRouter,
    private val voiceStateFlow: MutableStateFlow<VoiceUiState>,
    private val ttsStateFlow: MutableStateFlow<TtsUiState>
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var audioRecordFile: File? = null
    private var isUsingFallbackRecorder = false
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var onResultCallback: ((String) -> Unit)? = null
    private var onPartialCallback: ((String) -> Unit)? = null
    var onTtsCompletionCallback: (() -> Unit)? = null

    private val activeUtterances = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val pendingTtsQueue = java.util.Collections.synchronizedList(mutableListOf<Triple<String, String, Boolean>>())
    private val networkAudioQueue = java.util.Collections.synchronizedList(mutableListOf<Triple<String, File, String>>())
    @Volatile
    private var isPlayingNetworkAudio = false
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var speechWatchdogRunnable: Runnable? = null
    @Volatile
    private var isStreamFinishing = false
    @Volatile
    private var hasDeliveredRecognitionResult = false
    @Volatile
    private var isUserDictatingActive = false
    @Volatile
    private var isConversationalAutoSendMode = false
    private var accumulatedSessionTranscript = ""
    private var currentUtterancePartial = ""
    private val conversationalSilenceRunnable = Runnable {
        if (isUserDictatingActive && isConversationalAutoSendMode) {
            val fullSpoken = buildFullSpokenText()
            if (fullSpoken.isNotBlank()) {
                deliverFinalResultAndCloseSession(fullSpoken)
            }
        }
    }
    private val autoRestartRecognitionRunnable = Runnable {
        if (isUserDictatingActive && !isUsingFallbackRecorder) {
            launchSpeechRecognizerCycle()
        }
    }

    private fun buildFullSpokenText(): String {
        val base = accumulatedSessionTranscript.trim()
        val curr = currentUtterancePartial.trim()
        return when {
            base.isEmpty() -> curr
            curr.isEmpty() -> base
            base.endsWith(curr, ignoreCase = true) -> base
            else -> "$base $curr".trim()
        }
    }

    private fun deliverFinalResultAndCloseSession(finalText: String) {
        if (hasDeliveredRecognitionResult) return
        hasDeliveredRecognitionResult = true
        isUserDictatingActive = false
        mainHandler.removeCallbacks(conversationalSilenceRunnable)
        mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
        val cb = onResultCallback
        onResultCallback = null
        onPartialCallback = null
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
        voiceStateFlow.value = VoiceUiState(
            isListening = false,
            recognizedText = finalText,
            partialTranscript = finalText,
            errorText = null
        )
        if (finalText.isNotBlank()) {
            cb?.invoke(finalText)
        }
    }

    private fun scheduleSpeechCompletionWatchdog(expectedDurationMs: Long) {
        speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            if (isStreamFinishing && tts?.isSpeaking != true && mediaPlayer?.isPlaying != true) {
                activeUtterances.clear()
                ttsStateFlow.value = TtsUiState(
                    isSpeaking = false,
                    isPaused = false,
                    speechRate = ttsStateFlow.value.speechRate
                )
                onTtsCompletionCallback?.invoke()
            }
        }
        speechWatchdogRunnable = r
        mainHandler.postDelayed(r, expectedDurationMs.coerceIn(1800L, 18000L))
    }

    private fun initOrGetTts() {
        mainHandler.post {
            if (tts != null && isTtsReady) return@post
            runCatching {
                tts = TextToSpeech(context) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        runCatching {
                            tts?.setAudioAttributes(
                                android.media.AudioAttributes.Builder()
                                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                        }
                        tts?.language = Locale.getDefault()
                        isTtsReady = true
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                ttsStateFlow.value = ttsStateFlow.value.copy(isSpeaking = true, isPaused = false)
                            }

                            override fun onDone(utteranceId: String?) {
                                if (utteranceId != null) {
                                    activeUtterances.remove(utteranceId)
                                }
                                if (activeUtterances.isEmpty() && isStreamFinishing) {
                                    speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
                                    ttsStateFlow.value = TtsUiState(
                                        isSpeaking = false,
                                        isPaused = false,
                                        speechRate = ttsStateFlow.value.speechRate
                                    )
                                    mainHandler.post {
                                        onTtsCompletionCallback?.invoke()
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (utteranceId != null) {
                                    activeUtterances.remove(utteranceId)
                                }
                                if (activeUtterances.isEmpty() && isStreamFinishing) {
                                    speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
                                    ttsStateFlow.value = TtsUiState(
                                        isSpeaking = false,
                                        isPaused = false,
                                        speechRate = ttsStateFlow.value.speechRate
                                    )
                                    mainHandler.post {
                                        onTtsCompletionCallback?.invoke()
                                    }
                                }
                            }
                        })
                        // Flush any sentences queued while TTS engine was warming up
                        val queued = ArrayList(pendingTtsQueue)
                        pendingTtsQueue.clear()
                        queued.forEach { (msgId, sentence, first) ->
                            enqueueSpeechSentence(msgId, sentence, first)
                        }
                    } else {
                        isTtsReady = false
                    }
                }
            }
        }
    }

    init {
        initOrGetTts()
    }

    fun startVoiceInput(
        isConversationalMode: Boolean = false,
        onPartialResult: (String) -> Unit = {},
        onResult: (String) -> Unit = {}
    ) {
        onResultCallback = onResult
        onPartialCallback = onPartialResult
        hasDeliveredRecognitionResult = false
        isUserDictatingActive = true
        isConversationalAutoSendMode = isConversationalMode
        accumulatedSessionTranscript = ""
        currentUtterancePartial = ""

        mainHandler.post {
            mainHandler.removeCallbacks(conversationalSilenceRunnable)
            mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            speechRecognizer = null
            try {
                mediaRecorder?.stop()
            } catch (_: Exception) {}
            try {
                mediaRecorder?.release()
            } catch (_: Exception) {}
            mediaRecorder = null

            voiceStateFlow.value = VoiceUiState(
                isListening = true,
                recognizedText = "",
                partialTranscript = "Listening... Speak your query",
                errorText = null
            )

            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                launchSpeechRecognizerCycle()
            } else {
                startFallbackAudioRecorder()
            }
        }
    }

    private fun launchSpeechRecognizerCycle() {
        if (!isUserDictatingActive) return
        try {
            isUsingFallbackRecorder = false
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!isUserDictatingActive) return
                    val currentFull = buildFullSpokenText()
                    voiceStateFlow.value = voiceStateFlow.value.copy(
                        isListening = true,
                        partialTranscript = currentFull.ifBlank { "Listening..." },
                        errorText = null
                    )
                }

                override fun onBeginningOfSpeech() {
                    if (!isUserDictatingActive) return
                    mainHandler.removeCallbacks(conversationalSilenceRunnable)
                    val currentFull = buildFullSpokenText()
                    voiceStateFlow.value = voiceStateFlow.value.copy(
                        isListening = true,
                        partialTranscript = currentFull.ifBlank { "Hearing voice..." }
                    )
                }

                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (!isUserDictatingActive) return
                    val currentFull = buildFullSpokenText()
                    if (isConversationalAutoSendMode && currentFull.isNotBlank()) {
                        mainHandler.removeCallbacks(conversationalSilenceRunnable)
                        mainHandler.postDelayed(conversationalSilenceRunnable, 1300L)
                    }
                }

                override fun onError(error: Int) {
                    if (!isUserDictatingActive || hasDeliveredRecognitionResult) return
                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            isUserDictatingActive = false
                            voiceStateFlow.value = VoiceUiState(
                                isListening = false,
                                recognizedText = "",
                                partialTranscript = "",
                                errorText = "Microphone permission is required for voice input."
                            )
                        }
                        SpeechRecognizer.ERROR_AUDIO -> {
                            startFallbackAudioRecorder()
                        }
                        else -> {
                            if (currentUtterancePartial.isNotBlank()) {
                                accumulatedSessionTranscript = buildFullSpokenText()
                                currentUtterancePartial = ""
                            }
                            val fullSoFar = buildFullSpokenText()
                            if (isConversationalAutoSendMode && fullSoFar.isNotBlank()) {
                                deliverFinalResultAndCloseSession(fullSoFar)
                            } else if (isUserDictatingActive) {
                                voiceStateFlow.value = voiceStateFlow.value.copy(
                                    isListening = true,
                                    recognizedText = fullSoFar,
                                    partialTranscript = fullSoFar.ifBlank { "Listening..." },
                                    errorText = null
                                )
                                mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
                                mainHandler.postDelayed(autoRestartRecognitionRunnable, 220L)
                            }
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (!isUserDictatingActive || hasDeliveredRecognitionResult) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val segment = matches?.firstOrNull()?.trim().orEmpty()
                    if (segment.isNotBlank()) {
                        currentUtterancePartial = segment
                        accumulatedSessionTranscript = buildFullSpokenText()
                        currentUtterancePartial = ""
                    }
                    val fullText = buildFullSpokenText()
                    if (fullText.isNotBlank()) {
                        voiceStateFlow.value = voiceStateFlow.value.copy(
                            isListening = true,
                            recognizedText = fullText,
                            partialTranscript = fullText,
                            errorText = null
                        )
                        onPartialCallback?.invoke(fullText)
                    }

                    if (isConversationalAutoSendMode && fullText.isNotBlank()) {
                        deliverFinalResultAndCloseSession(fullText)
                    } else if (isUserDictatingActive) {
                        mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
                        mainHandler.postDelayed(autoRestartRecognitionRunnable, 150L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isUserDictatingActive || hasDeliveredRecognitionResult) return
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotBlank()) {
                        currentUtterancePartial = partial
                        val fullPreview = buildFullSpokenText()
                        voiceStateFlow.value = voiceStateFlow.value.copy(
                            isListening = true,
                            partialTranscript = fullPreview,
                            recognizedText = fullPreview,
                            errorText = null
                        )
                        onPartialCallback?.invoke(fullPreview)
                        if (isConversationalAutoSendMode) {
                            mainHandler.removeCallbacks(conversationalSilenceRunnable)
                            mainHandler.postDelayed(conversationalSilenceRunnable, 1800L)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15000L)
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            startFallbackAudioRecorder()
        }
    }

    private fun startFallbackAudioRecorder() {
        try {
            isUsingFallbackRecorder = true
            val outFile = File(context.cacheDir, "voice_input_${System.currentTimeMillis()}.m4a")
            audioRecordFile = outFile
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder = recorder
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(16000)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            voiceStateFlow.value = VoiceUiState(
                isListening = true,
                partialTranscript = "Recording voice... Tap stop when done",
                errorText = null
            )
        } catch (e: Exception) {
            isUsingFallbackRecorder = false
            voiceStateFlow.value = VoiceUiState(
                isListening = false,
                partialTranscript = "",
                errorText = "Unable to access microphone: ${e.message ?: "Check permission"}"
            )
        }
    }

    fun stopVoiceInput() {
        mainHandler.post {
            isUserDictatingActive = false
            mainHandler.removeCallbacks(conversationalSilenceRunnable)
            mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
            if (isUsingFallbackRecorder) {
                isUsingFallbackRecorder = false
                try {
                    mediaRecorder?.stop()
                } catch (_: Exception) {}
                try {
                    mediaRecorder?.release()
                } catch (_: Exception) {}
                mediaRecorder = null

                val recordedFile = audioRecordFile
                audioRecordFile = null
                if (recordedFile != null && recordedFile.exists() && recordedFile.length() > 128L) {
                    voiceStateFlow.value = VoiceUiState(
                        isListening = false,
                        partialTranscript = "Transcribing audio...",
                        errorText = null
                    )
                    scope.launch(Dispatchers.IO) {
                        val b64 = runCatching {
                            val bytes = recordedFile.readBytes()
                            Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }.getOrDefault("")
                        runCatching { recordedFile.delete() }
                        if (b64.isNotBlank()) {
                            val audioAttachment = AttachmentItem(
                                id = UUID.randomUUID().toString(),
                                name = "voice_query.m4a",
                                uriString = "data:audio/mp4;base64,$b64",
                                mimeType = "audio/mp4",
                                sizeBytes = b64.length.toLong(),
                                attachmentType = AttachmentType.AUDIO,
                                base64Data = b64
                            )
                            val sttResult = routerProvider().routeTextRequest(
                                conversationId = "voice_stt",
                                prompt = "Convert this audio to text. Return only the exact spoken transcript without quotes.",
                                history = emptyList(),
                                attachments = listOf(audioAttachment)
                            )
                            withContext(Dispatchers.Main) {
                                sttResult.onSuccess { resp ->
                                    val text = resp.text.trim()
                                    val cb = onResultCallback
                                    onResultCallback = null
                                    hasDeliveredRecognitionResult = true
                                    voiceStateFlow.value = VoiceUiState(
                                        isListening = false,
                                        recognizedText = text,
                                        partialTranscript = text,
                                        errorText = null
                                    )
                                    if (text.isNotBlank()) {
                                        cb?.invoke(text)
                                    }
                                }.onFailure { err ->
                                    voiceStateFlow.value = VoiceUiState(
                                        isListening = false,
                                        recognizedText = "",
                                        partialTranscript = "",
                                        errorText = err.message ?: "Unable to transcribe audio right now."
                                    )
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                voiceStateFlow.value = VoiceUiState(isListening = false)
                            }
                        }
                    }
                } else {
                    voiceStateFlow.value = VoiceUiState(isListening = false)
                }
            } else {
                val latestPartial = buildFullSpokenText().ifBlank {
                    voiceStateFlow.value.partialTranscript
                        .takeIf {
                            it.isNotBlank() &&
                                !it.startsWith("Listening") &&
                                !it.startsWith("Hearing") &&
                                !it.startsWith("Processing")
                        }.orEmpty()
                }
                try {
                    speechRecognizer?.cancel()
                    speechRecognizer?.destroy()
                } catch (_: Exception) {}
                speechRecognizer = null
                if (!hasDeliveredRecognitionResult && latestPartial.isNotBlank()) {
                    hasDeliveredRecognitionResult = true
                    val cb = onResultCallback
                    onResultCallback = null
                    cb?.invoke(latestPartial)
                }
                voiceStateFlow.value = voiceStateFlow.value.copy(
                    isListening = false,
                    recognizedText = latestPartial,
                    partialTranscript = latestPartial
                )
            }
        }
    }

    fun cancelAndClearVoiceInput() {
        isUserDictatingActive = false
        hasDeliveredRecognitionResult = true
        onResultCallback = null
        onPartialCallback = null
        accumulatedSessionTranscript = ""
        currentUtterancePartial = ""
        mainHandler.removeCallbacks(conversationalSilenceRunnable)
        mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
        speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }

        val cleanupAction = {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            speechRecognizer = null
            try {
                mediaRecorder?.stop()
            } catch (_: Exception) {}
            try {
                mediaRecorder?.release()
            } catch (_: Exception) {}
            mediaRecorder = null
            isUsingFallbackRecorder = false
            voiceStateFlow.value = VoiceUiState(
                isListening = false,
                recognizedText = "",
                partialTranscript = "",
                errorText = null
            )
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            cleanupAction()
        } else {
            mainHandler.post(cleanupAction)
        }
    }

    private fun stopInternalResources() {
        isUserDictatingActive = false
        mainHandler.removeCallbacks(conversationalSilenceRunnable)
        mainHandler.removeCallbacks(autoRestartRecognitionRunnable)
        speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        onResultCallback = null
        onPartialCallback = null
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {}
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun stopVoiceRecognition() {
        stopVoiceInput()
    }

    fun clearVoiceError() {
        voiceStateFlow.value = voiceStateFlow.value.copy(errorText = null)
    }

    private fun configureBestLocaleForText(text: String) {
        val t = tts ?: return
        val hasHindi = text.any { it.code in 0x0900..0x097F }
        val targetLocale = if (hasHindi) Locale("hi", "IN") else Locale("en", "IN")
        runCatching {
            val res = t.isLanguageAvailable(targetLocale)
            if (res >= TextToSpeech.LANG_AVAILABLE) {
                t.language = targetLocale
            } else {
                t.language = Locale.US
            }
        }
    }

    private fun playNetworkTtsFallback(messageId: String, text: String, utteranceId: String) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val hasHindi = text.any { it.code in 0x0900..0x097F }
                val lang = if (hasHindi) "hi" else "en-IN"
                val snippet = text.take(195)
                val encoded = java.net.URLEncoder.encode(snippet, "UTF-8")
                val url = "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=$lang&q=$encoded"
                val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size > 128) {
                    val tempFile = File(context.cacheDir, "tts_${utteranceId}.mp3")
                    tempFile.writeBytes(bytes)
                    withContext(Dispatchers.Main) {
                        enqueueAndPlayNetworkAudio(messageId, tempFile, utteranceId)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onUtteranceFinished(utteranceId)
                    }
                }
            }.onFailure {
                withContext(Dispatchers.Main) {
                    onUtteranceFinished(utteranceId)
                }
            }
        }
    }

    private fun enqueueAndPlayNetworkAudio(messageId: String, file: File, utteranceId: String) {
        if (isPlayingNetworkAudio && mediaPlayer?.isPlaying == true) {
            networkAudioQueue.add(Triple(messageId, file, utteranceId))
            return
        }
        playSingleNetworkAudioFile(messageId, file, utteranceId)
    }

    private fun playSingleNetworkAudioFile(messageId: String, file: File, utteranceId: String) {
        isPlayingNetworkAudio = true
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        val mp = android.media.MediaPlayer()
        mediaPlayer = mp
        mp.setDataSource(file.absolutePath)
        mp.setOnCompletionListener {
            runCatching { file.delete() }
            onUtteranceFinished(utteranceId)
            playNextNetworkAudioOrFinish()
        }
        mp.setOnErrorListener { _, _, _ ->
            runCatching { file.delete() }
            onUtteranceFinished(utteranceId)
            playNextNetworkAudioOrFinish()
            true
        }
        try {
            mp.prepare()
            mp.start()
            ttsStateFlow.value = TtsUiState(
                isSpeaking = true,
                isPaused = false,
                speechRate = ttsStateFlow.value.speechRate,
                speakingMessageId = messageId,
                currentMessageId = messageId
            )
        } catch (_: Exception) {
            runCatching { file.delete() }
            onUtteranceFinished(utteranceId)
            playNextNetworkAudioOrFinish()
        }
    }

    private fun playNextNetworkAudioOrFinish() {
        val next = synchronized(networkAudioQueue) {
            if (networkAudioQueue.isNotEmpty()) networkAudioQueue.removeAt(0) else null
        }
        if (next != null) {
            playSingleNetworkAudioFile(next.first, next.second, next.third)
        } else {
            isPlayingNetworkAudio = false
            if (activeUtterances.isEmpty() && isStreamFinishing) {
                speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
                ttsStateFlow.value = TtsUiState(
                    isSpeaking = false,
                    isPaused = false,
                    speechRate = ttsStateFlow.value.speechRate
                )
                onTtsCompletionCallback?.invoke()
            }
        }
    }

    private fun onUtteranceFinished(utteranceId: String) {
        activeUtterances.remove(utteranceId)
        if (activeUtterances.isEmpty() && !isPlayingNetworkAudio && isStreamFinishing) {
            speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
            ttsStateFlow.value = TtsUiState(
                isSpeaking = false,
                isPaused = false,
                speechRate = ttsStateFlow.value.speechRate
            )
            onTtsCompletionCallback?.invoke()
        }
    }

    fun prepareStreamingSpeech(messageId: String) {
        activeUtterances.clear()
        pendingTtsQueue.clear()
        synchronized(networkAudioQueue) {
            networkAudioQueue.forEach { runCatching { it.second.delete() } }
            networkAudioQueue.clear()
        }
        isPlayingNetworkAudio = false
        isStreamFinishing = false
        speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        initOrGetTts()
        mainHandler.post {
            tts?.stop()
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
        }
    }

    fun enqueueSpeechSentence(messageId: String, sentence: String, isFirstChunk: Boolean) {
        val cleanSentence = sentence
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("[#*_`~>|]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanSentence.isBlank()) return

        val utteranceId = "${messageId}_${UUID.randomUUID().toString().take(8)}"
        activeUtterances.add(utteranceId)
        mainHandler.post {
            if (isTtsReady && tts != null) {
                configureBestLocaleForText(cleanSentence)
                tts?.setSpeechRate(ttsStateFlow.value.speechRate)
                val queueMode = if (isFirstChunk) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val speakRes = tts?.speak(cleanSentence, queueMode, null, utteranceId) ?: TextToSpeech.ERROR
                if (speakRes == TextToSpeech.SUCCESS) {
                    ttsStateFlow.value = TtsUiState(
                        isSpeaking = true,
                        isPaused = false,
                        speechRate = ttsStateFlow.value.speechRate,
                        speakingMessageId = messageId,
                        currentMessageId = messageId
                    )
                    scheduleSpeechCompletionWatchdog(cleanSentence.length * 85L + 3000L)
                } else {
                    playNetworkTtsFallback(messageId, cleanSentence, utteranceId)
                }
            } else {
                playNetworkTtsFallback(messageId, cleanSentence, utteranceId)
            }
        }
    }

    fun markStreamingSpeechFinished() {
        isStreamFinishing = true
        mainHandler.post {
            if (activeUtterances.isEmpty() && pendingTtsQueue.isEmpty() && tts?.isSpeaking != true && mediaPlayer?.isPlaying != true) {
                speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
                ttsStateFlow.value = TtsUiState(
                    isSpeaking = false,
                    isPaused = false,
                    speechRate = ttsStateFlow.value.speechRate
                )
                onTtsCompletionCallback?.invoke()
            } else {
                scheduleSpeechCompletionWatchdog(6500L)
            }
        }
    }

    fun speakMessage(messageId: String, content: String) {
        val cleanText = content
            .replace(Regex("```[\\s\\S]*?```"), " code block ")
            .replace(Regex("[#*_`~>]"), "")
            .trim()
        if (cleanText.isBlank()) return

        activeUtterances.clear()
        pendingTtsQueue.clear()
        isStreamFinishing = true
        activeUtterances.add(messageId)
        mainHandler.post {
            if (isTtsReady && tts != null) {
                configureBestLocaleForText(cleanText)
                tts?.setSpeechRate(ttsStateFlow.value.speechRate)
                val res = tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId) ?: TextToSpeech.ERROR
                if (res == TextToSpeech.SUCCESS) {
                    ttsStateFlow.value = TtsUiState(
                        isSpeaking = true,
                        isPaused = false,
                        speechRate = ttsStateFlow.value.speechRate,
                        speakingMessageId = messageId,
                        currentMessageId = messageId
                    )
                    scheduleSpeechCompletionWatchdog(cleanText.length * 80L + 3000L)
                } else {
                    playNetworkTtsFallback(messageId, cleanText, messageId)
                }
            } else {
                initOrGetTts()
                playNetworkTtsFallback(messageId, cleanText, messageId)
            }
        }
    }

    fun stopSpeech() {
        activeUtterances.clear()
        pendingTtsQueue.clear()
        synchronized(networkAudioQueue) {
            networkAudioQueue.forEach { runCatching { it.second.delete() } }
            networkAudioQueue.clear()
        }
        isPlayingNetworkAudio = false
        isStreamFinishing = false
        speechWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        mainHandler.post {
            tts?.stop()
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
            ttsStateFlow.value = TtsUiState(
                isSpeaking = false,
                isPaused = false,
                speechRate = ttsStateFlow.value.speechRate,
                speakingMessageId = null,
                currentMessageId = null
            )
        }
    }

    fun pauseSpeech() {
        mainHandler.post {
            tts?.stop()
            ttsStateFlow.value = ttsStateFlow.value.copy(isSpeaking = false, isPaused = true)
        }
    }

    fun resumeSpeech() {
        ttsStateFlow.value = ttsStateFlow.value.copy(isSpeaking = true, isPaused = false)
    }

    fun updateSpeechSettings(rate: Float, pitch: Float) {
        ttsStateFlow.value = ttsStateFlow.value.copy(speechRate = rate)
        mainHandler.post {
            tts?.setSpeechRate(rate)
            tts?.setPitch(pitch)
        }
    }

    fun release() {
        mainHandler.post {
            stopInternalResources()
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val db = AppDatabase.getInstance(context)
    val dao: AetherDao = db.aetherDao()

    val authRepo = AuthRepository(context)
    val authRepository: AuthRepository get() = authRepo
    val dpdpManager: com.example.core.dpdp.DpdpComplianceManager get() = authRepo.dpdpManager
    val dpdpConsentRecords = authRepo.dpdpManager.consentAuditRecords
    val dataPrincipalRequests = authRepo.dpdpManager.dataPrincipalRequests
    val grievanceTickets = authRepo.dpdpManager.grievanceTickets
    val securityIncidents = authRepo.dpdpManager.securityIncidents

    val securityManager = SecurityManager(context)
    val providerManager = ProviderManager(securityManager, context)
    val externalIntegrationManager = ExternalIntegrationManager(context, securityManager)
    val pluginManager = PluginManager(context).apply { attachContext(context) }
    val supabaseRepo = SupabaseServiceRepository(securityManager)
    val supabaseRestClient = SupabaseDirectRestClient(securityManager)
    val realtimeManager = SupabaseRealtimeManager(dao)
    val attachmentManager = AttachmentAndExportManager(context)
    val notificationService = CloudNotificationService(context)
    val firebaseRepo = FirebaseServiceRepository(context)
    val autonomousMarketingEngine = com.example.domain.marketing.AutonomousMarketingEngine(
        context = context,
        dao = dao,
        providerManager = providerManager,
        securityManager = securityManager,
        externalIntegrationManager = externalIntegrationManager,
        firebaseRepo = firebaseRepo,
        supabaseRepo = supabaseRepo
    )
    private var conversationListenerRegistration: ListenerRegistration? = null
    private var messageListenerRegistration: ListenerRegistration? = null
    private val settingsPrefs = context.getSharedPreferences("aether_settings_prefs", Context.MODE_PRIVATE)

    // Navigation & Shell State
    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val backStack = mutableListOf<AppDestination>()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private var activeStreamJob: Job? = null

    private val _requestLifecycleState = MutableStateFlow(RequestLifecycleState.COMPLETED)
    val requestLifecycleState: StateFlow<RequestLifecycleState> = _requestLifecycleState.asStateFlow()

    private val _messageDeliveryStates = MutableStateFlow<Map<String, MessageDeliveryState>>(emptyMap())
    val messageDeliveryStates: StateFlow<Map<String, MessageDeliveryState>> = _messageDeliveryStates.asStateFlow()

    private val idempotencyPrefs = context.getSharedPreferences("indos_charged_requests_prefs", Context.MODE_PRIVATE)

    private val isSubmittingAtomic = java.util.concurrent.atomic.AtomicBoolean(false)
    private var lastSubmitTimestamp = 0L
    private val inFlightRequestIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _isSubmittingMessage = MutableStateFlow(false)
    val isSubmittingMessage: StateFlow<Boolean> = _isSubmittingMessage.asStateFlow()

    val routingPolicy: StateFlow<com.example.providers.RoutingPolicy> = providerManager.routingPolicy

    fun setRoutingPolicy(policy: com.example.providers.RoutingPolicy) {
        providerManager.setRoutingPolicy(policy)
    }

    fun moveProviderUp(providerId: String) {
        providerManager.moveProviderUp(providerId)
    }

    fun moveProviderDown(providerId: String) {
        providerManager.moveProviderDown(providerId)
    }


    fun isNetworkAvailable(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val net = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    fun isRequestProcessed(idempotencyKey: String): Boolean {
        return idempotencyPrefs.contains(idempotencyKey) || inFlightRequestIds.contains(idempotencyKey)
    }

    fun markRequestProcessed(idempotencyKey: String, status: String) {
        if (idempotencyKey.isNotBlank()) {
            idempotencyPrefs.edit().putString(idempotencyKey, "$status:${System.currentTimeMillis()}").apply()
            inFlightRequestIds.remove(idempotencyKey)
        }
    }

    private val _activeError = MutableStateFlow<NormalizedError?>(null)
    val activeError: StateFlow<NormalizedError?> = _activeError.asStateFlow()

    // Chat & Conversation State
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _isTemporaryChatMode = MutableStateFlow(false)
    val isTemporaryChatMode: StateFlow<Boolean> = _isTemporaryChatMode.asStateFlow()
    private val temporaryConversationIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<AttachmentItem>>(emptyList())
    val pendingAttachments: StateFlow<List<AttachmentItem>> = _pendingAttachments.asStateFlow()

    private val _editingMessage = MutableStateFlow<ChatMessage?>(null)
    val editingMessage: StateFlow<ChatMessage?> = _editingMessage.asStateFlow()

    val editingMessageId: StateFlow<String?> = _editingMessage.map { it?.id }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _chatGenerationMode = MutableStateFlow(ChatGenerationMode.AUTO)
    val chatGenerationMode: StateFlow<ChatGenerationMode> = _chatGenerationMode.asStateFlow()

    // Providers, Models & Routing
    val providers: StateFlow<List<AIProviderConfig>> = providerManager.providers
    val models: StateFlow<List<AIModelConfig>> = providerManager.models
    val routingConfig: StateFlow<Map<ModelCapability, ModelRoutingConfig>> = providerManager.routingConfig
    val routerAttemptLogs: StateFlow<List<RouterAttemptLog>> = providerManager.router.attemptLogs
    val externalIntegrations: StateFlow<List<ExternalApiIntegrationConfig>> = externalIntegrationManager.integrations

    private val _discoveringProviderId = MutableStateFlow<String?>(null)
    val discoveringProviderId: StateFlow<String?> = _discoveringProviderId.asStateFlow()

    private val _apiTestResults = MutableStateFlow<Map<String, ApiTestResult>>(emptyMap())
    val apiTestResults: StateFlow<Map<String, ApiTestResult>> = _apiTestResults.asStateFlow()

    private val _testingTargetId = MutableStateFlow<String?>(null)
    val testingTargetId: StateFlow<String?> = _testingTargetId.asStateFlow()

    private val _isBatchTestingModels = MutableStateFlow(false)
    val isBatchTestingModels: StateFlow<Boolean> = _isBatchTestingModels.asStateFlow()

    private val _batchTestProgressText = MutableStateFlow("")
    val batchTestProgressText: StateFlow<String> = _batchTestProgressText.asStateFlow()

    private val _selectedProviderId = MutableStateFlow("provider_indos")
    val selectedProviderId: StateFlow<String> = _selectedProviderId.asStateFlow()

    private val _selectedModelId = MutableStateFlow("model_provider_indos_openai_gpt_5_5")
    val selectedModelId: StateFlow<String> = _selectedModelId.asStateFlow()

    private fun defaultModelFallback(): AIModelConfig =
        providerManager.models.value.firstOrNull { it.isDefault }
            ?: providerManager.models.value.firstOrNull()
            ?: AIModelConfig(
                id = "model_provider_indos_openai_gpt_5_5",
                providerId = "provider_indos",
                providerName = "Indos AI Gateway",
                displayName = "GPT-5.5",
                modelIdentifier = "openai/gpt-5.5",
                description = "Primary multimodal model",
                tier = ModelTier.ADVANCED,
                contextWindowTokens = 128000,
                creditsPerRequest = 1
            )

    private fun defaultProviderFallback(): AIProviderConfig =
        providerManager.providers.value.firstOrNull { it.isDefault }
            ?: providerManager.providers.value.firstOrNull()
            ?: AIProviderConfig(
                id = "provider_indos",
                name = "Indos AI Gateway",
                providerType = ProviderType.INDOS,
                baseUrl = "https://indos.tech/v1"
            )

    val selectedModel: StateFlow<AIModelConfig> = combine(models, _selectedModelId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull() ?: defaultModelFallback()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultModelFallback())

    val selectedProvider: StateFlow<AIProviderConfig> = combine(providers, _selectedProviderId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull() ?: defaultProviderFallback()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultProviderFallback())

    // User Settings
    private val _settings = MutableStateFlow(loadPersistedSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    // Auth
    val currentUser: StateFlow<UserProfile?> = authRepo.currentUser
    val authState: StateFlow<AuthUiState> = authRepo.authState

    // Notifications & Audit
    val notifications: StateFlow<List<AppNotification>> = currentUser.flatMapLatest { user ->
        dao.observeNotifications(user?.uid ?: "usr_default").map { list -> list.map { it.toDomain() } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = notifications.map { list ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val auditLogs: StateFlow<List<AuditLog>> = dao.observeAuditLogs().map { list ->
        list.map { it.toDomain() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Conversations & Messages
    val activeConversations: StateFlow<List<Conversation>> = currentUser.flatMapLatest { user ->
        dao.observeActiveConversations(user?.uid ?: "usr_default").map { list ->
            list.filterNot { it.id.startsWith("temp_") }.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedConversations: StateFlow<List<Conversation>> = currentUser.flatMapLatest { user ->
        dao.observeArchivedConversations(user?.uid ?: "usr_default").map { list ->
            list.filterNot { it.id.startsWith("temp_") }.map { it.toDomain() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedConversations: StateFlow<List<Conversation>> = activeConversations.map { list ->
        list.filter { it.isPinned }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeConversationMessages: StateFlow<List<ChatMessage>> = _activeConversationId.flatMapLatest { convId ->
        if (convId == null) {
            flowOf(emptyList())
        } else {
            combine(
                dao.observeMessagesForConversation(convId),
                dao.observeAttachmentsForConversation(convId)
            ) { msgs, atts ->
                val attsByMsg = atts.groupBy { it.messageId }
                msgs.map { m ->
                    val domainAtts = attsByMsg[m.id]?.map { it.toDomain() } ?: emptyList()
                    m.toDomain().copy(attachments = domainAtts)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Attachments
    val allUserAttachments: StateFlow<List<AttachmentItem>> = currentUser.flatMapLatest { user ->
        dao.observeAllUserAttachments(user?.uid ?: "usr_default").map { list -> list.map { it.toDomain() } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.UPDATED_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    val recentSearches: StateFlow<List<String>> = currentUser.flatMapLatest { user ->
        dao.observeRecentSearches(user?.uid ?: "usr_default").map { list -> list.map { it.query } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchResultsConversations = MutableStateFlow<List<Conversation>>(emptyList())
    val searchResultsConversations: StateFlow<List<Conversation>> = _searchResultsConversations.asStateFlow()

    private val _searchResultsMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val searchResultsMessages: StateFlow<List<ChatMessage>> = _searchResultsMessages.asStateFlow()

    // Image Studio
    private val _isGeneratingImage = MutableStateFlow(false)
    val isGeneratingImage: StateFlow<Boolean> = _isGeneratingImage.asStateFlow()

    val generatedImages: StateFlow<List<GeneratedImageItem>> = dao.observeGeneratedImages().map { list ->
        list.map { it.toDomain() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Video Studio
    private val _isGeneratingVideo = MutableStateFlow(false)
    val isGeneratingVideo: StateFlow<Boolean> = _isGeneratingVideo.asStateFlow()

    private val _videoGenerationProgress = MutableStateFlow("Preparing video model...")
    val videoGenerationProgress: StateFlow<String> = _videoGenerationProgress.asStateFlow()

    val generatedVideos: StateFlow<List<GeneratedVideoItem>> = dao.observeGeneratedVideos().map { list ->
        list.map { it.toDomain() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val showcasePrefs = context.getSharedPreferences("admin_showcase_photos_prefs", Context.MODE_PRIVATE)
    private val _adminShowcaseImages = MutableStateFlow<List<ShowcaseImageItem>>(loadPersistedShowcaseItems())
    val adminShowcaseImages: StateFlow<List<ShowcaseImageItem>> = _adminShowcaseImages.asStateFlow()

    private val videoShowcasePrefs = context.getSharedPreferences("admin_showcase_videos_prefs", Context.MODE_PRIVATE)
    private val _adminShowcaseVideos = MutableStateFlow<List<ShowcaseVideoItem>>(loadPersistedVideoShowcaseItems())
    val adminShowcaseVideos: StateFlow<List<ShowcaseVideoItem>> = _adminShowcaseVideos.asStateFlow()

    private val subscriptionPlansPrefs = context.getSharedPreferences("admin_subscription_plans_prefs", Context.MODE_PRIVATE)
    private val _subscriptionPlanConfigs = MutableStateFlow<List<SubscriptionPlanConfig>>(loadPersistedSubscriptionPlans())
    val subscriptionPlanConfigs: StateFlow<List<SubscriptionPlanConfig>> = _subscriptionPlanConfigs.asStateFlow()

    // TTS Voice Presets & Custom Voice Cloning
    private val ttsVoicePrefs = context.getSharedPreferences("admin_tts_voice_prefs", Context.MODE_PRIVATE)
    private val _ttsVoicePresets = MutableStateFlow(loadPersistedTtsPresets())
    val ttsVoicePresets: StateFlow<List<TtsVoicePresetConfig>> = _ttsVoicePresets.asStateFlow()

    private val _selectedTtsVoiceId = MutableStateFlow(ttsVoicePrefs.getString("selected_tts_id", "preset_pro") ?: "preset_pro")
    val selectedTtsVoiceId: StateFlow<String> = _selectedTtsVoiceId.asStateFlow()

    private val _isAutoSpeakTtsEnabled = MutableStateFlow(ttsVoicePrefs.getBoolean("auto_speak_tts_enabled", true))
    val isAutoSpeakTtsEnabled: StateFlow<Boolean> = _isAutoSpeakTtsEnabled.asStateFlow()

    private val _autoSendVoiceOnSpeechComplete = MutableStateFlow(ttsVoicePrefs.getBoolean("auto_send_voice", false))
    val autoSendVoiceOnSpeechComplete: StateFlow<Boolean> = _autoSendVoiceOnSpeechComplete.asStateFlow()

    fun toggleAutoSpeakTts(enabled: Boolean) {
        _isAutoSpeakTtsEnabled.value = enabled
        ttsVoicePrefs.edit().putBoolean("auto_speak_tts_enabled", enabled).apply()
        updateSettings { it.copy(autoReadAloud = enabled) }
        if (!enabled) {
            voiceAndTtsManager.stopSpeech()
        }
    }

    fun toggleAutoSendVoice(enabled: Boolean) {
        _autoSendVoiceOnSpeechComplete.value = enabled
        ttsVoicePrefs.edit().putBoolean("auto_send_voice", enabled).apply()
    }

    val userStorageQuotaInfo: StateFlow<UserStorageQuotaInfo> = kotlinx.coroutines.flow.combine(
        allUserAttachments,
        currentUser,
        _subscriptionPlanConfigs,
        dao.observeGeneratedImages(),
        dao.observeGeneratedVideos()
    ) { attachments: List<AttachmentItem>, user: UserProfile?, plans: List<SubscriptionPlanConfig>, images: List<GeneratedImageEntity>, videos: List<GeneratedVideoEntity> ->
        val userPlanCode = user?.plan?.name ?: "FREE"
        val activePlanConfig = plans.find { it.planCode.equals(userPlanCode, ignoreCase = true) }
            ?: plans.firstOrNull() ?: defaultSubscriptionPlanConfigs().first()

        val totalAttachmentBytes = attachments.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val totalImageBytes = images.size * 250_000L
        val totalVideoBytes = videos.size * 2_500_000L
        val totalUsedBytes = totalAttachmentBytes + totalImageBytes + totalVideoBytes
        val usedMb = totalUsedBytes / (1024.0 * 1024.0)

        val monthlyLimit = if (activePlanConfig.monthlyStorageLimitMb > 0) activePlanConfig.monthlyStorageLimitMb else 2000L
        val dailyLimit = if (activePlanConfig.dailyStorageLimitMb > 0) activePlanConfig.dailyStorageLimitMb else 100L
        val remainingMb = (monthlyLimit.toDouble() - usedMb).coerceAtLeast(0.0)
        val usagePct = if (monthlyLimit > 0) ((usedMb / monthlyLimit) * 100).toFloat().coerceIn(0f, 100f) else 0f

        val oneDayAgo = System.currentTimeMillis() - 86_400_000L
        UserStorageQuotaInfo(
            usedBytes = totalUsedBytes,
            usedMb = String.format(java.util.Locale.US, "%.1f", usedMb).toDoubleOrNull() ?: usedMb,
            dailyLimitMb = dailyLimit,
            monthlyLimitMb = monthlyLimit,
            remainingMb = String.format(java.util.Locale.US, "%.1f", remainingMb).toDoubleOrNull() ?: remainingMb,
            usagePercentage = usagePct,
            dailyUploadsCount = attachments.count { it.createdAt > oneDayAgo },
            dailyUploadsLimit = activePlanConfig.maxUploadFileCount,
            monthlyUploadsCount = attachments.size,
            dailyChatsCount = 0,
            dailyChatsLimit = activePlanConfig.dailyChatLimit,
            dailyImagesCount = images.count { it.createdAt > oneDayAgo },
            dailyImagesLimit = activePlanConfig.dailyImageLimit,
            dailyVideosCount = videos.count { it.createdAt > oneDayAgo },
            dailyVideosLimit = activePlanConfig.dailyVideoLimit,
            currentPlanTitle = activePlanConfig.title
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserStorageQuotaInfo())

    private fun defaultTtsPresets(): List<TtsVoicePresetConfig> {
        return listOf(
            TtsVoicePresetConfig("preset_pro", "Natural Professional (Standard)", "Clear, professional, and balanced tone for general assistant responses.", false, "", 1.0f, 1.0f, "hi-IN"),
            TtsVoicePresetConfig("preset_warm", "Warm Conversational Assistant", "Friendly, welcoming, and slightly warm tone for everyday chats.", false, "", 1.05f, 1.1f, "hi-IN"),
            TtsVoicePresetConfig("preset_deep", "Deep Sovereign AI Persona", "Authoritative, calm, and grounded voice profile.", false, "", 0.95f, 0.85f, "hi-IN"),
            TtsVoicePresetConfig("preset_cinematic", "Cinematic Expressive", "High-energy, expressive, and dynamic voice tone.", false, "", 1.1f, 1.25f, "hi-IN")
        )
    }

    private fun loadPersistedTtsPresets(): List<TtsVoicePresetConfig> {
        val raw = ttsVoicePrefs.getString("presets_json", null)
        if (raw.isNullOrBlank()) return defaultTtsPresets()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<TtsVoicePresetConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    TtsVoicePresetConfig(
                        id = o.optString("id", "preset_$i"),
                        name = o.optString("name", "Voice"),
                        description = o.optString("description", ""),
                        isCustom = o.optBoolean("isCustom", false),
                        sampleUri = o.optString("sampleUri", ""),
                        speechRate = o.optDouble("speechRate", 1.0).toFloat(),
                        pitch = o.optDouble("pitch", 1.0).toFloat(),
                        languageCode = o.optString("languageCode", "hi-IN")
                    )
                )
            }
            if (list.isEmpty()) defaultTtsPresets() else list
        }.getOrDefault(defaultTtsPresets())
    }

    private fun persistTtsPresets(presets: List<TtsVoicePresetConfig>) {
        runCatching {
            val arr = org.json.JSONArray()
            presets.forEach { p ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("description", p.description)
                        .put("isCustom", p.isCustom)
                        .put("sampleUri", p.sampleUri)
                        .put("speechRate", p.speechRate.toDouble())
                        .put("pitch", p.pitch.toDouble())
                        .put("languageCode", p.languageCode)
                )
            }
            ttsVoicePrefs.edit().putString("presets_json", arr.toString()).apply()
        }
    }

    fun selectTtsVoicePreset(id: String) {
        _selectedTtsVoiceId.value = id
        ttsVoicePrefs.edit().putString("selected_tts_id", id).apply()
        val preset = _ttsVoicePresets.value.find { it.id == id }
        if (preset != null) {
            voiceAndTtsManager.updateSpeechSettings(preset.speechRate, preset.pitch)
            postSnackbar("Active TTS Voice: ${preset.name}")
        }
    }

    fun addCustomClonedVoice(name: String, description: String, sampleUri: String, speechRate: Float, pitch: Float) {
        val newPreset = TtsVoicePresetConfig(
            id = "custom_voice_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Cloned Custom Voice" },
            description = description.trim().ifBlank { "Custom cloned voice from audio sample reference." },
            isCustom = true,
            sampleUri = sampleUri,
            speechRate = speechRate.coerceIn(0.5f, 2.0f),
            pitch = pitch.coerceIn(0.5f, 2.0f),
            languageCode = "hi-IN"
        )
        val updated = _ttsVoicePresets.value + newPreset
        _ttsVoicePresets.value = updated
        persistTtsPresets(updated)
        selectTtsVoicePreset(newPreset.id)
        postSnackbar("Successfully cloned and created custom voice '${newPreset.name}'!")
    }

    fun deleteCustomTtsVoice(id: String) {
        val updated = _ttsVoicePresets.value.filterNot { it.id == id }
        _ttsVoicePresets.value = updated
        persistTtsPresets(updated)
        if (_selectedTtsVoiceId.value == id) {
            selectTtsVoicePreset("preset_pro")
        }
        postSnackbar("Removed custom voice")
    }

    fun testTtsVoicePreview(preset: TtsVoicePresetConfig, sampleText: String = "नमस्ते! यह Aether AI का नया वॉयस क्लोनिंग और टीडीएस परीक्षण है।") {
        voiceAndTtsManager.updateSpeechSettings(preset.speechRate, preset.pitch)
        voiceAndTtsManager.speakMessage("preview_${preset.id}", sampleText)
        postSnackbar("Testing voice '${preset.name}'...")
    }

    // Usage & Credits
    private val _creditBalance = MutableStateFlow(
        CreditBalance(
            userId = "usr_client",
            remainingCredits = 500,
            usedCreditsToday = 0,
            usedCreditsMonth = 0,
            dailyLimit = 500,
            monthlyLimit = 15000,
            requestsToday = 0,
            tokensToday = 0,
            imagesGeneratedCount = 0,
            filesProcessedCount = 0,
            voiceSecondsCount = 0
        )
    )
    val creditBalance: StateFlow<CreditBalance> = _creditBalance.asStateFlow()

    val usageHistory: StateFlow<List<UsageRecord>> = currentUser.flatMapLatest { user ->
        dao.observeUsageRecords(user?.uid ?: "usr_default").map { list -> list.map { it.toDomain() } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Voice & TTS
    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _ttsState = MutableStateFlow(TtsUiState())
    val ttsState: StateFlow<TtsUiState> = _ttsState.asStateFlow()

    private val _isConversationalVoiceMode = MutableStateFlow(false)
    val isConversationalVoiceMode: StateFlow<Boolean> = _isConversationalVoiceMode.asStateFlow()

    val voiceAndTtsManager = VoiceAndTtsController(
        context = context,
        scope = viewModelScope,
        routerProvider = { providerManager.router },
        voiceStateFlow = _voiceState,
        ttsStateFlow = _ttsState
    ).apply {
        onTtsCompletionCallback = {
            if (_isConversationalVoiceMode.value && !_isStreaming.value) {
                startConversationalListeningTurn()
            }
        }
    }
    private var voiceInputBasePrefix: String = ""

    // Maintenance & Feature Flags
    private val _maintenanceMode = MutableStateFlow(false)
    val maintenanceMode: StateFlow<Boolean> = _maintenanceMode.asStateFlow()

    private val _featureFlags = MutableStateFlow(
        listOf(
            FeatureFlag(id = "ff_reasoning", key = "REASONING_ENGINE", name = "Advanced Reasoning Engine", description = "Enable deep multi-step reasoning for complex queries", isEnabled = true),
            FeatureFlag(id = "ff_stream", key = "STREAMING_ENABLED", name = "Real-Time Token Streaming", description = "Stream tokens in real time from selected AI provider", isEnabled = true),
            FeatureFlag(id = "ff_images", key = "IMAGE_STUDIO", name = "AI Image Studio", description = "Enable image generation and visual rendering", isEnabled = true),
            FeatureFlag(id = "ff_files", key = "ATTACHMENTS_PROCESSOR", name = "Document & Attachment Analysis", description = "Allow uploading PDFs, TXT, CSV, JSON, and images", isEnabled = true),
            FeatureFlag(id = "ff_sync", key = "OFFLINE_SYNC", name = "Supabase Cloud Sync", description = "Bidirectional sync between local Room cache and Supabase", isEnabled = true),
            FeatureFlag(id = "ff_zapupi", key = "ZAP_UPI_PAYMENTS", name = "ZapUPI Payment Gateway", description = "Enable live UPI checkout and webhook verification", isEnabled = true),
            FeatureFlag(id = "ff_plugins", key = "PLUGIN_MARKETPLACE", name = "Plugin Architecture & SWB Studio", description = "Enable modular plugins including Sketchware Pro (.swb) Studio", isEnabled = true)
        )
    )
    val featureFlags: StateFlow<List<FeatureFlag>> = _featureFlags.asStateFlow()

    // Plugins & Global AI Brain (Cross-Chat Memory & User Brain Instructions)
    val plugins: StateFlow<List<PluginDefinition>> = pluginManager.plugins
    private val _activeReferencedPlugins = MutableStateFlow<List<PluginDefinition>>(emptyList())
    val activeReferencedPlugins: StateFlow<List<PluginDefinition>> = _activeReferencedPlugins.asStateFlow()

    fun attachPluginToChat(plugin: PluginDefinition) {
        if (!plugin.isInstalled) {
            pluginManager.installPlugin(plugin.id)
        } else if (!plugin.isEnabled) {
            pluginManager.togglePlugin(plugin.id, true)
        }
        val activePlugin = plugin.copy(isInstalled = true, isEnabled = true)
        val current = _activeReferencedPlugins.value
        if (current.none { it.id == activePlugin.id }) {
            _activeReferencedPlugins.value = current + activePlugin
        }
        postSnackbar("${activePlugin.iconEmoji} ${activePlugin.name} plugin active in chat")
    }

    fun activatePluginDirectlyInChat(plugin: PluginDefinition) {
        attachPluginToChat(plugin)
        val typedText = _inputText.value.trim()
        val promptToSend = typedText.ifBlank {
            "Activate ${plugin.iconEmoji} ${plugin.name} plugin in this chat and show how I can use its tools right now."
        }
        sendMessage(overridePrompt = promptToSend)
    }

    fun removeReferencedPlugin(pluginId: String) {
        _activeReferencedPlugins.value = _activeReferencedPlugins.value.filterNot { it.id == pluginId }
    }

    fun clearReferencedPlugins() {
        _activeReferencedPlugins.value = emptyList()
    }

    val brainMemories: StateFlow<List<BrainMemoryItem>> = pluginManager.brainMemories
    val isBrainMemoryEnabled: StateFlow<Boolean> = pluginManager.isBrainMemoryEnabled
    val userBrainInstruction: StateFlow<String> = pluginManager.userBrainInstruction
    val userDomainCounts: StateFlow<Map<String, Int>> = pluginManager.userDomainCounts

    // Admin Sovereign Brand Identity, Selectable Brand Models & Editable/Deleteable Admin Rules
    val sovereignBrandConfig = pluginManager.sovereignBrandConfig
    val adminBrandModels = pluginManager.adminBrandModels
    val adminInstructionRules = pluginManager.adminInstructionRules

    private fun syncBrandStateToCloudAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                supabaseRestClient.syncAdminBrandStateToCloud(
                    brandConfig = pluginManager.sovereignBrandConfig.value,
                    models = pluginManager.adminBrandModels.value,
                    rules = pluginManager.adminInstructionRules.value
                )
            }
        }
    }

    fun updateSovereignBrandConfig(config: com.example.domain.plugin.SovereignBrandConfig) {
        pluginManager.updateSovereignBrandConfig(config)
        syncBrandStateToCloudAsync()
        postSnackbar("Saved Sovereign Brand & Creator Identity")
    }

    fun selectAdminBrandModel(modelId: String) {
        pluginManager.selectAdminBrandModel(modelId)
        syncBrandStateToCloudAsync()
        val modelName = pluginManager.getActiveBrandModelProfile().modelName
        postSnackbar("Active Brand Model Identity: $modelName")
    }

    fun upsertAdminBrandModel(profile: com.example.domain.plugin.AdminBrandModelProfile) {
        pluginManager.upsertAdminBrandModel(profile)
        syncBrandStateToCloudAsync()
        postSnackbar("Saved Brand Model Identity: ${profile.modelName}")
    }

    fun deleteAdminBrandModel(modelId: String) {
        pluginManager.deleteAdminBrandModel(modelId)
        syncBrandStateToCloudAsync()
        postSnackbar("Deleted Brand Model Identity")
    }

    fun addAdminInstructionRule(title: String, instructionText: String) {
        pluginManager.addAdminInstructionRule(title, instructionText)
        syncBrandStateToCloudAsync()
        postSnackbar("Added Admin Instruction Rule")
    }

    fun updateAdminInstructionRule(id: String, title: String, instructionText: String) {
        pluginManager.updateAdminInstructionRule(id, title, instructionText)
        syncBrandStateToCloudAsync()
        postSnackbar("Updated Admin Instruction Rule")
    }

    fun toggleAdminInstructionRule(id: String, enabled: Boolean) {
        pluginManager.toggleAdminInstructionRule(id, enabled)
        syncBrandStateToCloudAsync()
    }

    fun deleteAdminInstructionRule(id: String) {
        pluginManager.deleteAdminInstructionRule(id)
        syncBrandStateToCloudAsync()
        postSnackbar("Deleted Admin Instruction Rule")
    }

    fun resetAdminBrandAndRulesToDefault() {
        pluginManager.resetAdminBrandAndRulesToDefault()
        syncBrandStateToCloudAsync()
        postSnackbar("Restored Default Sovereign Brand & Admin Rules")
    }

    private val _liveAnalysisStage = MutableStateFlow("")
    val liveAnalysisStage: StateFlow<String> = _liveAnalysisStage.asStateFlow()

    fun setBrainMemoryEnabled(enabled: Boolean) {
        pluginManager.setBrainMemoryEnabled(enabled)
    }

    fun updateUserBrainInstruction(instruction: String) {
        pluginManager.updateUserBrainInstruction(instruction)
        postSnackbar("Saved Custom Brain Instruction (Max 1 Directive)")
    }

    fun resetUserBrainInstructionToDefault() {
        pluginManager.resetUserBrainInstructionToDefault()
        postSnackbar("Restored default AI Brain Instructions")
    }

    fun addBrainMemory(title: String, content: String, category: String = "User Memory") {
        val activeTitle = activeConversations.value.find { it.id == _activeConversationId.value }?.title ?: "Manual"
        pluginManager.addBrainMemory(title, content, category, activeTitle)
        postSnackbar("Added to AI Brain Memory")
    }

    fun toggleBrainMemoryItem(id: String, enabled: Boolean) {
        pluginManager.toggleBrainMemoryItem(id, enabled)
    }

    fun deleteBrainMemoryItem(id: String) {
        pluginManager.deleteBrainMemoryItem(id)
        postSnackbar("Removed from AI Brain Memory")
    }

    fun updatePendingAttachmentContent(attachmentId: String, newName: String, newContent: String) {
        val formatted = buildString {
            appendLine("=== ATTACHED REFERENCE CODE / FILE: $newName (${newContent.length} chars) ===")
            appendLine(newContent)
            appendLine("=== END OF ATTACHED REFERENCE FILE: $newName ===")
        }
        _pendingAttachments.value = _pendingAttachments.value.map { item ->
            if (item.id == attachmentId) {
                item.copy(
                    name = newName.ifBlank { item.name },
                    sizeBytes = newContent.toByteArray().size.toLong().coerceAtLeast(1L),
                    extractedTextPreview = formatted,
                    extractedPreview = formatted
                )
            } else {
                item
            }
        }
        postSnackbar("Updated $newName in pending attachments")
    }

    fun modifyOpenedFileWithAi(fileName: String, fileContent: String, modificationInstruction: String) {
        val uid = currentUser.value?.uid ?: "usr_default"
        val cleanName = fileName.trim().ifBlank { "modified_file.txt" }
        val formatted = buildString {
            appendLine("=== ATTACHED REFERENCE CODE / FILE: $cleanName (${fileContent.length} chars) ===")
            appendLine(fileContent)
            appendLine("=== END OF ATTACHED REFERENCE FILE: $cleanName ===")
        }
        val fileAttachment = AttachmentItem(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            name = cleanName,
            mimeType = "text/plain",
            sizeBytes = fileContent.toByteArray().size.toLong().coerceAtLeast(1L),
            attachmentType = AttachmentType.CODE,
            extractedTextPreview = formatted,
            extractedPreview = formatted
        )
        val prompt = modificationInstruction.trim().ifBlank {
            "Inspect and modify `$cleanName`: fix any bugs/errors, improve code quality, and output the complete modified file."
        }
        sendMessage(
            overridePrompt = prompt,
            overrideAttachments = listOf(fileAttachment)
        )
    }

    // ZapUPI
    private val _zapUpiConfig = MutableStateFlow(ZapUpiGatewayConfig())
    val zapUpiConfig: StateFlow<ZapUpiGatewayConfig> = _zapUpiConfig.asStateFlow()

    private val _paymentVerificationState = MutableStateFlow(PaymentVerificationUiState())
    val paymentVerificationState: StateFlow<PaymentVerificationUiState> = _paymentVerificationState.asStateFlow()

    init {
        providerManager.router.onUsageLogged = { entry ->
            syncIndosUsageLogToSupabase(entry)
        }
        viewModelScope.launch {
            initDefaultData()
        }
        startPeriodicServerHealthSync()
        realtimeManager.connect()
        setupCloudDatabaseSync()
    }

    private fun applyCachedSupabaseHealthToModels(healthMap: Map<String, Pair<String, Long>>) {
        healthMap.forEach { (modelId, pair) ->
            val (status, _) = pair
            if (status.isNotBlank() && status != "UNTESTED") {
                if (providerManager.models.value.any { it.id == modelId }) {
                    providerManager.recordModelTestResult(
                        modelId = modelId,
                        statusText = status,
                        isHealthy = status.equals("HEALTHY", ignoreCase = true),
                        classifiedHealthStatus = status
                    )
                }
            }
        }
    }

    private fun startPeriodicServerHealthSync() {
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(15 * 60 * 1000L)
                runCatching {
                    val healthMap = supabaseRestClient.fetchModelHealthMap()
                    if (healthMap.isNotEmpty()) {
                        applyCachedSupabaseHealthToModels(healthMap)
                    }
                    supabaseRestClient.upsertModelHealthBatch(providerManager.models.value)
                }
            }
        }
    }

    private suspend fun initDefaultData() {
        dao.purgeLegacyTemplateMessages()
        runCatching {
            val (remoteProviders, remoteModels, remoteRouting) = supabaseRepo.fetchDynamicAiConfigFromSupabase()
            if (remoteProviders.isNotEmpty() || remoteModels.isNotEmpty() || remoteRouting.isNotEmpty()) {
                providerManager.applyRemoteProvidersAndModels(remoteProviders, remoteModels, remoteRouting)
            }
            val cachedHealth = supabaseRestClient.fetchModelHealthMap()
            if (cachedHealth.isNotEmpty()) {
                applyCachedSupabaseHealthToModels(cachedHealth)
            }
            withContext(Dispatchers.IO) {
                supabaseRestClient.syncModelCapabilitiesToSupabase(providerManager.models.value)
                supabaseRestClient.upsertModelHealthBatch(providerManager.models.value)
            }
            val remoteShowcase = supabaseRestClient.fetchShowcaseImagesFromDatabase()
            if (remoteShowcase.isNotEmpty()) {
                val remoteById = remoteShowcase.associateBy { it.id }
                val merged = _adminShowcaseImages.value.map { local ->
                    remoteById[local.id] ?: local
                } + remoteShowcase.filter { r -> _adminShowcaseImages.value.none { it.id == r.id } }
                _adminShowcaseImages.value = merged
                persistShowcaseItems(merged)
            }
            // Pull multi-user verified legal crowd-learned facts from Cloud into the Global Brain
            val cloudMemories = supabaseRestClient.fetchVerifiedCrowdKnowledgeFromCloud()
            if (cloudMemories.isNotEmpty()) {
                pluginManager.mergeCloudCrowdMemories(cloudMemories)
            }
            // Pull cloud-persisted Admin Brand Identity and Rules if configured
            val (cloudBrandCfg, cloudBrandModels, cloudBrandRules) = supabaseRestClient.fetchAdminBrandStateFromCloud()
            if (cloudBrandCfg != null) {
                pluginManager.updateSovereignBrandConfig(cloudBrandCfg)
            }
            cloudBrandModels?.forEach { m -> pluginManager.upsertAdminBrandModel(m) }
            cloudBrandRules?.forEach { r -> pluginManager.addAdminInstructionRule(r.title, r.instructionText) }

            // Pull cloud-persisted Admin Subscription Plan Configs if configured
            val cloudPlans = supabaseRestClient.fetchSubscriptionPlansFromCloud()
            if (cloudPlans.isNotEmpty()) {
                _subscriptionPlanConfigs.value = cloudPlans
                persistSubscriptionPlans(cloudPlans)
            }
            // Fetch authoritative user entitlements from Supabase backend (ZERO CLIENT-SIDE AUTHORITY)
            currentUser.value?.uid?.let { uid ->
                val entitlements = supabaseRepo.rpcGetAuthoritativeEntitlements(uid)
                if (entitlements != null) {
                    _creditBalance.value = _creditBalance.value.copy(
                        remainingCredits = entitlements.remainingCredits,
                        dailyLimit = entitlements.dailyCreditsLimit,
                        monthlyLimit = entitlements.monthlyCreditsLimit,
                        usedCreditsToday = entitlements.dailyChatUsed,
                        requestsToday = entitlements.dailyChatUsed,
                        tokensToday = entitlements.tokensUsedMonth,
                        imagesGeneratedCount = entitlements.imageGenerationUsed
                    )
                    val serverPlan = runCatching { SubscriptionPlan.valueOf(entitlements.planId.uppercase()) }.getOrNull()
                    if (serverPlan != null && serverPlan != currentUser.value?.plan) {
                        authRepo.updateSubscriptionPlan(serverPlan)
                    }
                }
            }
        }
        // Always start on a clean, fresh New Chat screen on app launch (_activeConversationId = null).
        // Previous conversations remain accessible anytime from the Drawer / History screen.
    }

    private fun setupCloudDatabaseSync() {
        viewModelScope.launch {
            currentUser.collect { user ->
                conversationListenerRegistration?.remove()
                conversationListenerRegistration = null
                if (user != null) {
                    launch(Dispatchers.IO) {
                        try {
                            val entitlements = supabaseRepo.rpcGetAuthoritativeEntitlements(user.uid)
                            if (entitlements != null) {
                                withContext(Dispatchers.Main) {
                                    _creditBalance.value = _creditBalance.value.copy(
                                        remainingCredits = entitlements.remainingCredits,
                                        dailyLimit = entitlements.dailyCreditsLimit,
                                        monthlyLimit = entitlements.monthlyCreditsLimit,
                                        usedCreditsToday = entitlements.dailyChatUsed,
                                        requestsToday = entitlements.dailyChatUsed,
                                        tokensToday = entitlements.tokensUsedMonth,
                                        imagesGeneratedCount = entitlements.imageGenerationUsed
                                    )
                                    val serverPlan = runCatching { SubscriptionPlan.valueOf(entitlements.planId.uppercase()) }.getOrNull()
                                    if (serverPlan != null && serverPlan != user.plan) {
                                        authRepo.updateSubscriptionPlan(serverPlan)
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    launch(Dispatchers.IO) {
                        try {
                            val firestoreConvs = firebaseRepo.fetchConversationsFromFirestore(user.uid)
                            if (firestoreConvs.isNotEmpty()) {
                                firestoreConvs.forEach { dao.insertConversation(it) }
                            } else {
                                val supabaseConvs = supabaseRepo.fetchConversationsFromSupabase(user.uid)
                                supabaseConvs.forEach { dao.insertConversation(it) }
                            }
                        } catch (_: Exception) {
                        }
                    }
                    conversationListenerRegistration = firebaseRepo.listenToConversations(user.uid) { remoteConvs ->
                        viewModelScope.launch(Dispatchers.IO) {
                            remoteConvs.forEach { dao.insertConversation(it) }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            _activeConversationId.collect { convId ->
                messageListenerRegistration?.remove()
                messageListenerRegistration = null
                if (convId != null && !convId.startsWith("temp_")) {
                    launch(Dispatchers.IO) {
                        try {
                            val firestoreMsgs = firebaseRepo.fetchMessagesFromFirestore(convId)
                            if (firestoreMsgs.isNotEmpty()) {
                                firestoreMsgs.forEach { dao.insertMessage(it) }
                            } else {
                                val supabaseMsgs = supabaseRepo.fetchMessagesFromSupabase(convId)
                                supabaseMsgs.forEach { dao.insertMessage(it) }
                            }
                        } catch (_: Exception) {
                        }
                    }
                    messageListenerRegistration = firebaseRepo.listenToMessages(convId) { remoteMsgs ->
                        viewModelScope.launch(Dispatchers.IO) {
                            remoteMsgs.forEach { dao.insertMessage(it) }
                        }
                    }
                }
            }
        }
    }

    fun isCurrentUserVerifiedAdmin(): Boolean {
        return authRepo.isVerifiedSuperAdmin(currentUser.value)
    }

    // Navigation Methods
    fun navigateTo(destination: AppDestination) {
        if ((destination == AppDestination.ADMIN || destination == AppDestination.ADMIN_PANEL) && !isCurrentUserVerifiedAdmin()) {
            postSnackbar("Admin access required")
            return
        }
        if (_currentDestination.value != destination) {
            backStack.add(_currentDestination.value)
            _currentDestination.value = destination
        }
    }

    fun navigateBack() {
        if (backStack.isNotEmpty()) {
            val prev = backStack.removeAt(backStack.size - 1)
            _currentDestination.value = prev
        } else if (_currentDestination.value != AppDestination.HOME) {
            _currentDestination.value = AppDestination.HOME
        }
    }

    fun postSnackbar(message: String) {
        viewModelScope.launch {
            _snackbarMessages.emit(message)
        }
    }

    fun setInputText(text: String) {
        if (text.isEmpty()) {
            voiceInputBasePrefix = ""
        }
        _inputText.value = text
    }

    fun updateInputText(text: String) {
        if (text.isEmpty()) {
            voiceInputBasePrefix = ""
        }
        _inputText.value = text
    }

    fun setChatGenerationMode(mode: ChatGenerationMode) {
        _chatGenerationMode.value = mode
    }

    val indosApiKeyMasked = MutableStateFlow(securityManager.maskSecret(securityManager.resolveIndosApiKey()))
    val isIndosKeyConfigured = MutableStateFlow(securityManager.resolveIndosApiKey().isNotBlank())

    fun updateIndosApiKey(newKey: String) {
        val clean = newKey.trim()
        securityManager.saveIndosApiKey(clean)
        providerManager.setProviderApiKey("provider_indos", clean)
        val resolved = securityManager.resolveIndosApiKey()
        indosApiKeyMasked.value = securityManager.maskSecret(resolved)
        isIndosKeyConfigured.value = resolved.isNotBlank()
        postSnackbar(if (resolved.isNotBlank()) "Indos API Key saved successfully!" else "Indos API Key removed.")
    }

    fun selectModel(modelId: String) {
        _selectedModelId.value = modelId
        models.value.find { it.id == modelId }?.let { m ->
            _selectedProviderId.value = m.providerId
        }
    }

    fun selectModel(model: AIModelConfig) {
        selectModel(model.id)
    }

    fun selectProvider(providerId: String) {
        _selectedProviderId.value = providerId
        models.value.firstOrNull { it.providerId == providerId && it.isEnabled }?.let { m ->
            _selectedModelId.value = m.id
        }
    }

    // Conversation Management
    fun toggleTemporaryChatMode() {
        val nextMode = !_isTemporaryChatMode.value
        val previousConvId = _activeConversationId.value
        _isTemporaryChatMode.value = nextMode
        _inputText.value = ""
        _editingMessage.value = null
        if (previousConvId != null && (previousConvId.startsWith("temp_") || temporaryConversationIds.remove(previousConvId))) {
            viewModelScope.launch {
                dao.deleteMessagesForConversation(previousConvId)
                dao.deleteConversation(previousConvId)
            }
        }
        _activeConversationId.value = null
        _currentDestination.value = AppDestination.CHAT
    }

    fun setActiveConversation(conversationId: String?) {
        val prev = _activeConversationId.value
        if (prev != null && prev != conversationId && (prev.startsWith("temp_") || temporaryConversationIds.remove(prev))) {
            viewModelScope.launch {
                dao.deleteMessagesForConversation(prev)
                dao.deleteConversation(prev)
            }
        }
        if (conversationId != null && !conversationId.startsWith("temp_")) {
            _isTemporaryChatMode.value = false
        }
        _activeConversationId.value = conversationId
    }

    fun selectConversation(conversationId: String) {
        setActiveConversation(conversationId)
    }

    fun startNewConversation(initialPrompt: String? = null) {
        createNewConversation(initialPrompt)
    }

    fun createNewConversation(initialPrompt: String? = null) {
        viewModelScope.launch {
            activeStreamJob?.cancel()
            _isStreaming.value = false
            _liveAnalysisStage.value = ""
            _editingMessage.value = null

            val prevId = _activeConversationId.value
            if (prevId != null && (prevId.startsWith("temp_") || temporaryConversationIds.remove(prevId))) {
                dao.deleteMessagesForConversation(prevId)
                dao.deleteConversation(prevId)
            }
            _isTemporaryChatMode.value = false

            // If opening a clean New Chat without an initial prompt, reset to a fresh empty New Chat state
            // so no blank conversation clutter is created until the user sends a message.
            if (initialPrompt.isNullOrBlank() && _pendingAttachments.value.isEmpty()) {
                clearChatInputState()
                _activeConversationId.value = null
                _currentDestination.value = AppDestination.CHAT
                return@launch
            }

            val uid = currentUser.value?.uid ?: "usr_default"
            val newId = UUID.randomUUID().toString()
            val title = initialPrompt?.take(36)?.let {
                if (initialPrompt.length > 36) "$it…" else it
            }?.takeIf { it.isNotBlank() } ?: "New Chat"
            val conv = ConversationEntity(
                id = newId,
                userId = uid,
                title = title,
                selectedModelId = _selectedModelId.value,
                providerId = _selectedProviderId.value
            )
            dao.insertConversation(conv)
            viewModelScope.launch(Dispatchers.IO) {
                firebaseRepo.syncConversationToFirestore(conv)
                supabaseRepo.syncConversationToSupabase(conv, null)
            }
            _activeConversationId.value = newId
            _currentDestination.value = AppDestination.CHAT

            if (!initialPrompt.isNullOrBlank() || _pendingAttachments.value.isNotEmpty()) {
                if (!initialPrompt.isNullOrBlank()) {
                    _inputText.value = initialPrompt
                }
                sendMessage(initialPrompt ?: _inputText.value)
            }
        }
    }

    fun setSortOption(sortOption: SortOption) {
        _sortOption.value = sortOption
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            dao.renameConversation(conversationId, newTitle.trim())
            launch(Dispatchers.IO) {
                dao.getConversationById(conversationId)?.let {
                    firebaseRepo.syncConversationToFirestore(it)
                    supabaseRepo.syncConversationToSupabase(it, null)
                }
            }
            postSnackbar("Conversation renamed")
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            dao.deleteMessagesForConversation(conversationId)
            dao.deleteConversation(conversationId)
            launch(Dispatchers.IO) {
                firebaseRepo.deleteConversationFromFirestore(conversationId)
                supabaseRepo.deleteConversationFromSupabase(conversationId, null)
            }
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            postSnackbar("Conversation deleted")
        }
    }

    fun deleteConversation(conversation: Conversation) {
        deleteConversation(conversation.id)
    }

    fun clearAllConversations(userId: String = currentUser.value?.uid ?: "usr_default") {
        viewModelScope.launch {
            dao.clearAllConversations(userId)
            _activeConversationId.value = null
            postSnackbar("All conversations deleted")
        }
    }

    fun clearAllHistory(userId: String = currentUser.value?.uid ?: "usr_default") {
        clearAllConversations(userId)
    }

    fun loadMoreConversations() {
        // Conversations are reactive via Room Flow
    }

    fun loadMoreMessages() {
        // Messages are reactive via Room Flow
    }

    fun togglePinConversation(conversationId: String, isPinned: Boolean) {
        viewModelScope.launch {
            dao.setConversationPinned(conversationId, isPinned)
            launch(Dispatchers.IO) {
                dao.getConversationById(conversationId)?.let {
                    firebaseRepo.syncConversationToFirestore(it)
                    supabaseRepo.syncConversationToSupabase(it, null)
                }
            }
        }
    }

    fun togglePinConversation(conversation: Conversation) {
        togglePinConversation(conversation.id, !conversation.isPinned)
    }

    fun toggleArchiveConversation(conversation: Conversation) {
        viewModelScope.launch {
            dao.setConversationArchived(conversation.id, !conversation.isArchived)
            launch(Dispatchers.IO) {
                dao.getConversationById(conversation.id)?.let {
                    firebaseRepo.syncConversationToFirestore(it)
                    supabaseRepo.syncConversationToSupabase(it, null)
                }
            }
        }
    }

    fun exportOrShareConversation(conversation: Conversation, asJson: Boolean = false) {
        exportConversation(conversation.id, if (asJson) "json" else "txt")
    }

    fun exportOrShareConversation(conversationId: String, asJson: Boolean = false) {
        exportConversation(conversationId, if (asJson) "json" else "txt")
    }

    fun exportConversation(conversationId: String, format: String = "txt") {
        viewModelScope.launch {
            val msgs = dao.getMessagesForConversationOnce(conversationId)
            val atts = dao.getAttachmentsForConversationOnce(conversationId).groupBy { it.messageId }
            val domainMsgs = msgs.map { m ->
                m.toDomain().copy(attachments = atts[m.id]?.map { it.toDomain() } ?: emptyList())
            }
            val conv = dao.getConversationById(conversationId)?.toDomain() ?: return@launch
            val exportedContent = if (format.equals("json", ignoreCase = true)) {
                attachmentManager.formatConversationAsJson(conv, domainMsgs)
            } else {
                attachmentManager.formatConversationAsMarkdown(conv, domainMsgs)
            }
            attachmentManager.shareText(conv.title, exportedContent)
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val convId = _activeConversationId.value
            dao.deleteMessage(messageId)
            launch(Dispatchers.IO) {
                if (convId != null) {
                    firebaseRepo.deleteMessageFromFirestore(convId, messageId)
                }
                supabaseRepo.deleteMessageFromSupabase(messageId, null)
            }
            postSnackbar("Message removed")
        }
    }

    fun deleteMessage(message: ChatMessage) {
        deleteMessage(message.id)
    }

    fun setEditingMessage(message: ChatMessage?) {
        _editingMessage.value = message
        if (message != null) {
            _inputText.value = message.content
        }
    }

    fun startEditingUserMessage(message: ChatMessage) {
        setEditingMessage(message)
    }

    fun cancelEditingMessage() {
        _editingMessage.value = null
        _inputText.value = ""
    }

    // Attachments Management
    fun addPendingAttachment(item: AttachmentItem) {
        _pendingAttachments.value = _pendingAttachments.value + item
    }

    fun removePendingAttachment(item: AttachmentItem) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == item.id }
    }

    fun removePendingAttachment(attachmentId: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == attachmentId }
    }

    fun clearPendingAttachments() {
        _pendingAttachments.value = emptyList()
    }

    /**
     * Dedicated cleanup mechanism for the chat input state.
     * Correctly and immediately clears typed and dictated text, image and video references,
     * message editing references, and stops active voice input sessions to prevent data retention bugs.
     */
    fun clearChatInputState() {
        // 1. Immediately reset typed input text and base voice dictation prefix
        _inputText.value = ""
        voiceInputBasePrefix = ""

        // 2. Immediately clear all pending image, video, audio, and file references
        _pendingAttachments.value = emptyList()

        // 3. Reset any active message editing state
        _editingMessage.value = null

        // 4. Clear referenced plugin selection strip
        _activeReferencedPlugins.value = emptyList()

        // 5. Reset chat generation mode back to default AUTO mode
        _chatGenerationMode.value = ChatGenerationMode.AUTO

        // 6. Terminate any active voice recording or speech-to-text dictation session
        voiceAndTtsManager.cancelAndClearVoiceInput()
    }

    fun handlePickedUri(uri: Uri, mimeTypeOverride: String? = null) {
        viewModelScope.launch {
            val item = attachmentManager.importUriAsAttachmentItem(uri, mimeTypeOverride)
            if (item != null) {
                addPendingAttachment(item)
            }
        }
    }

    // Voice & TTS Actions
    fun toggleVoiceRecording() {
        if (_voiceState.value.isListening) {
            stopVoiceRecognition()
        } else {
            _isConversationalVoiceMode.value = false
            startVoiceRecognition()
        }
    }

    fun toggleConversationalVoiceMode() {
        if (_isConversationalVoiceMode.value) {
            stopConversationalVoiceMode()
        } else {
            startConversationalVoiceMode()
        }
    }

    fun startConversationalVoiceMode() {
        _isConversationalVoiceMode.value = true
        _inputText.value = ""
        voiceInputBasePrefix = ""
        // If AI is currently speaking, interrupt it and listen immediately
        voiceAndTtsManager.stopSpeech()
        startConversationalListeningTurn()
    }

    fun startConversationalListeningTurn() {
        if (!_isConversationalVoiceMode.value) return
        voiceAndTtsManager.stopSpeech()
        voiceInputBasePrefix = ""
        _inputText.value = ""
        voiceAndTtsManager.startVoiceInput(
            isConversationalMode = true,
            onPartialResult = { _ ->
                // In Live Call Mode: User voice is direct speech-to-speech, NOT written to the chat text box!
            },
            onResult = { spokenText ->
                val cleanSpoken = spokenText.trim()
                if (_isConversationalVoiceMode.value && cleanSpoken.isNotBlank()) {
                    val pendingAtts = _pendingAttachments.value.toList()
                    clearChatInputState()
                    sendMessage(cleanSpoken, if (pendingAtts.isNotEmpty()) pendingAtts else null)
                }
            }
        )
    }

    fun interruptAndListenInVoiceMode() {
        if (_isConversationalVoiceMode.value) {
            voiceAndTtsManager.stopSpeech()
            if (_isStreaming.value) {
                stopGeneration()
            }
            startConversationalListeningTurn()
        } else {
            toggleVoiceRecording()
        }
    }

    fun stopConversationalVoiceMode() {
        _isConversationalVoiceMode.value = false
        _inputText.value = ""
        voiceInputBasePrefix = ""
        voiceAndTtsManager.cancelAndClearVoiceInput()
        voiceAndTtsManager.stopSpeech()
    }

    fun startVoiceRecognition(autoSend: Boolean = false) {
        voiceAndTtsManager.stopSpeech()
        voiceInputBasePrefix = _inputText.value.trim()
        val shouldAutoSend = autoSend && _isConversationalVoiceMode.value
        voiceAndTtsManager.startVoiceInput(
            isConversationalMode = shouldAutoSend,
            onPartialResult = { partialText ->
                if (partialText.isNotBlank()) {
                    _inputText.value = if (voiceInputBasePrefix.isBlank()) {
                        partialText
                    } else {
                        "$voiceInputBasePrefix $partialText"
                    }
                }
            },
            onResult = { spokenText ->
                if (spokenText.isNotBlank()) {
                    val full = if (voiceInputBasePrefix.isBlank()) {
                        spokenText.trim()
                    } else {
                        "$voiceInputBasePrefix ${spokenText.trim()}"
                    }
                    _inputText.value = full
                    if (shouldAutoSend) {
                        sendVoiceQueryImmediately()
                    }
                }
            }
        )
    }

    fun stopVoiceRecognition() {
        voiceAndTtsManager.stopVoiceInput()
    }

    fun stopVoiceInput() {
        if (_isConversationalVoiceMode.value) {
            stopConversationalVoiceMode()
        } else {
            stopVoiceRecognition()
        }
    }

    fun sendVoiceQueryImmediately() {
        val currentVoiceText = _voiceState.value.partialTranscript
            .takeIf {
                it.isNotBlank() &&
                    !it.startsWith("Listening") &&
                    !it.startsWith("Hearing") &&
                    !it.startsWith("Processing") &&
                    !it.startsWith("Recording") &&
                    !it.startsWith("Transcribing")
            }.orEmpty()
        val finalPrompt = _inputText.value.trim().ifBlank { currentVoiceText.trim() }
        val pendingAtts = _pendingAttachments.value.toList()
        val activePlugins = _activeReferencedPlugins.value.toList()

        clearChatInputState()

        if (finalPrompt.isNotBlank() || pendingAtts.isNotEmpty() || activePlugins.isNotEmpty()) {
            sendMessage(finalPrompt, pendingAtts)
        }
    }

    fun clearVoiceError() {
        voiceAndTtsManager.clearVoiceError()
    }

    fun speakMessage(messageId: String, content: String) {
        voiceAndTtsManager.speakMessage(messageId, content)
    }

    fun stopSpeech() {
        voiceAndTtsManager.stopSpeech()
    }

    fun pauseSpeech() {
        voiceAndTtsManager.pauseSpeech()
    }

    fun resumeSpeech() {
        voiceAndTtsManager.resumeSpeech()
    }

    override fun onCleared() {
        super.onCleared()
        conversationListenerRegistration?.remove()
        messageListenerRegistration?.remove()
        voiceAndTtsManager.release()
        realtimeManager.disconnect()
    }

    private fun updateMessageDeliveryState(
        userMessageId: String,
        lifecycleState: RequestLifecycleState,
        requestId: String = "",
        errorMessage: String? = null,
        capability: ModelCapability = ModelCapability.TEXT_GENERATION
    ) {
        _requestLifecycleState.value = lifecycleState
        val deliveryStatus = when (lifecycleState) {
            RequestLifecycleState.QUEUED,
            RequestLifecycleState.PROCESSING,
            RequestLifecycleState.STREAMING -> MessageDeliveryStatus.SENDING
            RequestLifecycleState.COMPLETED -> MessageDeliveryStatus.COMPLETED
            RequestLifecycleState.FAILED,
            RequestLifecycleState.CANCELLED,
            RequestLifecycleState.NOT_SUPPORTED,
            RequestLifecycleState.TEMPORARILY_UNAVAILABLE -> MessageDeliveryStatus.FAILED
        }
        _messageDeliveryStates.value = _messageDeliveryStates.value + (
            userMessageId to MessageDeliveryState(
                userMessageId = userMessageId,
                requestId = requestId.ifBlank { _messageDeliveryStates.value[userMessageId]?.requestId.orEmpty() },
                lifecycleState = lifecycleState,
                deliveryStatus = deliveryStatus,
                errorMessage = errorMessage,
                capability = capability
            )
        )
    }

    // Message Sending & AI Streaming
    fun retryUserMessage(userMessageId: String) {
        val convId = _activeConversationId.value ?: return
        val now = System.currentTimeMillis()
        if (now - lastSubmitTimestamp < 400L) return
        if (!isNetworkAvailable()) {
            viewModelScope.launch {
                _snackbarMessages.emit("Network Disconnected: Please check your Internet connection and try again.")
            }
            return
        }
        if (_isStreaming.value || !isSubmittingAtomic.compareAndSet(false, true)) return
        lastSubmitTimestamp = now
        _isSubmittingMessage.value = true

        viewModelScope.launch {
            try {
                val msgs = dao.getMessagesForConversationOnce(convId)
                val attsByMsg = dao.getAttachmentsForConversationOnce(convId).groupBy { it.messageId }
                val domainMsgs = msgs.map { m ->
                    m.toDomain().copy(attachments = attsByMsg[m.id]?.map { it.toDomain() } ?: emptyList())
                }
                val userMsgIndex = domainMsgs.indexOfFirst { it.id == userMessageId && it.role == MessageRole.USER }
                if (userMsgIndex == -1) return@launch
                val userMsg = domainMsgs[userMsgIndex]

                // Remove any failed or empty assistant bubble immediately following this user message
                if (userMsgIndex + 1 < domainMsgs.size) {
                    val nextMsg = domainMsgs[userMsgIndex + 1]
                    if (nextMsg.role == MessageRole.ASSISTANT && (nextMsg.isError || nextMsg.content.isBlank())) {
                        dao.deleteMessage(nextMsg.id)
                    }
                }

                val assistantMsgId = UUID.randomUUID().toString()
                val uid = currentUser.value?.uid ?: "usr_default"
                val assistantPlaceholder = MessageEntity(
                    id = assistantMsgId,
                    conversationId = convId,
                    userId = uid,
                    role = "ASSISTANT",
                    content = "",
                    modelId = "auto",
                    providerId = "provider_indos",
                    isStreaming = true
                )
                dao.insertMessage(assistantPlaceholder)

                updateMessageDeliveryState(
                    userMessageId = userMsg.id,
                    lifecycleState = RequestLifecycleState.PROCESSING,
                    errorMessage = null
                )

                val idempotencyKey = "retry_${userMsg.id}_${System.currentTimeMillis()}"
                inFlightRequestIds.add(idempotencyKey)

                executeAiStream(
                    conversationId = convId,
                    userMsgId = userMsg.id,
                    assistantMsgId = assistantMsgId,
                    userPrompt = userMsg.content,
                    attachments = userMsg.attachments,
                    idempotencyKey = idempotencyKey
                )
            } finally {
                isSubmittingAtomic.set(false)
                _isSubmittingMessage.value = false
            }
        }
    }

    fun sendMessage(
        overridePrompt: String? = null,
        overrideAttachments: List<AttachmentItem>? = null
    ) {
        val now = System.currentTimeMillis()
        if (now - lastSubmitTimestamp < 400L) {
            // Rapid double-tap debounce protection
            return
        }

        if (!isNetworkAvailable()) {
            viewModelScope.launch {
                _snackbarMessages.emit("Network Disconnected: Please check your Internet connection and try again.")
            }
            return
        }

        val user = currentUser.value
        if (user != null && user.isRestrictedMinor) {
            viewModelScope.launch {
                _snackbarMessages.emit("Under Section 9 of the India DPDP Act 2023, child accounts require Verified Parental Consent before AI generation can be accessed.")
            }
            navigateTo(AppDestination.PARENTAL_CONSENT)
            return
        }

        val rawTypedPrompt = (overridePrompt ?: _inputText.value).trim()
        val attachmentsToSend = (overrideAttachments ?: _pendingAttachments.value).toList()
        val activePlugins = _activeReferencedPlugins.value.toList()

        if (rawTypedPrompt.isEmpty() && attachmentsToSend.isEmpty() && activePlugins.isEmpty()) return

        if (_isStreaming.value || !isSubmittingAtomic.compareAndSet(false, true)) {
            // An operation is already in progress - ignore duplicate submit taps
            return
        }
        lastSubmitTimestamp = now
        _isSubmittingMessage.value = true

        val rawPrompt = if (rawTypedPrompt.isNotEmpty()) {
            rawTypedPrompt
        } else if (activePlugins.isNotEmpty()) {
            val pluginNames = activePlugins.joinToString(", ") { "${it.iconEmoji} ${it.name}" }
            "Activate $pluginNames plugin in this chat and assist me using its specialized capabilities."
        } else {
            ""
        }

        // Dedicated cleanup mechanism:
        // Immediately and completely clear text, image, and video references from the chat input state
        // on the main thread so that no data retention bugs occur after the send action is triggered.
        clearChatInputState()

        val uid = currentUser.value?.uid ?: "usr_default"

        viewModelScope.launch {
            try {
                val cleanPrompt = rawPrompt
                // Defensive secondary guarantee inside coroutine
                clearChatInputState()

                var convId = _activeConversationId.value
                val isTempChat = _isTemporaryChatMode.value
                if (convId == null) {
                    convId = if (isTempChat) {
                        "temp_${UUID.randomUUID()}"
                    } else {
                        UUID.randomUUID().toString()
                    }
                    if (isTempChat) {
                        temporaryConversationIds.add(convId)
                    }
                    val title = cleanPrompt.take(36).let {
                        if (cleanPrompt.length > 36) "$it…" else it
                    }.ifBlank { if (isTempChat) "Temporary Chat" else "Image Reference Chat" }
                    val newConv = ConversationEntity(
                        id = convId,
                        userId = uid,
                        title = title,
                        selectedModelId = "auto",
                        providerId = "provider_indos"
                    )
                    dao.insertConversation(newConv)
                    viewModelScope.launch(Dispatchers.IO) {
                        firebaseRepo.syncConversationToFirestore(newConv)
                        supabaseRepo.syncConversationToSupabase(newConv, null)
                    }
                    _activeConversationId.value = convId
                    _currentDestination.value = AppDestination.CHAT
                }

                // Ensure all attachments have base64Data populated for multimodal AI requests
                val enrichedAttachments = withContext(Dispatchers.IO) {
                    attachmentsToSend.map { att ->
                        if (att.attachmentType == AttachmentType.IMAGE && att.base64Data.isNullOrBlank()) {
                            val ref = att.resolvedUriString
                            val loaded = if (
                                ref.startsWith("http://", true) ||
                                ref.startsWith("https://", true) ||
                                ref.startsWith("data:image", true)
                            ) {
                                attachmentManager.importRemoteOrBase64ImageAsAttachmentItem(ref, att.name)
                            } else {
                                runCatching {
                                    attachmentManager.importUriAsAttachmentItem(Uri.parse(ref), att.mimeType, att.name)
                                }.getOrNull()
                            }
                            if (loaded != null && !loaded.base64Data.isNullOrBlank()) {
                                att.copy(
                                    base64Data = loaded.base64Data,
                                    uriString = loaded.uriString.ifBlank { att.uriString },
                                    uri = loaded.uri.ifBlank { att.uri },
                                    mimeType = loaded.mimeType.ifBlank { att.mimeType.ifBlank { "image/jpeg" } }
                                )
                            } else {
                                att
                            }
                        } else if (att.attachmentType != AttachmentType.IMAGE && att.resolvedExtractedText.isNullOrBlank() && att.uriString.isNotBlank()) {
                            val loaded = runCatching {
                                attachmentManager.importUriAsAttachmentItem(Uri.parse(att.uriString), att.mimeType, att.name)
                            }.getOrNull()
                            if (loaded != null && !loaded.extractedTextPreview.isNullOrBlank()) {
                                att.copy(
                                    extractedTextPreview = loaded.extractedTextPreview,
                                    extractedPreview = loaded.extractedTextPreview
                                )
                            } else {
                                att
                            }
                        } else {
                            att
                        }
                    }
                }

                val userMsgId = UUID.randomUUID().toString()
                val userMsg = MessageEntity(
                    id = userMsgId,
                    conversationId = convId,
                    userId = uid,
                    role = "USER",
                    content = cleanPrompt,
                    modelId = "auto",
                    providerId = "provider_indos"
                )
                dao.insertMessage(userMsg)
                viewModelScope.launch(Dispatchers.IO) {
                    firebaseRepo.syncMessageToFirestore(userMsg)
                    supabaseRepo.syncMessageToSupabase(userMsg, null)
                }

                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = RequestLifecycleState.PROCESSING
                )

                enrichedAttachments.forEach { att ->
                    val entity = AttachmentEntity(
                        id = att.id,
                        messageId = userMsgId,
                        conversationId = convId,
                        userId = uid,
                        name = att.name,
                        uriString = att.resolvedUriString,
                        mimeType = att.mimeType,
                        sizeBytes = att.sizeBytes,
                        attachmentType = att.attachmentType.name,
                        extractedTextPreview = att.resolvedExtractedText,
                        base64Data = att.base64Data,
                        createdAt = att.createdAt
                    )
                    dao.insertAttachment(entity)
                }

                val currentConv = dao.getConversationById(convId)
                val nextCount = (currentConv?.messageCount ?: 0) + 1
                val previewText = cleanPrompt.ifBlank {
                    val firstImg = enrichedAttachments.firstOrNull { it.attachmentType == AttachmentType.IMAGE }
                    if (firstImg != null) "🖼️ ${firstImg.name}" else enrichedAttachments.joinToString { it.name }
                }.take(80)
                dao.updateConversationMessageCount(convId, nextCount, previewText)
                if ((currentConv?.title == "New Chat" || currentConv?.title.isNullOrBlank()) && cleanPrompt.isNotBlank()) {
                    val autoTitle = cleanPrompt.take(36).let { if (cleanPrompt.length > 36) "$it…" else it }
                    dao.renameConversation(convId, autoTitle)
                }

                // Auto-learn important user facts, preferences, instructions, and opened files into the Global AI Brain
                // and sync legally verified crowd-learned facts across the multi-user cloud platform (skipped in Temporary Chat mode)
                if (!isTempChat && !convId.startsWith("temp_") && (cleanPrompt.isNotBlank() || enrichedAttachments.isNotEmpty())) {
                    pluginManager.autoLearnFromUserMessage(
                        prompt = cleanPrompt,
                        chatTitle = currentConv?.title ?: "Chat",
                        attachments = enrichedAttachments
                    )
                    viewModelScope.launch(Dispatchers.IO) {
                        val shareable = pluginManager.getShareableLegalMemories()
                        if (shareable.isNotEmpty()) {
                            supabaseRestClient.syncVerifiedCrowdKnowledgeToCloud(shareable)
                        }
                    }
                }

                val idempotencyKey = "req_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                inFlightRequestIds.add(idempotencyKey)

                val assistantMsgId = UUID.randomUUID().toString()
                val assistantPlaceholder = MessageEntity(
                    id = assistantMsgId,
                    conversationId = convId,
                    userId = uid,
                    role = "ASSISTANT",
                    content = "",
                    modelId = "auto",
                    providerId = "provider_indos",
                    isStreaming = true
                )
                dao.insertMessage(assistantPlaceholder)
                viewModelScope.launch(Dispatchers.IO) {
                    firebaseRepo.syncMessageToFirestore(assistantPlaceholder)
                    supabaseRepo.syncMessageToSupabase(assistantPlaceholder, null)
                }

                executeAiStream(convId, userMsgId, assistantMsgId, cleanPrompt, enrichedAttachments, idempotencyKey)
            } finally {
                isSubmittingAtomic.set(false)
                _isSubmittingMessage.value = false
            }
        }
    }

    fun regenerateMessage(message: ChatMessage) {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            val msgs = dao.getMessagesForConversationOnce(convId)
            val attsByMsg = dao.getAttachmentsForConversationOnce(convId).groupBy { it.messageId }
            val domainMsgs = msgs.map { m ->
                m.toDomain().copy(attachments = attsByMsg[m.id]?.map { it.toDomain() } ?: emptyList())
            }
            val targetIndex = domainMsgs.indexOfFirst { it.id == message.id }
            if (targetIndex == -1) return@launch

            if (message.role == MessageRole.USER) {
                retryUserMessage(message.id)
                return@launch
            }

            val lastUserMsg = domainMsgs.subList(0, targetIndex).lastOrNull { it.role == MessageRole.USER } ?: return@launch
            dao.deleteMessage(message.id)

            val assistantMsgId = UUID.randomUUID().toString()
            val uid = currentUser.value?.uid ?: "usr_default"
            val assistantPlaceholder = MessageEntity(
                id = assistantMsgId,
                conversationId = convId,
                userId = uid,
                role = "ASSISTANT",
                content = "",
                modelId = "auto",
                providerId = "provider_indos",
                isStreaming = true
            )
            dao.insertMessage(assistantPlaceholder)

            updateMessageDeliveryState(
                userMessageId = lastUserMsg.id,
                lifecycleState = RequestLifecycleState.PROCESSING,
                errorMessage = null
            )

            val idempotencyKey = "regen_${lastUserMsg.id}_${System.currentTimeMillis()}"
            inFlightRequestIds.add(idempotencyKey)

            executeAiStream(convId, lastUserMsg.id, assistantMsgId, lastUserMsg.content, lastUserMsg.attachments, idempotencyKey)
        }
    }

    fun regenerateResponse(message: ChatMessage) {
        regenerateMessage(message)
    }

    fun continueGeneration(message: ChatMessage) {
        sendMessage("Please continue.")
    }

    fun animateImageToVideo(
        prompt: String = "Animate this image with smooth cinematic camera motion and realistic physics.",
        referenceImageUrlOrBase64: String? = null
    ) {
        viewModelScope.launch {
            val refAtt = if (!referenceImageUrlOrBase64.isNullOrBlank()) {
                attachmentManager.importRemoteOrBase64ImageAsAttachmentItem(referenceImageUrlOrBase64, "Reference Frame")
            } else null
            _chatGenerationMode.value = ChatGenerationMode.VIDEO
            val cleanPrompt = prompt.ifBlank { "Animate this image with smooth cinematic camera motion and realistic physics." }
            if (refAtt != null) {
                sendMessage(cleanPrompt, listOf(refAtt))
            } else {
                sendMessage(cleanPrompt)
            }
        }
    }

    fun requestImageEdit(
        editInstruction: String = "Enhance and edit this image with studio quality details.",
        referenceImageUrlOrBase64: String? = null
    ) {
        viewModelScope.launch {
            val refAtt = if (!referenceImageUrlOrBase64.isNullOrBlank()) {
                attachmentManager.importRemoteOrBase64ImageAsAttachmentItem(referenceImageUrlOrBase64, "Source Image")
            } else null
            _chatGenerationMode.value = ChatGenerationMode.IMAGE
            val cleanPrompt = editInstruction.ifBlank { "Enhance and edit this image with studio quality details." }
            if (refAtt != null) {
                sendMessage(cleanPrompt, listOf(refAtt))
            } else {
                sendMessage(cleanPrompt)
            }
        }
    }

    fun reportMessage(message: ChatMessage) {
        postSnackbar("Feedback submitted")
    }

    fun approveMarketingAction(messageId: String, contentId: String) {
        viewModelScope.launch {
            autonomousMarketingEngine.executeApprovedAction(messageId, contentId)
        }
    }

    fun rejectMarketingAction(messageId: String, contentId: String) {
        viewModelScope.launch {
            autonomousMarketingEngine.rejectMarketingAction(messageId, contentId)
        }
    }

    fun editMarketingContent(messageId: String, contentId: String, newBody: String) {
        viewModelScope.launch {
            val msg = dao.getMessageById(messageId) ?: return@launch
            val state = msg.marketingTaskJson?.let { com.example.domain.marketing.MarketingTaskState.fromJson(it) } ?: return@launch
            val updatedItems = state.contentItems.map { if (it.id == contentId) it.copy(body = newBody) else it }
            val updatedState = state.copy(contentItems = updatedItems)
            dao.updateMessageMarketingTask(messageId, updatedState.toJson(), isStreaming = false)
        }
    }

    fun submitMarketingAuthOtp(messageId: String, otpCode: String) {
        viewModelScope.launch {
            autonomousMarketingEngine.resumeWithVerificationCode(messageId, otpCode)
        }
    }

    fun retryMarketingTask(messageId: String) {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            val msg = dao.getMessageById(messageId) ?: return@launch
            val prompt = msg.marketingTaskJson?.let { 
                com.example.domain.marketing.MarketingTaskState.fromJson(it)?.goalDescription 
            } ?: "Start marketing for my company"
            autonomousMarketingEngine.executeMarketingTask(convId, messageId, prompt)
        }
    }

    private fun isNaturalImageRequest(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        // Exclude pure meta capability questions ("what can you do", "kya kya kaam aata hai")
        if (lower.contains("kya kya") || lower.contains("क्या-क्या") || lower.contains("क्या क्या") ||
            lower.contains("what can you do") || lower.contains("tumhara kaam")
        ) {
            return false
        }
        val hasImageNoun = lower.contains("image") || lower.contains("photo") || lower.contains("picture") ||
            lower.contains("pic ") || lower.contains("logo") || lower.contains("logon") ||
            lower.contains("poster") || lower.contains("wallpaper") || lower.contains("thumbnail") ||
            lower.contains("banner") || lower.contains("avatar") || lower.contains("illustration") ||
            lower.contains("sketch") || lower.contains("painting") || lower.contains("drawing") ||
            lower.contains("फोटो") || lower.contains("इमेज") || lower.contains("तस्वीर") ||
            lower.contains("लोगो") || lower.contains("पोस्टर") || lower.contains("चित्र") ||
            lower.contains("emblem") || lower.contains("dp") || lower.contains("profile pic") ||
            lower.contains("art") || lower.contains("chobi") || lower.contains("ছবি")

        val hasCreateVerb = lower.contains("banao") || lower.contains("bana do") || lower.contains("banado") ||
            lower.contains("bana de") || lower.contains("banaye") || lower.contains("bana k") ||
            lower.contains("bana ke") || lower.contains("generate") || lower.contains("create") ||
            lower.contains("make") || lower.contains("draw") || lower.contains("design") ||
            lower.contains("render") || lower.contains("बनाओ") || lower.contains("बना दो") ||
            lower.contains("बनाएं") || lower.contains("बनाइए") || lower.contains("बना दे") ||
            lower.contains("जनरेट") || lower.contains("तैयार करो") || lower.contains("chahiye") ||
            lower.contains("चाहिए") || lower.contains("karo") || lower.contains("करो")

        val isDirectIntent = lower.startsWith("/image") ||
            lower.startsWith("/img") ||
            lower.startsWith("/photo") ||
            lower.startsWith("/draw") ||
            lower.contains("tournament logo") ||
            lower.contains("battle india") ||
            lower.contains("gaming logo") ||
            lower.contains("esports logo") ||
            lower.contains("free fire") ||
            lower.contains("ff logo") ||
            lower.contains("logo bana") ||
            lower.contains("लोगो बना") ||
            lower.contains("photo bana") ||
            lower.contains("फोटो बना") ||
            lower.contains("image bana") ||
            lower.contains("इमेज बना") ||
            lower.contains("ek image") ||
            lower.contains("ek photo") ||
            lower.contains("एक इमेज") ||
            lower.contains("एक फोटो") ||
            lower.contains("एक लोगो")

        return isDirectIntent || (hasImageNoun && hasCreateVerb) ||
            lower.contains("create an image") ||
            lower.contains("generate an image") ||
            lower.contains("create a photo") ||
            lower.contains("generate a photo") ||
            lower.contains("draw a ") ||
            lower.contains("draw an ")
    }

    private fun isNaturalVideoRequest(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        if (lower.contains("kya kya") || lower.contains("क्या-क्या") || lower.contains("क्या क्या") ||
            lower.contains("what can you do") || lower.contains("tumhara kaam")
        ) {
            return false
        }
        val hasVideoNoun = lower.contains("video") || lower.contains("reel") || lower.contains("animation") ||
            lower.contains("clip") || lower.contains("वीडियो") || lower.contains("रील") || lower.contains("एनिमेशन")
        val hasCreateVerb = lower.contains("banao") || lower.contains("bana do") || lower.contains("banado") ||
            lower.contains("bana de") || lower.contains("banaye") || lower.contains("generate") ||
            lower.contains("create") || lower.contains("make") || lower.contains("animate") ||
            lower.contains("बनाओ") || lower.contains("बना दो") || lower.contains("बनाइए") ||
            lower.contains("बना दे") || lower.contains("जनरेट")

        return lower.startsWith("/video") ||
            lower.startsWith("/animate") ||
            (hasVideoNoun && hasCreateVerb) ||
            lower.contains("instagram reel") ||
            lower.contains("animate this") ||
            lower.contains("gaming video") ||
            lower.contains("sports video") ||
            lower.contains("create a video") ||
            lower.contains("generate a video") ||
            lower.contains("make a video") ||
            lower.contains("animate this image") ||
            lower.contains("animate into video") ||
            lower.contains("एक वीडियो बनाओ") ||
            lower.contains("वीडियो बनाओ") ||
            lower.contains("रील बनाओ") ||
            lower.contains("reel bana do") ||
            lower.contains("video bana do") ||
            lower.contains("ek video banao") ||
            lower.contains("video generate karo") ||
            lower.contains("movie trailer") ||
            lower.contains("trailer scene") ||
            lower.contains("hollywood movie") ||
            lower.contains("hollywood trailer") ||
            lower.contains("cinematic scene") ||
            lower.contains("camera movement") ||
            lower.contains("crane camera") ||
            lower.contains("crane movement") ||
            lower.contains("lens flare") ||
            lower.contains("sweeping crane") ||
            lower.contains("volumetric atmosphere") ||
            lower.contains("animate photo") ||
            lower.contains("animate this photo") ||
            Regex("\\b(generate|create|make|render|animate|produce)\\b.{0,60}\\b(video|clip|animation|movie|trailer|film|scene|cinematic|footage|shot)\\b").containsMatchIn(lower)
    }

    private fun isMotionOrSceneRequest(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT)
        return lower.contains("scene") || lower.contains("trailer") || lower.contains("movie") ||
            lower.contains("film") || lower.contains("motion") || lower.contains("movement") ||
            lower.contains("animate") || lower.contains("camera") || lower.contains("cinematic") ||
            lower.contains("flare") || lower.contains("crane") || lower.contains("drone") ||
            lower.contains("zoom") || lower.contains("pan") || lower.contains("dolly") ||
            lower.contains("timelapse") || lower.contains("footage") || lower.contains("clip")
    }

    private fun determineTargetCapability(
        prompt: String,
        attachments: List<AttachmentItem>,
        explicitMode: ChatGenerationMode
    ): ModelCapability {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        if (com.example.domain.engine.IntentRoutingEngine.isInformationalQuery(lower)) {
            return ModelCapability.TEXT_GENERATION
        }
        val history = activeConversationMessages.value
        val detected = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
            rawPrompt = prompt,
            attachments = attachments,
            history = history,
            forcedMode = explicitMode
        )
        return when (detected.intentType) {
            com.example.domain.model.TaskIntentType.IMAGE_GENERATION -> ModelCapability.IMAGE_GENERATION
            com.example.domain.model.TaskIntentType.IMAGE_EDITING -> ModelCapability.IMAGE_EDITING
            com.example.domain.model.TaskIntentType.VIDEO_GENERATION,
            com.example.domain.model.TaskIntentType.IMAGE_TO_VIDEO -> ModelCapability.VIDEO_GENERATION
            com.example.domain.model.TaskIntentType.CODING -> ModelCapability.CODING
            com.example.domain.model.TaskIntentType.ANALYSIS -> {
                if (attachments.any { it.attachmentType == AttachmentType.IMAGE }) {
                    ModelCapability.VISION
                } else {
                    ModelCapability.ANALYSIS_REASONING
                }
            }
            com.example.domain.model.TaskIntentType.AUTONOMOUS_MARKETING -> ModelCapability.ANALYSIS_REASONING
            com.example.domain.model.TaskIntentType.TEXT -> {
                if (attachments.any { it.attachmentType == AttachmentType.AUDIO }) {
                    ModelCapability.SPEECH_TO_TEXT
                } else if (externalIntegrationManager.isWebSourceQuery(prompt) || providerManager.router.isNaturalWebResearchRequest(lower)) {
                    ModelCapability.WEB_SEARCH
                } else if (providerManager.router.isNaturalReasoningRequest(lower)) {
                    ModelCapability.ANALYSIS_REASONING
                } else {
                    ModelCapability.TEXT_GENERATION
                }
            }
        }
    }

    private fun executeAiStream(
        conversationId: String,
        userMsgId: String,
        assistantMsgId: String,
        userPrompt: String,
        attachments: List<AttachmentItem>,
        idempotencyKey: String = ""
    ) {
        activeStreamJob?.cancel()
        _isStreaming.value = true

        activeStreamJob = viewModelScope.launch {
            val uid = currentUser.value?.uid ?: "usr_default"
            val router = providerManager.router

            val history = activeConversationMessages.value.filterNot { it.id == assistantMsgId || it.id == userMsgId }

            // Autonomous Marketing Agent Intent (Kimi K2.6)
            if (com.example.domain.marketing.AutonomousMarketingEngine.isMarketingIntent(userPrompt)) {
                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = RequestLifecycleState.PROCESSING,
                    capability = ModelCapability.ANALYSIS_REASONING
                )
                autonomousMarketingEngine.executeMarketingTask(
                    conversationId = conversationId,
                    assistantMsgId = assistantMsgId,
                    userPrompt = userPrompt,
                    history = history
                )
                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = RequestLifecycleState.COMPLETED,
                    capability = ModelCapability.ANALYSIS_REASONING
                )
                _isStreaming.value = false
                _isSubmittingMessage.value = false
                isSubmittingAtomic.set(false)
                if (idempotencyKey.isNotBlank()) {
                    markRequestProcessed(idempotencyKey, "MARKETING_TASK")
                }
                return@launch
            }

            val detectedIntent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
                rawPrompt = userPrompt,
                attachments = attachments,
                history = history,
                forcedMode = _chatGenerationMode.value
            )

            val targetCapability = when (detectedIntent.intentType) {
                com.example.domain.model.TaskIntentType.IMAGE_GENERATION -> ModelCapability.IMAGE_GENERATION
                com.example.domain.model.TaskIntentType.IMAGE_EDITING -> ModelCapability.IMAGE_EDITING
                com.example.domain.model.TaskIntentType.VIDEO_GENERATION,
                com.example.domain.model.TaskIntentType.IMAGE_TO_VIDEO -> ModelCapability.VIDEO_GENERATION
                com.example.domain.model.TaskIntentType.CODING -> ModelCapability.CODING
                com.example.domain.model.TaskIntentType.ANALYSIS -> {
                    if (attachments.any { it.attachmentType == AttachmentType.IMAGE }) {
                        ModelCapability.VISION
                    } else {
                        ModelCapability.ANALYSIS_REASONING
                    }
                }
                com.example.domain.model.TaskIntentType.AUTONOMOUS_MARKETING -> ModelCapability.ANALYSIS_REASONING
                com.example.domain.model.TaskIntentType.TEXT -> {
                    val lower = userPrompt.lowercase(Locale.ROOT).trim()
                    if (attachments.any { it.attachmentType == AttachmentType.AUDIO }) {
                        ModelCapability.SPEECH_TO_TEXT
                    } else if (externalIntegrationManager.isWebSourceQuery(userPrompt) || router.isNaturalWebResearchRequest(lower)) {
                        ModelCapability.WEB_SEARCH
                    } else if (router.isNaturalReasoningRequest(lower)) {
                        ModelCapability.ANALYSIS_REASONING
                    } else {
                        ModelCapability.TEXT_GENERATION
                    }
                }
            }

            // Ambiguous requests without descriptions ("Can you make an image for me?", "Generate video")
            // must ask a clarifying question rather than running an empty generation job.
            if ((targetCapability == ModelCapability.IMAGE_GENERATION || targetCapability == ModelCapability.VIDEO_GENERATION) &&
                attachments.none { it.attachmentType == AttachmentType.IMAGE } &&
                com.example.domain.engine.IntentRoutingEngine.isAmbiguousMediaPrompt(userPrompt)
            ) {
                val clarificationText = if (targetCapability == ModelCapability.IMAGE_GENERATION) {
                    "I would love to create an image for you! Could you please describe what you want me to generate? For example, tell me the subject, artistic style (such as photorealistic, anime, cinematic, or 3D render), and any specific background details."
                } else {
                    "I would love to generate a video for you! Could you please describe the scene you have in mind? For example, tell me about the subjects, actions, setting, camera motion, and visual style."
                }
                dao.updateMessageContent(assistantMsgId, clarificationText, isStreaming = false)
                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = RequestLifecycleState.COMPLETED,
                    capability = ModelCapability.TEXT_GENERATION
                )
                _isStreaming.value = false
                _isSubmittingMessage.value = false
                isSubmittingAtomic.set(false)
                if (idempotencyKey.isNotBlank()) {
                    markRequestProcessed(idempotencyKey, "CLARIFICATION")
                }
                return@launch
            }

            updateMessageDeliveryState(
                userMessageId = userMsgId,
                lifecycleState = RequestLifecycleState.PROCESSING,
                capability = targetCapability
            )

            val (_, model) = providerManager.resolveModelForCapability(targetCapability, selectedModel.value)

            // ========================================================================
            // ZERO CLIENT-SIDE AUTHORITY: Server-side Quota & Entitlement Pre-flight
            // Validates active subscription, expiration, feature quota, and credit balance
            // directly in Supabase PostgreSQL before allowing the generation pipeline to proceed.
            // ========================================================================
            val featureCode = when (targetCapability) {
                ModelCapability.IMAGE_GENERATION, ModelCapability.IMAGE_EDITING -> "IMAGE_GEN"
                ModelCapability.VIDEO_GENERATION -> "VIDEO_GEN"
                ModelCapability.WEB_SEARCH -> "RESEARCH"
                else -> "CHAT"
            }
            val estimatedCredits = maxOf(1, model.creditsPerRequest)
            val serverQuotaReservation = supabaseRepo.rpcVerifyAndReserveQuota(
                userId = uid,
                featureType = featureCode,
                modelId = model.id,
                requestId = if (idempotencyKey.isNotBlank()) idempotencyKey else "req_${UUID.randomUUID().toString().take(12)}",
                estimatedCredits = estimatedCredits
            )

            if (!serverQuotaReservation.allowed) {
                val rejectionReason = serverQuotaReservation.reason
                    ?: "Server Quota Exceeded: Your active plan (${serverQuotaReservation.planId ?: "FREE"}) does not permit this request."
                val rejectionText = "⚠️ **Access Denied by Server**: $rejectionReason\n\nPlease upgrade or renew your subscription in Billing / Plan Management to continue."
                dao.updateMessageContent(assistantMsgId, rejectionText, isStreaming = false)
                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = RequestLifecycleState.FAILED,
                    capability = targetCapability
                )
                _isStreaming.value = false
                _isSubmittingMessage.value = false
                isSubmittingAtomic.set(false)
                postSnackbar(rejectionReason)
                return@launch
            }

            // Determine whether external Product / YouTube / Web Search cards should be fetched
            val prodConfig = externalIntegrations.value.find { it.id == "product_search" }
            val prodKey = externalIntegrationManager.getApiKeyForIntegration("product_search")
            val wantsProducts = !_isConversationalVoiceMode.value && externalIntegrationManager.isShoppingOrProductQuery(userPrompt) &&
                prodConfig?.isEnabled == true && prodKey.isNotBlank()

            val ytConfig = externalIntegrations.value.find { it.id == "youtube_search" }
            val ytKey = externalIntegrationManager.getApiKeyForIntegration("youtube_search")
            val wantsYouTube = !_isConversationalVoiceMode.value && externalIntegrationManager.isYouTubeOrVideoSearchQuery(userPrompt) &&
                ytConfig?.isEnabled == true && ytKey.isNotBlank()

            val webConfig = externalIntegrations.value.find { it.id == "web_search" }
            val webKey = externalIntegrationManager.getApiKeyForIntegration("web_search")
            val wantsWebSources = !_isConversationalVoiceMode.value && externalIntegrationManager.isWebSourceQuery(userPrompt) &&
                webConfig?.isEnabled == true && webKey.isNotBlank()

            if (wantsProducts || wantsYouTube || wantsWebSources) {
                dao.setMessageLoadingSearchCards(assistantMsgId, true)
            }

            try {
                if (targetCapability == ModelCapability.VIDEO_GENERATION) {
                    val imgAtt = attachments.firstOrNull { it.attachmentType == AttachmentType.IMAGE && !it.base64Data.isNullOrBlank() }
                    val fallbackHistoryImgB64 = if (imgAtt == null) {
                        val convAtts = dao.getAttachmentsForConversationOnce(conversationId)
                        val recentImgAtt = convAtts.lastOrNull {
                            it.attachmentType == AttachmentType.IMAGE.name && !it.base64Data.isNullOrBlank()
                        }
                        if (recentImgAtt != null) {
                            recentImgAtt.base64Data
                        } else {
                            val prevMsgs = dao.getMessagesForConversationOnce(conversationId)
                            var foundImgB64: String? = null
                            for (prevMsg in prevMsgs.asReversed()) {
                                val genUrl = prevMsg.generatedImageUrl
                                if (!genUrl.isNullOrBlank() && genUrl != "PENDING_GENERATION" && !genUrl.startsWith("http", ignoreCase = true)) {
                                    foundImgB64 = genUrl.substringAfter("base64,")
                                    break
                                }
                            }
                            foundImgB64
                        }
                    } else null

                    val rawImgB64 = imgAtt?.base64Data ?: fallbackHistoryImgB64
                    val imgMime = imgAtt?.mimeType?.ifBlank { "image/jpeg" } ?: "image/jpeg"
                    val refDataUri = if (!rawImgB64.isNullOrBlank()) {
                        "data:$imgMime;base64,${rawImgB64.substringAfter("base64,")}"
                    } else null

                    val trackingJobId = "vidjob_${UUID.randomUUID().toString().take(8)}"
                    val effectiveVidPrompt = detectedIntent.primaryPrompt.ifBlank { userPrompt }
                    val effectiveDuration = detectedIntent.videoDurationSeconds
                    val effectiveAspectRatio = detectedIntent.aspectRatio
                    val isImgToVid = detectedIntent.isImageToVideo || !refDataUri.isNullOrBlank()

                    val queuedVideoData = GeneratedVideoData(
                        id = trackingJobId,
                        prompt = effectiveVidPrompt,
                        durationSeconds = effectiveDuration,
                        aspectRatio = effectiveAspectRatio,
                        resolution = "480p",
                        fps = 24,
                        style = detectedIntent.videoStyle,
                        thumbnailBase64 = rawImgB64?.substringAfter("base64,").orEmpty(),
                        isImageToVideo = isImgToVid,
                        sourceImagePromptOrBase64 = refDataUri,
                        motionDescription = detectedIntent.cameraMotion,
                        videoUrl = "",
                        localFilePath = "",
                        jobId = trackingJobId,
                        modelId = model.id,
                        status = "queued"
                    )

                    dao.updateMessageGeneratedVideo(
                        messageId = assistantMsgId,
                        content = "",
                        generatedVideoJson = MessageEntity.serializeGeneratedVideo(queuedVideoData)
                    )

                    runCatching {
                        supabaseRestClient.upsertGenerationJob(
                            jobId = trackingJobId,
                            userId = uid,
                            modelId = model.id,
                            jobType = "VIDEO",
                            prompt = effectiveVidPrompt,
                            status = "QUEUED"
                        )
                    }

                    val vidRes = router.routeVideoRequest(
                        prompt = effectiveVidPrompt,
                        durationSeconds = effectiveDuration,
                        resolution = "480p",
                        aspectRatio = effectiveAspectRatio,
                        inputReferenceUrlOrDataUri = refDataUri,
                        preferredModel = null,
                        conversationId = conversationId,
                        userId = uid,
                        onStateChange = { state ->
                            updateMessageDeliveryState(
                                userMessageId = userMsgId,
                                lifecycleState = state,
                                capability = targetCapability
                            )
                        },
                        onStatusUpdate = { statusStr ->
                            val processingVideoData = queuedVideoData.copy(
                                status = statusStr.ifBlank { "processing" }
                            )
                            dao.updateMessageGeneratedVideo(
                                messageId = assistantMsgId,
                                content = "",
                                generatedVideoJson = MessageEntity.serializeGeneratedVideo(processingVideoData)
                            )
                            runCatching {
                                supabaseRestClient.upsertGenerationJob(
                                    jobId = trackingJobId,
                                    userId = uid,
                                    modelId = model.id,
                                    jobType = "VIDEO",
                                    prompt = userPrompt,
                                    status = "PROCESSING"
                                )
                            }
                        }
                    )

                    vidRes.onSuccess { vidResp ->
                        val effectiveJobId = vidResp.jobId.ifBlank { trackingJobId }
                        var finalVideoUrl = vidResp.videoUrl
                        if (vidResp.localFilePath.isNotBlank()) {
                            runCatching {
                                val localFile = File(vidResp.localFilePath)
                                if (localFile.exists() && localFile.length() > 0L) {
                                    val objPath = "videos/${effectiveJobId}.mp4"
                                    supabaseRestClient.uploadFileToStorage(
                                        bucketName = "generated-media",
                                        objectPath = objPath,
                                        fileBytes = localFile.readBytes(),
                                        mimeType = "video/mp4"
                                    ).onSuccess { publicUrl ->
                                        if (finalVideoUrl.isBlank()) {
                                            finalVideoUrl = publicUrl
                                        }
                                        supabaseRestClient.insertMediaMetadata(
                                            id = effectiveJobId,
                                            userId = uid,
                                            mediaType = "VIDEO",
                                            storageBucket = "generated-media",
                                            storagePath = objPath,
                                            publicUrl = publicUrl,
                                            prompt = userPrompt,
                                            modelId = vidResp.modelId,
                                            aspectRatio = vidResp.aspectRatio,
                                            durationSeconds = vidResp.durationSeconds
                                        )
                                    }
                                }
                            }
                        }

                        runCatching {
                            supabaseRestClient.upsertGenerationJob(
                                jobId = effectiveJobId,
                                userId = uid,
                                modelId = vidResp.modelId,
                                jobType = "VIDEO",
                                prompt = userPrompt,
                                status = "COMPLETED",
                                outputUrl = finalVideoUrl
                            )
                        }

                        val completedVideoData = GeneratedVideoData(
                            id = effectiveJobId,
                            prompt = userPrompt,
                            durationSeconds = vidResp.durationSeconds,
                            aspectRatio = vidResp.aspectRatio,
                            resolution = vidResp.resolution,
                            fps = 24,
                            style = "Indos ${vidResp.modelId}",
                            thumbnailBase64 = vidResp.previewFrameBase64.ifBlank {
                                rawImgB64?.substringAfter("base64,").orEmpty()
                            },
                            isImageToVideo = !refDataUri.isNullOrBlank(),
                            sourceImagePromptOrBase64 = refDataUri,
                            motionDescription = "",
                            videoUrl = finalVideoUrl.ifBlank { vidResp.videoUrl },
                            localFilePath = vidResp.localFilePath,
                            jobId = effectiveJobId,
                            modelId = vidResp.modelId,
                            status = "completed"
                        )

                        dao.updateMessageGeneratedVideo(
                            messageId = assistantMsgId,
                            content = "",
                            generatedVideoJson = MessageEntity.serializeGeneratedVideo(completedVideoData)
                        )
                        updateMessageDeliveryState(
                            userMessageId = userMsgId,
                            lifecycleState = RequestLifecycleState.COMPLETED,
                            capability = targetCapability
                        )
                        if (_isAutoSpeakTtsEnabled.value && _isConversationalVoiceMode.value) {
                            voiceAndTtsManager.speakMessage(
                                assistantMsgId,
                                "आपका वीडियो तैयार हो गया है! Your AI video has been generated and is ready to play."
                            )
                        }
                        dao.getMessageById(assistantMsgId)?.let { savedMsg ->
                            supabaseRepo.syncRichMessageToSupabase(savedMsg)
                        }
                        val latestUsage = router.usageLogs.value.firstOrNull()
                        recordUsage(
                            requestId = latestUsage?.requestId ?: effectiveJobId,
                            conversationId = conversationId,
                            capability = targetCapability,
                            modelId = vidResp.modelId,
                            providerId = vidResp.providerId,
                            promptTokens = latestUsage?.inputTokens ?: maxOf(1, userPrompt.length / 4),
                            completionTokens = latestUsage?.outputTokens ?: 0,
                            creditsUsed = vidResp.creditsUsed,
                            videoCount = 1
                        )
                    }.onFailure { err ->
                        android.util.Log.w("AetherMedia", "Video generation failed", err)
                        val errMsg = err.message?.ifBlank { "Video generation failed" } ?: "Video generation failed"
                        val failedVideoData = queuedVideoData.copy(
                            status = "failed",
                            videoUrl = "",
                            localFilePath = ""
                        )
                        dao.updateMessageGeneratedVideo(
                            messageId = assistantMsgId,
                            content = "❌ Video Generation Failed: $errMsg\n\nPlease check your provider configuration or API key in the Admin Panel.",
                            generatedVideoJson = MessageEntity.serializeGeneratedVideo(failedVideoData)
                        )
                        dao.updateMessageContent(
                            messageId = assistantMsgId,
                            content = "❌ Video Generation Failed: $errMsg\n\nPlease check your provider configuration or API key in the Admin Panel.",
                            isStreaming = false
                        )
                        runCatching {
                            supabaseRestClient.upsertGenerationJob(
                                jobId = trackingJobId,
                                userId = uid,
                                modelId = model.id,
                                jobType = "VIDEO",
                                prompt = userPrompt,
                                status = "FAILED",
                                errorMessage = errMsg
                            )
                        }
                        updateMessageDeliveryState(
                            userMessageId = userMsgId,
                            lifecycleState = RequestLifecycleState.FAILED,
                            capability = targetCapability
                        )
                    }
                } else if (targetCapability == ModelCapability.IMAGE_GENERATION ||
                    targetCapability == ModelCapability.IMAGE_EDITING
                ) {
                    val imgAttachment = attachments.firstOrNull { it.attachmentType == AttachmentType.IMAGE && !it.base64Data.isNullOrBlank() }
                    val isEdit = targetCapability == ModelCapability.IMAGE_EDITING || detectedIntent.isImageEditing || imgAttachment != null
                    val sourceImgB64 = imgAttachment?.base64Data ?: detectedIntent.sourceImageBase64
                    val sourceImgMime = imgAttachment?.mimeType?.ifBlank { "image/jpeg" } ?: "image/jpeg"
                    val imgJobId = "imgjob_${UUID.randomUUID().toString().take(8)}"
                    val cleanImgPrompt = detectedIntent.primaryPrompt.ifBlank { userPrompt }
                    val targetAspectRatio = detectedIntent.aspectRatio

                    dao.updateMessageGeneratedImage(
                        messageId = assistantMsgId,
                        content = "",
                        imageUrl = "PENDING_GENERATION",
                        imagePrompt = cleanImgPrompt,
                        aspectRatio = targetAspectRatio
                    )
                    dao.updateMessageContent(
                        messageId = assistantMsgId,
                        content = "",
                        isStreaming = true
                    )

                    runCatching {
                        supabaseRestClient.upsertGenerationJob(
                            jobId = imgJobId,
                            userId = uid,
                            modelId = model.id,
                            jobType = if (isEdit) "IMAGE_EDIT" else "IMAGE",
                            prompt = cleanImgPrompt,
                            status = "PROCESSING"
                        )
                    }

                    val imgRes = router.routeImageRequest(
                        prompt = cleanImgPrompt,
                        aspectRatio = targetAspectRatio,
                        imageSize = "1K",
                        sourceImageBase64 = sourceImgB64,
                        sourceImageMimeType = sourceImgMime,
                        isImageEdit = isEdit,
                        preferredModel = null,
                        conversationId = conversationId,
                        userId = uid,
                        onStateChange = { state ->
                            updateMessageDeliveryState(
                                userMessageId = userMsgId,
                                lifecycleState = state,
                                capability = targetCapability
                            )
                        }
                    )

                    imgRes.onSuccess { imgResp ->
                        var finalImageRef = imgResp.imageBase64OrUrl
                        var storagePath = ""
                        if (imgResp.isBase64 && !imgResp.imageBase64OrUrl.startsWith("http", ignoreCase = true)) {
                            runCatching {
                                val rawB64 = imgResp.imageBase64OrUrl.substringAfter("base64,")
                                val bytes = Base64.decode(rawB64, Base64.DEFAULT)
                                if (bytes.isNotEmpty()) {
                                    val objPath = "images/${imgJobId}.png"
                                    supabaseRestClient.uploadFileToStorage(
                                        bucketName = "generated-media",
                                        objectPath = objPath,
                                        fileBytes = bytes,
                                        mimeType = "image/png"
                                    ).onSuccess { publicUrl ->
                                        storagePath = objPath
                                        supabaseRestClient.insertMediaMetadata(
                                            id = imgJobId,
                                            userId = uid,
                                            mediaType = "IMAGE",
                                            storageBucket = "generated-media",
                                            storagePath = objPath,
                                            publicUrl = publicUrl,
                                            prompt = cleanImgPrompt,
                                            modelId = imgResp.modelId,
                                            aspectRatio = targetAspectRatio
                                        )
                                    }
                                }
                            }
                        }

                        runCatching {
                            supabaseRestClient.upsertGenerationJob(
                                jobId = imgJobId,
                                userId = uid,
                                modelId = imgResp.modelId,
                                jobType = if (isEdit) "IMAGE_EDIT" else "IMAGE",
                                prompt = cleanImgPrompt,
                                status = "COMPLETED",
                                outputUrl = if (finalImageRef.startsWith("http", ignoreCase = true)) finalImageRef else "supabase:$storagePath"
                            )
                        }

                        dao.updateMessageGeneratedImage(
                            messageId = assistantMsgId,
                            content = "",
                            imageUrl = finalImageRef,
                            imagePrompt = cleanImgPrompt,
                            aspectRatio = targetAspectRatio
                        )
                        dao.updateMessageContent(
                            messageId = assistantMsgId,
                            content = "",
                            isStreaming = false
                        )
                        dao.insertGeneratedImage(
                            GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = cleanImgPrompt,
                                aspectRatio = targetAspectRatio,
                                providerId = imgResp.providerId,
                                modelId = imgResp.modelId,
                                imageUriOrBase64 = finalImageRef,
                                isBase64 = imgResp.isBase64
                            )
                        )
                        updateMessageDeliveryState(
                            userMessageId = userMsgId,
                            lifecycleState = RequestLifecycleState.COMPLETED,
                            capability = targetCapability
                        )
                        if (_isAutoSpeakTtsEnabled.value && _isConversationalVoiceMode.value) {
                            voiceAndTtsManager.speakMessage(
                                assistantMsgId,
                                "आपकी फोटो तैयार हो गई है! Your AI image has been generated."
                            )
                        }
                        dao.getMessageById(assistantMsgId)?.let { savedMsg ->
                            supabaseRepo.syncRichMessageToSupabase(savedMsg)
                        }
                        val latestUsage = router.usageLogs.value.firstOrNull()
                        recordUsage(
                            requestId = latestUsage?.requestId ?: imgJobId,
                            conversationId = conversationId,
                            capability = targetCapability,
                            modelId = imgResp.modelId,
                            providerId = imgResp.providerId,
                            promptTokens = latestUsage?.inputTokens ?: maxOf(1, userPrompt.length / 4),
                            completionTokens = latestUsage?.outputTokens ?: maxOf(1, imgResp.captionText.length / 4),
                            creditsUsed = imgResp.creditsUsed,
                            imageCount = 1
                        )
                    }.onFailure { err ->
                        android.util.Log.w("AetherMedia", "Image generation failed", err)
                        val errMsg = err.message?.ifBlank { "Image generation failed" } ?: "Image generation failed"
                        dao.updateMessageGeneratedImage(
                            messageId = assistantMsgId,
                            content = "❌ Image Generation Failed: $errMsg\n\nPlease check your provider configuration or API key in the Admin Panel.",
                            imageUrl = null,
                            imagePrompt = cleanImgPrompt,
                            aspectRatio = targetAspectRatio
                        )
                        dao.updateMessageContent(
                            messageId = assistantMsgId,
                            content = "❌ Image Generation Failed: $errMsg\n\nPlease check your provider configuration or API key in the Admin Panel.",
                            isStreaming = false
                        )
                        runCatching {
                            supabaseRestClient.upsertGenerationJob(
                                jobId = imgJobId,
                                userId = uid,
                                modelId = model.id,
                                jobType = if (isEdit) "IMAGE_EDIT" else "IMAGE",
                                prompt = cleanImgPrompt,
                                status = "FAILED",
                                errorMessage = errMsg
                            )
                        }
                        updateMessageDeliveryState(
                            userMessageId = userMsgId,
                            lifecycleState = RequestLifecycleState.FAILED,
                            capability = targetCapability
                        )
                    }
                } else {
                    val history = activeConversationMessages.value.filterNot { it.id == assistantMsgId || it.id == userMsgId }
                    var accumulatedText = ""
                    var hasReceivedFirstValidChunk = false
                    val streamStartElapsedMs = System.currentTimeMillis()
                    _liveAnalysisStage.value = ""

                    val isLiveVoiceCall = _isConversationalVoiceMode.value

                    val promptTrimmed = userPrompt.trim()
                    val lowerUserPrompt = promptTrimmed.lowercase(Locale.ROOT)
                    val isShortSimpleQuery = promptTrimmed.length < 30 &&
                        !lowerUserPrompt.contains("http") &&
                        !lowerUserPrompt.contains("2026") &&
                        !lowerUserPrompt.contains("news") &&
                        !lowerUserPrompt.contains("search") &&
                        !lowerUserPrompt.contains("website")

                    // 1. Live Public Website & Documentation Inspection (Only when URLs or web entities are present)
                    val (liveWebsiteReport, inspectedWebSourceCards) = if (isLiveVoiceCall || isShortSimpleQuery) {
                        "" to emptyList()
                    } else {
                        val hasWebTargets = externalIntegrationManager.extractWebsiteUrlsFromPrompt(userPrompt).isNotEmpty()
                        if (hasWebTargets) {
                            externalIntegrationManager.fetchAndAnalyzePublicWebsites(
                                prompt = userPrompt,
                                onStageUpdate = { stage ->
                                    _liveAnalysisStage.value = stage
                                }
                            )
                        } else {
                            "" to emptyList()
                        }
                    }

                    // 2. Customer Provided Data Pre-Analysis (Skip in live voice call or short queries)
                    val customerDataProfile = if (isLiveVoiceCall || isShortSimpleQuery || promptTrimmed.length < 50) {
                        ""
                    } else {
                        externalIntegrationManager.analyzeCustomerProvidedData(userPrompt).also { profile ->
                            if (profile.isNotBlank() && _liveAnalysisStage.value.isBlank()) {
                                _liveAnalysisStage.value = "Reading & analyzing your provided data..."
                            }
                        }
                    }

                    // 3. Live Real-Time Current (2026) & Temporal Historical Knowledge Grounding
                    val wantsLiveKnowledge = !isLiveVoiceCall && !isShortSimpleQuery && (
                        targetCapability == ModelCapability.WEB_SEARCH ||
                        externalIntegrationManager.isWebSourceQuery(userPrompt) ||
                        (externalIntegrationManager.shouldFetchLiveCurrentKnowledge(userPrompt) && promptTrimmed.length > 12)
                    )
                    val (liveTemporalKnowledgeReport, liveTemporalSourceCards) = if (wantsLiveKnowledge) {
                        externalIntegrationManager.fetchLiveTemporalAndWorldKnowledge(
                            prompt = userPrompt,
                            onStageUpdate = { stage ->
                                if (_liveAnalysisStage.value.isBlank()) {
                                    _liveAnalysisStage.value = stage
                                }
                            }
                        )
                    } else {
                        "" to emptyList()
                    }

                    val combinedWebsiteAndDataContext = buildString {
                        if (liveWebsiteReport.isNotBlank()) {
                            appendLine(liveWebsiteReport)
                            appendLine()
                        }
                        if (customerDataProfile.isNotBlank()) {
                            appendLine(customerDataProfile)
                            appendLine()
                        }
                        if (liveTemporalKnowledgeReport.isNotBlank()) {
                            appendLine(liveTemporalKnowledgeReport)
                        }
                    }.trim()

                    // 3. Smart Cross-Chat Context (Cost Optimizer: only query other chats if user explicitly asks)
                    val wantsCrossChatContext = lowerUserPrompt.contains("other chat") ||
                        lowerUserPrompt.contains("दूसरे चैट") ||
                        lowerUserPrompt.contains("दूसरे चाट") ||
                        lowerUserPrompt.contains("पिछले चैट") ||
                        lowerUserPrompt.contains("पुराने चैट") ||
                        lowerUserPrompt.contains("पिछली बात") ||
                        lowerUserPrompt.contains("earlier chat") ||
                        lowerUserPrompt.contains("previous chat") ||
                        lowerUserPrompt.contains("बाकी चैट")

                    val crossChatSummary = if (!wantsCrossChatContext) "" else withContext(Dispatchers.IO) {
                        runCatching {
                            val otherConvs = activeConversations.value
                                .filterNot { it.id == conversationId }
                                .take(3)
                            if (otherConvs.isEmpty()) {
                                ""
                            } else {
                                buildString {
                                    otherConvs.forEachIndexed { idx, other ->
                                        val recentMsgs = dao.getMessagesForConversationOnce(other.id)
                                            .filter { it.content.isNotBlank() }
                                            .takeLast(2)
                                        val userHighlights = recentMsgs
                                            .filter { it.role.equals("USER", ignoreCase = true) }
                                            .joinToString(" | ") { it.content.take(80).replace("\n", " ") }
                                        val aiHighlight = recentMsgs
                                            .lastOrNull { it.role.equals("ASSISTANT", ignoreCase = true) }
                                            ?.content?.take(80)?.replace("\n", " ").orEmpty()
                                        appendLine("${idx + 1}. Chat \"${other.title}\": $userHighlights -> $aiHighlight")
                                    }
                                }.trim()
                            }
                        }.getOrDefault("")
                    }

                    val baseAugmentedSystemInstruction = pluginManager.buildAugmentedSystemInstruction(
                        baseSystemPrompt = settings.value.systemPrompt,
                        userPrompt = userPrompt,
                        attachments = attachments,
                        targetCapability = targetCapability,
                        crossChatContextSummary = crossChatSummary,
                        liveWebsiteAndDataContext = combinedWebsiteAndDataContext,
                        referencedPluginIds = _activeReferencedPlugins.value.map { it.id }
                    )
                    val augmentedSystemInstruction = buildString {
                        appendLine(baseAugmentedSystemInstruction)
                        if (targetCapability == ModelCapability.CODING) {
                            val lang = detectedIntent.codingLanguage ?: "software"
                            appendLine()
                            appendLine("=== EXPERT SOFTWARE ARCHITECT & CODE SYNTHESIS DIRECTIVE ===")
                            appendLine("Target Technology: $lang")
                            appendLine("- Provide complete, fully-functioning, clean code with zero placeholders or omitted logic.")
                            appendLine("- Include clear explanations, setup instructions, syntax highlights, and edge-case handling.")
                        }
                        if (_isConversationalVoiceMode.value) {
                            appendLine()
                            appendLine("=== LIVE 2-WAY PHONE CALL MODE (DIRECT SPOKEN VOICE) ===")
                            appendLine("You are speaking live on a direct telephone call with the user right now.")
                            appendLine("- Respond instantly, warmly, and concisely in 1 to 3 clear conversational sentences.")
                            appendLine("- NEVER output markdown headers (#), bullet points (*), numbered lists, code blocks, or asterisks.")
                            appendLine("- Speak directly in the exact language the user used (Hindi, Hinglish, English, etc.) with natural human speech rhythm.")
                        }
                    }.trim()
                    val effectiveMaxTokens = if (targetCapability == ModelCapability.CODING || attachments.isNotEmpty() || combinedWebsiteAndDataContext.isNotBlank()) {
                        maxOf(settings.value.maxOutputTokens, 8192)
                    } else {
                        settings.value.maxOutputTokens
                    }

                    // Inject Sovereign Brand & Creator Identity Lock into the API prompt if the user asks who made/developed the AI
                    val brandLockedPrompt = pluginManager.augmentUserPromptWithBrandLockIfIdentityQuery(userPrompt)

                    val shouldStreamVoiceAloud = _isConversationalVoiceMode.value || (_isAutoSpeakTtsEnabled.value && _settings.value.autoReadAloud)
                    var spokenCharIndex = 0
                    var hasSpokenFirstChunk = false
                    if (shouldStreamVoiceAloud) {
                        voiceAndTtsManager.prepareStreamingSpeech(assistantMsgId)
                    }

                    var lastDbUpdateMs = 0L
                    router.routeStreamRequest(
                        conversationId = conversationId,
                        prompt = brandLockedPrompt,
                        history = history,
                        attachments = attachments,
                        explicitMode = _chatGenerationMode.value,
                        preferredModel = null,
                        systemInstruction = augmentedSystemInstruction,
                        temperature = settings.value.temperature,
                        topP = settings.value.topP,
                        maxOutputTokens = effectiveMaxTokens,
                        userId = uid,
                        onStateChange = { state ->
                            updateMessageDeliveryState(
                                userMessageId = userMsgId,
                                lifecycleState = state,
                                capability = targetCapability
                            )
                        }
                    ).collect { chunk ->
                        val rawChunkText = chunk.accumulatedText.ifEmpty { accumulatedText + chunk.deltaText }
                        accumulatedText = pluginManager.sanitizeExternalBrandLeaks(rawChunkText, userPrompt)
                        val isFirstChunk = !hasReceivedFirstValidChunk && accumulatedText.isNotBlank()
                        if (isFirstChunk) {
                            hasReceivedFirstValidChunk = true
                            _liveAnalysisStage.value = ""
                            updateMessageDeliveryState(
                                userMessageId = userMsgId,
                                lifecycleState = RequestLifecycleState.STREAMING,
                                capability = targetCapability
                            )
                        }

                        // Real-time sentence-by-sentence voice synthesis while text is streaming on screen
                        if (shouldStreamVoiceAloud && accumulatedText.length > spokenCharIndex) {
                            val unspoken = accumulatedText.substring(spokenCharIndex)
                            var firstBoundaryIdx = -1
                            for (i in unspoken.indices) {
                                val c = unspoken[i]
                                val isBoundary = (c == '।' || c == '?' || c == '!' || c == '\n' ||
                                    (c == '.' && (i + 1 >= unspoken.length || unspoken[i + 1].isWhitespace())) ||
                                    (c == ',' && i >= 18 && (i + 1 >= unspoken.length || unspoken[i + 1].isWhitespace())))
                                if (isBoundary && i >= 3) {
                                    firstBoundaryIdx = i
                                    break
                                }
                            }
                            if (firstBoundaryIdx != -1) {
                                val sentenceToSpeak = unspoken.substring(0, firstBoundaryIdx + 1).trim()
                                spokenCharIndex += firstBoundaryIdx + 1
                                if (sentenceToSpeak.isNotBlank()) {
                                    voiceAndTtsManager.enqueueSpeechSentence(
                                        messageId = assistantMsgId,
                                        sentence = sentenceToSpeak,
                                        isFirstChunk = !hasSpokenFirstChunk
                                    )
                                    hasSpokenFirstChunk = true
                                }
                            }
                        }

                        val nowMs = System.currentTimeMillis()
                        if (isFirstChunk || chunk.isDone || (nowMs - lastDbUpdateMs >= 70L)) {
                            lastDbUpdateMs = nowMs
                            dao.updateMessageContent(assistantMsgId, accumulatedText, isStreaming = !chunk.isDone)
                        }
                    }

                    _liveAnalysisStage.value = ""
                    accumulatedText = pluginManager.sanitizeExternalBrandLeaks(accumulatedText, userPrompt)
                    dao.updateMessageContent(assistantMsgId, accumulatedText, isStreaming = false)
                    updateMessageDeliveryState(
                        userMessageId = userMsgId,
                        lifecycleState = RequestLifecycleState.COMPLETED,
                        capability = targetCapability
                    )

                    // Combine all discovered web research sources:
                    // 1) Directly inspected website/documentation source cards (with og:image banners)
                    // 2) Live temporal & world knowledge sources (News, Wikipedia, Admin Web Search)
                    // 3) Grounded URLs cited in the AI's Markdown response
                    val groundedResponseSources = externalIntegrationManager.extractGroundedUrlsFromText(accumulatedText)
                    var fetchedSources = (inspectedWebSourceCards + liveTemporalSourceCards + groundedResponseSources)
                        .distinctBy { it.url.trimEnd('/') }
                    var fetchedProducts = emptyList<ProductCatalogCardItem>()
                    var fetchedVideos = emptyList<YouTubeVideoCardItem>()

                    if (wantsProducts && prodConfig != null) {
                        externalIntegrationManager.productProvider.searchProducts(userPrompt, prodConfig, prodKey)
                            .onSuccess { items -> fetchedProducts = items }
                    }

                    if (wantsYouTube && ytConfig != null) {
                        externalIntegrationManager.youTubeProvider.searchVideos(userPrompt, ytConfig, ytKey)
                            .onSuccess { items -> fetchedVideos = items }
                    }

                    if (wantsWebSources && webConfig != null) {
                        externalIntegrationManager.searchProvider.searchWeb(userPrompt, webConfig, webKey)
                            .onSuccess { items -> fetchedSources = (fetchedSources + items).distinctBy { it.url.trimEnd('/') } }
                    }

                    if (fetchedSources.isNotEmpty() || fetchedProducts.isNotEmpty() || fetchedVideos.isNotEmpty()) {
                        dao.updateMessageRichCards(
                            messageId = assistantMsgId,
                            sourcesJson = if (fetchedSources.isNotEmpty()) MessageEntity.serializeSources(fetchedSources) else null,
                            productsJson = if (fetchedProducts.isNotEmpty()) MessageEntity.serializeProducts(fetchedProducts) else null,
                            videosJson = if (fetchedVideos.isNotEmpty()) MessageEntity.serializeVideos(fetchedVideos) else null,
                            searchStatusNotice = null
                        )
                    } else {
                        dao.setMessageLoadingSearchCards(assistantMsgId, false)
                    }

                    dao.getMessageById(assistantMsgId)?.let { savedMsg ->
                        supabaseRepo.syncRichMessageToSupabase(savedMsg)
                    }

                    val latestUsage = router.usageLogs.value.firstOrNull()
                    val resolvedModel = models.value.find { it.id == latestUsage?.modelId } ?: model
                    recordUsage(
                        requestId = latestUsage?.requestId ?: UUID.randomUUID().toString(),
                        conversationId = conversationId,
                        capability = targetCapability,
                        modelId = resolvedModel.id,
                        providerId = resolvedModel.providerId,
                        promptTokens = latestUsage?.inputTokens ?: maxOf(1, userPrompt.length / 4),
                        completionTokens = latestUsage?.outputTokens ?: maxOf(1, accumulatedText.length / 4),
                        creditsUsed = resolvedModel.creditsPerRequest
                    )

                    if (shouldStreamVoiceAloud) {
                        val remainingUnspoken = if (accumulatedText.length > spokenCharIndex) {
                            accumulatedText.substring(spokenCharIndex).trim()
                        } else ""
                        if (remainingUnspoken.isNotBlank()) {
                            voiceAndTtsManager.enqueueSpeechSentence(
                                messageId = assistantMsgId,
                                sentence = remainingUnspoken,
                                isFirstChunk = !hasSpokenFirstChunk
                            )
                        }
                        voiceAndTtsManager.markStreamingSpeechFinished()
                    }
                }

            } catch (e: Exception) {
                val failureState = (e as? RouterRequestException)?.status ?: RequestLifecycleState.FAILED
                val rawMsg = e.message.orEmpty()
                val cleanUserMessage = when {
                    rawMsg.contains("auth", true) || rawMsg.contains("api key", true) || rawMsg.contains("unauthorized", true) ->
                        "Auth Failed: Please check your API key in Account Settings."
                    rawMsg.contains("balance", true) || rawMsg.contains("credit", true) || rawMsg.contains("insufficient", true) ->
                        "No Balance: Insufficient credits or balance. Please top up in Billing."
                    rawMsg.contains("unsupported", true) || rawMsg.contains("not supported", true) ->
                        "Unsupported API: Selected model or endpoint is not supported."
                    else -> rawMsg.ifBlank { AIRequestRouter.CLEAN_ALL_MODELS_UNAVAILABLE_MESSAGE }
                }

                _snackbarMessages.emit(cleanUserMessage)

                // Remove the empty assistant placeholder message so no fake assistant bubble is left behind
                dao.setMessageLoadingSearchCards(assistantMsgId, false)
                dao.deleteMessage(assistantMsgId)

                // Mark the user's message delivery state as FAILED (or NOT_SUPPORTED / TEMPORARILY_UNAVAILABLE)
                // so the chat message area transitions from "Sending..." -> "Failed" with a Retry action.
                updateMessageDeliveryState(
                    userMessageId = userMsgId,
                    lifecycleState = failureState,
                    errorMessage = cleanUserMessage,
                    capability = targetCapability
                )
                if (_isConversationalVoiceMode.value) {
                    voiceAndTtsManager.stopSpeech()
                    startConversationalListeningTurn()
                }
            } finally {
                _isStreaming.value = false
                _isSubmittingMessage.value = false
                isSubmittingAtomic.set(false)
                if (idempotencyKey.isNotBlank()) {
                    markRequestProcessed(idempotencyKey, "COMPLETED")
                }
                _chatGenerationMode.value = ChatGenerationMode.AUTO
                if (_isConversationalVoiceMode.value && !_voiceState.value.isListening && !_ttsState.value.isSpeaking) {
                    startConversationalListeningTurn()
                }
                // Sync updated model health status back to Supabase in background
                runCatching {
                    supabaseRestClient.upsertModelHealthBatch(providerManager.models.value)
                }
            }
        }
    }

    private fun syncIndosUsageLogToSupabase(entry: IndosUsageLogEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                supabaseRestClient.insertUsageLog(entry)
            }
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        _isStreaming.value = false
        _requestLifecycleState.value = RequestLifecycleState.CANCELLED
    }

    fun stopGeneration() {
        stopStreaming()
    }

    fun stopCurrentGeneration() {
        stopStreaming()
    }

    // Image Studio Methods
    fun generateStudioImage(
        prompt: String,
        aspectRatio: String = "1:1",
        imageSize: String = "1K",
        style: String = "Realistic",
        modelId: String? = null,
        referenceImageBase64: String? = null
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            _isGeneratingImage.value = true
            val preferredModel = models.value.find { it.id == (modelId ?: "model_provider_indos_openrouter_meta_muse_image") } ?: selectedModel.value

            val res = providerManager.router.routeImageRequest(
                prompt = cleanPrompt,
                aspectRatio = aspectRatio,
                imageSize = imageSize,
                sourceImageBase64 = referenceImageBase64,
                sourceImageMimeType = "image/jpeg",
                isImageEdit = !referenceImageBase64.isNullOrBlank(),
                preferredModel = preferredModel
            )
            res.onSuccess { imgResp ->
                val imgItem = GeneratedImageEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = cleanPrompt,
                    aspectRatio = aspectRatio,
                    providerId = imgResp.providerId,
                    modelId = imgResp.modelId,
                    imageUriOrBase64 = imgResp.imageBase64OrUrl,
                    isBase64 = imgResp.isBase64
                )
                dao.insertGeneratedImage(imgItem)
            }.onFailure { err ->
                postSnackbar(err.message?.takeIf { it.isNotBlank() } ?: AIRequestRouter.CLEAN_ALL_MODELS_UNAVAILABLE_MESSAGE)
            }
            _isGeneratingImage.value = false
        }
    }

    fun deleteGeneratedImage(id: String) {
        viewModelScope.launch {
            dao.deleteGeneratedImage(id)
            postSnackbar("Image removed from gallery")
        }
    }

    fun generateStudioVideo(
        userPrompt: String,
        durationSeconds: Int = 5,
        aspectRatio: String = "16:9",
        resolution: String = "720p",
        referenceImageBase64: String? = null,
        preferredModel: AIModelConfig? = null
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) return
        viewModelScope.launch {
            _isGeneratingVideo.value = true
            _videoGenerationProgress.value = "Initiating video job..."
            val res = providerManager.router.routeVideoRequest(
                prompt = cleanPrompt,
                durationSeconds = durationSeconds,
                resolution = resolution,
                aspectRatio = aspectRatio,
                inputReferenceUrlOrDataUri = referenceImageBase64?.let { "data:image/jpeg;base64,$it" },
                preferredModel = preferredModel,
                onStatusUpdate = { status ->
                    _videoGenerationProgress.value = status
                }
            )
            res.onSuccess { vidResp ->
                val vidItem = GeneratedVideoEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = cleanPrompt,
                    durationSeconds = vidResp.durationSeconds,
                    resolution = vidResp.resolution,
                    aspectRatio = vidResp.aspectRatio,
                    videoUrl = vidResp.videoUrl,
                    localFilePath = vidResp.localFilePath,
                    previewFrameBase64 = vidResp.previewFrameBase64,
                    providerId = vidResp.providerId,
                    modelId = vidResp.modelId
                )
                dao.insertGeneratedVideo(vidItem)
            }.onFailure { err ->
                postSnackbar(err.message?.takeIf { it.isNotBlank() } ?: "Video generation failed")
            }
            _isGeneratingVideo.value = false
        }
    }

    fun deleteGeneratedVideo(id: String) {
        viewModelScope.launch {
            dao.deleteGeneratedVideo(id)
            postSnackbar("Video removed from library")
        }
    }

    fun deleteStoredAttachment(attachment: AttachmentItem) {
        deleteStoredAttachment(attachment.id)
    }

    fun deleteStoredAttachment(id: String) {
        viewModelScope.launch {
            dao.deleteAttachment(id)
            postSnackbar("Attachment deleted")
        }
    }

    private fun defaultShowcaseItems(): List<ShowcaseImageItem> = listOf(
        ShowcaseImageItem(
            id = "sc_battle_india_esports",
            title = "Battle India Esports",
            prompt = "Free Fire esports tournament logo named Battle India with fierce tiger mascot and flaming golden wings",
            category = "Gaming & Esports",
            aspectRatio = "1:1",
            imageUrl = "android.resource://com.aistudio.aetherai.ultimate/drawable/battle_india_logo",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        // "Try a style on an image" horizontal portrait cards (ChatGPT Images style)
        ShowcaseImageItem(
            id = "sc_style_ghibli",
            title = "Ghibli",
            prompt = "Transform this photo into a warm, hand-painted Studio Ghibli anime illustration with lush lighting and expressive details.",
            category = "Anime Style",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1578632767115-351597cf2477?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseImageItem(
            id = "sc_style_acid",
            title = "80s Acid Graphics",
            prompt = "Apply a bold 80s retro acid graphics poster aesthetic with halftone textures, neon magenta-cyan contrast, and synthwave typography.",
            category = "Retro Design",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseImageItem(
            id = "sc_style_popart",
            title = "Pop Art",
            prompt = "Reimagine this photo in vibrant Andy Warhol / Roy Lichtenstein Pop Art style with bold outlines and vivid color blocks.",
            category = "Pop Art",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1541701494587-cb58502866ab?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseImageItem(
            id = "sc_style_dramatic",
            title = "Dramatic",
            prompt = "Enhance this portrait with dramatic chiaroscuro studio lighting, deep moody shadows, and crisp 85mm cinema lens depth of field.",
            category = "Portrait",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseImageItem(
            id = "sc_style_pixar",
            title = "3D Pixar",
            prompt = "Convert this subject into a charming 3D Pixar animated movie character with soft subsurface scattering and cinematic rim lighting.",
            category = "3D Render",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseImageItem(
            id = "sc_style_cyberpunk",
            title = "Cyberpunk Neon",
            prompt = "Restyle this photo into a futuristic cyberpunk night scene with glowing holographic neon reflections and rain-slicked atmosphere.",
            category = "Sci-Fi",
            aspectRatio = "3:4",
            imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CAMERA,
            sectionType = "STYLE"
        ),
        // "What's new" / Discover & Library clean photo cards
        ShowcaseImageItem(
            id = "sc_disc_caricature",
            title = "Caricature trend",
            prompt = "Create a playful, hyper-detailed 3D caricature portrait sitting at a creative studio desk surrounded by miniature accessories.",
            category = "What's New",
            aspectRatio = "4:3",
            imageUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "DISCOVER"
        ),
        ShowcaseImageItem(
            id = "sc_disc_scene",
            title = "Set the scene",
            prompt = "Place the subject on a cinematic movie set with golden hour lighting, vintage film cameras, and atmospheric lens flare.",
            category = "What's New",
            aspectRatio = "4:3",
            imageUrl = "https://images.unsplash.com/photo-1492691527719-9d1e07e534b4?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIRECT_GALLERY,
            sectionType = "DISCOVER"
        ),
        ShowcaseImageItem(
            id = "sc_disc_portrait",
            title = "Studio photoshoot",
            prompt = "Transform this photo into a professional high-fashion magazine cover photoshoot with softbox lighting and editorial color grading.",
            category = "What's New",
            aspectRatio = "4:3",
            imageUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "DISCOVER"
        ),
        ShowcaseImageItem(
            id = "sc_disc_cosplay",
            title = "Cosplay",
            prompt = "Transform the person in this photo into an epic fantasy hero wearing ornate silver-and-gold armor in a cinematic castle courtyard.",
            category = "What's New",
            aspectRatio = "4:3",
            imageUrl = "https://images.unsplash.com/photo-1531746020798-e6953c6e8e04?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "DISCOVER"
        )
    )

    private fun loadPersistedShowcaseItems(): List<ShowcaseImageItem> {
        val rawJson = showcasePrefs.getString("showcase_items_json", null)
        if (rawJson.isNullOrBlank()) return defaultShowcaseItems()
        return runCatching {
            val arr = org.json.JSONArray(rawJson)
            val list = mutableListOf<ShowcaseImageItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { "sc_${UUID.randomUUID().toString().take(8)}" }
                val title = o.optString("title")
                val prompt = o.optString("prompt")
                if (title.isBlank() || prompt.isBlank()) continue
                val actionStr = o.optString("tapAction", ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY.name)
                val tapAction = runCatching { ShowcaseTapAction.valueOf(actionStr) }
                    .getOrDefault(ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY)
                list.add(
                    ShowcaseImageItem(
                        id = id,
                        title = title,
                        prompt = prompt,
                        category = o.optString("category", "Style"),
                        aspectRatio = o.optString("aspectRatio", "3:4"),
                        imageUrl = o.optString("imageUrl", ""),
                        tapAction = tapAction,
                        sectionType = o.optString("sectionType", "STYLE"),
                        previewImageBase64 = o.optString("previewImageBase64").ifBlank { null }
                    )
                )
            }
            if (list.isEmpty()) defaultShowcaseItems() else list
        }.getOrDefault(defaultShowcaseItems())
    }

    private fun persistShowcaseItems(items: List<ShowcaseImageItem>) {
        runCatching {
            val arr = org.json.JSONArray()
            items.forEach { item ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", item.id)
                        .put("title", item.title)
                        .put("prompt", item.prompt)
                        .put("category", item.category)
                        .put("aspectRatio", item.aspectRatio)
                        .put("imageUrl", item.imageUrl)
                        .put("tapAction", item.tapAction.name)
                        .put("sectionType", item.sectionType)
                        .put("previewImageBase64", item.previewImageBase64 ?: "")
                )
            }
            showcasePrefs.edit().putString("showcase_items_json", arr.toString()).apply()
        }
    }

    fun openShowcasePromptInChat(item: ShowcaseImageItem, autoSend: Boolean = false) {
        viewModelScope.launch {
            val isDirectPrompt = item.tapAction == ShowcaseTapAction.DIRECT_CHAT_PROMPT
            val rawRef = if (isDirectPrompt) "" else (item.previewImageBase64?.takeIf { it.isNotBlank() } ?: item.imageUrl)
            val refAttachment = if (rawRef.isNotBlank()) {
                attachmentManager.importRemoteOrBase64ImageAsAttachmentItem(rawRef, "${item.title} Reference")
            } else null

            _inputText.value = item.prompt
            _chatGenerationMode.value = ChatGenerationMode.IMAGE
            if (refAttachment != null) {
                _pendingAttachments.value = listOf(refAttachment)
            } else {
                _pendingAttachments.value = emptyList()
            }
            _currentDestination.value = AppDestination.CHAT
            if (autoSend) {
                if (refAttachment != null) {
                    sendMessage(item.prompt, listOf(refAttachment))
                } else {
                    sendMessage(item.prompt)
                }
            }
        }
    }

    fun applyShowcaseStyleWithPhoto(item: ShowcaseImageItem, uri: Uri) {
        viewModelScope.launch {
            val userPhotoAttachment = withContext(Dispatchers.IO) {
                runCatching {
                    attachmentManager.importUriAsAttachmentItem(
                        uri = uri,
                        mimeType = "image/jpeg",
                        name = "${item.title.replace(" ", "_")}_Reference_Photo.jpg"
                    )
                }.getOrNull()
            }
            if (userPhotoAttachment != null) {
                val stylePrompt = "${item.prompt} (Apply '${item.title}' style to the attached reference photo while keeping the subject's identity and key features)."
                _pendingAttachments.value = listOf(userPhotoAttachment)
                _inputText.value = stylePrompt
                _chatGenerationMode.value = ChatGenerationMode.IMAGE
                _currentDestination.value = AppDestination.CHAT
                sendMessage(stylePrompt, listOf(userPhotoAttachment))
            } else {
                postSnackbar("Could not load selected reference photo")
            }
        }
    }

    fun convertGalleryUriToDirectUrlOrBase64(uri: Uri, onResult: (String, String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val attachment = runCatching { attachmentManager.importUriAsAttachmentItem(uri) }.getOrNull()
            val b64 = attachment?.base64Data
            var uploadedSupabaseUrl: String? = null
            if (attachment != null && !b64.isNullOrBlank()) {
                val mime = attachment.mimeType.ifBlank { "image/jpeg" }
                val bytes = runCatching { Base64.decode(b64.substringAfter("base64,"), Base64.DEFAULT) }.getOrNull()
                if (bytes != null && bytes.isNotEmpty()) {
                    val objPath = "admin_showcase/sc_${System.currentTimeMillis()}.jpg"
                    supabaseRestClient.uploadFileToStorage(
                        bucketName = SupabaseDirectRestClient.BUCKET_SHOWCASE_IMAGES,
                        objectPath = objPath,
                        fileBytes = bytes,
                        mimeType = mime
                    ).onSuccess { publicUrl ->
                        uploadedSupabaseUrl = publicUrl
                        supabaseRestClient.insertMediaMetadata(
                            id = "sc_media_${System.currentTimeMillis()}",
                            userId = currentUser.value?.uid ?: "admin",
                            mediaType = "SHOWCASE_IMAGE",
                            storageBucket = SupabaseDirectRestClient.BUCKET_SHOWCASE_IMAGES,
                            storagePath = objPath,
                            publicUrl = publicUrl,
                            prompt = attachment.name,
                            modelId = "admin_upload",
                            aspectRatio = "3:4"
                        )
                    }
                }
            }
            withContext(Dispatchers.Main) {
                if (!uploadedSupabaseUrl.isNullOrBlank()) {
                    onResult(uploadedSupabaseUrl!!, b64)
                } else if (attachment != null && !b64.isNullOrBlank()) {
                    val mime = attachment.mimeType.ifBlank { "image/jpeg" }
                    val directDataUrl = "data:$mime;base64,$b64"
                    onResult(directDataUrl, b64)
                } else {
                    onResult(uri.toString(), null)
                }
            }
        }
    }

    /**
     * One-tap Admin action to replace an existing Showcase card's image directly from the device gallery,
     * uploading the file to Supabase Storage (`showcase-images`) and updating `public.showcase_images` in Supabase Database.
     */
    fun replaceShowcaseCardPhotoFromGallery(itemId: String, uri: Uri) {
        val target = _adminShowcaseImages.value.find { it.id == itemId } ?: return
        postSnackbar("Uploading replacement photo for '${target.title}' to Supabase Storage...")
        convertGalleryUriToDirectUrlOrBase64(uri) { resolvedUrl, previewB64 ->
            val updatedItem = target.copy(
                imageUrl = resolvedUrl,
                previewImageBase64 = previewB64 ?: target.previewImageBase64
            )
            val nextList = _adminShowcaseImages.value.map { if (it.id == itemId) updatedItem else it }
            _adminShowcaseImages.value = nextList
            persistShowcaseItems(nextList)
            viewModelScope.launch(Dispatchers.IO) {
                supabaseRestClient.upsertShowcaseImageToDatabase(updatedItem)
            }
            postSnackbar("Updated '${target.title}' in Supabase Storage & customer app!")
        }
    }

    fun uploadAndSaveAdminShowcaseFromUri(
        uri: Uri,
        existingId: String?,
        title: String,
        prompt: String,
        category: String,
        aspectRatio: String,
        tapAction: ShowcaseTapAction,
        sectionType: String,
        onUploadedUrl: (String) -> Unit = {}
    ) {
        postSnackbar("Uploading '${title}' to Supabase Storage (showcase-images)...")
        convertGalleryUriToDirectUrlOrBase64(uri) { resolvedUrl, previewB64 ->
            onUploadedUrl(resolvedUrl)
            addOrUpdateAdminShowcaseItem(
                existingId = existingId,
                title = title,
                prompt = prompt,
                imageUrl = resolvedUrl,
                category = category,
                aspectRatio = aspectRatio,
                tapAction = tapAction,
                sectionType = sectionType,
                previewImageBase64 = previewB64
            )
        }
    }

    fun addAdminShowcaseItem(item: ShowcaseImageItem) {
        val next = listOf(item) + _adminShowcaseImages.value.filterNot { it.id == item.id }
        _adminShowcaseImages.value = next
        persistShowcaseItems(next)
        viewModelScope.launch(Dispatchers.IO) {
            supabaseRestClient.upsertShowcaseImageToDatabase(item)
        }
        postSnackbar("Showcase photo saved to Supabase: ${item.title}")
    }

    fun addAdminShowcaseItem(
        title: String,
        prompt: String,
        category: String,
        aspectRatio: String,
        imageUrl: String = "",
        tapAction: ShowcaseTapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
        sectionType: String = "STYLE",
        previewImageBase64: String? = null
    ) {
        addAdminShowcaseItem(
            ShowcaseImageItem(
                id = "sc_${UUID.randomUUID().toString().take(8)}",
                title = title.trim(),
                prompt = prompt.trim(),
                category = category.trim().ifBlank { "Style" },
                aspectRatio = aspectRatio.trim().ifBlank { "3:4" },
                imageUrl = imageUrl.trim(),
                tapAction = tapAction,
                sectionType = sectionType,
                previewImageBase64 = previewImageBase64
            )
        )
    }

    fun addOrUpdateAdminShowcaseItem(
        existingId: String?,
        title: String,
        prompt: String,
        imageUrl: String,
        category: String,
        aspectRatio: String,
        tapAction: ShowcaseTapAction,
        sectionType: String,
        previewImageBase64: String? = null
    ) {
        val cleanId = existingId ?: "sc_${UUID.randomUUID().toString().take(8)}"
        val existingItem = existingId?.let { id -> _adminShowcaseImages.value.find { it.id == id } }
        val resolvedUrl = imageUrl.trim().ifBlank {
            existingItem?.imageUrl?.takeIf { it.isNotBlank() }
                ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=600&auto=format&fit=crop&q=80"
        }
        val item = ShowcaseImageItem(
            id = cleanId,
            title = title.trim(),
            prompt = prompt.trim(),
            category = category.trim().ifBlank { "AI Style" },
            aspectRatio = aspectRatio.trim().ifBlank { "3:4" },
            imageUrl = resolvedUrl,
            tapAction = tapAction,
            sectionType = sectionType,
            previewImageBase64 = previewImageBase64 ?: existingItem?.previewImageBase64
        )
        val current = _adminShowcaseImages.value
        val updated = if (existingId != null && current.any { it.id == existingId }) {
            current.map { if (it.id == existingId) item else it }
        } else {
            listOf(item) + current
        }
        _adminShowcaseImages.value = updated
        persistShowcaseItems(updated)
        viewModelScope.launch(Dispatchers.IO) {
            supabaseRestClient.upsertShowcaseImageToDatabase(item)
        }
        postSnackbar(if (existingId != null) "Showcase photo updated in Supabase: ${item.title}" else "Showcase photo published to Supabase: ${item.title}")
    }

    fun resetAdminShowcaseToDefaults() {
        val defaults = defaultShowcaseItems()
        _adminShowcaseImages.value = defaults
        persistShowcaseItems(defaults)
        viewModelScope.launch(Dispatchers.IO) {
            defaults.forEach { supabaseRestClient.upsertShowcaseImageToDatabase(it) }
        }
        postSnackbar("Showcase photos reset to default collection")
    }

    fun deleteAdminShowcaseItem(id: String) {
        val next = _adminShowcaseImages.value.filterNot { it.id == id }
        _adminShowcaseImages.value = next
        persistShowcaseItems(next)
        viewModelScope.launch(Dispatchers.IO) {
            supabaseRestClient.deleteShowcaseImageFromDatabase(id)
        }
        postSnackbar("Showcase photo removed from Supabase")
    }

    // -------------------------------------------------------------------------
    // VIDEO SHOWCASE ITEMS & REDIRECT-TO-CHAT VIDEO GENERATION
    // -------------------------------------------------------------------------

    private fun defaultVideoShowcaseItems(): List<ShowcaseVideoItem> = listOf(
        // "Try a video style" horizontal portrait cards (matching Screenshot 3)
        ShowcaseVideoItem(
            id = "vsc_style_cinematic_drone",
            title = "Cinematic Drone",
            prompt = "Generate a breathtaking 4K cinematic aerial drone video flying through a sunlit mountain valley with golden hour mist and crystal water reflections.",
            category = "Cinematic",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        ShowcaseVideoItem(
            id = "vsc_style_cyberpunk",
            title = "Cyberpunk Motion",
            prompt = "Create a high-definition futuristic cyberpunk city video in neon rain with glowing holographic signs, flying vehicles, and smooth tracking camera motion.",
            category = "Sci-Fi",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        ShowcaseVideoItem(
            id = "vsc_style_anime_sakura",
            title = "Anime Action",
            prompt = "Generate a smooth Studio Ghibli & Makoto Shinkai inspired anime video with cherry blossom petals swirling in golden twilight wind and dynamic camera pan.",
            category = "Anime",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1578632767115-351597cf2477?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        ShowcaseVideoItem(
            id = "vsc_style_3d_pixar",
            title = "3D Pixar Animation",
            prompt = "Animate this scene in charming 3D Pixar movie animation style with expressive character motion, soft studio rim lighting, and cinematic depth of field.",
            category = "3D Animation",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "STYLE"
        ),
        ShowcaseVideoItem(
            id = "vsc_style_slowmo_wildlife",
            title = "Wildlife Slow-Mo",
            prompt = "Create an ultra-crisp slow-motion nature wildlife documentary video of a majestic tiger walking through morning jungle mist with dramatic sunbeams.",
            category = "Wildlife",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1561731216-c3a4d99437d5?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        ShowcaseVideoItem(
            id = "vsc_style_cosmic",
            title = "Cosmic Odyssey",
            prompt = "Generate an epic deep-space video cruising above Saturn's glowing rings with interstellar nebula clouds and cinematic starlight.",
            category = "Space",
            aspectRatio = "16:9",
            durationSeconds = 8,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=600&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "STYLE"
        ),
        // "What's new" / Discover 2-column grid cards
        ShowcaseVideoItem(
            id = "vsc_disc_portrait_live",
            title = "Animate Portrait",
            prompt = "Animate this portrait photo into a lifelike cinematic video with natural head movement, gentle breeze in the hair, and warm bokeh studio lighting.",
            category = "Image to Video",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "DISCOVER"
        ),
        ShowcaseVideoItem(
            id = "vsc_disc_movie_scene",
            title = "Set the Scene",
            prompt = "Create a Hollywood movie trailer scene with dramatic anamorphic lens flare, sweeping crane camera movement, and volumetric atmosphere.",
            category = "Cinematic",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1492691527719-9d1e07e534b4?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "DISCOVER"
        ),
        ShowcaseVideoItem(
            id = "vsc_disc_product_ad",
            title = "Product Commercial",
            prompt = "Generate a sleek luxury commercial video with 360-degree slow-motion studio camera orbit, water droplets, and dramatic rim lighting.",
            category = "Commercial",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
            sectionType = "DISCOVER"
        ),
        ShowcaseVideoItem(
            id = "vsc_disc_fantasy_world",
            title = "Fantasy Realm",
            prompt = "Create an enchanted fantasy kingdom video with floating waterfalls, glowing crystal towers, and a soaring dragon across sunset clouds.",
            category = "Fantasy",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=700&q=80",
            tapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
            sectionType = "DISCOVER"
        )
    )

    private fun loadPersistedVideoShowcaseItems(): List<ShowcaseVideoItem> {
        val rawJson = videoShowcasePrefs.getString("video_showcase_items_json", null)
        if (rawJson.isNullOrBlank()) return defaultVideoShowcaseItems()
        return runCatching {
            val arr = org.json.JSONArray(rawJson)
            val list = mutableListOf<ShowcaseVideoItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { "vsc_${UUID.randomUUID().toString().take(8)}" }
                val title = o.optString("title")
                val prompt = o.optString("prompt")
                if (title.isBlank() || prompt.isBlank()) continue
                val actionStr = o.optString("tapAction", ShowcaseTapAction.DIRECT_CHAT_PROMPT.name)
                val tapAction = runCatching { ShowcaseTapAction.valueOf(actionStr) }
                    .getOrDefault(ShowcaseTapAction.DIRECT_CHAT_PROMPT)
                list.add(
                    ShowcaseVideoItem(
                        id = id,
                        title = title,
                        prompt = prompt,
                        category = o.optString("category", "Video Style"),
                        aspectRatio = o.optString("aspectRatio", "16:9"),
                        durationSeconds = o.optInt("durationSeconds", 5),
                        resolution = o.optString("resolution", "720p"),
                        imageUrl = o.optString("imageUrl", ""),
                        tapAction = tapAction,
                        sectionType = o.optString("sectionType", "STYLE"),
                        previewImageBase64 = o.optString("previewImageBase64").ifBlank { null }
                    )
                )
            }
            if (list.isEmpty()) defaultVideoShowcaseItems() else list
        }.getOrDefault(defaultVideoShowcaseItems())
    }

    private fun persistVideoShowcaseItems(items: List<ShowcaseVideoItem>) {
        runCatching {
            val arr = org.json.JSONArray()
            items.forEach { item ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", item.id)
                        .put("title", item.title)
                        .put("prompt", item.prompt)
                        .put("category", item.category)
                        .put("aspectRatio", item.aspectRatio)
                        .put("durationSeconds", item.durationSeconds)
                        .put("resolution", item.resolution)
                        .put("imageUrl", item.imageUrl)
                        .put("tapAction", item.tapAction.name)
                        .put("sectionType", item.sectionType)
                        .put("previewImageBase64", item.previewImageBase64 ?: "")
                )
            }
            videoShowcasePrefs.edit().putString("video_showcase_items_json", arr.toString()).apply()
        }
    }

    /**
     * Redirects directly to the Chat Screen and triggers AI Video Generation with the selected
     * video showcase reference image and prompt (matching the exact Photo Studio flow).
     */
    fun openVideoShowcasePromptInChat(item: ShowcaseVideoItem, autoSend: Boolean = true) {
        viewModelScope.launch {
            val isDirectPrompt = item.tapAction == ShowcaseTapAction.DIRECT_CHAT_PROMPT
            val rawRef = if (isDirectPrompt) "" else (item.previewImageBase64?.takeIf { it.isNotBlank() } ?: item.imageUrl)
            val refAttachment = if (rawRef.isNotBlank()) {
                attachmentManager.importRemoteOrBase64ImageAsAttachmentItem(rawRef, "${item.title} Reference")
            } else null

            _inputText.value = item.prompt
            _chatGenerationMode.value = ChatGenerationMode.VIDEO
            if (refAttachment != null) {
                _pendingAttachments.value = listOf(refAttachment)
            } else {
                _pendingAttachments.value = emptyList()
            }
            _currentDestination.value = AppDestination.CHAT
            if (autoSend) {
                if (refAttachment != null) {
                    sendMessage(item.prompt, listOf(refAttachment))
                } else {
                    sendMessage(item.prompt)
                }
            }
        }
    }

    /**
     * Applies a Video Showcase style to a user-picked Camera or Gallery photo, redirects to Chat,
     * and starts Image-to-Video generation immediately.
     */
    fun applyVideoShowcaseStyleWithPhoto(item: ShowcaseVideoItem?, uri: Uri, customPrompt: String? = null) {
        viewModelScope.launch {
            val label = item?.title ?: "Custom Video"
            val userPhotoAttachment = withContext(Dispatchers.IO) {
                runCatching {
                    attachmentManager.importUriAsAttachmentItem(
                        uri = uri,
                        mimeType = "image/jpeg",
                        name = "${label.replace(" ", "_")}_Video_Reference.jpg"
                    )
                }.getOrNull()
            }
            if (userPhotoAttachment != null) {
                val videoPrompt = when {
                    !customPrompt.isNullOrBlank() -> customPrompt
                    item != null -> "${item.prompt} (Animate the attached reference photo in '${item.title}' style with smooth cinematic motion)."
                    else -> "Animate this attached reference photo into a smooth cinematic HD video."
                }
                _pendingAttachments.value = listOf(userPhotoAttachment)
                _inputText.value = videoPrompt
                _chatGenerationMode.value = ChatGenerationMode.VIDEO
                _currentDestination.value = AppDestination.CHAT
                sendMessage(videoPrompt, listOf(userPhotoAttachment))
            } else {
                postSnackbar("Could not load selected reference photo")
            }
        }
    }

    /**
     * Redirects from Video Studio composer directly to Chat Screen and starts Video generation.
     */
    fun startVideoGenerationInChat(
        userPrompt: String,
        referenceImageUriString: String? = null
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank() && referenceImageUriString.isNullOrBlank()) return
        viewModelScope.launch {
            val refAtt = if (!referenceImageUriString.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        attachmentManager.importUriAsAttachmentItem(
                            uri = Uri.parse(referenceImageUriString),
                            mimeType = "image/jpeg",
                            name = "Video_Reference_Frame.jpg"
                        )
                    }.getOrNull()
                }
            } else null

            val finalPrompt = cleanPrompt.ifBlank {
                "Animate this reference image into a smooth cinematic AI video."
            }
            _chatGenerationMode.value = ChatGenerationMode.VIDEO
            _currentDestination.value = AppDestination.CHAT
            if (refAtt != null) {
                sendMessage(finalPrompt, listOf(refAtt))
            } else {
                sendMessage(finalPrompt)
            }
        }
    }

    fun addOrUpdateAdminVideoShowcaseItem(
        existingId: String?,
        title: String,
        prompt: String,
        imageUrl: String,
        category: String,
        aspectRatio: String,
        durationSeconds: Int = 5,
        tapAction: ShowcaseTapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
        sectionType: String = "STYLE",
        previewImageBase64: String? = null
    ) {
        val cleanId = existingId ?: "vsc_${UUID.randomUUID().toString().take(8)}"
        val existingItem = existingId?.let { id -> _adminShowcaseVideos.value.find { it.id == id } }
        val resolvedUrl = imageUrl.trim().ifBlank {
            existingItem?.imageUrl?.takeIf { it.isNotBlank() }
                ?: "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=600&q=80"
        }
        val item = ShowcaseVideoItem(
            id = cleanId,
            title = title.trim(),
            prompt = prompt.trim(),
            category = category.trim().ifBlank { "Video Style" },
            aspectRatio = aspectRatio.trim().ifBlank { "16:9" },
            durationSeconds = durationSeconds,
            imageUrl = resolvedUrl,
            tapAction = tapAction,
            sectionType = sectionType,
            previewImageBase64 = previewImageBase64 ?: existingItem?.previewImageBase64
        )
        val current = _adminShowcaseVideos.value
        val updated = if (existingId != null && current.any { it.id == existingId }) {
            current.map { if (it.id == existingId) item else it }
        } else {
            listOf(item) + current
        }
        _adminShowcaseVideos.value = updated
        persistVideoShowcaseItems(updated)
        postSnackbar(if (existingId != null) "Updated video template: ${item.title}" else "Added video template: ${item.title}")
    }

    fun deleteAdminVideoShowcaseItem(id: String) {
        val next = _adminShowcaseVideos.value.filterNot { it.id == id }
        _adminShowcaseVideos.value = next
        persistVideoShowcaseItems(next)
        postSnackbar("Video template removed")
    }

    fun resetAdminVideoShowcaseToDefaults() {
        val defaults = defaultVideoShowcaseItems()
        _adminShowcaseVideos.value = defaults
        persistVideoShowcaseItems(defaults)
        postSnackbar("Video templates reset to defaults")
    }

    // Search methods
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResultsConversations.value = emptyList()
            _searchResultsMessages.value = emptyList()
            return
        }

        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: "usr_default"
            val convs = dao.searchConversations(uid, query).map { it.toDomain() }
            val msgs = dao.searchMessages(uid, query).map { it.toDomain() }
            _searchResultsConversations.value = convs
            _searchResultsMessages.value = msgs
        }
    }

    fun commitRecentSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: "usr_default"
            dao.insertRecentSearch(
                RecentSearchEntity(
                    query = query.trim(),
                    userId = uid
                )
            )
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: "usr_default"
            dao.clearRecentSearches(uid)
            postSnackbar("Search history cleared")
        }
    }

    // Plugin Management
    fun togglePlugin(pluginId: String, isEnabled: Boolean) {
        pluginManager.togglePlugin(pluginId, isEnabled)
    }

    fun togglePlugin(plugin: PluginDefinition) {
        togglePlugin(plugin.id, !plugin.isEnabled)
    }

    fun togglePluginEnabled(pluginId: String, isEnabled: Boolean) {
        togglePlugin(pluginId, isEnabled)
    }

    fun installPlugin(plugin: PluginDefinition) {
        installPlugin(plugin.id)
    }

    fun installPlugin(pluginId: String) {
        viewModelScope.launch {
            pluginManager.installPlugin(pluginId)
            postSnackbar("Plugin installed")
        }
    }

    fun uninstallPlugin(plugin: PluginDefinition) {
        uninstallPlugin(plugin.id)
    }

    fun uninstallPlugin(pluginId: String) {
        pluginManager.uninstallPlugin(pluginId)
        postSnackbar("Plugin uninstalled")
    }

    fun deletePlugin(pluginId: String) {
        pluginManager.deletePlugin(pluginId)
        postSnackbar("Plugin deleted")
    }

    fun addCustomPlugin(plugin: PluginDefinition) {
        pluginManager.registerPlugin(plugin)
        postSnackbar("Plugin '${plugin.name}' installed & active")
    }

    fun updatePluginInstruction(pluginId: String, newInstruction: String) {
        pluginManager.updatePluginInstruction(pluginId, newInstruction)
        postSnackbar("Plugin AI coding instructions saved & active")
    }

    // Provider, Model, Routing & External Search Admin methods
    fun toggleProviderEnabled(providerId: String, isEnabled: Boolean) {
        providerManager.toggleProvider(providerId, isEnabled)
        viewModelScope.launch {
            providers.value.find { it.id == providerId }?.let { prov ->
                supabaseRepo.upsertAiProviderToSupabase(prov)
            }
        }
        postSnackbar(if (isEnabled) "Provider enabled" else "Provider disabled")
    }

    fun deleteAdminProvider(providerId: String) {
        providerManager.deleteProvider(providerId)
        postSnackbar("Provider and associated models removed")
    }

    fun updateAdminProviderPriority(providerId: String, priority: Int) {
        providerManager.updateProviderPriority(providerId, priority)
        viewModelScope.launch {
            providers.value.find { it.id == providerId }?.let { prov ->
                supabaseRepo.upsertAiProviderToSupabase(prov)
            }
        }
        postSnackbar("Provider priority updated to $priority")
    }

    fun saveOrUpdateAdminProvider(
        existingProviderId: String? = null,
        name: String,
        providerType: ProviderType,
        baseUrl: String,
        apiKey: String = "",
        requestFormat: String = providerType.defaultRequestFormat,
        customHeadersJson: String = "{}",
        isEnabled: Boolean = true,
        priority: Int = 1,
        timeoutSeconds: Int = 60,
        retryCount: Int = 2,
        costInfo: String = "Standard API Tier",
        isDefault: Boolean = false
    ) {
        val prov = providerManager.saveOrUpdateProviderConfig(
            existingProviderId = existingProviderId,
            name = name,
            providerType = providerType,
            baseUrl = baseUrl,
            apiKey = apiKey,
            requestFormat = requestFormat,
            customHeadersJson = customHeadersJson,
            isEnabled = isEnabled,
            priority = priority,
            timeoutSeconds = timeoutSeconds,
            retryCount = retryCount,
            costInfo = costInfo,
            isDefault = isDefault
        )
        viewModelScope.launch {
            supabaseRepo.upsertAiProviderToSupabase(prov, apiKey.takeIf { it.isNotBlank() })
        }
        postSnackbar("Saved provider '${prov.name}'")
    }

    fun updateProviderApiKey(providerId: String, apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isNotBlank()) {
            providerManager.updateProviderApiKey(providerId, trimmed)
            viewModelScope.launch {
                providers.value.find { it.id == providerId }?.let { prov ->
                    supabaseRepo.upsertAiProviderToSupabase(prov, trimmed)
                }
            }
            postSnackbar("API Key for provider '$providerId' saved securely")
        }
    }

    fun discoverProviderModels(providerId: String, overrideApiKey: String? = null) {
        viewModelScope.launch {
            _discoveringProviderId.value = providerId
            val res = providerManager.discoverAndSyncModelsForProvider(providerId, overrideApiKey)
            _discoveringProviderId.value = null
            res.fold(
                onSuccess = { synced ->
                    synced.forEach { mod ->
                        supabaseRepo.upsertAiModelToSupabase(mod)
                    }
                    postSnackbar("Synced ${synced.size} models from provider catalog")
                },
                onFailure = { err ->
                    postSnackbar("Catalog sync failed: ${err.message ?: "Unable to fetch /models"}")
                }
            )
        }
    }

    fun toggleModelEnabled(modelId: String, isEnabled: Boolean) {
        providerManager.toggleModelAvailability(modelId, isEnabled)
        viewModelScope.launch {
            models.value.find { it.id == modelId }?.let { mod ->
                supabaseRepo.upsertAiModelToSupabase(mod)
            }
        }
        postSnackbar(if (isEnabled) "Model enabled" else "Model disabled")
    }

    fun duplicateAdminModel(modelId: String) {
        val copy = providerManager.duplicateModel(modelId) ?: return
        viewModelScope.launch {
            supabaseRepo.upsertAiModelToSupabase(copy)
        }
        postSnackbar("Duplicated '${copy.displayName}'")
    }

    fun updateAdminModelPriority(modelId: String, priority: Int, fallbackPriority: Int? = null) {
        providerManager.updateModelPriority(modelId, priority, fallbackPriority)
        viewModelScope.launch {
            models.value.find { it.id == modelId }?.let { mod ->
                supabaseRepo.upsertAiModelToSupabase(mod)
            }
        }
        postSnackbar("Updated model priority to $priority")
    }

    fun clearRouterAttemptLogs() {
        providerManager.router.clearAttemptLogs()
        postSnackbar("Router diagnostic logs cleared")
    }

    fun deleteAdminModel(modelId: String) {
        providerManager.deleteModel(modelId)
        viewModelScope.launch {
            supabaseRepo.deleteAiModelFromSupabase(modelId)
        }
        postSnackbar("Model deleted")
    }

    fun saveOrUpdateAdminModel(
        existingModelId: String? = null,
        existingProviderId: String? = null,
        providerName: String,
        providerType: ProviderType,
        baseUrl: String,
        apiKey: String,
        modelDisplayName: String,
        modelIdentifier: String,
        capability: ModelCapability,
        capabilities: List<ModelCapability> = listOf(capability),
        tier: ModelTier = ModelTier.BALANCED,
        apiEndpoint: String = "/chat/completions",
        apiType: String = providerType.name,
        requestFormat: String = providerType.defaultRequestFormat,
        inputModalities: List<String> = listOf("text", "image"),
        outputModalities: List<String> = listOf("text"),
        customHeadersJson: String = "{}",
        priority: Int = 1,
        fallbackPriority: Int = 10,
        timeoutSeconds: Int = 60,
        retryCount: Int = 2,
        creditsPerRequest: Int = 1,
        costPer1kTokens: Double = 0.0,
        costInfo: String = "$${costPer1kTokens} / 1K tokens",
        isEnabled: Boolean = true,
        contextWindowTokens: Int = 128_000,
        maxOutputTokens: Int = 8192,
        supportsStreaming: Boolean = capability != ModelCapability.IMAGE_GENERATION && capability != ModelCapability.SPEECH_TO_TEXT && capability != ModelCapability.TEXT_TO_SPEECH,
        supportsReasoning: Boolean = capability == ModelCapability.ANALYSIS_REASONING,
        supportsVision: Boolean = capability == ModelCapability.VISION || "image" in inputModalities,
        supportsImageGeneration: Boolean = capability == ModelCapability.IMAGE_GENERATION || "image" in outputModalities,
        supportsImageEditing: Boolean = capability == ModelCapability.IMAGE_EDITING,
        supportsAudioInput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.SPEECH_TO_TEXT,
        supportsAudioOutput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.TEXT_TO_SPEECH,
        supportsSpeechToText: Boolean = capability == ModelCapability.SPEECH_TO_TEXT,
        supportsTextToSpeech: Boolean = capability == ModelCapability.TEXT_TO_SPEECH,
        supportsFunctionCalling: Boolean = true,
        supportsStructuredOutput: Boolean = true,
        supportsWebSearch: Boolean = capability == ModelCapability.WEB_SEARCH,
        description: String = ""
    ) {
        val (prov, mod) = providerManager.saveOrUpdateCustomModel(
            existingModelId = existingModelId,
            existingProviderId = existingProviderId,
            providerName = providerName,
            providerType = providerType,
            baseUrl = baseUrl,
            apiKey = apiKey,
            modelDisplayName = modelDisplayName,
            modelIdentifier = modelIdentifier,
            capability = capability,
            capabilities = capabilities,
            tier = tier,
            apiEndpoint = apiEndpoint,
            apiType = apiType,
            requestFormat = requestFormat,
            inputModalities = inputModalities,
            outputModalities = outputModalities,
            customHeadersJson = customHeadersJson,
            priority = priority,
            fallbackPriority = fallbackPriority,
            timeoutSeconds = timeoutSeconds,
            retryCount = retryCount,
            creditsPerRequest = creditsPerRequest,
            costPer1kTokens = costPer1kTokens,
            costInfo = costInfo,
            isEnabled = isEnabled,
            contextWindowTokens = contextWindowTokens,
            maxOutputTokens = maxOutputTokens,
            supportsStreaming = supportsStreaming,
            supportsReasoning = supportsReasoning,
            supportsVision = supportsVision,
            supportsImageGeneration = supportsImageGeneration,
            supportsImageEditing = supportsImageEditing,
            supportsAudioInput = supportsAudioInput,
            supportsAudioOutput = supportsAudioOutput,
            supportsSpeechToText = supportsSpeechToText,
            supportsTextToSpeech = supportsTextToSpeech,
            supportsFunctionCalling = supportsFunctionCalling,
            supportsStructuredOutput = supportsStructuredOutput,
            supportsWebSearch = supportsWebSearch,
            description = description
        )
        viewModelScope.launch {
            supabaseRepo.upsertAiProviderToSupabase(prov, apiKey.takeIf { it.isNotBlank() })
            supabaseRepo.upsertAiModelToSupabase(mod)
        }
        postSnackbar("Saved model '${mod.displayName}' (${mod.capability.label})")
    }

    fun addCustomProviderAndModel(
        providerName: String,
        baseUrl: String,
        providerType: ProviderType,
        modelDisplayName: String,
        modelIdentifier: String,
        tier: ModelTier = ModelTier.BALANCED
    ) {
        saveOrUpdateAdminModel(
            providerName = providerName,
            providerType = providerType,
            baseUrl = baseUrl,
            apiKey = "",
            modelDisplayName = modelDisplayName,
            modelIdentifier = modelIdentifier,
            capability = ModelCapability.TEXT_GENERATION,
            tier = tier
        )
    }

    fun updateCapabilityRouting(capability: ModelCapability, modelId: String) {
        val updated = providerManager.setCapabilityRouting(capability, modelId) ?: return
        viewModelScope.launch {
            supabaseRepo.upsertAiRoutingToSupabase(updated)
        }
        val modName = models.value.find { it.id == modelId }?.displayName ?: modelId
        postSnackbar("Routed ${capability.label} → $modName")
    }

    fun testAiModelConnection(modelId: String, overrideApiKey: String? = null) {
        viewModelScope.launch {
            _testingTargetId.value = modelId
            val result = providerManager.testModelApiLive(modelId, overrideApiKey)
            _apiTestResults.value = _apiTestResults.value + (modelId to result)
            _testingTargetId.value = null
            models.value.find { it.id == modelId }?.let { mod ->
                supabaseRepo.upsertAiModelToSupabase(mod)
            }
            postSnackbar(result.message)
        }
    }

    fun testAllAiModelsLive(providerIdFilter: String? = null) {
        if (_isBatchTestingModels.value) return
        viewModelScope.launch {
            _isBatchTestingModels.value = true
            _batchTestProgressText.value = "Starting live verification of models..."
            val results = providerManager.testAllModelsLive(
                onlyProviderId = providerIdFilter,
                onProgress = { current, total, latestResult ->
                    _batchTestProgressText.value = "Testing ($current/$total): ${latestResult.statusTitle}"
                }
            )
            _apiTestResults.value = _apiTestResults.value + results
            _isBatchTestingModels.value = false
            _batchTestProgressText.value = ""
            val currentModels = models.value
            val healthy = currentModels.count { it.healthStatus.equals("HEALTHY", ignoreCase = true) }
            val balance = currentModels.count { it.healthStatus.equals("BALANCE_ERROR", ignoreCase = true) }
            val auth = currentModels.count { it.healthStatus.equals("AUTH_ERROR", ignoreCase = true) }
            val notFound = currentModels.count {
                it.healthStatus.equals("NOT_FOUND", ignoreCase = true) ||
                    it.healthStatus.equals("UNSUPPORTED", ignoreCase = true)
            }
            postSnackbar("Live Test Complete: $healthy Healthy, $balance Balance Error, $auth Auth Error, $notFound 404/Unsupported")
        }
    }

    fun saveSearchIntegrationConfig(
        id: String,
        providerName: String,
        baseUrl: String,
        newApiKey: String?,
        engineIdOrCx: String,
        customHeadersJson: String,
        isEnabled: Boolean
    ) {
        val updated = externalIntegrationManager.updateIntegrationConfig(
            id = id,
            providerName = providerName,
            baseUrl = baseUrl,
            newApiKey = newApiKey,
            engineIdOrCx = engineIdOrCx,
            customHeadersJson = customHeadersJson,
            isEnabled = isEnabled
        )
        viewModelScope.launch {
            supabaseRepo.upsertSearchIntegrationToSupabase(updated, newApiKey?.takeIf { it.isNotBlank() })
        }
        postSnackbar("${updated.displayName} saved")
    }

    fun testSearchIntegrationConnection(integrationId: String, overrideApiKey: String? = null) {
        viewModelScope.launch {
            val config = externalIntegrations.value.find { it.id == integrationId } ?: return@launch
            _testingTargetId.value = integrationId
            if (!overrideApiKey.isNullOrBlank()) {
                securityManager.saveProviderApiKey("integration_$integrationId", overrideApiKey.trim())
            }
            val keyToUse = overrideApiKey?.takeIf { it.isNotBlank() }
                ?: externalIntegrationManager.getApiKeyForIntegration(integrationId)

            val result = when (integrationId) {
                "web_search" -> externalIntegrationManager.searchProvider.testConnection(config, keyToUse)
                "product_search" -> externalIntegrationManager.productProvider.testConnection(config, keyToUse)
                "youtube_search" -> externalIntegrationManager.youTubeProvider.testConnection(config, keyToUse)
                else -> ApiTestResult(integrationId, false, "Failed", "Unknown integration ID")
            }
            externalIntegrationManager.recordTestStatus(integrationId, result.statusTitle)
            _apiTestResults.value = _apiTestResults.value + (integrationId to result)
            _testingTargetId.value = null
            externalIntegrations.value.find { it.id == integrationId }?.let { updated ->
                supabaseRepo.upsertSearchIntegrationToSupabase(updated)
            }
            postSnackbar(result.message)
        }
    }

    // Maintenance & Feature Flags
    fun toggleMaintenanceMode(enabled: Boolean = !_maintenanceMode.value) {
        _maintenanceMode.value = enabled
        postSnackbar(if (enabled) "Maintenance mode enabled" else "Maintenance mode disabled")
    }

    fun toggleFeatureFlag(flag: FeatureFlag) {
        _featureFlags.value = _featureFlags.value.map {
            if (it.id == flag.id) it.copy(isEnabled = !it.isEnabled) else it
        }
    }

    fun toggleFeatureFlag(flagKey: String, isEnabled: Boolean) {
        _featureFlags.value = _featureFlags.value.map {
            if (it.key == flagKey || it.id == flagKey) it.copy(isEnabled = isEnabled) else it
        }
    }

    // Usage & Credits (ZERO CLIENT-SIDE AUTHORITY: Server-authoritative via Supabase PostgreSQL RPC)
    fun resetCredits(userId: String = currentUser.value?.uid ?: "usr_default") {
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: userId
            postSnackbar("Contacting server to synchronize authoritative credits...")
            val entitlements = supabaseRepo.rpcGetAuthoritativeEntitlements(uid)
            if (entitlements != null) {
                _creditBalance.value = _creditBalance.value.copy(
                    remainingCredits = entitlements.remainingCredits,
                    dailyLimit = entitlements.dailyCreditsLimit,
                    monthlyLimit = entitlements.monthlyCreditsLimit,
                    usedCreditsToday = entitlements.dailyChatUsed,
                    requestsToday = entitlements.dailyChatUsed,
                    tokensToday = entitlements.tokensUsedMonth,
                    imagesGeneratedCount = entitlements.imageGenerationUsed
                )
                // Update authoritative plan if changed on server
                val currentPlan = currentUser.value?.plan
                val serverPlan = runCatching { SubscriptionPlan.valueOf(entitlements.planId.uppercase()) }.getOrNull()
                if (serverPlan != null && serverPlan != currentPlan) {
                    authRepo.updateSubscriptionPlan(serverPlan)
                }
                postSnackbar("Authoritative server balance: ${entitlements.remainingCredits} / ${entitlements.dailyCreditsLimit} credits (${entitlements.planName})")
            } else {
                refreshSubscriptionStatusFromBackend(silent = false)
            }
        }
    }

    fun refreshSubscriptionStatusFromBackend(silent: Boolean = false) {
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: return@launch
            val entitlements = supabaseRepo.rpcGetAuthoritativeEntitlements(uid)
            if (entitlements != null) {
                _creditBalance.value = _creditBalance.value.copy(
                    remainingCredits = entitlements.remainingCredits,
                    dailyLimit = entitlements.dailyCreditsLimit,
                    monthlyLimit = entitlements.monthlyCreditsLimit,
                    usedCreditsToday = entitlements.dailyChatUsed,
                    requestsToday = entitlements.dailyChatUsed,
                    tokensToday = entitlements.tokensUsedMonth,
                    imagesGeneratedCount = entitlements.imageGenerationUsed
                )
                val serverPlan = runCatching { SubscriptionPlan.valueOf(entitlements.planId.uppercase()) }.getOrNull()
                if (serverPlan != null && serverPlan != currentUser.value?.plan) {
                    authRepo.updateSubscriptionPlan(serverPlan)
                }
                if (!silent) postSnackbar("Subscription authoritative status: ${entitlements.planName} (${if (entitlements.isExpired) "Expired" else entitlements.subscriptionStatus})")
            } else {
                val res = supabaseRepo.fetchAuthoritativeSubscriptionStatus(uid, null)
                if (res != null) {
                    _creditBalance.value = _creditBalance.value.copy(
                        remainingCredits = res.remainingCredits,
                        dailyLimit = res.dailyCredits,
                        monthlyLimit = res.monthlyCredits
                    )
                    if (!silent) postSnackbar("Subscription refreshed: ${res.plan.displayName}")
                } else if (!silent) {
                    postSnackbar("Subscription status checked")
                }
            }
        }
    }

    fun triggerManualSubscriptionStatusCheck() {
        val activeOrderId = _paymentVerificationState.value.activeOrderId
        if (!activeOrderId.isNullOrBlank()) {
            verifyPaymentServerSide(activeOrderId)
        } else {
            refreshSubscriptionStatusFromBackend(silent = false)
        }
    }

    fun verifyPaymentServerSide(orderId: String, txnId: String = "", utr: String = "", signature: String = "") {
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: return@launch
            _paymentVerificationState.value = _paymentVerificationState.value.copy(
                isVerifying = true,
                statusMessage = "Verifying order $orderId with server..."
            )
            val success = supabaseRepo.rpcServerVerifyPaymentAndActivateSubscription(
                userId = uid,
                orderId = orderId,
                txnId = txnId,
                utr = utr,
                signature = signature
            )
            if (success) {
                _paymentVerificationState.value = _paymentVerificationState.value.copy(
                    isVerifying = false,
                    orderStatus = "paid",
                    statusMessage = "Payment verified! Subscription activated by server."
                )
                refreshSubscriptionStatusFromBackend(silent = true)
                postSnackbar("Payment verified by backend! Subscription activated.")
            } else {
                _paymentVerificationState.value = _paymentVerificationState.value.copy(
                    isVerifying = false,
                    orderStatus = "pending",
                    statusMessage = "Awaiting payment confirmation from gateway..."
                )
                postSnackbar("Payment verification pending or awaiting gateway callback.")
            }
        }
    }

    fun dismissPaymentVerificationBanner() {
        _paymentVerificationState.value = PaymentVerificationUiState()
    }

    private suspend fun recordUsage(
        requestId: String,
        conversationId: String,
        capability: ModelCapability = ModelCapability.TEXT_GENERATION,
        modelId: String,
        providerId: String,
        promptTokens: Int,
        completionTokens: Int,
        creditsUsed: Int,
        imageCount: Int = 0,
        videoCount: Int = 0,
        audioSeconds: Int = 0
    ) {
        // Idempotency guard: prevent duplicate charging on retries, reconnects, or refreshes
        val cleanReqId = requestId.ifBlank { UUID.randomUUID().toString() }
        synchronized(idempotencyPrefs) {
            if (idempotencyPrefs.getBoolean("charged_$cleanReqId", false)) {
                return
            }
            idempotencyPrefs.edit().putBoolean("charged_$cleanReqId", true).apply()
        }

        val uid = currentUser.value?.uid ?: "usr_default"
        val totalTokens = promptTokens + completionTokens
        val record = UsageRecordEntity(
            id = cleanReqId,
            userId = uid,
            conversationId = conversationId,
            modelId = modelId,
            providerId = providerId,
            requestType = capability.name,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
            creditsUsed = creditsUsed
        )
        dao.insertUsageRecord(record)

        val cur = _creditBalance.value
        val updatedRemaining = maxOf(0, cur.remainingCredits - creditsUsed)
        _creditBalance.value = cur.copy(
            remainingCredits = updatedRemaining,
            usedCreditsToday = cur.usedCreditsToday + creditsUsed,
            usedCreditsMonth = cur.usedCreditsMonth + creditsUsed,
            requestsToday = cur.requestsToday + 1,
            tokensToday = cur.tokensToday + totalTokens,
            imagesGeneratedCount = cur.imagesGeneratedCount + imageCount,
            voiceSecondsCount = cur.voiceSecondsCount + audioSeconds
        )

        runCatching {
            supabaseRestClient.insertIdempotentCreditTransaction(
                requestId = cleanReqId,
                userId = uid,
                modelId = modelId,
                capability = capability.name,
                creditsDeducted = creditsUsed,
                remainingCredits = updatedRemaining,
                inputTokens = promptTokens,
                outputTokens = completionTokens,
                totalTokens = totalTokens,
                imageCount = imageCount,
                videoCount = videoCount,
                audioSeconds = audioSeconds
            )
        }

        // Finalize server-authoritative usage deduction in Supabase PostgreSQL
        runCatching {
            supabaseRepo.rpcFinalizeUsageDeduction(
                userId = uid,
                requestId = cleanReqId,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                creditsCost = creditsUsed,
                success = true
            )
        }
    }

    // ZapUPI Payments
    fun initiateZapUpiSubscriptionCheckout(plan: SubscriptionPlan, onPaymentUrlGenerated: (String) -> Unit) {
        val matchingConfig = _subscriptionPlanConfigs.value.find { it.planCode.equals(plan.name, ignoreCase = true) }
        val finalAmount = matchingConfig?.amountInr ?: plan.amountInr
        val orderId = "ORD_${System.currentTimeMillis()}"
        _paymentVerificationState.value = PaymentVerificationUiState(
            isVerifying = true,
            activeOrderId = orderId,
            targetPlan = plan,
            amountInr = finalAmount,
            statusMessage = "Connecting to ZapUPI Gateway..."
        )

        viewModelScope.launch(Dispatchers.IO) {
            val paymentUrl = "${_zapUpiConfig.value.createOrderUrl}?order_id=$orderId&amount=$finalAmount"
            withContext(Dispatchers.Main) {
                _paymentVerificationState.value = _paymentVerificationState.value.copy(
                    paymentUrl = paymentUrl,
                    statusMessage = "Order created. Please complete payment."
                )
                onPaymentUrlGenerated(paymentUrl)
            }
        }
    }

    fun initiateSubscriptionConfigCheckout(planConfig: SubscriptionPlanConfig, onPaymentUrlGenerated: (String) -> Unit) {
        val mappedPlan = runCatching { SubscriptionPlan.valueOf(planConfig.planCode.uppercase()) }.getOrDefault(SubscriptionPlan.PLUS)
        val orderId = "ORD_${System.currentTimeMillis()}"
        _paymentVerificationState.value = PaymentVerificationUiState(
            isVerifying = true,
            activeOrderId = orderId,
            targetPlan = mappedPlan,
            amountInr = planConfig.amountInr,
            statusMessage = "Connecting to ZapUPI Gateway..."
        )

        viewModelScope.launch(Dispatchers.IO) {
            val paymentUrl = "${_zapUpiConfig.value.createOrderUrl}?order_id=$orderId&amount=${planConfig.amountInr}"
            withContext(Dispatchers.Main) {
                _paymentVerificationState.value = _paymentVerificationState.value.copy(
                    paymentUrl = paymentUrl,
                    statusMessage = "Order created. Please complete payment."
                )
                onPaymentUrlGenerated(paymentUrl)
            }
        }
    }

    // Admin Subscription Plan Configuration Management
    private fun loadPersistedSubscriptionPlans(): List<SubscriptionPlanConfig> {
        val rawJson = subscriptionPlansPrefs.getString("plans_json", null)
        if (rawJson.isNullOrBlank()) return defaultSubscriptionPlanConfigs()
        return runCatching {
            val arr = org.json.JSONArray(rawJson)
            val list = mutableListOf<SubscriptionPlanConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val featArr = o.optJSONArray("features")
                val feats = mutableListOf<String>()
                if (featArr != null) {
                    for (j in 0 until featArr.length()) {
                        val f = featArr.optString(j, "").trim()
                        if (f.isNotEmpty()) feats.add(f)
                    }
                }
                list.add(
                    SubscriptionPlanConfig(
                        id = o.optString("id", "plan_$i"),
                        planCode = o.optString("planCode", "FREE"),
                        title = o.optString("title", "Plan"),
                        subtitle = o.optString("subtitle", ""),
                        priceDisplay = o.optString("priceDisplay", "₹0"),
                        amountInr = o.optInt("amountInr", 0),
                        billingPeriodText = o.optString("billingPeriodText", "/ month"),
                        ctaButtonText = o.optString("ctaButtonText", "Get Plan"),
                        ctaButtonIconType = o.optString("ctaButtonIconType", "CHEVRON_RIGHT"),
                        everythingInPrefix = o.optString("everythingInPrefix", ""),
                        features = feats,
                        footerLine1 = o.optString("footerLine1", ""),
                        footerLine1LinkText = o.optString("footerLine1LinkText", ""),
                        footerLine1LinkUrl = o.optString("footerLine1LinkUrl", ""),
                        footerLine2 = o.optString("footerLine2", ""),
                        footerLine2LinkText = o.optString("footerLine2LinkText", ""),
                        footerLine2LinkUrl = o.optString("footerLine2LinkUrl", ""),
                        dailyCredits = o.optInt("dailyCredits", 100),
                        monthlyCredits = o.optInt("monthlyCredits", 3000),
                        dailyChatLimit = o.optInt("dailyChatLimit", -1),
                        monthlyChatLimit = o.optInt("monthlyChatLimit", -1),
                        dailyImageLimit = o.optInt("dailyImageLimit", 15),
                        monthlyImageLimit = o.optInt("monthlyImageLimit", 300),
                        dailyVideoLimit = o.optInt("dailyVideoLimit", 3),
                        monthlyVideoLimit = o.optInt("monthlyVideoLimit", 50),
                        dailyStorageLimitMb = o.optLong("dailyStorageLimitMb", 100L),
                        monthlyStorageLimitMb = o.optLong("monthlyStorageLimitMb", 2000L),
                        maxUploadFileCount = o.optInt("maxUploadFileCount", 30),
                        isEnabled = o.optBoolean("isEnabled", true),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
            if (list.isEmpty()) defaultSubscriptionPlanConfigs() else list.sortedBy { it.sortOrder }
        }.getOrDefault(defaultSubscriptionPlanConfigs())
    }

    private fun persistSubscriptionPlans(plans: List<SubscriptionPlanConfig>) {
        runCatching {
            val arr = org.json.JSONArray()
            plans.sortedBy { it.sortOrder }.forEach { p ->
                val featArr = org.json.JSONArray()
                p.features.forEach { featArr.put(it) }
                arr.put(
                    org.json.JSONObject()
                        .put("id", p.id)
                        .put("planCode", p.planCode)
                        .put("title", p.title)
                        .put("subtitle", p.subtitle)
                        .put("priceDisplay", p.priceDisplay)
                        .put("amountInr", p.amountInr)
                        .put("billingPeriodText", p.billingPeriodText)
                        .put("ctaButtonText", p.ctaButtonText)
                        .put("ctaButtonIconType", p.ctaButtonIconType)
                        .put("everythingInPrefix", p.everythingInPrefix)
                        .put("features", featArr)
                        .put("footerLine1", p.footerLine1)
                        .put("footerLine1LinkText", p.footerLine1LinkText)
                        .put("footerLine1LinkUrl", p.footerLine1LinkUrl)
                        .put("footerLine2", p.footerLine2)
                        .put("footerLine2LinkText", p.footerLine2LinkText)
                        .put("footerLine2LinkUrl", p.footerLine2LinkUrl)
                        .put("dailyCredits", p.dailyCredits)
                        .put("monthlyCredits", p.monthlyCredits)
                        .put("dailyChatLimit", p.dailyChatLimit)
                        .put("monthlyChatLimit", p.monthlyChatLimit)
                        .put("dailyImageLimit", p.dailyImageLimit)
                        .put("monthlyImageLimit", p.monthlyImageLimit)
                        .put("dailyVideoLimit", p.dailyVideoLimit)
                        .put("monthlyVideoLimit", p.monthlyVideoLimit)
                        .put("dailyStorageLimitMb", p.dailyStorageLimitMb)
                        .put("monthlyStorageLimitMb", p.monthlyStorageLimitMb)
                        .put("maxUploadFileCount", p.maxUploadFileCount)
                        .put("isEnabled", p.isEnabled)
                        .put("sortOrder", p.sortOrder)
                )
            }
            subscriptionPlansPrefs.edit().putString("plans_json", arr.toString()).apply()
        }
    }

    private fun syncSubscriptionPlansToCloudAsync(plans: List<SubscriptionPlanConfig>) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                supabaseRestClient.syncSubscriptionPlansToCloud(plans)
            }
        }
    }

    fun upsertSubscriptionPlanConfig(config: SubscriptionPlanConfig) {
        val current = _subscriptionPlanConfigs.value.toMutableList()
        val idx = current.indexOfFirst { it.id == config.id }
        if (idx >= 0) {
            current[idx] = config
        } else {
            current.add(config)
        }
        val sorted = current.sortedBy { it.sortOrder }
        _subscriptionPlanConfigs.value = sorted
        persistSubscriptionPlans(sorted)
        syncSubscriptionPlansToCloudAsync(sorted)
        postSnackbar("Saved subscription plan '${config.title}'")
    }

    fun deleteSubscriptionPlanConfig(planId: String) {
        val updated = _subscriptionPlanConfigs.value.filterNot { it.id == planId }
        _subscriptionPlanConfigs.value = updated
        persistSubscriptionPlans(updated)
        syncSubscriptionPlansToCloudAsync(updated)
        postSnackbar("Removed subscription plan")
    }

    fun resetSubscriptionPlanConfigsToDefault() {
        val defaults = defaultSubscriptionPlanConfigs()
        _subscriptionPlanConfigs.value = defaults
        persistSubscriptionPlans(defaults)
        syncSubscriptionPlansToCloudAsync(defaults)
        postSnackbar("Restored default Free, Go, and Plus subscription plans")
    }

    fun saveZapUpiGatewaySettings(config: ZapUpiGatewayConfig) {
        _zapUpiConfig.value = config
        postSnackbar("ZapUPI settings saved")
    }

    fun saveZapUpiGatewaySettings(
        apiKeyInput: String,
        createOrderUrl: String,
        orderStatusUrl: String,
        webhookUrl: String,
        environmentMode: String,
        isEnabled: Boolean
    ) {
        viewModelScope.launch {
            supabaseRepo.saveZapUpiGatewayConfig(
                newApiKeyInput = apiKeyInput.takeIf { it.isNotBlank() },
                createOrderUrl = createOrderUrl,
                orderStatusUrl = orderStatusUrl,
                webhookUrl = webhookUrl,
                environmentMode = environmentMode,
                isEnabled = isEnabled,
                jwtToken = null
            )
            _zapUpiConfig.value = _zapUpiConfig.value.copy(
                hasConfiguredApiKey = apiKeyInput.isNotBlank() || _zapUpiConfig.value.hasConfiguredApiKey,
                createOrderUrl = createOrderUrl,
                orderStatusUrl = orderStatusUrl,
                webhookUrl = webhookUrl,
                environmentMode = environmentMode,
                isEnabled = isEnabled
            )
            postSnackbar("ZapUPI settings saved")
        }
    }

    fun testZapUpiGatewayConnection(createOrderUrl: String, orderStatusUrl: String) {
        viewModelScope.launch {
            val res = supabaseRepo.testZapUpiGatewayConnection(createOrderUrl, orderStatusUrl, null)
            res.onSuccess { msg -> postSnackbar(msg) }
                .onFailure { err -> postSnackbar("Connection failed: ${err.message}") }
        }
    }

    fun updateSettings(newSettings: UserSettings) {
        _settings.value = newSettings
        persistSettings(newSettings)
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value)
        updateSettings(updated)
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        postSnackbar("Copied to clipboard")
    }

    fun shareText(text: String, title: String = "Share") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(Intent.createChooser(intent, title).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })
    }

    fun shareMessageText(text: String) {
        shareText(text, "Share Message")
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            dao.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            dao.markAllNotificationsRead()
            postSnackbar("All notifications marked as read")
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            dao.markAllNotificationsRead()
            postSnackbar("Notifications cleared")
        }
    }

    private fun loadPersistedSettings(): UserSettings {
        val defaultNaturalSystemPrompt = "Respond naturally and directly to the user's message in the same language they use. Match the length and tone of your reply to the user's message—keep replies short and natural for casual messages, and provide detailed answers when asked complex or technical questions. Never add promotional text, routing explanations, model headers, or unsolicited capability descriptions."
        val rawSavedPrompt = settingsPrefs.getString("systemPrompt", defaultNaturalSystemPrompt) ?: defaultNaturalSystemPrompt
        val cleanSystemPrompt = if (
            rawSavedPrompt.contains("expert programming", ignoreCase = true) ||
            rawSavedPrompt.contains("specializing in coding", ignoreCase = true)
        ) {
            defaultNaturalSystemPrompt
        } else {
            rawSavedPrompt
        }

        return UserSettings(
            themeMode = runCatching { ThemeMode.valueOf(settingsPrefs.getString("themeMode", ThemeMode.SYSTEM.name)!!) }.getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = settingsPrefs.getBoolean("dynamicColor", true),
            accentColor = settingsPrefs.getString("accentColor", "Black") ?: "Black",
            fontScale = settingsPrefs.getFloat("fontScale", 1.0f),
            chatDensity = runCatching { ChatDensity.valueOf(settingsPrefs.getString("chatDensity", ChatDensity.COMFORTABLE.name)!!) }.getOrDefault(ChatDensity.COMFORTABLE),
            systemPrompt = cleanSystemPrompt,
            temperature = settingsPrefs.getFloat("temperature", 0.7f),
            maxOutputTokens = settingsPrefs.getInt("maxOutputTokens", 4096),
            notificationsEnabled = settingsPrefs.getBoolean("notificationsEnabled", true),
            autoReadAloud = settingsPrefs.getBoolean("autoReadAloud", false),
            cloudSyncEnabled = settingsPrefs.getBoolean("cloudSyncEnabled", true),
            trustedContactEmail = settingsPrefs.getString("trustedContactEmail", "") ?: "",
            parentalControlsEnabled = settingsPrefs.getBoolean("parentalControlsEnabled", false),
            personalizedAdsEnabled = settingsPrefs.getBoolean("personalizedAdsEnabled", false)
        )
    }

    private fun persistSettings(settings: UserSettings) {
        settingsPrefs.edit().apply {
            putString("themeMode", settings.themeMode.name)
            putBoolean("dynamicColor", settings.dynamicColor)
            putString("accentColor", settings.accentColor)
            putFloat("fontScale", settings.fontScale)
            putString("chatDensity", settings.chatDensity.name)
            putString("systemPrompt", settings.systemPrompt)
            putFloat("temperature", settings.temperature)
            putInt("maxOutputTokens", settings.maxOutputTokens)
            putBoolean("notificationsEnabled", settings.notificationsEnabled)
            putBoolean("autoReadAloud", settings.autoReadAloud)
            putBoolean("cloudSyncEnabled", settings.cloudSyncEnabled)
            putString("trustedContactEmail", settings.trustedContactEmail)
            putBoolean("parentalControlsEnabled", settings.parentalControlsEnabled)
            putBoolean("personalizedAdsEnabled", settings.personalizedAdsEnabled)
            apply()
        }
    }
}

data class TtsVoicePresetConfig(
    val id: String,
    val name: String,
    val description: String,
    val isCustom: Boolean = false,
    val sampleUri: String = "",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val languageCode: String = "hi-IN"
)

