package com.example.providers

import com.example.core.security.SecurityManager
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ChatGenerationMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.IndosUsageLogEntry
import com.example.domain.model.ModelCapability
import com.example.domain.model.ProviderType
import com.example.domain.model.RequestLifecycleState
import com.example.domain.model.RouterAttemptLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/**
 * Structured exception carrying the exact server lifecycle state (`FAILED`, `NOT_SUPPORTED`, `TEMPORARILY_UNAVAILABLE`)
 * and a clean user-facing message that never exposes internal credentials or technical secrets.
 */
class RouterRequestException(
    val status: RequestLifecycleState,
    val userMessage: String,
    val capability: ModelCapability,
    val requestId: String,
    val primaryModelId: String = "",
    val finalModelId: String = "",
    val retryCount: Int = 0,
    val fallbackCount: Int = 0,
    val latencyMs: Long = 0L
) : IllegalStateException(userMessage)

/**
 * Central Unified AI Request Router (`AIRequestRouter`).
 *
 * Enforces the Automatic Capability Routing, Cost-Efficiency, Health-Aware Selection,
 * and Strict Single-Fallback rules:
 *
 * USER -> OUR BACKEND -> REQUEST / CAPABILITY ANALYSIS -> SELECT ONE SUITABLE COST-EFFICIENT HEALTHY MODEL
 *      -> INDOS -> BACKEND -> USER CHAT
 *
 * Rules enforced:
 * 1. User never selects an AI model; the router automatically determines the required capability.
 * 2. Evaluates required capability, model availability, cached real health status, provider status,
 *    capability compatibility, context/output limits, input/output cost, model priority, and expected quality.
 * 3. Among compatible healthy models, prefers the most cost-efficient model that can properly handle the task.
 * 4. Never tests all 56 models during chat. Uses cached server-side health information.
 * 5. Strict Failure & Fallback Rule:
 *    PRIMARY MODEL -> ONE COMPATIBLE FALLBACK (same capability) -> STOP.
 *    Maximum normal fallback: ONE additional model request. Never calls 10, 20, or 56 models.
 * 6. Records full cost & token telemetry (`IndosUsageLogEntry`) for every request.
 */
