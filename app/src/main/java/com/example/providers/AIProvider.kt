package com.example.providers

import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.AttachmentItem
import com.example.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

enum class ProviderCapability {
    TEXT_GENERATION,
    STREAMING,
    IMAGE_UNDERSTANDING,
    TOOL_CALLING,
    FILE_INPUT,
    IMAGE_GENERATION,
    IMAGE_EDITING,
    SPEECH_TO_TEXT,
    TEXT_TO_SPEECH,
    AUDIO_CONVERSATION,
    REASONING,
    WEB_SEARCH,
    STRUCTURED_OUTPUT,
    VIDEO_GENERATION
}

data class AIRequest(
    val conversationId: String,
    val prompt: String,
    val history: List<ChatMessage> = emptyList(),
    val attachments: List<AttachmentItem> = emptyList(),
    val modelConfig: AIModelConfig,
    val providerConfig: AIProviderConfig,
    val systemInstruction: String = "Respond naturally and directly to the user's message in the same language they use. Keep replies concise for casual or short messages, and detailed when asked complex or technical questions.",
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 4096,
    val enableThinking: Boolean = false,
    val structuredJsonSchema: String? = null,
    val enableTools: Boolean = false,
    val authHeaderToken: String? = null,
    val openRouterFallbackModels: List<String> = emptyList(),
    val audioBase64Data: String? = null,
    val audioMimeType: String = "audio/wav",
    val enableCaching: Boolean = false
)

data class AIResponse(
    val text: String,
    val thinkingText: String? = null,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val providerId: String,
    val modelId: String,
    val usedSecureProxy: Boolean = true,
    val functionCallName: String? = null,
    val functionCallArgsJson: String? = null,
    val audioBase64Output: String? = null
)

data class StreamChunk(
    val deltaText: String,
    val accumulatedText: String,
    val thinkingDelta: String? = null,
    val isDone: Boolean = false,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0
)

data class ImageGenerationRequest(
    val prompt: String,
    val aspectRatio: String = "1:1",
    val imageSize: String = "1K",
    val modelConfig: AIModelConfig,
    val providerConfig: AIProviderConfig,
    val authHeaderToken: String? = null,
    val sourceImageBase64: String? = null,
    val sourceImageMimeType: String = "image/jpeg",
    val isImageEdit: Boolean = false,
    val openRouterFallbackModels: List<String> = emptyList(),
    val enableCaching: Boolean = false,
    val testOnlyJobCreation: Boolean = false
)

data class ImageGenerationResponse(
    val imageBase64OrUrl: String,
    val isBase64: Boolean,
    val captionText: String,
    val providerId: String,
    val modelId: String,
    val creditsUsed: Int
)

data class VideoGenerationRequest(
    val prompt: String,
    val durationSeconds: Int = 5,
    val resolution: String = "480p",
    val aspectRatio: String = "16:9",
    val inputReferenceUrlOrDataUri: String? = null,
    val modelConfig: AIModelConfig,
    val providerConfig: AIProviderConfig,
    val onStatusUpdate: (suspend (String) -> Unit)? = null,
    val testOnlyJobCreation: Boolean = false,
    val enableCaching: Boolean = false
)

data class VideoGenerationResponse(
    val jobId: String,
    val status: String,
    val videoUrl: String,
    val localFilePath: String,
    val previewFrameBase64: String = "",
    val durationSeconds: Int,
    val resolution: String,
    val aspectRatio: String,
    val providerId: String,
    val modelId: String,
    val creditsUsed: Int
)

/**
 * Core provider abstraction allowing Indos (`https://api.indos.tech/v1`)
 * and compatible endpoints to operate under a unified AI Gateway.
 */
interface AIProvider {
    val providerId: String
    val providerName: String

    fun supportsCapability(capability: ProviderCapability, model: AIModelConfig): Boolean

    suspend fun generateText(request: AIRequest): Result<AIResponse>

    fun streamText(request: AIRequest): Flow<StreamChunk>

    suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResponse>

    suspend fun generateVideo(request: VideoGenerationRequest): Result<VideoGenerationResponse> =
        Result.failure(UnsupportedOperationException("Video generation is not supported by $providerName"))

    suspend fun discoverModels(providerConfig: AIProviderConfig): Result<List<AIModelConfig>> =
        Result.success(emptyList())
}
