package com.example.domain.model

import java.util.UUID

enum class UserRole(val displayName: String) {
    USER("User"),
    MODERATOR("Moderator"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin")
}

enum class SubscriptionPlan(
    val displayName: String,
    val dailyCredits: Int,
    val monthlyCredits: Int,
    val maxFileSizeMb: Int,
    val allowedModels: List<String>,
    val amountInr: Int = 0,
    val priceText: String = "Free"
) {
    FREE("Free", 50, 1500, 15, listOf("model_provider_indos_openai_gpt_5_5", "model_provider_indos_gemini_gemini_3_8_flash", "model_provider_indos_Deepseek_deepseek_v4_flash"), 0, "₹0 / month"),
    GO("Go", 250, 7500, 50, listOf("model_provider_indos_openai_gpt_5_5", "model_provider_indos_anthropic_claude_sonnet_5", "model_provider_indos_Deepseek_deepseek_v4_pro"), 399, "₹399 / month"),
    PLUS("Plus", 1000, 30000, 100, listOf("all"), 1999, "₹1,999 / month"),
    PRO("Pro", 2500, 75000, 250, listOf("all"), 1999, "₹1,999 / month"),
    ENTERPRISE("Enterprise Ultra", 5000, 150000, 500, listOf("all"), 2499, "₹2,499 / month")
}

data class SubscriptionPlanConfig(
    val id: String,
    val planCode: String,
    val title: String,
    val subtitle: String,
    val priceDisplay: String,
    val amountInr: Int,
    val billingPeriodText: String = "/ month",
    val ctaButtonText: String,
    val ctaButtonIconType: String = "CHEVRON_RIGHT", // "CHEVRON_RIGHT" or "ARROW_OUTWARD"
    val everythingInPrefix: String = "",
    val features: List<String>,
    val footerLine1: String = "",
    val footerLine1LinkText: String = "",
    val footerLine1LinkUrl: String = "",
    val footerLine2: String = "",
    val footerLine2LinkText: String = "",
    val footerLine2LinkUrl: String = "",
    val dailyCredits: Int = 100,
    val monthlyCredits: Int = 3000,
    val dailyChatLimit: Int = -1, // -1 = Unlimited
    val monthlyChatLimit: Int = -1, // -1 = Unlimited
    val dailyImageLimit: Int = 15,
    val monthlyImageLimit: Int = 300,
    val dailyVideoLimit: Int = 3,
    val monthlyVideoLimit: Int = 50,
    val dailyStorageLimitMb: Long = 100L,
    val monthlyStorageLimitMb: Long = 2000L,
    val maxUploadFileCount: Int = 30,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0
)

data class UserStorageQuotaInfo(
    val usedBytes: Long = 0L,
    val usedMb: Double = 0.0,
    val dailyLimitMb: Long = 100L,
    val monthlyLimitMb: Long = 2000L,
    val remainingMb: Double = 2000.0,
    val usagePercentage: Float = 0f,
    val dailyUploadsCount: Int = 0,
    val dailyUploadsLimit: Int = 30,
    val monthlyUploadsCount: Int = 0,
    val dailyChatsCount: Int = 0,
    val dailyChatsLimit: Int = -1,
    val dailyImagesCount: Int = 0,
    val dailyImagesLimit: Int = 15,
    val dailyVideosCount: Int = 0,
    val dailyVideosLimit: Int = 3,
    val currentPlanTitle: String = "Free"
)

fun defaultSubscriptionPlanConfigs(): List<SubscriptionPlanConfig> = listOf(
    SubscriptionPlanConfig(
        id = "plan_free",
        planCode = "FREE",
        title = "Free",
        subtitle = "Best for trying out Aether AI",
        priceDisplay = "₹0",
        amountInr = 0,
        billingPeriodText = "/ month",
        ctaButtonText = "Get Free",
        ctaButtonIconType = "CHEVRON_RIGHT",
        everythingInPrefix = "",
        features = listOf(
            "Unlimited text chats with Aether AI",
            "Limited messages with uploads",
            "Limited image creation",
            "Limited voice chats",
            "Limited deep research",
            "Limited memory and context",
            "Limited Codex access",
            "Limited Aether AI Work access on desktop"
        ),
        footerLine1 = "Have an existing plan? See ",
        footerLine1LinkText = "billing help",
        footerLine1LinkUrl = "https://aetherai.com/help",
        footerLine2 = "Unlimited text chats subject to abuse guardrails. ",
        footerLine2LinkText = "Learn more",
        footerLine2LinkUrl = "https://aetherai.com/policies",
        dailyCredits = 50,
        monthlyCredits = 1500,
        isEnabled = true,
        sortOrder = 0
    ),
    SubscriptionPlanConfig(
        id = "plan_go",
        planCode = "GO",
        title = "Go",
        subtitle = "Best for longer conversations",
        priceDisplay = "₹399",
        amountInr = 399,
        billingPeriodText = "/ month",
        ctaButtonText = "Get Go",
        ctaButtonIconType = "ARROW_OUTWARD",
        everythingInPrefix = "Everything in Free and:",
        features = listOf(
            "More messages with tools",
            "More uploads",
            "More image creation",
            "More voice chats",
            "Longer memory"
        ),
        footerLine1 = "This plan may include ads. ",
        footerLine1LinkText = "Learn more",
        footerLine1LinkUrl = "https://aetherai.com/policies",
        footerLine2 = "Unlimited text chats subject to abuse guardrails. ",
        footerLine2LinkText = "Learn more",
        footerLine2LinkUrl = "https://aetherai.com/policies",
        dailyCredits = 250,
        monthlyCredits = 7500,
        isEnabled = true,
        sortOrder = 1
    ),
    SubscriptionPlanConfig(
        id = "plan_plus",
        planCode = "PLUS",
        title = "Plus",
        subtitle = "Best for advanced work and productivity",
        priceDisplay = "₹1,999",
        amountInr = 1999,
        billingPeriodText = "/ month",
        ctaButtonText = "Get Plus",
        ctaButtonIconType = "CHEVRON_RIGHT",
        everythingInPrefix = "Everything in Go and:",
        features = listOf(
            "Advanced reasoning models with Aether AI",
            "Expanded messages and uploads",
            "More complex and accurate image creation",
            "Expanded voice chats and video sharing",
            "Deep research and agentic tools",
            "Expanded memory and context window",
            "Full Codex and Aether AI Work access"
        ),
        footerLine1 = "Have an existing plan? See ",
        footerLine1LinkText = "billing help",
        footerLine1LinkUrl = "https://aetherai.com/help",
        footerLine2 = "Unlimited text chats subject to abuse guardrails. ",
        footerLine2LinkText = "Learn more",
        footerLine2LinkUrl = "https://aetherai.com/policies",
        dailyCredits = 1000,
        monthlyCredits = 30000,
        isEnabled = true,
        sortOrder = 2
    )
)

enum class AuthMethod {
    EMAIL_PASSWORD,
    GOOGLE_OAUTH,
    APPLE_OAUTH,
    ANONYMOUS_GUEST
}

data class ParentalConsentRecord(
    val parentFullName: String,
    val parentEmail: String,
    val parentPhone: String,
    val relationship: String = "Parent", // "Parent" or "Legal Guardian"
    val verificationMethod: String = "OTP_VERIFIED", // "OTP_VERIFIED", "DIGILOCKER", "GOVT_ID_DECLARATION"
    val statutoryDeclarationAccepted: Boolean = true,
    val verifiedAt: Long = System.currentTimeMillis(),
    val verificationReferenceId: String = "VPC-${System.currentTimeMillis().toString().takeLast(6)}"
)

enum class DpdpConsentStatus {
    ACTIVE,
    WITHDRAWN,
    PENDING_VERIFICATION
}

data class DpdpConsentItem(
    val scopeId: String,
    val title: String,
    val purpose: String,
    val isMandatory: Boolean,
    val isGranted: Boolean,
    val thirdPartiesInvolved: List<String> = emptyList()
)

data class DpdpConsentAuditRecord(
    val id: String = "cns_${System.currentTimeMillis()}",
    val userId: String,
    val userEmail: String,
    val isMinor: Boolean,
    val age: Int,
    val consentStatus: DpdpConsentStatus = DpdpConsentStatus.ACTIVE,
    val grantedAt: Long = System.currentTimeMillis(),
    val withdrawnAt: Long? = null,
    val items: List<DpdpConsentItem> = emptyList(),
    val parentConsent: ParentalConsentRecord? = null,
    val noticeVersion: String = "DPDP-2023-V2.1",
    val ipHash: String = "device_keystore_signed"
)

enum class DataPrincipalRequestType {
    ACCESS_SUMMARY,
    CORRECTION,
    ERASURE,
    NOMINATION
}

enum class DataPrincipalRequestStatus {
    PENDING,
    UNDER_REVIEW,
    FULFILLED,
    REJECTED
}

data class DataPrincipalRequest(
    val id: String = "dpr_${System.currentTimeMillis()}",
    val userId: String,
    val userEmail: String,
    val requestType: DataPrincipalRequestType,
    val details: String,
    val requestedAt: Long = System.currentTimeMillis(),
    val status: DataPrincipalRequestStatus = DataPrincipalRequestStatus.PENDING,
    val resolutionNotes: String? = null,
    val resolvedAt: Long? = null
)

data class GrievanceTicket(
    val ticketId: String = "GRV-${System.currentTimeMillis().toString().takeLast(6)}",
    val userId: String,
    val userEmail: String,
    val subject: String,
    val description: String,
    val status: String = "OPEN", // "OPEN", "INVESTIGATING", "RESOLVED"
    val submittedAt: Long = System.currentTimeMillis(),
    val officerName: String = "Ms. Ananya Sharma (Data Protection Officer)",
    val response: String? = null,
    val resolvedAt: Long? = null
)

data class SecurityIncidentRecord(
    val incidentId: String = "INC-${System.currentTimeMillis().toString().takeLast(6)}",
    val title: String,
    val severity: String = "LOW", // "LOW", "MEDIUM", "HIGH", "CRITICAL"
    val affectedScope: String,
    val detectedAt: Long = System.currentTimeMillis(),
    val status: String = "CONTAINED", // "DETECTED", "CONTAINED", "RESOLVED"
    val notifiedToBoard: Boolean = false,
    val notifiedToUsers: Boolean = false,
    val remediationSummary: String
)

data class PolicyVersion(
    val id: String,
    val documentType: String, // "PRIVACY_POLICY" or "TERMS_AND_CONDITIONS"
    val versionString: String,
    val effectiveDate: String,
    val summaryOfChanges: String,
    val isActive: Boolean = true
)

data class DataDeletionRequest(
    val id: String = "del_${System.currentTimeMillis()}",
    val userId: String,
    val userEmail: String,
    val requestedAt: Long = System.currentTimeMillis(),
    val status: String = "COMPLETED", // "PENDING", "PROCESSING", "COMPLETED"
    val reason: String = "User requested erasure under DPDP Section 12",
    val completedAt: Long = System.currentTimeMillis()
)

data class UserProfile(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String? = null,
    val role: UserRole = UserRole.USER,
    val plan: SubscriptionPlan = SubscriptionPlan.FREE,
    val authMethod: AuthMethod = AuthMethod.EMAIL_PASSWORD,
    val emailVerified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis(),
    // India DPDP Act 2023 & DPDP Rules 2025 compliance fields
    val dateOfBirth: String? = null,
    val age: Int? = null,
    val isMinor: Boolean = false,
    val parentConsent: ParentalConsentRecord? = null,
    val dpdpConsentActive: Boolean = true,
    val dpdpConsentGivenAt: Long = System.currentTimeMillis(),
    val trackingDisabled: Boolean = false,
    val targetedAdsDisabled: Boolean = false,
    val childProtectionGuardrails: Boolean = false,
    val nomineeName: String? = null,
    val nomineeContact: String? = null,
    val optionalBrainMemoryConsentGranted: Boolean = false,
    val optionalPersonalizationConsentGranted: Boolean = false
) {
    val isParentConsentVerified: Boolean
        get() = !isMinor || (parentConsent != null && parentConsent.statutoryDeclarationAccepted)
    val isRestrictedMinor: Boolean
        get() = isMinor && !isParentConsentVerified
}

enum class ProviderType(val label: String, val defaultBaseUrl: String, val defaultRequestFormat: String) {
    OPENAI("OpenAI", "https://api.openai.com/v1", "OPENAI_CHAT"),
    INDOS("Indos", "https://api.indos.tech/v1", "OPENAI_CHAT"),
    KIE_AI("Kie AI (KIE.AI)", "https://api.kie.ai", "KIE_ASYNC"),
    MIXROUTE("MixRoute AI", "https://api.mixroute.ai", "MIXROUTE_VIDEO"),
    MAGIC_HOUR("Magic Hour AI", "https://api.magichour.ai", "MAGICHOUR_VIDEO"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", "OPENROUTER_CHAT"),
    GOOGLE_GEMINI("Aether Neural Engine", "https://generativelanguage.googleapis.com/v1beta", "GEMINI_GENERATE"),
    OPENAI_COMPATIBLE("Custom OpenAI-Compatible", "https://api.openai.com/v1", "OPENAI_CHAT"),
    OPENROUTER_COMPATIBLE("OpenRouter Gateway", "https://openrouter.ai/api/v1", "OPENROUTER_CHAT"),
    ANTHROPIC_CLAUDE("Anthropic Claude", "https://api.anthropic.com/v1", "OPENAI_CHAT"),
    SELF_HOSTED("Self-Hosted Cluster", "http://127.0.0.1:11434/v1", "OPENAI_CHAT"),
    CUSTOM_REST("Custom REST API", "https://api.openai.com/v1", "OPENAI_CHAT")
}

enum class ModelCapability(val label: String, val badge: String) {
    TEXT_GENERATION("Text Generation", "TEXT"),
    CODING("Coding / Engineering", "CODING"),
    ANALYSIS_REASONING("Complex Reasoning", "REASONING"),
    VISION("Vision / Image Understanding", "VISION"),
    IMAGE_GENERATION("Image Generation", "IMG GEN"),
    IMAGE_EDITING("Image Editing / BG Removal", "IMG EDIT"),
    SPEECH_TO_TEXT("Speech-to-Text (STT)", "STT"),
    TEXT_TO_SPEECH("Text-to-Speech (TTS)", "TTS"),
    AUDIO("Realtime / Voice Audio", "AUDIO"),
    SPEECH_VOICE("Speech / Voice", "SPEECH"),
    WEB_SEARCH("Web / Research Search", "WEB"),
    VIDEO_GENERATION("Video Generation", "VIDEO"),
    EMBEDDING("Embedding", "EMBED"),
    OTHER("Other / Custom", "CUSTOM")
}

data class AIProviderConfig(
    val id: String,
    val name: String,
    val providerType: ProviderType,
    val baseUrl: String,
    val apiType: String = providerType.name,
    val protocol: String = providerType.label,
    val requestFormat: String = providerType.defaultRequestFormat,
    val customHeadersJson: String = "{}",
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "Not Configured",
    val isEnabled: Boolean = true,
    val requiresSecureProxy: Boolean = false,
    val supportsStreaming: Boolean = true,
    val supportsVision: Boolean = true,
    val supportsImageGen: Boolean = true,
    val supportsImageEditing: Boolean = true,
    val supportsAudioStt: Boolean = false,
    val supportsAudioTts: Boolean = false,
    val supportsTools: Boolean = true,
    val supportsWebSearch: Boolean = false,
    val supportedCapabilities: List<ModelCapability> = listOf(
        ModelCapability.TEXT_GENERATION,
        ModelCapability.CODING,
        ModelCapability.ANALYSIS_REASONING,
        ModelCapability.VISION,
        ModelCapability.IMAGE_GENERATION
    ),
    val priority: Int = 1,
    val timeoutSeconds: Int = 60,
    val retryCount: Int = 2,
    val costInfo: String = "Standard API Tier",
    val healthStatus: String = "HEALTHY",
    val lastSuccessfulRequestAt: Long = 0L,
    val lastFailedRequestAt: Long = 0L,
    val lastErrorMessage: String = "",
    val errorCount: Int = 0,
    val isDefault: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val displayName: String get() = name
}

enum class ModelTier(val label: String, val badge: String) {
    FAST("Fast", "FAST"),
    BALANCED("Balanced", "BALANCED"),
    ADVANCED("Advanced Reasoning", "PRO"),
    IMAGE("Image Generation", "IMAGE"),
    VISION("Multimodal Vision", "VISION")
}

data class AIModelConfig(
    val id: String,
    val providerId: String,
    val providerName: String,
    val displayName: String,
    val modelIdentifier: String,
    val description: String,
    val tier: ModelTier,
    val contextWindowTokens: Int,
    val maxOutputTokens: Int = 8192,
    val creditsPerRequest: Int,
    val capability: ModelCapability = when (tier) {
        ModelTier.IMAGE -> ModelCapability.IMAGE_GENERATION
        ModelTier.VISION -> ModelCapability.VISION
        ModelTier.ADVANCED -> ModelCapability.ANALYSIS_REASONING
        else -> ModelCapability.TEXT_GENERATION
    },
    val capabilities: List<ModelCapability> = listOf(capability),
    val apiEndpoint: String = "/chat/completions",
    val apiType: String = "OPENAI_COMPATIBLE",
    val requestFormat: String = "OPENAI_CHAT",
    val inputModalities: List<String> = listOf("text", "image"),
    val outputModalities: List<String> = listOf("text"),
    val customHeadersJson: String = "{}",
    val costPer1kTokens: Double = 0.0,
    val costInfo: String = "$0.00 / 1K tokens",
    val priority: Int = 1,
    val fallbackPriority: Int = 10,
    val isEnabled: Boolean = true,
    val healthStatus: String = "UNTESTED",
    val lastTestStatus: String = "Untested — Tap 'Test API' to verify live",
    val lastTestedAt: Long = 0L,
    val supportsStreaming: Boolean = true,
    val supportsReasoning: Boolean = capability == ModelCapability.ANALYSIS_REASONING || tier == ModelTier.ADVANCED,
    val supportsVision: Boolean = true,
    val supportsImageGeneration: Boolean = capability == ModelCapability.IMAGE_GENERATION,
    val supportsImageEditing: Boolean = capability == ModelCapability.IMAGE_EDITING,
    val supportsAudioInput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.SPEECH_TO_TEXT || capability == ModelCapability.SPEECH_VOICE,
    val supportsAudioOutput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.TEXT_TO_SPEECH || capability == ModelCapability.SPEECH_VOICE,
    val supportsSpeechToText: Boolean = capability == ModelCapability.SPEECH_TO_TEXT || capability == ModelCapability.SPEECH_VOICE,
    val supportsTextToSpeech: Boolean = capability == ModelCapability.TEXT_TO_SPEECH || capability == ModelCapability.SPEECH_VOICE,
    val supportsFunctionCalling: Boolean = true,
    val supportsStructuredOutput: Boolean = true,
    val supportsWebSearch: Boolean = capability == ModelCapability.WEB_SEARCH,
    val supportsFileInput: Boolean = true,
    val isAvailable: Boolean = true,
    val isDefault: Boolean = false
)

data class RouterAttemptLog(
    val id: String = UUID.randomUUID().toString(),
    val requestId: String,
    val providerId: String,
    val providerName: String,
    val modelId: String,
    val modelIdentifier: String,
    val capability: ModelCapability,
    val attemptNumber: Int,
    val httpStatus: Int = 200,
    val errorCode: String = "",
    val errorMessage: String = "",
    val latencyMs: Long = 0L,
    val isSuccess: Boolean,
    val finalSelectedModel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class AttachmentType(val label: String) {
    IMAGE("Image"),
    AUDIO("Audio Recording"),
    PDF("PDF Document"),
    TXT("Text File"),
    CSV("CSV Spreadsheet"),
    JSON("JSON Data"),
    CODE("Source Code"),
    FILE("File"),
    DOC("Word Document")
}

data class AttachmentItem(
    val id: String = UUID.randomUUID().toString(),
    val messageId: String = "",
    val conversationId: String = "",
    val userId: String = "",
    val name: String,
    val uriString: String = "",
    val uri: String = uriString,
    val mimeType: String,
    val sizeBytes: Long,
    val attachmentType: AttachmentType,
    val extractedTextPreview: String? = null,
    val extractedPreview: String? = extractedTextPreview,
    val base64Data: String? = null,
    val uploadProgress: Float = 1.0f,
    val createdAt: Long = System.currentTimeMillis()
) {
    val resolvedUriString: String
        get() = uriString.ifBlank { uri }

    val resolvedExtractedText: String?
        get() = extractedTextPreview?.takeIf { it.isNotBlank() } ?: extractedPreview?.takeIf { it.isNotBlank() }
}

enum class TaskIntentType(val label: String) {
    TEXT("Conversation"),
    IMAGE_GENERATION("Image Generation"),
    IMAGE_EDITING("Image Editing"),
    VIDEO_GENERATION("Video Generation"),
    IMAGE_TO_VIDEO("Image to Video"),
    CODING("Code Synthesis"),
    ANALYSIS("File & Vision Analysis"),
    AUTONOMOUS_MARKETING("Autonomous Marketing")
}

data class GeneratedVideoData(
    val id: String,
    val prompt: String,
    val durationSeconds: Int = 5,
    val aspectRatio: String = "16:9",
    val resolution: String = "480p",
    val fps: Int = 24,
    val style: String = "Cinematic HD",
    val thumbnailBase64: String = "",
    val isImageToVideo: Boolean = false,
    val sourceImagePromptOrBase64: String? = null,
    val motionDescription: String = "Smooth cinematic camera motion",
    val videoUrl: String = "",
    val localFilePath: String = "",
    val jobId: String = "",
    val modelId: String = "xai/grok-imagine-video-1.5",
    val status: String = "completed",
    val createdAt: Long = System.currentTimeMillis()
)

data class WebSourceCardItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val domain: String,
    val description: String,
    val url: String,
    val faviconUrl: String = "",
    val bannerImageUrl: String = ""
)

data class ProductCatalogCardItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val price: String,
    val storeName: String,
    val rating: String = "",
    val reviewCount: String = "",
    val shortInfo: String = "",
    val imageUrl: String = "",
    val productUrl: String
)

data class YouTubeVideoCardItem(
    val id: String = UUID.randomUUID().toString(),
    val videoId: String,
    val title: String,
    val channelName: String,
    val duration: String = "",
    val thumbnailUrl: String,
    val videoUrl: String
)

data class ModelRoutingConfig(
    val capability: ModelCapability,
    val modelId: String,
    val providerId: String,
    val fallbackModelId: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class ExternalApiIntegrationConfig(
    val id: String,
    val category: String,
    val displayName: String,
    val providerName: String,
    val baseUrl: String,
    val hasApiKey: Boolean = false,
    val maskedKeyPreview: String = "Not Configured",
    val engineIdOrCx: String = "",
    val customHeadersJson: String = "{}",
    val isEnabled: Boolean = false,
    val lastTestStatus: String = "Not Configured",
    val lastTestedAt: Long = 0L
)

data class ApiTestResult(
    val targetId: String,
    val isSuccess: Boolean,
    val statusTitle: String,
    val message: String,
    val latencyMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val userId: String,
    val role: MessageRole,
    val content: String,
    val attachments: List<AttachmentItem> = emptyList(),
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
    val generatedVideo: GeneratedVideoData? = null,
    val taskIntent: String? = null,
    val codeLanguage: String? = null,
    val sources: List<WebSourceCardItem> = emptyList(),
    val products: List<ProductCatalogCardItem> = emptyList(),
    val youtubeVideos: List<YouTubeVideoCardItem> = emptyList(),
    val searchStatusNotice: String? = null,
    val isLoadingSearchCards: Boolean = false,
    val marketingTask: com.example.domain.marketing.MarketingTaskState? = null
)

enum class SyncStatus {
    SYNCED,
    PENDING_SYNC,
    LOCAL_ONLY
}

data class Conversation(
    val id: String = UUID.randomUUID().toString(),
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
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val draftText: String = ""
)

data class UsageRecord(
    val id: String = UUID.randomUUID().toString(),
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
)

data class CreditBalance(
    val userId: String,
    val remainingCredits: Int,
    val usedCreditsToday: Int,
    val usedCreditsMonth: Int,
    val dailyLimit: Int,
    val monthlyLimit: Int,
    val requestsToday: Int,
    val tokensToday: Int,
    val imagesGeneratedCount: Int,
    val filesProcessedCount: Int,
    val voiceSecondsCount: Int,
    val verifiedServerSide: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

enum class NotificationCategory(val label: String) {
    GENERAL("General"),
    ACCOUNT("Account & Security"),
    SYSTEM_ANNOUNCEMENT("System Announcement"),
    AI_TASK_COMPLETE("AI Task Completion")
}

data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val body: String,
    val category: NotificationCategory,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark Obsidian"),
    LIGHT("Light Alabaster")
}

enum class ChatDensity(val label: String, val verticalSpacingDp: Int) {
    COMPACT("Compact", 6),
    COMFORTABLE("Comfortable", 12),
    SPACIOUS("Spacious", 18)
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val accentColor: String = "Black",
    val fontScale: Float = 1.0f,
    val chatDensity: ChatDensity = ChatDensity.COMFORTABLE,
    val defaultProviderId: String = "provider_indos",
    val defaultModelId: String = "model_provider_indos_openai_gpt_5_5",
    val streamingEnabled: Boolean = true,
    val enterToSend: Boolean = false,
    val autoScroll: Boolean = true,
    val showTimestamps: Boolean = true,
    val autoReadAloud: Boolean = false,
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 4096,
    val systemPrompt: String = "Respond naturally and directly to the user's message in the same language they use. Keep replies concise for casual or short messages, and detailed when asked complex or technical questions.",
    val thinkingEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val chatNotifications: Boolean = true,
    val systemNotifications: Boolean = true,
    val cloudSyncEnabled: Boolean = true,
    val maxFileSizeMb: Int = 25,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val secureProxyMode: Boolean = false,
    val trustedContactEmail: String = "",
    val parentalControlsEnabled: Boolean = false,
    val personalizedAdsEnabled: Boolean = false
)

data class FeatureFlag(
    val id: String = UUID.randomUUID().toString(),
    val key: String,
    val name: String,
    val description: String,
    val isEnabled: Boolean = true,
    val minRole: UserRole = UserRole.USER,
    val updatedAt: Long = System.currentTimeMillis()
)

data class AuditLog(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val action: String,
    val category: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ErrorCategory {
    NO_INTERNET,
    TIMEOUT,
    API_FAILURE,
    AUTH_FAILURE,
    RATE_LIMIT,
    SERVER_ERROR,
    INVALID_REQUEST,
    FILE_UPLOAD_FAILURE,
    FIREBASE_FAILURE,
    SUPABASE_FAILURE,
    PROVIDER_UNAVAILABLE,
    MODEL_UNAVAILABLE
}

data class NormalizedError(
    val category: ErrorCategory,
    val userMessage: String,
    val isRetryable: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

data class GeneratedImageItem(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val aspectRatio: String = "1:1",
    val providerId: String = "provider_google",
    val modelId: String = "model_gemini_flash_image",
    val imageUriOrBase64: String,
    val isBase64: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class GeneratedVideoItem(
    val id: String = UUID.randomUUID().toString(),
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
)

enum class SortOption(val label: String) {
    UPDATED_DESC("Recently Active"),
    CREATED_DESC("Newest Created"),
    TITLE_ASC("Title (A–Z)"),
    TOKENS_DESC("Highest Token Usage")
}

enum class ShowcaseTapAction(val label: String, val badge: String) {
    DIALOG_CAMERA_OR_GALLERY("Camera or Gallery Dialog", "Camera / Gallery"),
    DIRECT_GALLERY("Open Gallery Directly", "Direct Gallery"),
    DIRECT_CAMERA("Open Camera Directly", "Direct Camera"),
    DIRECT_CHAT_PROMPT("Direct AI Generate in Chat", "Direct Chat")
}

data class ShowcaseImageItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val prompt: String,
    val category: String,
    val aspectRatio: String = "1:1",
    val imageUrl: String = "",
    val tapAction: ShowcaseTapAction = ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY,
    val sectionType: String = "STYLE",
    val tags: List<String> = emptyList(),
    val previewImageBase64: String? = null
)

data class ShowcaseVideoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val prompt: String,
    val category: String = "Video Style",
    val aspectRatio: String = "16:9",
    val durationSeconds: Int = 5,
    val resolution: String = "720p",
    val imageUrl: String = "",
    val tapAction: ShowcaseTapAction = ShowcaseTapAction.DIRECT_CHAT_PROMPT,
    val sectionType: String = "STYLE",
    val previewImageBase64: String? = null
)

data class ZapUpiGatewayConfig(
    val hasConfiguredApiKey: Boolean = false,
    val maskedApiKeyPreview: String = "Not Configured",
    val createOrderUrl: String = "https://pay.zapupi.com/api/create-order",
    val orderStatusUrl: String = "https://pay.zapupi.com/api/order-status",
    val webhookUrl: String = "https://ilfclfrlfllkbllwfjpy.supabase.co/functions/v1/zapupi-webhook",
    val environmentMode: String = "PRODUCTION",
    val isEnabled: Boolean = true,
    val webhookStatus: String = "READY (Listening on Backend)",
    val lastWebhookReceived: String = "Never",
    val lastPaymentStatus: String = "None",
    val lastTransactionId: String = "—",
    val lastUtr: String = "—",
    val lastError: String = "None",
    val updatedAt: Long = System.currentTimeMillis()
)

data class PaymentOrderRecord(
    val orderId: String,
    val userId: String,
    val planId: String,
    val amount: Int,
    val status: String,
    val txnId: String = "",
    val utr: String = "",
    val paymentUrl: String = "",
    val createdAt: String = "",
    val paidAt: String? = null
)

data class BackendSubscriptionStatus(
    val userId: String,
    val plan: SubscriptionPlan,
    val status: String,
    val startAt: String? = null,
    val endAt: String? = null,
    val dailyCredits: Int,
    val monthlyCredits: Int,
    val remainingCredits: Int,
    val lastOrderId: String? = null,
    val latestOrder: PaymentOrderRecord? = null
)

data class ServerUserEntitlements(
    val userId: String,
    val planId: String,
    val planName: String,
    val subscriptionStatus: String,
    val isExpired: Boolean = false,
    val subscriptionStartAt: String? = null,
    val subscriptionEndAt: String? = null,
    val dailyCreditsLimit: Int = 50,
    val monthlyCreditsLimit: Int = 1500,
    val remainingCredits: Int = 50,
    val dailyChatQuota: Int = 50,
    val dailyChatUsed: Int = 0,
    val imageGenerationQuota: Int = 5,
    val imageGenerationUsed: Int = 0,
    val videoGenerationQuota: Int = 0,
    val videoGenerationUsed: Int = 0,
    val webResearchQuota: Int = 10,
    val webResearchUsed: Int = 0,
    val fileProcessingQuota: Int = 5,
    val fileProcessingUsed: Int = 0,
    val tokensUsedMonth: Int = 0,
    val monthlyTokenLimit: Int = 100000,
    val maxFileSizeMb: Int = 15,
    val allowedModels: List<String> = emptyList(),
    val serverTimestamp: Long = System.currentTimeMillis()
)

data class QuotaReservationResult(
    val allowed: Boolean,
    val errorCode: String? = null,
    val reason: String? = null,
    val planId: String? = null,
    val remainingCredits: Int = 0,
    val requestId: String? = null,
    val status: String? = null
)

data class ServerAiResponse(
    val success: Boolean,
    val text: String = "",
    val modelId: String = "",
    val providerId: String = "",
    val requestId: String = "",
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val creditsDeducted: Int = 0,
    val errorMessage: String? = null
)

data class PaymentVerificationUiState(
    val isVerifying: Boolean = false,
    val activeOrderId: String? = null,
    val targetPlan: SubscriptionPlan? = null,
    val amountInr: Int = 0,
    val paymentUrl: String = "",
    val statusMessage: String = "",
    val orderStatus: String = "idle",
    val lastCheckedAt: Long = 0L
)

enum class ChatGenerationMode(val label: String, val badge: String) {
    AUTO("Smart Auto", "✨"),
    IMAGE("Create Photo", "🎨"),
    VIDEO("Create Video", "🎬"),
    CODE("Write Code", "💻"),
    CODE_PREVIEW("Write Code", "💻")
}

// ============================================================================
// CLEAN PLUGIN DEFINITIONS
// ============================================================================

enum class PluginCategory(val label: String) {
    STUDIO("Studio & IDE"),
    DEVELOPER_TOOLS("Developer Tools"),
    DATABASE_BACKEND("Database & Backend"),
    CODE_ANALYSIS("Code Analysis"),
    AI_AUGMENTATION("AI Augmentation"),
    SYSTEM("System & Integration")
}

enum class PluginStatus {
    AVAILABLE,
    INSTALLED,
    ACTIVE,
    DISABLED,
    ERROR
}

data class PluginCapability(
    val id: String,
    val name: String,
    val description: String
)

data class PluginDefinition(
    val id: String,
    val name: String,
    val category: PluginCategory,
    val description: String,
    val version: String,
    val author: String = "Official",
    val iconEmoji: String = "🧩",
    val badgeText: String = "Official Plugin",
    val status: PluginStatus = PluginStatus.AVAILABLE,
    val isInstalled: Boolean = false,
    val isEnabled: Boolean = false,
    val isInstalling: Boolean = false,
    val installProgress: Float = 0f,
    val capabilities: List<PluginCapability> = emptyList(),
    val aiSystemInstruction: String = "",
    val settingsSchemaJson: String? = null,
    val customConfig: Map<String, String> = emptyMap(),
    val documentationUrl: String? = null,
    val entryPointClass: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class AppDestination {
    HOME,
    CHAT,
    HISTORY,
    SAVED,
    SEARCH,
    IMAGES,
    VIDEOS,
    VIDEO_STUDIO,
    LIBRARY,
    PLUGINS,
    FILES,
    USAGE,
    SUBSCRIPTION,
    NOTIFICATIONS,
    PROFILE,
    AUTH,
    SETTINGS,
    ADMIN,
    HELP,
    ABOUT,
    IMAGE_STUDIO,
    GALLERY,
    DRAWER_HISTORY,
    ADMIN_PANEL,
    PRIVACY_POLICY,
    TERMS_CONDITIONS,
    PARENTAL_CONSENT,
    CONSENT_MANAGEMENT
}

enum class RequestLifecycleState {
    QUEUED,
    PROCESSING,
    STREAMING,
    COMPLETED,
    FAILED,
    CANCELLED,
    NOT_SUPPORTED,
    TEMPORARILY_UNAVAILABLE
}

enum class MessageDeliveryStatus {
    SENDING,
    COMPLETED,
    FAILED
}

data class IndosUsageLogEntry(
    val requestId: String,
    val userId: String,
    val conversationId: String = "",
    val capability: String,
    val modelId: String,
    val providerId: String = "provider_indos",
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int = inputTokens + outputTokens,
    val providerCost: Double,
    val estimatedCost: Double,
    val creditsDeducted: Int = 0,
    val retryCount: Int = 0,
    val fallbackCount: Int = 0,
    val latencyMs: Long,
    val status: String,
    val createdAt: Long,
    val completedAt: Long = System.currentTimeMillis()
)