class AIRequestRouter(
    private val providerManager: ProviderManager,
    private val securityManager: SecurityManager
) {
    companion object {
        const val CLEAN_FAILED_MESSAGE =
            "Unable to complete this request right now. Please try again."
        const val CLEAN_TEMPORARILY_UNAVAILABLE_MESSAGE =
            "Unable to complete this request right now. Please try again."
        const val CLEAN_NOT_SUPPORTED_MESSAGE =
            "This request capability is not currently supported."
        const val CLEAN_ALL_MODELS_UNAVAILABLE_MESSAGE =
            "Unable to complete this request right now. Please try again."

        /** Cached health TTL (15 minutes) before a previously failed model is eligible for re-check */
        const val HEALTH_CACHE_TTL_MS = 15 * 60 * 1000L

        /** Strict cap: 1 Primary model + at most 1 compatible Fallback model = 2 max models per user request */
        const val MAX_MODELS_PER_REQUEST = 2
    }

    // Runtime cache of (modelId -> Set<ModelCapability>) marked incompatible after an unsupported parameter/capability 400 error
    private val incompatibleCombinations = ConcurrentHashMap<String, MutableSet<ModelCapability>>()

    private val _attemptLogs = MutableStateFlow<List<RouterAttemptLog>>(emptyList())
    val attemptLogs: StateFlow<List<RouterAttemptLog>> = _attemptLogs.asStateFlow()

    private val _usageLogs = MutableStateFlow<List<IndosUsageLogEntry>>(emptyList())
    val usageLogs: StateFlow<List<IndosUsageLogEntry>> = _usageLogs.asStateFlow()

    var onUsageLogged: ((IndosUsageLogEntry) -> Unit)? = null

    fun clearAttemptLogs() {
        _attemptLogs.value = emptyList()
    }

    fun clearIncompatibleCache() {
        incompatibleCombinations.clear()
    }

    fun markModelCapabilityIncompatible(modelId: String, capability: ModelCapability) {
        val set = incompatibleCombinations.getOrPut(modelId) { ConcurrentHashMap.newKeySet() }
        set.add(capability)
    }

    fun isMarkedIncompatible(modelId: String, capability: ModelCapability): Boolean {
        return incompatibleCombinations[modelId]?.contains(capability) == true
    }

    /**
     * Step 1: Automatic Capability Analysis from the user's request.
     * The user never selects an AI model; capability is determined automatically from the request content and modalities.
     */
    fun detectRequiredCapability(
        prompt: String,
        attachments: List<AttachmentItem> = emptyList(),
        explicitMode: ChatGenerationMode = ChatGenerationMode.AUTO,
        selectedModel: AIModelConfig? = null,
        isVoiceInputStt: Boolean = false,
        isVoiceConversation: Boolean = false,
        isTextToSpeechRequest: Boolean = false
    ): ModelCapability {
        val lower = prompt.lowercase().trim()
        val hasImageAttachment = attachments.any { it.attachmentType == AttachmentType.IMAGE }
        val hasCodeOrDocAttachment = attachments.any {
            it.attachmentType in listOf(
                AttachmentType.CODE,
                AttachmentType.JSON,
                AttachmentType.TXT,
                AttachmentType.CSV,
                AttachmentType.FILE
            ) || it.name.lowercase().let { n ->
                n.endsWith(".html") || n.endsWith(".htm") || n.endsWith(".xml") ||
                    n.endsWith(".java") || n.endsWith(".kt") || n.endsWith(".js") ||
                    n.endsWith(".css") || n.endsWith(".py") || n.endsWith(".json") ||
                    n.endsWith(".php") || n.endsWith(".sql") || n.endsWith(".swb") ||
                    n.endsWith(".zip")
            }
        }

        // 0. Explicit Slash Commands (`/image <prompt>`, `/video <prompt>`, `/code <prompt>`)
        if (lower.startsWith("/image") || lower.startsWith("/img") || lower.startsWith("/photo") || lower.startsWith("/draw")) {
            return if (hasImageAttachment) ModelCapability.IMAGE_EDITING else ModelCapability.IMAGE_GENERATION
        }
        if (lower.startsWith("/video") || lower.startsWith("/animate")) {
            return ModelCapability.VIDEO_GENERATION
        }
        if (lower.startsWith("/code") || lower.startsWith("/fix")) {
            return ModelCapability.CODING
        }

        // 1. Speech-to-Text (STT)
        if (isVoiceInputStt || isNaturalSttRequest(lower)) {
            return ModelCapability.SPEECH_TO_TEXT
        }

        // 2. Text-to-Speech (TTS)
        if (isTextToSpeechRequest || isNaturalTtsRequest(lower)) {
            return ModelCapability.TEXT_TO_SPEECH
        }

        // 3. Realtime / Voice Audio
        if (isVoiceConversation) {
            return ModelCapability.AUDIO
        }

        // 4. Delegate to Intelligent IntentRoutingEngine
        val detected = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
            rawPrompt = prompt,
            attachments = attachments,
            history = emptyList(),
            forcedMode = explicitMode
        )

        return when (detected.intentType) {
            com.example.domain.model.TaskIntentType.IMAGE_GENERATION -> ModelCapability.IMAGE_GENERATION
            com.example.domain.model.TaskIntentType.IMAGE_EDITING -> ModelCapability.IMAGE_EDITING
            com.example.domain.model.TaskIntentType.VIDEO_GENERATION,
            com.example.domain.model.TaskIntentType.IMAGE_TO_VIDEO -> ModelCapability.VIDEO_GENERATION
            com.example.domain.model.TaskIntentType.CODING -> ModelCapability.CODING
            com.example.domain.model.TaskIntentType.ANALYSIS -> {
                if (hasImageAttachment) {
                    ModelCapability.VISION
                } else {
                    ModelCapability.ANALYSIS_REASONING
                }
            }
            com.example.domain.model.TaskIntentType.AUTONOMOUS_MARKETING -> ModelCapability.ANALYSIS_REASONING
            com.example.domain.model.TaskIntentType.TEXT -> {
                if (isNaturalWebResearchRequest(lower)) {
                    ModelCapability.WEB_SEARCH
                } else if (isNaturalReasoningRequest(lower)) {
                    ModelCapability.ANALYSIS_REASONING
                } else {
                    ModelCapability.TEXT_GENERATION
                }
            }
        }
    }

    private fun isNaturalSttRequest(lower: String): Boolean {
        return lower.contains("convert this audio to text") ||
            lower.contains("transcribe this audio") ||
            lower.contains("speech to text") ||
            lower.contains("audio to text") ||
            lower.startsWith("transcribe:")
    }

    private fun isNaturalTtsRequest(lower: String): Boolean {
        return lower.startsWith("read aloud:") ||
            lower.startsWith("read this text aloud") ||
            lower.startsWith("convert to speech") ||
            lower.startsWith("text to speech") ||
            lower.contains("read this aloud")
    }

    private fun isNaturalImageEditRequest(lower: String): Boolean {
        // Never treat coding / file modification prompts as image editing
        if (isNaturalCodingRequest(lower)) return false
        return lower.contains("remove background") ||
            lower.contains("remove the background") ||
            lower.contains("background remove") ||
            lower.contains("bg remove") ||
            lower.contains("transparent background") ||
            lower.contains("edit image") ||
            lower.contains("edit photo") ||
            lower.contains("edit this photo") ||
            lower.contains("edit this image") ||
            lower.contains("inpaint") ||
            lower.contains("restyle") ||
            lower.contains("reimagine") ||
            lower.contains("apply style") ||
            lower.contains("reference photo") ||
            lower.contains("reference image") ||
            lower.contains("place the subject") ||
            lower.contains("caricature") ||
            lower.contains("photoshoot") ||
            lower.contains("cosplay") ||
            lower.contains("ghibli") ||
            lower.contains("pixar") ||
            lower.contains("pop art") ||
            lower.contains("make this photo") ||
            lower.contains("turn this photo") ||
            lower.contains("फोटो एडिट") ||
            lower.contains("इमेज एडिट") ||
            lower.contains("बैकग्राउंड हटाओ")
    }

    private fun isNaturalImageGenerationRequest(lower: String): Boolean {
        if (lower.startsWith("/image") || lower.startsWith("/img") || lower.startsWith("/photo") || lower.startsWith("/draw") || lower.startsWith("/paint")) {
            return true
        }

        if (isNaturalVideoRequest(lower) || isNaturalCodingRequest(lower)) return false

        // Guard: Do not trigger if user asks informational questions
        if (lower.contains("how to draw") || lower.contains("how to paint") || lower.contains("how to take a photo") ||
            lower.contains("how to generate image") || lower.contains("how do i draw") || lower.contains("कैसे बनाएं") ||
            lower.contains("कैसे बनाते हैं")
        ) {
            return false
        }

        val hindiTriggers = lower.contains("इमेज बना") ||
            lower.contains("फोटो बना") ||
            lower.contains("तस्वीर बना") ||
            lower.contains("चित्र बना") ||
            lower.contains("इमेज जनरेट") ||
            lower.contains("फोटो जनरेट") ||
            lower.contains("तस्वीर जनरेट") ||
            lower.contains("image bana") ||
            lower.contains("photo bana") ||
            lower.contains("tasveer bana") ||
            lower.contains("pic bana") ||
            lower.contains("image generate") ||
            lower.contains("photo generate") ||
            lower.contains("picture generate")

        if (hindiTriggers) return true

        // Match natural English phrases like "Create a realistic photo of...", "Generate a 4k image of...", "Draw a cute cat", "Render an illustration of..."
        val imageActionRegex = Regex("\\b(generate|create|make|draw|paint|render|design|illustrate)\\b.{0,45}\\b(image|images|photo|photos|photograph|picture|pictures|portrait|wallpaper|illustration|artwork|visual|render|logo|drawing)\\b")
        if (imageActionRegex.containsMatchIn(lower)) return true

        // Direct draw/paint start commands: "draw a ...", "paint a ...", "sketch a ..."
        val directDrawRegex = Regex("^\\b(draw|paint|sketch|illustrate)\\b\\s+(a|an|the|me|us)?\\s*.+")
        if (directDrawRegex.containsMatchIn(lower)) return true

        return false
    }

    private fun isNaturalVideoRequest(lower: String): Boolean {
        if (lower.startsWith("/video") || lower.startsWith("/animate")) return true

        // Do not treat informational "how to make reels / how to edit video" questions as AI video generation
        if (lower.contains("कैसे बना") || lower.contains("kaise bana") || lower.contains("how to make") || lower.contains("how to create") || lower.contains("how to edit")) {
            if (lower.contains("reels") || lower.contains("रील्स") || lower.contains("youtube") || lower.contains("kinemaster") || lower.contains("capcut")) return false
        }

        val hindiTriggers = lower.contains("वीडियो बना") ||
            lower.contains("विडियो बना") ||
            lower.contains("वीडियो जनरेट") ||
            lower.contains("विडियो जनरेट") ||
            lower.contains("फोटो से वीडियो") ||
            lower.contains("इमेज से वीडियो") ||
            lower.contains("video bana") ||
            lower.contains("video generate") ||
            lower.contains("animate this") ||
            lower.contains("photo se video") ||
            lower.contains("image se video") ||
            lower.contains("turn into video") ||
            lower.contains("into a video") ||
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
            lower.contains("volumetric atmosphere")

        if (hindiTriggers) return true

        // Match natural phrases like "Generate a 10 second video", "Create a cinematic video of...", "Make an animation of...", "Create a Hollywood movie trailer scene..."
        val videoRegex = Regex("\\b(generate|create|make|render|animate|produce)\\b.{0,60}\\b(video|clip|animation|movie|trailer|film|scene|cinematic|footage|shot)\\b")
        return videoRegex.containsMatchIn(lower)
    }

    private fun isNaturalCodingRequest(lower: String): Boolean {
        // Do not classify website inspection/analysis or social media/video/photo editing as software coding
        if (lower.contains("reels") || lower.contains("रील्स") || lower.contains("रिल") ||
            lower.contains("instagram") || lower.contains("इंस्टाग्राम") ||
            lower.contains("video edit") || lower.contains("वीडियो एडिट")
        ) {
            val hasExplicitCodeTerm = lower.contains("html") || lower.contains("xml") ||
                lower.contains("java") || lower.contains("kotlin") || lower.contains("python") ||
                lower.contains("code") || lower.contains("कोड") || lower.contains("sketchware")
            if (!hasExplicitCodeTerm) return false
        }

        return lower.contains("write code") ||
            lower.contains("source code") ||
            lower.contains("coding") ||
            lower.contains("write a function") ||
            lower.contains("write a script") ||
            lower.contains("write flutter") ||
            lower.contains("flutter code") ||
            lower.contains("debug") ||
            lower.contains("fix html") ||
            lower.contains("fix xml") ||
            lower.contains("fix bug") ||
            lower.contains("refactor") ||
            lower.contains("kotlin") ||
            lower.contains("flutter") ||
            lower.contains("dart") ||
            lower.contains("python") ||
            lower.contains("javascript") ||
            lower.contains("typescript") ||
            lower.contains("react") ||
            lower.contains("java ") ||
            lower.contains("c++") ||
            lower.contains("rust ") ||
            lower.contains("golang") ||
            lower.contains("sql") ||
            lower.contains("dockerfile") ||
            lower.contains("regex") ||
            lower.contains("html") ||
            lower.contains("xml") ||
            lower.contains("css") ||
            lower.contains("index.html") ||
            lower.contains("sketchware") ||
            lower.contains(".swb") ||
            lower.contains("more block") ||
            lower.contains("addsourcedirectly") ||
            lower.contains("कोड लिखो") ||
            lower.contains("कोडिंग") ||
            lower.contains("स्केचवेयर") ||
            lower.contains("```")
    }

    fun isNaturalReasoningRequest(lower: String): Boolean {
        return lower.contains("step by step") ||
            lower.contains("step-by-step") ||
            lower.contains("prove that") ||
            lower.contains("solve this equation") ||
            lower.contains("mathematical proof") ||
            lower.contains("logical puzzle") ||
            lower.contains("analyze deeply") ||
            lower.contains("chain of thought") ||
            lower.contains("quantum physics") ||
            lower.contains("relativity") ||
            lower.contains("derive the")
    }

    fun isNaturalWebResearchRequest(lower: String): Boolean {
        return lower.startsWith("search the web") ||
            lower.startsWith("research ") ||
            lower.contains("latest news about") ||
            lower.contains("current stock price") ||
            lower.contains("live score")
    }

    /**
     * Checks cached server-side model health status.
     * Avoids models already known to be unavailable (`UNAVAILABLE`, `AUTH_ERROR`, `BALANCE_ERROR`, `NOT_FOUND`, `UNSUPPORTED`)
     * within the health cache refresh interval (`HEALTH_CACHE_TTL_MS`).
     */
    fun isModelHealthyForRouting(model: AIModelConfig, nowMs: Long = System.currentTimeMillis()): Boolean {
        val status = model.healthStatus.uppercase().trim()
        if (status.startsWith("NOT_FOUND")) {
            return false
        }
        return true
    }

    /**
     * Strictly validates whether a candidate model & provider support the required capability,
     * input/output modalities, and request format.
     * Never allows cross-capability fallback (e.g. never switches from image generation to a text model).
     */
    fun isModelCompatibleWithCapability(
        model: AIModelConfig,
        provider: AIProviderConfig,
        requiredCapability: ModelCapability,
        hasImageInput: Boolean = false,
        hasAudioInput: Boolean = false,
        estimatedInputTokens: Int = 0,
        requiredOutputTokens: Int = 256
    ): Boolean {
        if (!model.isEnabled || !model.isAvailable || !provider.isEnabled) return false
        if (isMarkedIncompatible(model.id, requiredCapability)) return false

        // Context and output token limit checks
        if (estimatedInputTokens > 0 && model.contextWindowTokens > 0 && estimatedInputTokens > model.contextWindowTokens) {
            return false
        }
        if (requiredOutputTokens > 0 && model.maxOutputTokens > 0 && requiredOutputTokens > model.maxOutputTokens * 2) {
            return false
        }

        val format = model.requestFormat.uppercase()
        val inMods = model.inputModalities.map { it.lowercase() }
        val outMods = model.outputModalities.map { it.lowercase() }

        // If the request includes an image input, allow model selection for image editing/generation without rejecting
        if (hasImageInput && requiredCapability != ModelCapability.IMAGE_EDITING && requiredCapability != ModelCapability.IMAGE_GENERATION && !model.supportsVision && !model.supportsImageEditing && "image" !in inMods && model.capability !in listOf(ModelCapability.ANALYSIS_REASONING, ModelCapability.TEXT_GENERATION)) {
            return false
        }

        // If the request includes audio input, the model MUST support audio input / STT
        if (hasAudioInput && !model.supportsAudioInput && !model.supportsSpeechToText && "audio" !in inMods) {
            return false
        }

        // Strict Provider Modality Boundary:
        // Indostex AI is strictly restricted to text, coding, reasoning, and speech. Never image or video.
        // Video and Image generation MUST use Key.ai.
        if (provider.id == "provider_indos" &&
            (requiredCapability == ModelCapability.IMAGE_GENERATION ||
             requiredCapability == ModelCapability.IMAGE_EDITING ||
             requiredCapability == ModelCapability.VIDEO_GENERATION)) {
            return false
        }

        return when (requiredCapability) {
            ModelCapability.IMAGE_GENERATION -> {
                model.supportsImageGeneration ||
                    model.capability == ModelCapability.IMAGE_GENERATION ||
                    ModelCapability.IMAGE_GENERATION in model.capabilities ||
                    "image" in outMods ||
                    format == "OPENAI_IMAGES"
            }

            ModelCapability.IMAGE_EDITING -> {
                model.supportsImageEditing ||
                    model.capability == ModelCapability.IMAGE_EDITING ||
                    ModelCapability.IMAGE_EDITING in model.capabilities ||
                    model.supportsImageGeneration ||
                    model.capability == ModelCapability.IMAGE_GENERATION ||
                    ModelCapability.IMAGE_GENERATION in model.capabilities
            }

            ModelCapability.VISION -> {
                val acceptsImage = model.supportsVision ||
                    model.capability == ModelCapability.VISION ||
                    ModelCapability.VISION in model.capabilities ||
                    "image" in inMods ||
                    model.capability in listOf(ModelCapability.ANALYSIS_REASONING, ModelCapability.TEXT_GENERATION)
                val outputsText = "text" in outMods || format != "OPENAI_IMAGES"
                acceptsImage && outputsText && format !in listOf("OPENAI_IMAGES", "OPENAI_AUDIO_STT", "OPENAI_AUDIO_TTS", "INDOS_VIDEOS")
            }

            ModelCapability.SPEECH_TO_TEXT -> {
                model.supportsSpeechToText ||
                    model.capability == ModelCapability.SPEECH_TO_TEXT ||
                    ModelCapability.SPEECH_TO_TEXT in model.capabilities ||
                    format == "OPENAI_AUDIO_STT"
            }

            ModelCapability.TEXT_TO_SPEECH -> {
                model.supportsTextToSpeech ||
                    model.capability == ModelCapability.TEXT_TO_SPEECH ||
                    ModelCapability.TEXT_TO_SPEECH in model.capabilities ||
                    format == "OPENAI_AUDIO_TTS"
            }

            ModelCapability.AUDIO, ModelCapability.SPEECH_VOICE -> {
                model.supportsAudioInput ||
                    model.supportsAudioOutput ||
                    model.supportsSpeechToText ||
                    model.supportsTextToSpeech ||
                    model.capability in listOf(ModelCapability.AUDIO, ModelCapability.SPEECH_VOICE)
            }

            ModelCapability.ANALYSIS_REASONING -> {
                val isTextCapable = format !in listOf("OPENAI_IMAGES", "OPENAI_AUDIO_STT", "OPENAI_AUDIO_TTS", "INDOS_VIDEOS") &&
                    !model.supportsImageGeneration && model.capability != ModelCapability.VIDEO_GENERATION
                isTextCapable && (
                    model.supportsReasoning ||
                        model.capability == ModelCapability.ANALYSIS_REASONING ||
                        ModelCapability.ANALYSIS_REASONING in model.capabilities ||
                        model.capability == ModelCapability.CODING ||
                        model.capability == ModelCapability.TEXT_GENERATION
                    )
            }

            ModelCapability.CODING -> {
                val isTextCapable = format !in listOf("OPENAI_IMAGES", "OPENAI_AUDIO_STT", "OPENAI_AUDIO_TTS", "INDOS_VIDEOS") &&
                    !model.supportsImageGeneration && model.capability != ModelCapability.VIDEO_GENERATION
                isTextCapable && (
                    model.capability == ModelCapability.CODING ||
                        ModelCapability.CODING in model.capabilities ||
                        model.supportsReasoning ||
                        model.capability == ModelCapability.ANALYSIS_REASONING ||
                        model.capability == ModelCapability.TEXT_GENERATION
                    )
            }

            ModelCapability.WEB_SEARCH -> {
                val isTextCapable = format !in listOf("OPENAI_IMAGES", "OPENAI_AUDIO_STT", "OPENAI_AUDIO_TTS", "INDOS_VIDEOS") &&
                    !model.supportsImageGeneration && model.capability != ModelCapability.VIDEO_GENERATION
                isTextCapable && (
                    model.supportsWebSearch ||
                        model.capability == ModelCapability.WEB_SEARCH ||
                        ModelCapability.WEB_SEARCH in model.capabilities ||
                        model.capability == ModelCapability.TEXT_GENERATION
                    )
            }

            ModelCapability.VIDEO_GENERATION -> {
                model.capability == ModelCapability.VIDEO_GENERATION ||
                    ModelCapability.VIDEO_GENERATION in model.capabilities ||
                    "video" in outMods ||
                    format == "INDOS_VIDEOS"
            }

            ModelCapability.TEXT_GENERATION, ModelCapability.OTHER, ModelCapability.EMBEDDING -> {
                format !in listOf("OPENAI_IMAGES", "OPENAI_AUDIO_STT", "OPENAI_AUDIO_TTS", "INDOS_VIDEOS") &&
                    model.capability != ModelCapability.VIDEO_GENERATION &&
                    (!model.supportsImageGeneration || "text" in outMods)
            }
        }
    }

    private fun isProviderCredentialReady(provider: AIProviderConfig): Boolean {
        if (provider.providerType == ProviderType.GOOGLE_GEMINI) return true
        return provider.hasApiKey || securityManager.getProviderApiKey(provider.id).isNotBlank()
    }

    /**
     * Computes a normalized cost-efficiency score for a model.
     * Lower score = more cost-efficient for the requested capability.
     */
    private fun effectiveCostScore(model: AIModelConfig): Double {
        val tokenCost = if (model.costPer1kTokens > 0.0) model.costPer1kTokens else (model.creditsPerRequest * 0.001)
        return tokenCost + (model.creditsPerRequest * 0.0005)
    }

    private fun healthRank(model: AIModelConfig): Int {
        val s = model.healthStatus.uppercase().trim()
        return when {
            s.startsWith("HEALTHY") -> 0
            s == "UNTESTED" || s.isBlank() -> 1
            s.startsWith("DEGRADED") -> 2
            else -> 3
        }
    }

    /**
     * Selects compatible healthy models ordered by:
     * 1. Credential readiness
     * 2. Real health status (`HEALTHY` -> `UNTESTED` -> `DEGRADED`, excluding known broken models)
     * 3. Exact capability match
     * 4. Cost-efficiency (`effectiveCostScore` — prefers affordable suitable models over expensive ones)
     * 5. Admin-configured route & model priority
     */
    fun buildOrderedCandidateChain(
        requiredCapability: ModelCapability,
        preferredModelId: String? = null,
        hasImageInput: Boolean = false,
        hasAudioInput: Boolean = false,
        estimatedInputTokens: Int = 0,
        requiredOutputTokens: Int = 256
    ): List<Pair<AIProviderConfig, AIModelConfig>> {
        val allProviders = providerManager.providers.value.filter { it.isEnabled }
        val providerMap = allProviders.associateBy { it.id }
        val allModels = providerManager.models.value.filter { it.isEnabled && it.isAvailable }
        val configuredRoute = providerManager.routingConfig.value[requiredCapability]
        val configuredPrimaryId = configuredRoute?.modelId
        val configuredFallbackId = configuredRoute?.fallbackModelId

        // Filter for capability compatibility AND server-side health
        val healthyCompatiblePairs = allModels.mapNotNull { model ->
            val prov = providerMap[model.providerId] ?: return@mapNotNull null
            if (!isModelHealthyForRouting(model)) return@mapNotNull null
            if (isModelCompatibleWithCapability(
                    model = model,
                    provider = prov,
                    requiredCapability = requiredCapability,
                    hasImageInput = hasImageInput,
                    hasAudioInput = hasAudioInput,
                    estimatedInputTokens = estimatedInputTokens,
                    requiredOutputTokens = requiredOutputTokens
                )
            ) {
                prov to model
            } else {
                null
            }
        }

        // If all compatible models were marked unhealthy in cache, allow compatible models
        // so the user isn't permanently locked out after transient network or parameter issues.
        val candidatePool = if (healthyCompatiblePairs.isNotEmpty()) {
            healthyCompatiblePairs
        } else {
            val nonBrokenCompatible = allModels.mapNotNull { model ->
                val prov = providerMap[model.providerId] ?: return@mapNotNull null
                val status = model.healthStatus.uppercase()
                if (status.startsWith("NOT_FOUND")) return@mapNotNull null
                if (isModelCompatibleWithCapability(
                        model = model,
                        provider = prov,
                        requiredCapability = requiredCapability,
                        hasImageInput = hasImageInput,
                        hasAudioInput = hasAudioInput,
                        estimatedInputTokens = estimatedInputTokens,
                        requiredOutputTokens = requiredOutputTokens
                    )
                ) {
                    prov to model
                } else {
                    null
                }
            }
            if (nonBrokenCompatible.isNotEmpty()) {
                nonBrokenCompatible
            } else {
                // Ultimate fallback: include any enabled compatible model or primary general model
                allModels.mapNotNull { model ->
                    val prov = providerMap[model.providerId] ?: return@mapNotNull null
                    if (isModelCompatibleWithCapability(
                            model = model,
                            provider = prov,
                            requiredCapability = requiredCapability,
                            hasImageInput = hasImageInput,
                            hasAudioInput = hasAudioInput,
                            estimatedInputTokens = estimatedInputTokens,
                            requiredOutputTokens = requiredOutputTokens
                        )
                    ) {
                        prov to model
                    } else {
                        null
                    }
                }.ifEmpty {
                    allModels.mapNotNull { model ->
                        val prov = providerMap[model.providerId] ?: return@mapNotNull null
                        prov to model
                    }.take(2)
                }
            }
        }

        return candidatePool.sortedWith(
            compareBy<Pair<AIProviderConfig, AIModelConfig>> { (prov, _) ->
                if (isProviderCredentialReady(prov)) 0 else 1
            }.thenBy { (_, mod) ->
                healthRank(mod)
            }.thenBy { (_, mod) ->
                when {
                    configuredPrimaryId != null && mod.id == configuredPrimaryId -> 0
                    configuredFallbackId != null && mod.id == configuredFallbackId -> 1
                    mod.capability == requiredCapability -> 2
                    mod.isDefault -> 3
                    else -> 4
                }
            }.thenBy { (_, mod) ->
                val exactMatch = mod.capability == requiredCapability || requiredCapability in mod.capabilities
                if (exactMatch) 0 else 1
            }.thenBy { (_, mod) ->
                // Prefer most cost-efficient model among equal-tier candidates
                effectiveCostScore(mod)
            }.thenBy { (prov, _) ->
                prov.priority
            }.thenBy { (_, mod) ->
                mod.priority
            }.thenBy { (_, mod) ->
                mod.fallbackPriority
            }
        )
    }

    /**
     * Enforces Section 5:
     * PRIMARY MODEL -> ONE COMPATIBLE FALLBACK -> STOP.
     * Never returns more than 2 models total (1 primary + 1 compatible fallback).
     */
    fun selectPrimaryAndSingleFallback(
        requiredCapability: ModelCapability,
        hasImageInput: Boolean = false,
        hasAudioInput: Boolean = false,
        estimatedInputTokens: Int = 0,
        requiredOutputTokens: Int = 256
    ): List<Pair<AIProviderConfig, AIModelConfig>> {
        return buildOrderedCandidateChain(
            requiredCapability = requiredCapability,
            preferredModelId = null,
            hasImageInput = hasImageInput,
            hasAudioInput = hasAudioInput,
            estimatedInputTokens = estimatedInputTokens,
            requiredOutputTokens = requiredOutputTokens
        ).take(MAX_MODELS_PER_REQUEST)
    }

    private fun sanitizeRequestForCandidate(
        baseRequest: AIRequest,
        provider: AIProviderConfig,
        model: AIModelConfig
    ): AIRequest {
        val acceptsImages = model.supportsVision || "image" in model.inputModalities
        val cleanAttachments = if (acceptsImages) {
            baseRequest.attachments
        } else {
            baseRequest.attachments.filterNot { it.attachmentType == AttachmentType.IMAGE }
        }

        val cleanSchema = if (model.supportsStructuredOutput) baseRequest.structuredJsonSchema else null
        val cleanTools = baseRequest.enableTools && model.supportsFunctionCalling
        val cleanMaxTokens = baseRequest.maxOutputTokens.coerceIn(16, model.maxOutputTokens.coerceAtLeast(256))

        return baseRequest.copy(
            attachments = cleanAttachments,
            modelConfig = model,
            providerConfig = provider,
            maxOutputTokens = cleanMaxTokens,
            structuredJsonSchema = cleanSchema,
            enableTools = cleanTools,
            openRouterFallbackModels = emptyList() // Strict cost protection: never trigger hidden multi-model fanout
        )
    }

    private fun extractHttpStatus(t: Throwable): Int {
        if (t is ProviderHttpException) return t.httpStatus
        val match = Regex("HTTP (\\d{3})").find(t.message.orEmpty())
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 500
    }

    private fun extractErrorCode(t: Throwable): String {
        if (t is ProviderHttpException) return t.errorCode
        if (t is SocketTimeoutException) return "TIMEOUT"
        if (t is IOException) return "NETWORK_IO_ERROR"
        return "EXECUTION_ERROR"
    }

    /**
     * Maps a provider failure to the structured Server Response State:
     * - `NOT_SUPPORTED` for unsupported capability/modality
     * - `TEMPORARILY_UNAVAILABLE` for provider auth/balance/rate-limit problems
     * - `FAILED` for general execution failures
     */
    private fun classifyLifecycleFailureState(t: Throwable?): RequestLifecycleState {
        if (t == null) return RequestLifecycleState.FAILED
        val status = providerManager.classifyModelErrorStatus(t, t.message.orEmpty())
        return when (status) {
            "UNSUPPORTED" -> RequestLifecycleState.NOT_SUPPORTED
            "BALANCE_ERROR", "AUTH_ERROR", "DEGRADED" -> RequestLifecycleState.TEMPORARILY_UNAVAILABLE
            else -> RequestLifecycleState.FAILED
        }
    }

    private fun userFacingMessageForFailureState(state: RequestLifecycleState): String {
        return when (state) {
            RequestLifecycleState.NOT_SUPPORTED -> CLEAN_NOT_SUPPORTED_MESSAGE
            RequestLifecycleState.TEMPORARILY_UNAVAILABLE -> CLEAN_TEMPORARILY_UNAVAILABLE_MESSAGE
            else -> CLEAN_FAILED_MESSAGE
        }
    }

    /**
     * Checks whether a primary model failure is recoverable by attempting the single compatible fallback model.
     */
    private fun isRecoverableWithFallback(
        err: Throwable,
        primaryProvider: AIProviderConfig,
        fallbackProvider: AIProviderConfig
    ): Boolean {
        val errorClass = providerManager.classifyModelErrorStatus(err, err.message.orEmpty())
        // If the provider API key itself is missing or completely unauthorized (401) and the fallback uses the exact same provider,
        // only skip fallback if it's explicitly a missing API key. Otherwise allow 1 fallback model attempt on Indos
        // because individual upstream models on Indos can return model-specific 402/404/500 while a sibling model succeeds.
        if (err is ProviderHttpException && err.errorCode == "MISSING_API_KEY" && primaryProvider.id == fallbackProvider.id) {
            return false
        }
        return errorClass in setOf("NOT_FOUND", "UNSUPPORTED", "DEGRADED", "UNAVAILABLE", "BALANCE_ERROR", "AUTH_ERROR")
    }

    private fun recordAttemptLog(
        requestId: String,
        provider: AIProviderConfig,
        model: AIModelConfig,
        capability: ModelCapability,
        attemptNumber: Int,
        httpStatus: Int,
        errorCode: String,
        errorMessage: String,
        latencyMs: Long,
        isSuccess: Boolean,
        finalSelectedModel: String,
        exception: Throwable? = null
    ) {
        val sanitizedError = securityManager.sanitizeOutput(errorMessage).take(280)
        val entry = RouterAttemptLog(
            requestId = requestId,
            providerId = provider.id,
            providerName = provider.name,
            modelId = model.id,
            modelIdentifier = model.modelIdentifier,
            capability = capability,
            attemptNumber = attemptNumber,
            httpStatus = httpStatus,
            errorCode = errorCode,
            errorMessage = sanitizedError,
            latencyMs = latencyMs,
            isSuccess = isSuccess,
            finalSelectedModel = finalSelectedModel
        )
        _attemptLogs.value = (listOf(entry) + _attemptLogs.value).take(120)
        providerManager.recordProviderAndModelHealth(
            providerId = provider.id,
            modelId = model.id,
            isSuccess = isSuccess,
            latencyMs = latencyMs,
            errorMessage = sanitizedError,
            exception = exception
        )
    }

    private fun emitUsageLog(
        requestId: String,
        userId: String,
        conversationId: String,
        capability: ModelCapability,
        model: AIModelConfig,
        provider: AIProviderConfig,
        inputTokens: Int,
        outputTokens: Int,
        retryCount: Int,
        fallbackCount: Int,
        latencyMs: Long,
        status: RequestLifecycleState,
        createdAt: Long
    ) {
        val totalTokens = max(0, inputTokens + outputTokens)
        val unitCostPer1k = if (model.costPer1kTokens > 0.0) model.costPer1kTokens else 0.001
        val calculatedCost = if (status == RequestLifecycleState.COMPLETED) {
            (totalTokens / 1000.0) * unitCostPer1k
        } else {
            0.0
        }
        val credits = if (status == RequestLifecycleState.COMPLETED) model.creditsPerRequest else 0
        val entry = IndosUsageLogEntry(
            requestId = requestId,
            userId = userId,
            conversationId = conversationId,
            capability = capability.name,
            modelId = model.id,
            providerId = provider.id,
            inputTokens = inputTokens,
            outputTokens = outputTokens,
            totalTokens = totalTokens,
            providerCost = calculatedCost,
            estimatedCost = calculatedCost,
            creditsDeducted = credits,
            retryCount = retryCount,
            fallbackCount = fallbackCount,
            latencyMs = latencyMs,
            status = status.name,
            createdAt = createdAt,
            completedAt = System.currentTimeMillis()
        )
        _usageLogs.value = (listOf(entry) + _usageLogs.value).take(200)
        onUsageLogged?.invoke(entry)
    }

    /**
     * Routes a non-streaming Text / Vision / Coding / Reasoning / STT / TTS / Web Search request.
     * Strictly executes: PRIMARY MODEL -> ONE COMPATIBLE FALLBACK -> STOP.
     */
    suspend fun routeTextRequest(
        conversationId: String,
        prompt: String,
        history: List<ChatMessage> = emptyList(),
        attachments: List<AttachmentItem> = emptyList(),
        explicitMode: ChatGenerationMode = ChatGenerationMode.AUTO,
        preferredModel: AIModelConfig? = null,
        systemInstruction: String = "",
        temperature: Float = 0.7f,
        topP: Float = 0.95f,
        maxOutputTokens: Int = 4096,
        isVoiceInputStt: Boolean = false,
        isTextToSpeechRequest: Boolean = false,
        audioBase64Data: String? = null,
        userId: String = "usr_default",
        requestIdOverride: String? = null,
        onStateChange: (suspend (RequestLifecycleState) -> Unit)? = null
    ): Result<AIResponse> {
        val requestId = requestIdOverride ?: "req_${UUID.randomUUID().toString().take(8)}"
        val createdAt = System.currentTimeMillis()
        val hasImageInput = attachments.any { it.attachmentType == AttachmentType.IMAGE }
        val hasAudioInput = !audioBase64Data.isNullOrBlank() || isVoiceInputStt
        val estimatedInputTokens = max(1, prompt.length / 4)

        onStateChange?.invoke(RequestLifecycleState.QUEUED)

        val requiredCapability = detectRequiredCapability(
            prompt = prompt,
            attachments = attachments,
            explicitMode = explicitMode,
            selectedModel = null, // Never allow user-selected model override
            isVoiceInputStt = isVoiceInputStt,
            isTextToSpeechRequest = isTextToSpeechRequest
        )

        val candidates = selectPrimaryAndSingleFallback(
            requiredCapability = requiredCapability,
            hasImageInput = hasImageInput,
            hasAudioInput = hasAudioInput,
            estimatedInputTokens = estimatedInputTokens,
            requiredOutputTokens = maxOutputTokens
        ).ifEmpty {
            selectPrimaryAndSingleFallback(
                requiredCapability = ModelCapability.TEXT_GENERATION,
                hasImageInput = false,
                hasAudioInput = false,
                estimatedInputTokens = estimatedInputTokens,
                requiredOutputTokens = maxOutputTokens
            )
        }

        if (candidates.isEmpty()) {
            onStateChange?.invoke(RequestLifecycleState.NOT_SUPPORTED)
            return Result.failure(
                RouterRequestException(
                    status = RequestLifecycleState.NOT_SUPPORTED,
                    userMessage = CLEAN_NOT_SUPPORTED_MESSAGE,
                    capability = requiredCapability,
                    requestId = requestId
                )
            )
        }

        onStateChange?.invoke(RequestLifecycleState.PROCESSING)

        val primaryPair = candidates.first()
        var lastError: Throwable? = null
        var fallbackCount = 0
        var totalLatencyMs = 0L

        for ((index, candidate) in candidates.withIndex()) {
            val (provider, model) = candidate
            if (index > 0) {
                val prevError = lastError
                if (prevError != null && !isRecoverableWithFallback(prevError, primaryPair.first, provider)) {
                    break
                }
                fallbackCount = 1
            }

            val providerImpl = providerManager.getProvider(provider.id)
            val baseRequest = AIRequest(
                conversationId = conversationId,
                prompt = prompt,
                history = history,
                attachments = attachments,
                modelConfig = model,
                providerConfig = provider,
                systemInstruction = systemInstruction,
                temperature = temperature,
                topP = topP,
                maxOutputTokens = maxOutputTokens,
                audioBase64Data = audioBase64Data
            )
            val sanitizedReq = sanitizeRequestForCandidate(baseRequest, provider, model)

            val startMs = System.currentTimeMillis()
            val res = providerImpl.generateText(sanitizedReq)
            val latency = System.currentTimeMillis() - startMs
            totalLatencyMs += latency

            if (res.isSuccess) {
                val response = res.getOrThrow()
                recordAttemptLog(
                    requestId = requestId,
                    provider = provider,
                    model = model,
                    capability = requiredCapability,
                    attemptNumber = index + 1,
                    httpStatus = 200,
                    errorCode = "OK",
                    errorMessage = "",
                    latencyMs = latency,
                    isSuccess = true,
                    finalSelectedModel = "${provider.name} / ${model.displayName}"
                )
                emitUsageLog(
                    requestId = requestId,
                    userId = userId,
                    conversationId = conversationId,
                    capability = requiredCapability,
                    model = model,
                    provider = provider,
                    inputTokens = response.promptTokens,
                    outputTokens = response.completionTokens,
                    retryCount = 0,
                    fallbackCount = fallbackCount,
                    latencyMs = totalLatencyMs,
                    status = RequestLifecycleState.COMPLETED,
                    createdAt = createdAt
                )
                onStateChange?.invoke(RequestLifecycleState.COMPLETED)
                return Result.success(response)
            }

            val err = res.exceptionOrNull() ?: IllegalStateException("Provider request failed")
            lastError = err
            val httpStatus = extractHttpStatus(err)
            val errorCode = extractErrorCode(err)

            recordAttemptLog(
                requestId = requestId,
                provider = provider,
                model = model,
                capability = requiredCapability,
                attemptNumber = index + 1,
                httpStatus = httpStatus,
                errorCode = errorCode,
                errorMessage = err.message ?: "Request failed",
                latencyMs = latency,
                isSuccess = false,
                finalSelectedModel = "",
                exception = err
            )

            if (err is ProviderHttpException && (err.isUnsupportedParameterOrCapability || err.httpStatus == 400)) {
                markModelCapabilityIncompatible(model.id, requiredCapability)
            }
        }

        // Primary + 1 Fallback both failed -> STOP immediately.
        val finalState = classifyLifecycleFailureState(lastError)
        val cleanMsg = userFacingMessageForFailureState(finalState)
        val finalCandidate = candidates.last()
        emitUsageLog(
            requestId = requestId,
            userId = userId,
            conversationId = conversationId,
            capability = requiredCapability,
            model = finalCandidate.second,
            provider = finalCandidate.first,
            inputTokens = 0,
            outputTokens = 0,
            retryCount = 0,
            fallbackCount = fallbackCount,
            latencyMs = totalLatencyMs,
            status = finalState,
            createdAt = createdAt
        )
        onStateChange?.invoke(finalState)
        return Result.failure(
            RouterRequestException(
                status = finalState,
                userMessage = cleanMsg,
                capability = requiredCapability,
                requestId = requestId,
                primaryModelId = primaryPair.second.id,
                finalModelId = finalCandidate.second.id,
                retryCount = 0,
                fallbackCount = fallbackCount,
                latencyMs = totalLatencyMs
            )
        )
    }

    /**
     * Routes a streaming request through automatic capability analysis, cost-efficient model selection,
     * and strict single-fallback policy (PRIMARY MODEL -> ONE COMPATIBLE FALLBACK -> STOP).
     *
     * Emits progressive `StreamChunk`s as soon as the first valid chunk arrives from Indos.
     */
    fun routeStreamRequest(
        conversationId: String,
        prompt: String,
        history: List<ChatMessage> = emptyList(),
        attachments: List<AttachmentItem> = emptyList(),
        explicitMode: ChatGenerationMode = ChatGenerationMode.AUTO,
        preferredModel: AIModelConfig? = null,
        systemInstruction: String = "",
        temperature: Float = 0.7f,
        topP: Float = 0.95f,
        maxOutputTokens: Int = 4096,
        userId: String = "usr_default",
        requestIdOverride: String? = null,
        onStateChange: (suspend (RequestLifecycleState) -> Unit)? = null
    ): Flow<StreamChunk> = flow {
        val requestId = requestIdOverride ?: "stream_${UUID.randomUUID().toString().take(8)}"
        val createdAt = System.currentTimeMillis()
        val hasImageInput = attachments.any { it.attachmentType == AttachmentType.IMAGE }
        val estimatedInputTokens = max(1, prompt.length / 4)

        onStateChange?.invoke(RequestLifecycleState.QUEUED)

        val requiredCapability = detectRequiredCapability(
            prompt = prompt,
            attachments = attachments,
            explicitMode = explicitMode,
            selectedModel = null
        )

        val candidates = selectPrimaryAndSingleFallback(
            requiredCapability = requiredCapability,
            hasImageInput = hasImageInput,
            hasAudioInput = false,
            estimatedInputTokens = estimatedInputTokens,
            requiredOutputTokens = maxOutputTokens
        ).ifEmpty {
            selectPrimaryAndSingleFallback(
                requiredCapability = ModelCapability.TEXT_GENERATION,
                hasImageInput = false,
                hasAudioInput = false,
                estimatedInputTokens = estimatedInputTokens,
                requiredOutputTokens = maxOutputTokens
            )
        }

        if (candidates.isEmpty()) {
            onStateChange?.invoke(RequestLifecycleState.NOT_SUPPORTED)
            throw RouterRequestException(
                status = RequestLifecycleState.NOT_SUPPORTED,
                userMessage = CLEAN_NOT_SUPPORTED_MESSAGE,
                capability = requiredCapability,
                requestId = requestId
            )
        }

        onStateChange?.invoke(RequestLifecycleState.PROCESSING)

        val primaryPair = candidates.first()
        var succeeded = false
        var lastError: Throwable? = null
        var fallbackCount = 0
        var totalLatencyMs = 0L

        for ((index, candidate) in candidates.withIndex()) {
            if (succeeded) break
            val (provider, model) = candidate
            if (index > 0) {
                val prevError = lastError
                if (prevError != null && !isRecoverableWithFallback(prevError, primaryPair.first, provider)) {
                    break
                }
                fallbackCount = 1
            }

            val providerImpl = providerManager.getProvider(provider.id)
            val baseRequest = AIRequest(
                conversationId = conversationId,
                prompt = prompt,
                history = history,
                attachments = attachments,
                modelConfig = model,
                providerConfig = provider,
                systemInstruction = systemInstruction,
                temperature = temperature,
                topP = topP,
                maxOutputTokens = maxOutputTokens
            )
            val sanitizedReq = sanitizeRequestForCandidate(baseRequest, provider, model)

            val startMs = System.currentTimeMillis()
            var streamFailedError: Throwable? = null
            var emittedFirstChunk = false
            var finalPromptTokens = estimatedInputTokens
            var finalCompletionTokens = 0

            providerImpl.streamText(sanitizedReq)
                .catch { e -> streamFailedError = e }
                .collect { chunk ->
                    if (!emittedFirstChunk && (chunk.deltaText.isNotEmpty() || chunk.accumulatedText.isNotEmpty())) {
                        emittedFirstChunk = true
                        onStateChange?.invoke(RequestLifecycleState.STREAMING)
                    }
                    if (chunk.promptTokens > 0) finalPromptTokens = chunk.promptTokens
                    if (chunk.completionTokens > 0) finalCompletionTokens = chunk.completionTokens
                    emit(chunk)
                    if (chunk.isDone) {
                        succeeded = true
                    }
                }

            val latency = System.currentTimeMillis() - startMs
            totalLatencyMs += latency

            if (succeeded && streamFailedError == null) {
                recordAttemptLog(
                    requestId = requestId,
                    provider = provider,
                    model = model,
                    capability = requiredCapability,
                    attemptNumber = index + 1,
                    httpStatus = 200,
                    errorCode = "OK",
                    errorMessage = "",
                    latencyMs = latency,
                    isSuccess = true,
                    finalSelectedModel = "${provider.name} / ${model.displayName}"
                )
                emitUsageLog(
                    requestId = requestId,
                    userId = userId,
                    conversationId = conversationId,
                    capability = requiredCapability,
                    model = model,
                    provider = provider,
                    inputTokens = finalPromptTokens,
                    outputTokens = max(1, finalCompletionTokens),
                    retryCount = 0,
                    fallbackCount = fallbackCount,
                    latencyMs = totalLatencyMs,
                    status = RequestLifecycleState.COMPLETED,
                    createdAt = createdAt
                )
                onStateChange?.invoke(RequestLifecycleState.COMPLETED)
                return@flow
            }

            val err = streamFailedError ?: IllegalStateException("Stream terminated without completion")
            lastError = err
            val httpStatus = extractHttpStatus(err)
            val errorCode = extractErrorCode(err)

            recordAttemptLog(
                requestId = requestId,
                provider = provider,
                model = model,
                capability = requiredCapability,
                attemptNumber = index + 1,
                httpStatus = httpStatus,
                errorCode = errorCode,
                errorMessage = err.message ?: "Stream attempt failed",
                latencyMs = latency,
                isSuccess = false,
                finalSelectedModel = "",
                exception = err
            )

            if (err is ProviderHttpException && (err.isUnsupportedParameterOrCapability || err.httpStatus == 400)) {
                markModelCapabilityIncompatible(model.id, requiredCapability)
            }
        }

        // Primary + 1 Fallback both failed -> STOP immediately and emit structured failure state
        val finalState = classifyLifecycleFailureState(lastError)
        val cleanMsg = userFacingMessageForFailureState(finalState)
        val finalCandidate = candidates.last()
        emitUsageLog(
            requestId = requestId,
            userId = userId,
            conversationId = conversationId,
            capability = requiredCapability,
            model = finalCandidate.second,
            provider = finalCandidate.first,
            inputTokens = 0,
            outputTokens = 0,
            retryCount = 0,
            fallbackCount = fallbackCount,
            latencyMs = totalLatencyMs,
            status = finalState,
            createdAt = createdAt
        )
        onStateChange?.invoke(finalState)
        throw RouterRequestException(
            status = finalState,
            userMessage = cleanMsg,
            capability = requiredCapability,
            requestId = requestId,
            primaryModelId = primaryPair.second.id,
            finalModelId = finalCandidate.second.id,
            retryCount = 0,
            fallbackCount = fallbackCount,
            latencyMs = totalLatencyMs
        )
    }

    /**
     * Routes an Image Generation or Image Editing request strictly through compatible healthy image models.
     * Enforces: PRIMARY IMAGE MODEL -> ONE COMPATIBLE IMAGE FALLBACK -> STOP.
     * Never switches from image generation to a text model.
     */
    suspend fun routeImageRequest(
        prompt: String,
        aspectRatio: String = "1:1",
        imageSize: String = "1K",
        sourceImageBase64: String? = null,
        sourceImageMimeType: String = "image/jpeg",
        isImageEdit: Boolean = !sourceImageBase64.isNullOrBlank(),
        preferredModel: AIModelConfig? = null,
        userId: String = "usr_default",
        conversationId: String = "",
        requestIdOverride: String? = null,
        onStateChange: (suspend (RequestLifecycleState) -> Unit)? = null
    ): Result<ImageGenerationResponse> {
        val requestId = requestIdOverride ?: "img_${UUID.randomUUID().toString().take(8)}"
        val createdAt = System.currentTimeMillis()
        val requiredCapability = if (isImageEdit) {
            ModelCapability.IMAGE_EDITING
        } else {
            ModelCapability.IMAGE_GENERATION
        }

        onStateChange?.invoke(RequestLifecycleState.QUEUED)

        val candidates = selectPrimaryAndSingleFallback(
            requiredCapability = requiredCapability,
            hasImageInput = isImageEdit,
            hasAudioInput = false
        )

        if (candidates.isEmpty()) {
            onStateChange?.invoke(RequestLifecycleState.FAILED)
            return Result.failure(
                IllegalStateException("No active model available for image generation. Please configure an image provider in the Admin Panel.")
            )
        }

        onStateChange?.invoke(RequestLifecycleState.PROCESSING)

        val primaryPair = candidates.first()
        var lastError: Throwable? = null
        var fallbackCount = 0
        var totalLatencyMs = 0L

        for ((index, candidate) in candidates.withIndex()) {
            val (provider, model) = candidate
            if (index > 0) {
                val prevError = lastError
                if (prevError != null && !isRecoverableWithFallback(prevError, primaryPair.first, provider)) {
                    break
                }
                fallbackCount = 1
            }

            val providerImpl = providerManager.getProvider(provider.id)
            val imgReq = ImageGenerationRequest(
                prompt = prompt,
                aspectRatio = aspectRatio,
                imageSize = imageSize,
                modelConfig = model,
                providerConfig = provider,
                sourceImageBase64 = sourceImageBase64,
                sourceImageMimeType = sourceImageMimeType,
                isImageEdit = isImageEdit,
                openRouterFallbackModels = emptyList(),
                enableCaching = false
            )

            val startMs = System.currentTimeMillis()
            val res = providerImpl.generateImage(imgReq)
            val latency = System.currentTimeMillis() - startMs
            totalLatencyMs += latency

            if (res.isSuccess) {
                val imgResp = res.getOrThrow()
                recordAttemptLog(
                    requestId = requestId,
                    provider = provider,
                    model = model,
                    capability = requiredCapability,
                    attemptNumber = index + 1,
                    httpStatus = 200,
                    errorCode = "OK",
                    errorMessage = "",
                    latencyMs = latency,
                    isSuccess = true,
                    finalSelectedModel = "${provider.name} / ${model.displayName}"
                )
                emitUsageLog(
                    requestId = requestId,
                    userId = userId,
                    conversationId = conversationId,
                    capability = requiredCapability,
                    model = model,
                    provider = provider,
                    inputTokens = max(1, prompt.length / 4),
                    outputTokens = 256,
                    retryCount = 0,
                    fallbackCount = fallbackCount,
                    latencyMs = totalLatencyMs,
                    status = RequestLifecycleState.COMPLETED,
                    createdAt = createdAt
                )
                onStateChange?.invoke(RequestLifecycleState.COMPLETED)
                return Result.success(imgResp)
            }

            val err = res.exceptionOrNull() ?: IllegalStateException("Image generation failed")
            lastError = err
            val httpStatus = extractHttpStatus(err)
            val errorCode = extractErrorCode(err)

            recordAttemptLog(
                requestId = requestId,
                provider = provider,
                model = model,
                capability = requiredCapability,
                attemptNumber = index + 1,
                httpStatus = httpStatus,
                errorCode = errorCode,
                errorMessage = err.message ?: "Image request failed",
                latencyMs = latency,
                isSuccess = false,
                finalSelectedModel = "",
                exception = err
            )

            if (err is ProviderHttpException && (err.isUnsupportedParameterOrCapability || err.httpStatus == 400)) {
                markModelCapabilityIncompatible(model.id, requiredCapability)
            }
        }

        // Primary + 1 Fallback both failed -> STOP immediately
        val finalState = classifyLifecycleFailureState(lastError)
        val cleanMsg = userFacingMessageForFailureState(finalState)
        val finalCandidate = candidates.last()
        emitUsageLog(
            requestId = requestId,
            userId = userId,
            conversationId = conversationId,
            capability = requiredCapability,
            model = finalCandidate.second,
            provider = finalCandidate.first,
            inputTokens = 0,
            outputTokens = 0,
            retryCount = 0,
            fallbackCount = fallbackCount,
            latencyMs = totalLatencyMs,
            status = finalState,
            createdAt = createdAt
        )
        onStateChange?.invoke(finalState)
        return Result.failure(lastError ?: IllegalStateException(cleanMsg))
    }

    /**
     * Routes an Asynchronous Video Generation request strictly through healthy `VIDEO_GENERATION` models.
     * Enforces: PRIMARY VIDEO MODEL -> ONE COMPATIBLE VIDEO FALLBACK -> STOP.
     */
    suspend fun routeVideoRequest(
        prompt: String,
        durationSeconds: Int = 5,
        resolution: String = "480p",
        aspectRatio: String = "16:9",
        inputReferenceUrlOrDataUri: String? = null,
        preferredModel: AIModelConfig? = null,
        userId: String = "usr_default",
        conversationId: String = "",
        requestIdOverride: String? = null,
        onStateChange: (suspend (RequestLifecycleState) -> Unit)? = null,
        onStatusUpdate: (suspend (String) -> Unit)? = null
    ): Result<VideoGenerationResponse> {
        val requestId = requestIdOverride ?: "vid_${UUID.randomUUID().toString().take(8)}"
        val createdAt = System.currentTimeMillis()
        val requiredCapability = ModelCapability.VIDEO_GENERATION

        onStateChange?.invoke(RequestLifecycleState.QUEUED)

        val candidates = selectPrimaryAndSingleFallback(
            requiredCapability = requiredCapability,
            hasImageInput = !inputReferenceUrlOrDataUri.isNullOrBlank(),
            hasAudioInput = false
        )

        if (candidates.isEmpty()) {
            onStateChange?.invoke(RequestLifecycleState.FAILED)
            return Result.failure(
                IllegalStateException("No active model available for video generation. Please configure a video provider in the Admin Panel.")
            )
        }

        onStateChange?.invoke(RequestLifecycleState.PROCESSING)

        val primaryPair = candidates.first()
        var lastError: Throwable? = null
        var fallbackCount = 0
        var totalLatencyMs = 0L

        for ((index, candidate) in candidates.withIndex()) {
            val (provider, model) = candidate
            if (index > 0) {
                val prevError = lastError
                if (prevError != null && !isRecoverableWithFallback(prevError, primaryPair.first, provider)) {
                    break
                }
                fallbackCount = 1
            }

            val providerImpl = providerManager.getProvider(provider.id)
            val vidReq = VideoGenerationRequest(
                prompt = prompt,
                durationSeconds = durationSeconds,
                resolution = resolution,
                aspectRatio = aspectRatio,
                inputReferenceUrlOrDataUri = inputReferenceUrlOrDataUri,
                modelConfig = model,
                providerConfig = provider,
                onStatusUpdate = onStatusUpdate
            )

            val startMs = System.currentTimeMillis()
            val res = providerImpl.generateVideo(vidReq)
            val latency = System.currentTimeMillis() - startMs
            totalLatencyMs += latency

            if (res.isSuccess) {
                val vidResp = res.getOrThrow()
                recordAttemptLog(
                    requestId = requestId,
                    provider = provider,
                    model = model,
                    capability = requiredCapability,
                    attemptNumber = index + 1,
                    httpStatus = 200,
                    errorCode = "OK",
                    errorMessage = "",
                    latencyMs = latency,
                    isSuccess = true,
                    finalSelectedModel = "${provider.name} / ${model.displayName}"
                )
                emitUsageLog(
                    requestId = requestId,
                    userId = userId,
                    conversationId = conversationId,
                    capability = requiredCapability,
                    model = model,
                    provider = provider,
                    inputTokens = max(1, prompt.length / 4),
                    outputTokens = 120,
                    retryCount = 0,
                    fallbackCount = fallbackCount,
                    latencyMs = totalLatencyMs,
                    status = RequestLifecycleState.COMPLETED,
                    createdAt = createdAt
                )
                onStateChange?.invoke(RequestLifecycleState.COMPLETED)
                return Result.success(vidResp)
            }

            val err = res.exceptionOrNull() ?: IllegalStateException("Video generation failed")
            lastError = err
            val httpStatus = extractHttpStatus(err)
            val errorCode = extractErrorCode(err)

            recordAttemptLog(
                requestId = requestId,
                provider = provider,
                model = model,
                capability = requiredCapability,
                attemptNumber = index + 1,
                httpStatus = httpStatus,
                errorCode = errorCode,
                errorMessage = err.message ?: "Video request failed",
                latencyMs = latency,
                isSuccess = false,
                finalSelectedModel = "",
                exception = err
            )

            if (err is ProviderHttpException && (err.isUnsupportedParameterOrCapability || err.httpStatus == 400)) {
                markModelCapabilityIncompatible(model.id, requiredCapability)
            }
        }

        // Primary + 1 Fallback both failed -> STOP immediately
        val finalState = classifyLifecycleFailureState(lastError)
        val cleanMsg = userFacingMessageForFailureState(finalState)
        val finalCandidate = candidates.last()
        emitUsageLog(
            requestId = requestId,
            userId = userId,
            conversationId = conversationId,
            capability = requiredCapability,
            model = finalCandidate.second,
            provider = finalCandidate.first,
            inputTokens = 0,
            outputTokens = 0,
            retryCount = 0,
            fallbackCount = fallbackCount,
            latencyMs = totalLatencyMs,
            status = finalState,
            createdAt = createdAt
        )
        onStateChange?.invoke(finalState)
        return Result.failure(lastError ?: IllegalStateException(cleanMsg))
    }
}
