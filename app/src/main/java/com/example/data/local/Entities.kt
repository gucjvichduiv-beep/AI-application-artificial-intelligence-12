package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AppNotification
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.AuditLog
import com.example.domain.model.ChatMessage
import com.example.domain.model.Conversation
import com.example.domain.model.FeatureFlag
import com.example.domain.model.GeneratedImageItem
import com.example.domain.model.GeneratedVideoData
import com.example.domain.model.GeneratedVideoItem
import com.example.domain.model.MessageRole
import com.example.domain.model.NotificationCategory
import com.example.domain.model.ProductCatalogCardItem
import com.example.domain.model.SyncStatus
import com.example.domain.model.UsageRecord
import com.example.domain.model.UserRole
import com.example.domain.model.WebSourceCardItem
import com.example.domain.model.YouTubeVideoCardItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["userId", "updatedAt"]),
        Index(value = ["userId", "isPinned", "isArchived"])
    ]
)
data class ConversationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val selectedModelId: String,
    val providerId: String,
    val messageCount: Int = 0,
    val lastMessagePreview: String = "",
    val totalTokens: Int = 0,
    val estimatedCredits: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val syncStatus: String = "SYNCED",
    val draftText: String = ""
) {
    fun toDomain(): Conversation = Conversation(
        id = id,
        userId = userId,
        title = title,
        createdAt = createdAt,
        updatedAt = updatedAt,
        selectedModelId = selectedModelId,
        providerId = providerId,
        messageCount = messageCount,
        lastMessagePreview = lastMessagePreview,
        totalTokens = totalTokens,
        estimatedCredits = estimatedCredits,
        isPinned = isPinned,
        isArchived = isArchived,
        syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
        draftText = draftText
    )
}

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["conversationId", "createdAt"]),
        Index(value = ["userId"])
    ]
)
data class MessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val userId: String,
    val role: String,
    val content: String,
    val modelId: String,
    val providerId: String,
    val tokenCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val thinkingText: String? = null,
    val generatedImageUrl: String? = null,
    val generatedImagePrompt: String? = null,
    val generatedImageAspectRatio: String? = null,
    val generatedVideoJson: String? = null,
    val taskIntent: String? = null,
    val codeLanguage: String? = null,
    val sourcesJson: String? = null,
    val productsJson: String? = null,
    val videosJson: String? = null,
    val searchStatusNotice: String? = null,
    val isLoadingSearchCards: Boolean = false,
    val marketingTaskJson: String? = null
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        userId = userId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.USER),
        content = content,
        modelId = modelId,
        providerId = providerId,
        tokenCount = tokenCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isStreaming = isStreaming,
        isError = isError,
        thinkingText = thinkingText,
        generatedImageUrl = generatedImageUrl?.takeIf { it.isNotBlank() },
        generatedImagePrompt = generatedImagePrompt,
        generatedImageAspectRatio = generatedImageAspectRatio,
        generatedVideo = parseGeneratedVideoJson(generatedVideoJson),
        taskIntent = taskIntent,
        codeLanguage = codeLanguage,
        sources = parseSourcesJson(sourcesJson),
        products = parseProductsJson(productsJson),
        youtubeVideos = parseVideosJson(videosJson),
        searchStatusNotice = searchStatusNotice,
        isLoadingSearchCards = isLoadingSearchCards,
        marketingTask = marketingTaskJson?.let { com.example.domain.marketing.MarketingTaskState.fromJson(it) }
    )

    companion object {
        fun serializeGeneratedVideo(video: GeneratedVideoData): String {
            return JSONObject()
                .put("id", video.id)
                .put("prompt", video.prompt)
                .put("durationSeconds", video.durationSeconds)
                .put("aspectRatio", video.aspectRatio)
                .put("resolution", video.resolution)
                .put("fps", video.fps)
                .put("style", video.style)
                .put("thumbnailBase64", video.thumbnailBase64)
                .put("videoUrl", video.videoUrl)
                .put("localFilePath", video.localFilePath)
                .put("jobId", video.jobId)
                .put("modelId", video.modelId)
                .put("status", video.status)
                .put("isImageToVideo", video.isImageToVideo)
                .put("sourceImagePromptOrBase64", video.sourceImagePromptOrBase64 ?: "")
                .put("motionDescription", video.motionDescription)
                .put("createdAt", video.createdAt)
                .toString()
        }

        fun parseGeneratedVideoJson(json: String?): GeneratedVideoData? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                val prompt = o.optString("prompt")
                if (prompt.isBlank()) return null
                GeneratedVideoData(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    prompt = prompt,
                    durationSeconds = o.optInt("durationSeconds", 5),
                    aspectRatio = o.optString("aspectRatio", "16:9"),
                    resolution = o.optString("resolution", "480p"),
                    fps = o.optInt("fps", 24),
                    style = o.optString("style", "Cinematic HD"),
                    thumbnailBase64 = o.optString("thumbnailBase64", ""),
                    videoUrl = o.optString("videoUrl", ""),
                    localFilePath = o.optString("localFilePath", ""),
                    jobId = o.optString("jobId", ""),
                    modelId = o.optString("modelId", "xai/grok-imagine-video-1.5"),
                    status = o.optString("status", "completed"),
                    isImageToVideo = o.optBoolean("isImageToVideo", false),
                    sourceImagePromptOrBase64 = o.optString("sourceImagePromptOrBase64").ifBlank { null },
                    motionDescription = o.optString("motionDescription", "Smooth cinematic camera motion"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }.getOrNull()
        }
        fun serializeSources(items: List<WebSourceCardItem>): String {
            val arr = JSONArray()
            items.forEach { s ->
                arr.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("title", s.title)
                        .put("domain", s.domain)
                        .put("description", s.description)
                        .put("url", s.url)
                        .put("faviconUrl", s.faviconUrl)
                        .put("bannerImageUrl", s.bannerImageUrl)
                )
            }
            return arr.toString()
        }

        fun parseSourcesJson(json: String?): List<WebSourceCardItem> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        if (url.isNotBlank()) {
                            add(
                                WebSourceCardItem(
                                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    title = o.optString("title"),
                                    domain = o.optString("domain"),
                                    description = o.optString("description"),
                                    url = url,
                                    faviconUrl = o.optString("faviconUrl"),
                                    bannerImageUrl = o.optString("bannerImageUrl")
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun serializeProducts(items: List<ProductCatalogCardItem>): String {
            val arr = JSONArray()
            items.forEach { p ->
                arr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("price", p.price)
                        .put("storeName", p.storeName)
                        .put("rating", p.rating)
                        .put("reviewCount", p.reviewCount)
                        .put("shortInfo", p.shortInfo)
                        .put("imageUrl", p.imageUrl)
                        .put("productUrl", p.productUrl)
                )
            }
            return arr.toString()
        }

        fun parseProductsJson(json: String?): List<ProductCatalogCardItem> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val productUrl = o.optString("productUrl")
                        if (productUrl.isNotBlank()) {
                            add(
                                ProductCatalogCardItem(
                                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    name = o.optString("name"),
                                    price = o.optString("price"),
                                    storeName = o.optString("storeName"),
                                    rating = o.optString("rating"),
                                    reviewCount = o.optString("reviewCount"),
                                    shortInfo = o.optString("shortInfo"),
                                    imageUrl = o.optString("imageUrl"),
                                    productUrl = productUrl
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun serializeVideos(items: List<YouTubeVideoCardItem>): String {
            val arr = JSONArray()
            items.forEach { v ->
                arr.put(
                    JSONObject()
                        .put("id", v.id)
                        .put("videoId", v.videoId)
                        .put("title", v.title)
                        .put("channelName", v.channelName)
                        .put("duration", v.duration)
                        .put("thumbnailUrl", v.thumbnailUrl)
                        .put("videoUrl", v.videoUrl)
                )
            }
            return arr.toString()
        }

        fun parseVideosJson(json: String?): List<YouTubeVideoCardItem> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val videoUrl = o.optString("videoUrl")
                        if (videoUrl.isNotBlank()) {
                            add(
                                YouTubeVideoCardItem(
                                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    videoId = o.optString("videoId"),
                                    title = o.optString("title"),
                                    channelName = o.optString("channelName"),
                                    duration = o.optString("duration"),
                                    thumbnailUrl = o.optString("thumbnailUrl"),
                                    videoUrl = videoUrl
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

@Entity(
    tableName = "attachments",
    indices = [
        Index(value = ["messageId"]),
        Index(value = ["conversationId"]),
        Index(value = ["userId"])
    ]
)
data class AttachmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val messageId: String = "",
    val conversationId: String = "",
    val userId: String,
    val name: String,
    val uriString: String,
    val mimeType: String,
    val sizeBytes: Long,
    val attachmentType: String,
    val extractedTextPreview: String? = null,
    val base64Data: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): AttachmentItem = AttachmentItem(
        id = id,
        name = name,
        uri = uriString,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        attachmentType = runCatching { AttachmentType.valueOf(attachmentType) }.getOrDefault(AttachmentType.FILE),
        extractedPreview = extractedTextPreview,
        base64Data = base64Data
    )
}

@Entity(
    tableName = "providers",
    indices = [Index(value = ["priority"])]
)
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val providerType: String,
    val baseUrl: String,
    val isEnabled: Boolean = true,
    val requiresSecureProxy: Boolean = false,
    val supportsStreaming: Boolean = true,
    val supportsVision: Boolean = true,
    val supportsImageGen: Boolean = true,
    val supportsTools: Boolean = true,
    val priority: Int = 1,
    val timeoutSeconds: Int = 60,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "models",
    indices = [Index(value = ["providerId"])]
)
data class ModelEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val providerName: String,
    val displayName: String,
    val modelIdentifier: String,
    val description: String,
    val tier: String,
    val contextWindowTokens: Int = 128000,
    val creditsPerRequest: Int = 1,
    val supportsStreaming: Boolean = true,
    val supportsVision: Boolean = true,
    val supportsImageGeneration: Boolean = true,
    val supportsFunctionCalling: Boolean = true,
    val supportsStructuredOutput: Boolean = true,
    val supportsFileInput: Boolean = true,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "usage_records",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class UsageRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val conversationId: String,
    val providerId: String,
    val modelId: String,
    val requestType: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val imagesGenerated: Int = 0,
    val filesProcessed: Int = 0,
    val voiceSeconds: Int = 0,
    val creditsUsed: Int,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): UsageRecord = UsageRecord(
        id = id,
        userId = userId,
        conversationId = conversationId,
        providerId = providerId,
        modelId = modelId,
        requestType = requestType,
        promptTokens = promptTokens,
        completionTokens = completionTokens,
        imagesGenerated = imagesGenerated,
        filesProcessed = filesProcessed,
        voiceSeconds = voiceSeconds,
        creditsUsed = creditsUsed,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val body: String,
    val category: String = "GENERAL",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): AppNotification = AppNotification(
        id = id,
        userId = userId,
        title = title,
        body = body,
        category = runCatching { NotificationCategory.valueOf(category) }.getOrDefault(NotificationCategory.GENERAL),
        isRead = isRead,
        createdAt = createdAt
    )
}

@Entity(tableName = "feature_flags")
data class FeatureFlagEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val key: String,
    val name: String,
    val description: String,
    val isEnabled: Boolean = true,
    val minRole: String = "USER",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): FeatureFlag = FeatureFlag(
        id = id,
        key = key,
        name = name,
        description = description,
        isEnabled = isEnabled,
        minRole = runCatching { UserRole.valueOf(minRole) }.getOrDefault(UserRole.USER),
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val action: String,
    val category: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): AuditLog = AuditLog(
        id = id,
        userId = userId,
        action = action,
        category = category,
        details = details,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "recent_searches",
    indices = [Index(value = ["userId", "searchedAt"])]
)
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val userId: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "generated_images",
    indices = [Index(value = ["createdAt"])]
)
data class GeneratedImageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val aspectRatio: String = "1:1",
    val providerId: String = "provider_google",
    val modelId: String = "model_gemini_flash_image",
    val imageUriOrBase64: String,
    val isBase64: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): GeneratedImageItem = GeneratedImageItem(
        id = id,
        prompt = prompt,
        aspectRatio = aspectRatio,
        providerId = providerId,
        modelId = modelId,
        imageUriOrBase64 = imageUriOrBase64,
        isBase64 = isBase64,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "generated_videos",
    indices = [Index(value = ["createdAt"])]
)
data class GeneratedVideoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val durationSeconds: Int = 8,
    val aspectRatio: String = "16:9",
    val resolution: String = "1080p",
    val fps: Int = 24,
    val style: String = "Cinematic 4K",
    val thumbnailBase64: String = "",
    val previewFrameBase64: String = "",
    val videoUrl: String = "",
    val localFilePath: String = "",
    val providerId: String = "",
    val modelId: String = "",
    val isImageToVideo: Boolean = false,
    val sourceImagePrompt: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): GeneratedVideoItem = GeneratedVideoItem(
        id = id,
        prompt = prompt,
        durationSeconds = durationSeconds,
        aspectRatio = aspectRatio,
        resolution = resolution,
        fps = fps,
        style = style,
        thumbnailBase64 = thumbnailBase64.ifBlank { previewFrameBase64 },
        previewFrameBase64 = previewFrameBase64.ifBlank { thumbnailBase64 },
        videoUrl = videoUrl,
        localFilePath = localFilePath,
        providerId = providerId,
        modelId = modelId,
        isImageToVideo = isImageToVideo,
        sourceImagePrompt = sourceImagePrompt,
        createdAt = createdAt
    )
}
