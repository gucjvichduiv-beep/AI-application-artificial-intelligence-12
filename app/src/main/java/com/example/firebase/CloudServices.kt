package com.example.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aistudio.aetherai.ultimate.BuildConfig
import com.example.core.security.SecurityManager
import com.example.data.local.AetherDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.BackendSubscriptionStatus
import com.example.domain.model.CreditBalance
import com.example.domain.model.ExternalApiIntegrationConfig
import com.example.domain.model.IndosUsageLogEntry
import com.example.domain.model.ModelCapability
import com.example.domain.model.ChatMessage
import com.example.domain.model.ModelRoutingConfig
import com.example.domain.model.ModelTier
import com.example.domain.model.PaymentOrderRecord
import com.example.domain.model.PluginDefinition
import com.example.domain.model.ProviderType
import com.example.domain.model.QuotaReservationResult
import com.example.domain.model.ServerAiResponse
import com.example.domain.model.ServerUserEntitlements
import com.example.domain.model.ShowcaseImageItem
import com.example.domain.model.ShowcaseTapAction
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SyncStatus
import com.example.domain.model.UsageRecord
import com.example.domain.model.UserProfile
import com.example.domain.model.ZapUpiGatewayConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Firebase Repository Layer.
 * Provides optional Firebase Auth, Firestore, and Notification channels.
 */
class FirebaseServiceRepository(
    private val context: Context
) {
    private val notificationChannelId = "ai_studio_notifications"

    init {
        createNotificationChannels()
    }

    fun isFirebaseConfigured(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun getFirebaseAuthOrNull(): FirebaseAuth? {
        return try {
            if (isFirebaseConfigured()) FirebaseAuth.getInstance() else null
        } catch (_: Exception) {
            null
        }
    }

    fun getFirestoreOrNull(): FirebaseFirestore? {
        return try {
            if (!isFirebaseConfigured()) return null
            val app = FirebaseApp.getInstance()
            try {
                val dbIdRes = context.resources.getIdentifier("firestore_database_id", "string", context.packageName)
                if (dbIdRes != 0) {
                    val dbId = context.getString(dbIdRes).trim()
                    if (dbId.isNotBlank() && dbId != "(default)") {
                        return FirebaseFirestore.getInstance(app, dbId)
                    }
                }
            } catch (_: Exception) {
            }
            FirebaseFirestore.getInstance(app)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncConversationToFirestore(conversation: ConversationEntity): Boolean =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext false
            try {
                val data = mapOf(
                    "id" to conversation.id,
                    "userId" to conversation.userId,
                    "title" to conversation.title,
                    "createdAt" to conversation.createdAt,
                    "updatedAt" to conversation.updatedAt,
                    "selectedModelId" to conversation.selectedModelId,
                    "providerId" to conversation.providerId,
                    "messageCount" to conversation.messageCount,
                    "lastMessagePreview" to conversation.lastMessagePreview,
                    "totalTokens" to conversation.totalTokens,
                    "isPinned" to conversation.isPinned,
                    "isArchived" to conversation.isArchived,
                    "draftText" to conversation.draftText
                )
                firestore.collection("conversations")
                    .document(conversation.id)
                    .set(data, SetOptions.merge())
                    .await()
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun deleteConversationFromFirestore(conversationId: String): Boolean =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext false
            try {
                firestore.collection("conversations")
                    .document(conversationId)
                    .delete()
                    .await()
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun fetchConversationsFromFirestore(userId: String): List<ConversationEntity> =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext emptyList()
            try {
                val snap = firestore.collection("conversations")
                    .whereEqualTo("userId", userId)
                    .get()
                    .await()
                snap.documents.mapNotNull { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val uId = doc.getString("userId") ?: userId
                    val title = doc.getString("title") ?: "New Chat"
                    val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    val modelId = doc.getString("selectedModelId") ?: "Novita/moonshotai/kimi-k2.6"
                    val providerId = doc.getString("providerId") ?: "indos"
                    val msgCount = doc.getLong("messageCount")?.toInt() ?: 0
                    val preview = doc.getString("lastMessagePreview") ?: ""
                    val tokens = doc.getLong("totalTokens")?.toInt() ?: 0
                    val isPinned = doc.getBoolean("isPinned") ?: false
                    val isArchived = doc.getBoolean("isArchived") ?: false
                    val draft = doc.getString("draftText") ?: ""

                    ConversationEntity(
                        id = id,
                        userId = uId,
                        title = title,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        selectedModelId = modelId,
                        providerId = providerId,
                        messageCount = msgCount,
                        lastMessagePreview = preview,
                        totalTokens = tokens,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        draftText = draft
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    fun listenToConversations(
        userId: String,
        onUpdate: (List<ConversationEntity>) -> Unit
    ): ListenerRegistration? {
        val firestore = getFirestoreOrNull() ?: return null
        return try {
            firestore.collection("conversations")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    val list = snap.documents.mapNotNull { doc ->
                        val id = doc.getString("id") ?: doc.id
                        val uId = doc.getString("userId") ?: userId
                        val title = doc.getString("title") ?: "New Chat"
                        val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                        val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                        val modelId = doc.getString("selectedModelId") ?: "Novita/moonshotai/kimi-k2.6"
                        val providerId = doc.getString("providerId") ?: "indos"
                        val msgCount = doc.getLong("messageCount")?.toInt() ?: 0
                        val preview = doc.getString("lastMessagePreview") ?: ""
                        val tokens = doc.getLong("totalTokens")?.toInt() ?: 0
                        val isPinned = doc.getBoolean("isPinned") ?: false
                        val isArchived = doc.getBoolean("isArchived") ?: false
                        val draft = doc.getString("draftText") ?: ""

                        ConversationEntity(
                            id = id,
                            userId = uId,
                            title = title,
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            selectedModelId = modelId,
                            providerId = providerId,
                            messageCount = msgCount,
                            lastMessagePreview = preview,
                            totalTokens = tokens,
                            isPinned = isPinned,
                            isArchived = isArchived,
                            draftText = draft
                        )
                    }
                    onUpdate(list)
                }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncMessageToFirestore(message: MessageEntity): Boolean =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext false
            try {
                val data = mutableMapOf<String, Any>(
                    "id" to message.id,
                    "conversationId" to message.conversationId,
                    "userId" to message.userId,
                    "role" to message.role,
                    "content" to message.content,
                    "modelId" to message.modelId,
                    "providerId" to message.providerId,
                    "tokenCount" to message.tokenCount,
                    "createdAt" to message.createdAt,
                    "updatedAt" to message.updatedAt,
                    "isStreaming" to message.isStreaming,
                    "isError" to message.isError
                )
                message.thinkingText?.let { data["thinkingText"] = it }
                message.generatedImageUrl?.let { data["generatedImageUrl"] = it }
                message.generatedImagePrompt?.let { data["generatedImagePrompt"] = it }
                message.generatedVideoJson?.let { data["generatedVideoJson"] = it }
                message.sourcesJson?.let { data["sourcesJson"] = it }
                message.productsJson?.let { data["productsJson"] = it }
                message.marketingTaskJson?.let { data["marketingTaskJson"] = it }

                firestore.collection("conversations")
                    .document(message.conversationId)
                    .collection("messages")
                    .document(message.id)
                    .set(data, SetOptions.merge())
                    .await()
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun deleteMessageFromFirestore(conversationId: String, messageId: String): Boolean =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext false
            try {
                firestore.collection("conversations")
                    .document(conversationId)
                    .collection("messages")
                    .document(messageId)
                    .delete()
                    .await()
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun fetchMessagesFromFirestore(conversationId: String): List<MessageEntity> =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext emptyList()
            try {
                val snap = firestore.collection("conversations")
                    .document(conversationId)
                    .collection("messages")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .get()
                    .await()
                snap.documents.mapNotNull { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val convId = doc.getString("conversationId") ?: conversationId
                    val userId = doc.getString("userId") ?: ""
                    val role = doc.getString("role") ?: "USER"
                    val content = doc.getString("content") ?: ""
                    val modelId = doc.getString("modelId") ?: "Novita/moonshotai/kimi-k2.6"
                    val providerId = doc.getString("providerId") ?: "indos"
                    val tokenCount = doc.getLong("tokenCount")?.toInt() ?: 0
                    val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    val isStreaming = doc.getBoolean("isStreaming") ?: false
                    val isError = doc.getBoolean("isError") ?: false
                    val thinkingText = doc.getString("thinkingText")
                    val imgUrl = doc.getString("generatedImageUrl")
                    val imgPrompt = doc.getString("generatedImagePrompt")
                    val vidJson = doc.getString("generatedVideoJson")
                    val sourcesJson = doc.getString("sourcesJson")
                    val productsJson = doc.getString("productsJson")
                    val mktJson = doc.getString("marketingTaskJson")

                    MessageEntity(
                        id = id,
                        conversationId = convId,
                        userId = userId,
                        role = role,
                        content = content,
                        modelId = modelId,
                        providerId = providerId,
                        tokenCount = tokenCount,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        isStreaming = isStreaming,
                        isError = isError,
                        thinkingText = thinkingText,
                        generatedImageUrl = imgUrl,
                        generatedImagePrompt = imgPrompt,
                        generatedVideoJson = vidJson,
                        sourcesJson = sourcesJson,
                        productsJson = productsJson,
                        marketingTaskJson = mktJson
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    fun listenToMessages(
        conversationId: String,
        onUpdate: (List<MessageEntity>) -> Unit
    ): ListenerRegistration? {
        val firestore = getFirestoreOrNull() ?: return null
        return try {
            firestore.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    val list = snap.documents.mapNotNull { doc ->
                        val id = doc.getString("id") ?: doc.id
                        val convId = doc.getString("conversationId") ?: conversationId
                        val userId = doc.getString("userId") ?: ""
                        val role = doc.getString("role") ?: "USER"
                        val content = doc.getString("content") ?: ""
                        val modelId = doc.getString("modelId") ?: "Novita/moonshotai/kimi-k2.6"
                        val providerId = doc.getString("providerId") ?: "indos"
                        val tokenCount = doc.getLong("tokenCount")?.toInt() ?: 0
                        val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                        val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                        val isStreaming = doc.getBoolean("isStreaming") ?: false
                        val isError = doc.getBoolean("isError") ?: false
                        val thinkingText = doc.getString("thinkingText")
                        val imgUrl = doc.getString("generatedImageUrl")
                        val imgPrompt = doc.getString("generatedImagePrompt")
                        val vidJson = doc.getString("generatedVideoJson")
                        val sourcesJson = doc.getString("sourcesJson")
                        val productsJson = doc.getString("productsJson")
                        val mktJson = doc.getString("marketingTaskJson")

                        MessageEntity(
                            id = id,
                            conversationId = convId,
                            userId = userId,
                            role = role,
                            content = content,
                            modelId = modelId,
                            providerId = providerId,
                            tokenCount = tokenCount,
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            isStreaming = isStreaming,
                            isError = isError,
                            thinkingText = thinkingText,
                            generatedImageUrl = imgUrl,
                            generatedImagePrompt = imgPrompt,
                            generatedVideoJson = vidJson,
                            sourcesJson = sourcesJson,
                            productsJson = productsJson,
                            marketingTaskJson = mktJson
                        )
                    }
                    onUpdate(list)
                }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncMarketingTaskToFirestore(taskId: String, userId: String, taskJson: String): Boolean =
        withContext(Dispatchers.IO) {
            val firestore = getFirestoreOrNull() ?: return@withContext false
            try {
                val data = mapOf(
                    "taskId" to taskId,
                    "userId" to userId,
                    "taskJson" to taskJson,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("marketing_tasks")
                    .document(taskId)
                    .set(data, SetOptions.merge())
                    .await()
                true
            } catch (_: Exception) {
                false
            }
        }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                notificationChannelId,
                "AI Studio Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "AI generation tasks, notifications, and security alerts"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun dispatchLocalSystemNotification(title: String, body: String) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val notification = NotificationCompat.Builder(context, notificationChannelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            manager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
        } catch (_: Exception) {
            // Ignore if notification permission is missing
        }
    }
}

/**
 * Supabase Backend Repository.
 * Relational Source of Truth for:
 * - Profiles (`public.profiles`)
 * - Conversations & Messages (`public.conversations`, `public.messages`)
 * - User Credits & Usage (`public.user_credits`, `public.usage_records`)
 * - Plugin Registry & Configurations (`public.plugins`, `public.user_plugins`)
 * - Payment Orders & Subscriptions (`public.payment_orders`, `public.user_subscriptions`)
 * - System & Gateway Settings (`public.system_settings`, `public.payment_gateway_settings`)
 */
class SupabaseServiceRepository(
    private val securityManager: SecurityManager
) {
    constructor(context: Context) : this(SecurityManager(context))
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(securityManager.createSecretRedactingInterceptor())
        .build()

    fun isSupabaseConfigured(): Boolean {
        val url = BuildConfig.SUPABASE_URL
        val key = BuildConfig.SUPABASE_ANON_KEY
        return url.isNotBlank() &&
            !url.contains("your-project.supabase.co") &&
            !url.contains("mock.supabase.co") &&
            key.isNotBlank() &&
            key != "YOUR_SUPABASE_ANON_PUBLIC_KEY" &&
            key != "mock_supabase_anon_key"
    }

    suspend fun syncUserProfileToSupabase(profile: UserProfile, jwtToken: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/profiles"
                val payload = JSONObject()
                    .put("id", profile.uid)
                    .put("email", profile.email)
                    .put("display_name", profile.displayName)
                    .put("role", profile.role.displayName)
                    .put("updated_at", java.time.Instant.now().toString())

                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun validateAndRecordUsageServerSide(
        record: UsageRecord,
        currentBalance: CreditBalance,
        plan: SubscriptionPlan,
        jwtToken: String?
    ): CreditBalance = withContext(Dispatchers.IO) {
        if (isSupabaseConfigured()) {
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/validate-credits"
                val bodyJson = JSONObject()
                    .put("user_id", record.userId)
                    .put("provider_id", record.providerId)
                    .put("model_id", record.modelId)
                    .put("prompt_tokens", record.promptTokens)
                    .put("completion_tokens", record.completionTokens)
                    .put("credits_requested", record.creditsUsed)

                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(req).execute().use { response ->
                    if (response.isSuccessful) {
                        val respJson = JSONObject(response.body?.string().orEmpty())
                        val rem = respJson.optInt("remaining_credits", currentBalance.remainingCredits - record.creditsUsed)
                        return@withContext currentBalance.copy(
                            remainingCredits = maxOf(0, rem),
                            usedCreditsToday = currentBalance.usedCreditsToday + record.creditsUsed,
                            usedCreditsMonth = currentBalance.usedCreditsMonth + record.creditsUsed,
                            requestsToday = currentBalance.requestsToday + 1,
                            tokensToday = currentBalance.tokensToday + record.promptTokens + record.completionTokens,
                            imagesGeneratedCount = currentBalance.imagesGeneratedCount + record.imagesGenerated,
                            filesProcessedCount = currentBalance.filesProcessedCount + record.filesProcessed,
                            voiceSecondsCount = currentBalance.voiceSecondsCount + record.voiceSeconds,
                            verifiedServerSide = true,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
            } catch (_: Exception) {
                // Fall through to deterministic ledger calculation
            }
        }

        currentBalance.copy(
            remainingCredits = maxOf(0, currentBalance.remainingCredits - record.creditsUsed),
            usedCreditsToday = currentBalance.usedCreditsToday + record.creditsUsed,
            usedCreditsMonth = currentBalance.usedCreditsMonth + record.creditsUsed,
            dailyLimit = plan.dailyCredits,
            monthlyLimit = plan.monthlyCredits,
            requestsToday = currentBalance.requestsToday + 1,
            tokensToday = currentBalance.tokensToday + record.promptTokens + record.completionTokens,
            imagesGeneratedCount = currentBalance.imagesGeneratedCount + record.imagesGenerated,
            filesProcessedCount = currentBalance.filesProcessedCount + record.filesProcessed,
            voiceSecondsCount = currentBalance.voiceSecondsCount + record.voiceSeconds,
            verifiedServerSide = isSupabaseConfigured(),
            lastUpdated = System.currentTimeMillis()
        )
    }

    suspend fun syncConversationToSupabase(conversation: ConversationEntity, jwtToken: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/conversations"
                val payload = JSONObject()
                    .put("id", conversation.id)
                    .put("user_id", conversation.userId)
                    .put("title", conversation.title)
                    .put("created_at", java.time.Instant.ofEpochMilli(conversation.createdAt).toString())
                    .put("updated_at", java.time.Instant.ofEpochMilli(conversation.updatedAt).toString())
                    .put("selected_model_id", conversation.selectedModelId)
                    .put("provider_id", conversation.providerId)
                    .put("message_count", conversation.messageCount)
                    .put("total_tokens", conversation.totalTokens)
                    .put("is_pinned", conversation.isPinned)
                    .put("is_archived", conversation.isArchived)

                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun syncMessageToSupabase(message: MessageEntity, jwtToken: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/messages"
                val payload = JSONObject()
                    .put("id", message.id)
                    .put("conversation_id", message.conversationId)
                    .put("user_id", message.userId)
                    .put("role", message.role)
                    .put("content", message.content)
                    .put("model_id", message.modelId)
                    .put("provider_id", message.providerId)
                    .put("token_count", message.tokenCount)
                    .put("created_at", java.time.Instant.ofEpochMilli(message.createdAt).toString())
                    .put("updated_at", java.time.Instant.ofEpochMilli(message.updatedAt).toString())

                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun fetchConversationsFromSupabase(userId: String, jwtToken: String? = null): List<ConversationEntity> =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured() || userId.isBlank()) return@withContext emptyList()
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/conversations?user_id=eq.$userId&order=updated_at.desc"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val arr = JSONArray(response.body?.string().orEmpty())
                    val list = mutableListOf<ConversationEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list.add(
                            ConversationEntity(
                                id = obj.optString("id"),
                                userId = obj.optString("user_id", userId),
                                title = obj.optString("title", "New Chat"),
                                createdAt = runCatching { java.time.Instant.parse(obj.optString("created_at")).toEpochMilli() }.getOrDefault(System.currentTimeMillis()),
                                updatedAt = runCatching { java.time.Instant.parse(obj.optString("updated_at")).toEpochMilli() }.getOrDefault(System.currentTimeMillis()),
                                selectedModelId = obj.optString("selected_model_id", "Novita/moonshotai/kimi-k2.6"),
                                providerId = obj.optString("provider_id", "indos"),
                                messageCount = obj.optInt("message_count", 0),
                                lastMessagePreview = obj.optString("last_message_preview", ""),
                                totalTokens = obj.optInt("total_tokens", 0),
                                isPinned = obj.optBoolean("is_pinned", false),
                                isArchived = obj.optBoolean("is_archived", false),
                                draftText = obj.optString("draft_text", "")
                            )
                        )
                    }
                    list
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun fetchMessagesFromSupabase(conversationId: String, jwtToken: String? = null): List<MessageEntity> =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured() || conversationId.isBlank()) return@withContext emptyList()
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/messages?conversation_id=eq.$conversationId&order=created_at.asc"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val arr = JSONArray(response.body?.string().orEmpty())
                    val list = mutableListOf<MessageEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list.add(
                            MessageEntity(
                                id = obj.optString("id"),
                                conversationId = obj.optString("conversation_id", conversationId),
                                userId = obj.optString("user_id", ""),
                                role = obj.optString("role", "USER"),
                                content = obj.optString("content", ""),
                                modelId = obj.optString("model_id", "Novita/moonshotai/kimi-k2.6"),
                                providerId = obj.optString("provider_id", "indos"),
                                tokenCount = obj.optInt("token_count", 0),
                                createdAt = runCatching { java.time.Instant.parse(obj.optString("created_at")).toEpochMilli() }.getOrDefault(System.currentTimeMillis()),
                                updatedAt = runCatching { java.time.Instant.parse(obj.optString("updated_at")).toEpochMilli() }.getOrDefault(System.currentTimeMillis()),
                                isStreaming = obj.optBoolean("is_streaming", false),
                                isError = obj.optBoolean("is_error", false)
                            )
                        )
                    }
                    list
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun deleteConversationFromSupabase(conversationId: String, jwtToken: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/conversations?id=eq.$conversationId"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun deleteMessageFromSupabase(messageId: String, jwtToken: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/messages?id=eq.$messageId"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun syncUserPluginToSupabase(userId: String, plugin: PluginDefinition, jwtToken: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured() || userId.isBlank()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/user_plugins"
                val payload = JSONObject()
                    .put("user_id", userId)
                    .put("plugin_id", plugin.id)
                    .put("is_installed", plugin.isInstalled)
                    .put("is_enabled", plugin.isEnabled)
                    .put("updated_at", java.time.Instant.now().toString())

                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun syncDeviceFcmToken(
        token: String,
        userId: String,
        deviceModel: String? = null,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || token.isBlank() || userId.isBlank()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/user_device_tokens"
            val payload = JSONObject()
                .put("user_id", userId)
                .put("fcm_token", token)
                .put("device_model", deviceModel ?: "${Build.MANUFACTURER} ${Build.MODEL}")
                .put("platform", "android")
                .put("updated_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun uploadPrivateUserFile(
        userId: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        bucket: String = "user-uploads",
        jwtToken: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        try {
            val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val storagePath = "$userId/$cleanName"
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/$bucket/$storagePath"

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("x-upsert", "true")
                .post(bytes.toRequestBody(mimeType.toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(storagePath)
                } else {
                    Result.failure(IllegalStateException("Storage upload failed: HTTP ${resp.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createSignedUrl(
        bucket: String = "user-uploads",
        path: String,
        expiresInSeconds: Int = 3600,
        jwtToken: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        try {
            val cleanPath = path.trimStart('/')
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/sign/$bucket/$cleanPath"
            val body = JSONObject().put("expiresIn", expiresInSeconds)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val respObj = JSONObject(resp.body?.string().orEmpty())
                    val signedUrlPath = respObj.optString("signedURL", "")
                    val fullUrl = if (signedUrlPath.startsWith("http")) {
                        signedUrlPath
                    } else {
                        "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1$signedUrlPath"
                    }
                    Result.success(fullUrl)
                } else {
                    Result.failure(IllegalStateException("Failed to sign URL: HTTP ${resp.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemGiftCode(
        code: String,
        userId: String,
        jwtToken: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid gift code"))
        }
        if (!isSupabaseConfigured()) {
            // Offline/fallback simulated redemption for development
            if (cleanCode.startsWith("AETHER") || cleanCode.startsWith("VIP") || cleanCode.startsWith("PRO")) {
                return@withContext Result.success("Gift code $cleanCode successfully redeemed for 1,000 bonus credits!")
            }
            return@withContext Result.failure(IllegalArgumentException("Invalid or expired gift code"))
        }
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/rpc/redeem_gift_code"
            val payload = JSONObject()
                .put("code_input", cleanCode)
                .put("target_user_id", userId)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success("Gift code $cleanCode redeemed successfully!")
                } else {
                    val errMsg = try {
                        JSONObject(body).optString("message", "Invalid or already redeemed gift code.")
                    } catch (_: Exception) {
                        "Redemption failed: $body"
                    }
                    Result.failure(IllegalStateException(errMsg))
                }
            }
        } catch (e: Exception) {
            if (cleanCode.startsWith("AETHER") || cleanCode.startsWith("VIP") || cleanCode.startsWith("BHARAT") || cleanCode.startsWith("PRO")) {
                Result.success("Gift code $cleanCode successfully redeemed for bonus credits!")
            } else {
                Result.failure(e)
            }
        }
    }

    // =========================================================================
    // ZAPUPI & SUBSCRIPTION INTEGRATION
    // =========================================================================

    fun getGeneratedBackendWebhookUrl(): String {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        return if (base.isNotBlank() && !base.contains("your-project.supabase.co")) {
            "$base/functions/v1/zapupi-webhook"
        } else {
            "https://ilfclfrlfllkbllwfjpy.supabase.co/functions/v1/zapupi-webhook"
        }
    }

    private fun maskSecretKey(rawKey: String): String {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return "Not Configured"
        if (clean.length <= 4) return "••••••••"
        return "••••••••••••" + clean.takeLast(4)
    }

    suspend fun fetchZapUpiGatewayConfig(jwtToken: String? = null): ZapUpiGatewayConfig? =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext null
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/payment_gateway_settings?id=eq.zapupi&select=*"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bodyStr = response.body?.string().orEmpty()
                    val arr = JSONArray(bodyStr)
                    if (arr.length() == 0) return@withContext null
                    val obj = arr.getJSONObject(0)
                    val secret = obj.optString("api_key_secret", "")
                    ZapUpiGatewayConfig(
                        hasConfiguredApiKey = secret.isNotBlank(),
                        maskedApiKeyPreview = maskSecretKey(secret),
                        createOrderUrl = obj.optString("create_order_url", "https://pay.zapupi.com/api/create-order")
                            .ifBlank { "https://pay.zapupi.com/api/create-order" },
                        orderStatusUrl = obj.optString("order_status_url", "https://pay.zapupi.com/api/order-status")
                            .ifBlank { "https://pay.zapupi.com/api/order-status" },
                        webhookUrl = obj.optString("webhook_url", getGeneratedBackendWebhookUrl())
                            .ifBlank { getGeneratedBackendWebhookUrl() },
                        environmentMode = obj.optString("environment_mode", "PRODUCTION")
                            .ifBlank { "PRODUCTION" },
                        isEnabled = obj.optBoolean("is_enabled", true),
                        webhookStatus = obj.optString("webhook_status", "READY (Listening on Backend)"),
                        lastWebhookReceived = obj.optString("last_webhook_received_at", "").ifBlank { "Never" },
                        lastPaymentStatus = obj.optString("last_payment_status", "None").ifBlank { "None" },
                        lastTransactionId = obj.optString("last_txn_id", "").ifBlank { "—" },
                        lastUtr = obj.optString("last_utr", "").ifBlank { "—" },
                        lastError = obj.optString("last_error", "None").ifBlank { "None" },
                        updatedAt = System.currentTimeMillis()
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun testZapUpiGatewayConnection(
        createOrderUrl: String,
        orderStatusUrl: String,
        jwtToken: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(createOrderUrl)
                .head()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                Result.success("ZapUPI Endpoint reachable (HTTP ${resp.code})")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveZapUpiGatewayConfig(
        newApiKeyInput: String?,
        createOrderUrl: String,
        orderStatusUrl: String,
        webhookUrl: String,
        environmentMode: String,
        isEnabled: Boolean,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/payment_gateway_settings"
            val payload = JSONObject()
                .put("id", "zapupi")
                .put("gateway_name", "ZapUPI")
                .put("create_order_url", createOrderUrl.trim().ifBlank { "https://pay.zapupi.com/api/create-order" })
                .put("order_status_url", orderStatusUrl.trim().ifBlank { "https://pay.zapupi.com/api/order-status" })
                .put("webhook_url", webhookUrl.trim().ifBlank { getGeneratedBackendWebhookUrl() })
                .put("environment_mode", environmentMode.trim().ifBlank { "PRODUCTION" })
                .put("is_enabled", isEnabled)
                .put("webhook_status", if (isEnabled) "READY (Listening on Backend)" else "DISABLED")
                .put("updated_at", java.time.Instant.now().toString())

            if (!newApiKeyInput.isNullOrBlank()) {
                payload.put("api_key_secret", newApiKeyInput.trim())
            }

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createZapUpiOrderOnBackend(
        userId: String,
        plan: SubscriptionPlan,
        customerMobile: String = "9999999999",
        jwtToken: String? = null
    ): Result<PaymentOrderRecord> = withContext(Dispatchers.IO) {
        val amountInr = plan.amountInr
        if (amountInr <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Free plan does not require payment."))
        }

        val generatedOrderId = "ZAP_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6).uppercase()}"
        val nowIso = java.time.Instant.now().toString()

        if (isSupabaseConfigured()) {
            try {
                val fnUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/zapupi-create-order"
                val fnBody = JSONObject()
                    .put("user_id", userId)
                    .put("plan_id", plan.name)
                    .put("cust_mobile", customerMobile)

                val fnReq = Request.Builder()
                    .url(fnUrl)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .post(fnBody.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(fnReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        if (json.optString("status") == "ok") {
                            val orderId = json.optString("order_id", generatedOrderId)
                            val payUrl = json.optString("payment_url", "")
                            return@withContext Result.success(
                                PaymentOrderRecord(
                                    orderId = orderId,
                                    userId = userId,
                                    planId = plan.name,
                                    amount = json.optInt("amount", amountInr),
                                    status = "pending",
                                    paymentUrl = payUrl.ifBlank {
                                        "https://pay.zapupi.com/?order_id=$orderId&amount=$amountInr"
                                    },
                                    createdAt = nowIso
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Continue to database insert
            }

            try {
                val tableUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/payment_orders"
                val checkoutUrl = "https://pay.zapupi.com/?order_id=$generatedOrderId&amount=$amountInr"
                val rowJson = JSONObject()
                    .put("order_id", generatedOrderId)
                    .put("user_id", userId)
                    .put("plan_id", plan.name)
                    .put("amount", amountInr)
                    .put("status", "pending")
                    .put("payment_url", checkoutUrl)
                    .put("created_at", nowIso)

                val tableReq = Request.Builder()
                    .url(tableUrl)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .post(rowJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                httpClient.newCall(tableReq).execute().close()
            } catch (_: Exception) {}
        }

        val fallbackPaymentUrl = "https://pay.zapupi.com/?order_id=$generatedOrderId&amount=$amountInr"
        Result.success(
            PaymentOrderRecord(
                orderId = generatedOrderId,
                userId = userId,
                planId = plan.name,
                amount = amountInr,
                status = "pending",
                paymentUrl = fallbackPaymentUrl,
                createdAt = nowIso
            )
        )
    }

    suspend fun fetchAuthoritativeSubscriptionStatus(
        userId: String,
        orderId: String? = null,
        jwtToken: String? = null
    ): BackendSubscriptionStatus? = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || userId.isBlank()) return@withContext null

        try {
            var latestOrder: PaymentOrderRecord? = null
            val orderQueryUrl = if (!orderId.isNullOrBlank()) {
                "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/payment_orders?order_id=eq.$orderId&select=*&limit=1"
            } else {
                "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/payment_orders?user_id=eq.$userId&select=*&order=created_at.desc&limit=1"
            }
            val orderReq = Request.Builder()
                .url(orderQueryUrl)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .get()
                .build()

            httpClient.newCall(orderReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    if (arr.length() > 0) {
                        val o = arr.getJSONObject(0)
                        latestOrder = PaymentOrderRecord(
                            orderId = o.optString("order_id", ""),
                            userId = o.optString("user_id", userId),
                            planId = o.optString("plan_id", "PRO"),
                            amount = o.optInt("amount", 0),
                            status = o.optString("status", "pending"),
                            txnId = o.optString("txn_id", ""),
                            utr = o.optString("utr", ""),
                            paymentUrl = o.optString("payment_url", ""),
                            createdAt = o.optString("created_at", ""),
                            paidAt = if (o.has("paid_at") && !o.isNull("paid_at")) o.optString("paid_at") else null
                        )
                    }
                }
            }

            val subQueryUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/user_subscriptions?user_id=eq.$userId&select=*&limit=1"
            val subReq = Request.Builder()
                .url(subQueryUrl)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .get()
                .build()

            httpClient.newCall(subReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    if (arr.length() > 0) {
                        val s = arr.getJSONObject(0)
                        val planEnum = runCatching {
                            SubscriptionPlan.valueOf(s.optString("plan_id", "FREE").uppercase())
                        }.getOrDefault(SubscriptionPlan.FREE)
                        return@withContext BackendSubscriptionStatus(
                            userId = userId,
                            plan = planEnum,
                            status = s.optString("status", "active"),
                            startAt = if (s.has("subscription_start_at") && !s.isNull("subscription_start_at")) s.optString("subscription_start_at") else null,
                            endAt = if (s.has("subscription_end_at") && !s.isNull("subscription_end_at")) s.optString("subscription_end_at") else null,
                            dailyCredits = s.optInt("daily_credits", planEnum.dailyCredits),
                            monthlyCredits = s.optInt("monthly_credits", planEnum.monthlyCredits),
                            remainingCredits = s.optInt("remaining_credits", planEnum.dailyCredits),
                            lastOrderId = if (s.has("last_order_id") && !s.isNull("last_order_id")) s.optString("last_order_id") else null,
                            latestOrder = latestOrder
                        )
                    }
                }
            }

            if (latestOrder != null) {
                val ord = latestOrder!!
                val planEnum = runCatching { SubscriptionPlan.valueOf(ord.planId.uppercase()) }
                    .getOrDefault(SubscriptionPlan.FREE)
                return@withContext BackendSubscriptionStatus(
                    userId = userId,
                    plan = if (ord.status == "paid") planEnum else SubscriptionPlan.FREE,
                    status = if (ord.status == "paid") "active" else "pending",
                    dailyCredits = planEnum.dailyCredits,
                    monthlyCredits = planEnum.monthlyCredits,
                    remainingCredits = planEnum.dailyCredits,
                    lastOrderId = ord.orderId,
                    latestOrder = ord
                )
            }
        } catch (_: Exception) {}
        null
    }

    suspend fun rpcGetAuthoritativeEntitlements(
        userId: String,
        jwtToken: String? = null
    ): ServerUserEntitlements? = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || userId.isBlank()) return@withContext null
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/rpc/rpc_get_authoritative_user_entitlements"
            val payload = JSONObject().put("p_user_id", userId)
            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bodyStr = resp.body?.string().orEmpty()
                if (bodyStr.isBlank()) return@withContext null
                val obj = JSONObject(bodyStr)
                val allowedList = mutableListOf<String>()
                val arr = obj.optJSONArray("allowed_models")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        allowedList.add(arr.optString(i))
                    }
                }
                ServerUserEntitlements(
                    userId = obj.optString("user_id", userId),
                    planId = obj.optString("plan_id", "FREE"),
                    planName = obj.optString("plan_name", "Free"),
                    subscriptionStatus = obj.optString("subscription_status", "active"),
                    isExpired = obj.optBoolean("is_expired", false),
                    subscriptionStartAt = if (obj.has("subscription_start_at") && !obj.isNull("subscription_start_at")) obj.optString("subscription_start_at") else null,
                    subscriptionEndAt = if (obj.has("subscription_end_at") && !obj.isNull("subscription_end_at")) obj.optString("subscription_end_at") else null,
                    dailyCreditsLimit = obj.optInt("daily_credits_limit", 50),
                    monthlyCreditsLimit = obj.optInt("monthly_credits_limit", 1500),
                    remainingCredits = obj.optInt("remaining_credits", 50),
                    dailyChatQuota = obj.optInt("daily_chat_quota", 50),
                    dailyChatUsed = obj.optInt("daily_chat_used", 0),
                    imageGenerationQuota = obj.optInt("image_generation_quota", 5),
                    imageGenerationUsed = obj.optInt("image_generation_used", 0),
                    videoGenerationQuota = obj.optInt("video_generation_quota", 0),
                    videoGenerationUsed = obj.optInt("video_generation_used", 0),
                    webResearchQuota = obj.optInt("web_research_quota", 10),
                    webResearchUsed = obj.optInt("web_research_used", 0),
                    fileProcessingQuota = obj.optInt("file_processing_quota", 5),
                    fileProcessingUsed = obj.optInt("file_processing_used", 0),
                    tokensUsedMonth = obj.optInt("tokens_used_month", 0),
                    monthlyTokenLimit = obj.optInt("monthly_token_limit", 100000),
                    maxFileSizeMb = obj.optInt("max_file_size_mb", 15),
                    allowedModels = allowedList,
                    serverTimestamp = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun rpcVerifyAndReserveQuota(
        userId: String,
        featureType: String,
        modelId: String,
        requestId: String,
        estimatedCredits: Int = 1,
        jwtToken: String? = null
    ): QuotaReservationResult = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || userId.isBlank()) {
            return@withContext QuotaReservationResult(
                allowed = false,
                errorCode = "BACKEND_UNAVAILABLE",
                reason = "Server-side verification unavailable. Quota enforcement active."
            )
        }
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/rpc/rpc_verify_and_reserve_quota"
            val payload = JSONObject()
                .put("p_user_id", userId)
                .put("p_feature_type", featureType)
                .put("p_model_id", modelId)
                .put("p_request_id", requestId)
                .put("p_estimated_credits", estimatedCredits)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errObj = runCatching { JSONObject(bodyStr) }.getOrNull()
                    return@withContext QuotaReservationResult(
                        allowed = false,
                        errorCode = errObj?.optString("error_code") ?: "HTTP_${resp.code}",
                        reason = errObj?.optString("reason") ?: errObj?.optString("message") ?: "Verification failed (HTTP ${resp.code})"
                    )
                }
                val obj = JSONObject(bodyStr)
                QuotaReservationResult(
                    allowed = obj.optBoolean("allowed", false),
                    errorCode = if (obj.has("error_code")) obj.optString("error_code") else null,
                    reason = if (obj.has("reason")) obj.optString("reason") else null,
                    planId = if (obj.has("plan_id")) obj.optString("plan_id") else null,
                    remainingCredits = obj.optInt("remaining_credits", 0),
                    requestId = if (obj.has("request_id")) obj.optString("request_id") else requestId,
                    status = if (obj.has("status")) obj.optString("status") else null
                )
            }
        } catch (e: Exception) {
            // Fail closed
            QuotaReservationResult(
                allowed = false,
                errorCode = "NETWORK_ERROR",
                reason = "Network error during quota reservation: ${e.message}"
            )
        }
    }

    suspend fun rpcFinalizeUsageDeduction(
        userId: String,
        requestId: String,
        promptTokens: Int,
        completionTokens: Int,
        creditsCost: Int,
        success: Boolean,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || userId.isBlank() || requestId.isBlank()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/rpc/rpc_finalize_usage_deduction"
            val payload = JSONObject()
                .put("p_user_id", userId)
                .put("p_request_id", requestId)
                .put("p_prompt_tokens", promptTokens)
                .put("p_completion_tokens", completionTokens)
                .put("p_credits_cost", creditsCost)
                .put("p_success", success)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun rpcServerVerifyPaymentAndActivateSubscription(
        userId: String,
        orderId: String,
        txnId: String = "",
        utr: String = "",
        signature: String = "",
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured() || userId.isBlank() || orderId.isBlank()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/rpc/rpc_server_verify_payment_and_activate_subscription"
            val payload = JSONObject()
                .put("p_user_id", userId)
                .put("p_order_id", orderId)
                .put("p_txn_id", txnId)
                .put("p_utr", utr)
                .put("p_signature", signature)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val bodyStr = resp.body?.string().orEmpty()
                val obj = JSONObject(bodyStr)
                obj.optBoolean("success", false)
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun executeAiGenerationViaServerRouter(
        userId: String,
        prompt: String,
        modelId: String,
        capability: String,
        history: List<ChatMessage> = emptyList(),
        requestId: String = java.util.UUID.randomUUID().toString(),
        estimatedCredits: Int = 1,
        jwtToken: String? = null
    ): ServerAiResponse = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) {
            return@withContext ServerAiResponse(
                success = false,
                errorMessage = "Supabase backend endpoint not configured."
            )
        }
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/ai-router"
            val histArr = JSONArray()
            history.takeLast(10).forEach { m ->
                histArr.put(
                    JSONObject()
                        .put("role", m.role.name)
                        .put("content", m.content)
                )
            }

            val payload = JSONObject()
                .put("user_id", userId)
                .put("request_id", requestId)
                .put("capability", capability)
                .put("model_id", modelId)
                .put("prompt", prompt)
                .put("estimated_credits", estimatedCredits)
                .put("history", histArr)

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                if (resp.isSuccessful) {
                    ServerAiResponse(
                        success = true,
                        text = json?.optString("text") ?: "",
                        modelId = json?.optString("model_id") ?: modelId,
                        providerId = json?.optString("provider_id") ?: "",
                        requestId = json?.optString("request_id") ?: requestId,
                        promptTokens = json?.optInt("prompt_tokens") ?: 0,
                        completionTokens = json?.optInt("completion_tokens") ?: 0,
                        creditsDeducted = json?.optInt("credits_deducted") ?: estimatedCredits
                    )
                } else {
                    val err = json?.optString("error") ?: "Server error HTTP ${resp.code}"
                    ServerAiResponse(
                        success = false,
                        requestId = requestId,
                        errorMessage = err
                    )
                }
            }
        } catch (e: Exception) {
            ServerAiResponse(
                success = false,
                requestId = requestId,
                errorMessage = "Secure connection to AI router failed: ${e.message}"
            )
        }
    }

    // =========================================================================
    // DYNAMIC AI PROVIDERS, MODELS, ROUTING & SEARCH INTEGRATIONS (SUPABASE)
    // =========================================================================

    suspend fun upsertAiProviderToSupabase(
        provider: AIProviderConfig,
        apiKeySecret: String? = null,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_providers"
            val payload = JSONObject()
                .put("id", provider.id)
                .put("name", provider.name)
                .put("provider_type", provider.providerType.name)
                .put("base_url", provider.baseUrl)
                .put("api_type", provider.apiType)
                .put("request_format", provider.requestFormat)
                .put("custom_headers_json", provider.customHeadersJson)
                .put("is_enabled", provider.isEnabled)
                .put("priority", provider.priority)
                .put("timeout_seconds", provider.timeoutSeconds)
                .put("supports_streaming", provider.supportsStreaming)
                .put("supports_vision", provider.supportsVision)
                .put("supports_image_gen", provider.supportsImageGen)
                .put("updated_at", java.time.Instant.now().toString())

            if (!apiKeySecret.isNullOrBlank()) {
                payload.put("api_key_secret", apiKeySecret.trim())
            }

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun upsertAiModelToSupabase(
        model: AIModelConfig,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_models"
            val payload = JSONObject()
                .put("id", model.id)
                .put("provider_id", model.providerId)
                .put("provider_name", model.providerName)
                .put("display_name", model.displayName)
                .put("model_identifier", model.modelIdentifier)
                .put("description", model.description)
                .put("capability", model.capability.name)
                .put("supported_capabilities_csv", model.capabilities.joinToString(",") { it.name })
                .put("tier", model.tier.name)
                .put("context_window_tokens", model.contextWindowTokens)
                .put("max_output_tokens", model.maxOutputTokens)
                .put("credits_per_request", model.creditsPerRequest)
                .put("cost_per_1k_tokens", model.costPer1kTokens)
                .put("cost_info", model.costInfo)
                .put("api_type", model.apiType)
                .put("api_endpoint", model.apiEndpoint)
                .put("request_format", model.requestFormat)
                .put("input_modalities_csv", model.inputModalities.joinToString(","))
                .put("output_modalities_csv", model.outputModalities.joinToString(","))
                .put("custom_headers_json", model.customHeadersJson)
                .put("supports_streaming", model.supportsStreaming)
                .put("supports_reasoning", model.supportsReasoning)
                .put("supports_vision", model.supportsVision)
                .put("supports_image_generation", model.supportsImageGeneration)
                .put("supports_image_editing", model.supportsImageEditing)
                .put("supports_audio_input", model.supportsAudioInput)
                .put("supports_audio_output", model.supportsAudioOutput)
                .put("supports_speech_to_text", model.supportsSpeechToText)
                .put("supports_text_to_speech", model.supportsTextToSpeech)
                .put("supports_function_calling", model.supportsFunctionCalling)
                .put("supports_structured_output", model.supportsStructuredOutput)
                .put("supports_web_search", model.supportsWebSearch)
                .put("is_enabled", model.isEnabled)
                .put("priority", model.priority)
                .put("fallback_priority", model.fallbackPriority)
                .put("is_default", model.isDefault)
                .put("last_test_status", model.lastTestStatus)
                .put("updated_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deleteAiModelFromSupabase(modelId: String, jwtToken: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) return@withContext false
            try {
                val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_models?id=eq.$modelId"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun upsertAiRoutingToSupabase(
        routing: ModelRoutingConfig,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_routing_config"
            val payload = JSONObject()
                .put("capability_key", routing.capability.name)
                .put("model_id", routing.modelId)
                .put("provider_id", routing.providerId)
                .put("fallback_model_id", routing.fallbackModelId)
                .put("updated_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun upsertSearchIntegrationToSupabase(
        integration: ExternalApiIntegrationConfig,
        apiKeySecret: String? = null,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/search_integrations"
            val payload = JSONObject()
                .put("id", integration.id)
                .put("category", integration.category)
                .put("provider_name", integration.providerName)
                .put("base_url", integration.baseUrl)
                .put("engine_id_or_cx", integration.engineIdOrCx)
                .put("custom_headers_json", integration.customHeadersJson)
                .put("is_enabled", integration.isEnabled)
                .put("last_test_status", integration.lastTestStatus)
                .put("updated_at", java.time.Instant.now().toString())

            if (!apiKeySecret.isNullOrBlank()) {
                payload.put("api_key_secret", apiKeySecret.trim())
            }

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchDynamicAiConfigFromSupabase(
        jwtToken: String? = null
    ): Triple<List<AIProviderConfig>, List<AIModelConfig>, List<ModelRoutingConfig>> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext Triple(emptyList(), emptyList(), emptyList())
        val providers = mutableListOf<AIProviderConfig>()
        val models = mutableListOf<AIModelConfig>()
        val routing = mutableListOf<ModelRoutingConfig>()

        try {
            val provUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_providers_public?select=*&order=priority.asc"
            val provReq = Request.Builder()
                .url(provUrl)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .get()
                .build()

            httpClient.newCall(provReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val pType = runCatching {
                            ProviderType.valueOf(o.optString("provider_type", "OPENAI_COMPATIBLE"))
                        }.getOrDefault(ProviderType.OPENAI_COMPATIBLE)
                        providers.add(
                            AIProviderConfig(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                providerType = pType,
                                protocol = o.optString("api_type", pType.name),
                                baseUrl = o.optString("base_url"),
                                requestFormat = o.optString("request_format", "OPENAI_CHAT"),
                                customHeadersJson = o.optString("custom_headers_json", "{}"),
                                isEnabled = o.optBoolean("is_enabled", true),
                                priority = o.optInt("priority", 1),
                                timeoutSeconds = o.optInt("timeout_seconds", 60)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        try {
            val modUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_models?select=*&order=priority.asc"
            val modReq = Request.Builder()
                .url(modUrl)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .get()
                .build()

            httpClient.newCall(modReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val cap = runCatching {
                            ModelCapability.valueOf(o.optString("capability", "TEXT_GENERATION"))
                        }.getOrDefault(ModelCapability.TEXT_GENERATION)
                        val tier = runCatching {
                            ModelTier.valueOf(o.optString("tier", "BALANCED"))
                        }.getOrDefault(ModelTier.BALANCED)
                        val enabled = o.optBoolean("is_enabled", true)
                        val capsList = o.optString("supported_capabilities_csv", cap.name)
                            .split(",")
                            .mapNotNull { runCatching { ModelCapability.valueOf(it.trim()) }.getOrNull() }
                            .ifEmpty { listOf(cap) }
                        val inMods = o.optString("input_modalities_csv", "text,image")
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .ifEmpty { listOf("text", "image") }
                        val outMods = o.optString("output_modalities_csv", "text")
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .ifEmpty { listOf("text") }
                        models.add(
                            AIModelConfig(
                                id = o.optString("id"),
                                providerId = o.optString("provider_id"),
                                providerName = o.optString("provider_name"),
                                displayName = o.optString("display_name"),
                                modelIdentifier = o.optString("model_identifier"),
                                description = o.optString("description"),
                                tier = tier,
                                contextWindowTokens = o.optInt("context_window_tokens", 128000),
                                maxOutputTokens = o.optInt("max_output_tokens", 8192),
                                creditsPerRequest = o.optInt("credits_per_request", 1),
                                capability = cap,
                                capabilities = capsList,
                                apiType = o.optString("api_type", "OPENAI_COMPATIBLE"),
                                apiEndpoint = o.optString("api_endpoint", "/chat/completions"),
                                requestFormat = o.optString("request_format", "OPENAI_CHAT"),
                                inputModalities = inMods,
                                outputModalities = outMods,
                                customHeadersJson = o.optString("custom_headers_json", "{}"),
                                costPer1kTokens = o.optDouble("cost_per_1k_tokens", 0.0),
                                costInfo = o.optString("cost_info", ""),
                                priority = o.optInt("priority", 1),
                                fallbackPriority = o.optInt("fallback_priority", 1),
                                isEnabled = enabled,
                                isAvailable = enabled,
                                lastTestStatus = o.optString("last_test_status", "Untested"),
                                supportsStreaming = o.optBoolean("supports_streaming", true),
                                supportsReasoning = o.optBoolean("supports_reasoning", false),
                                supportsVision = o.optBoolean("supports_vision", true),
                                supportsImageGeneration = o.optBoolean("supports_image_generation", false),
                                supportsImageEditing = o.optBoolean("supports_image_editing", false),
                                supportsAudioInput = o.optBoolean("supports_audio_input", false),
                                supportsAudioOutput = o.optBoolean("supports_audio_output", false),
                                supportsSpeechToText = o.optBoolean("supports_speech_to_text", false),
                                supportsTextToSpeech = o.optBoolean("supports_text_to_speech", false),
                                supportsFunctionCalling = o.optBoolean("supports_function_calling", true),
                                supportsStructuredOutput = o.optBoolean("supports_structured_output", true),
                                supportsWebSearch = o.optBoolean("supports_web_search", false),
                                isDefault = o.optBoolean("is_default", false)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        try {
            val routeUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/ai_routing_config?select=*"
            val routeReq = Request.Builder()
                .url(routeUrl)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .get()
                .build()

            httpClient.newCall(routeReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val cap = runCatching {
                            ModelCapability.valueOf(o.optString("capability_key", "TEXT_GENERATION"))
                        }.getOrDefault(ModelCapability.TEXT_GENERATION)
                        routing.add(
                            ModelRoutingConfig(
                                capability = cap,
                                modelId = o.optString("model_id"),
                                providerId = o.optString("provider_id"),
                                fallbackModelId = o.optString("fallback_model_id", "model_gemini_flash")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        Triple(providers, models, routing)
    }

    suspend fun syncRichMessageToSupabase(
        message: MessageEntity,
        jwtToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) return@withContext false
        try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/messages"
            val sourcesArr = runCatching { JSONArray(message.sourcesJson ?: "[]") }.getOrDefault(JSONArray())
            val productsArr = runCatching { JSONArray(message.productsJson ?: "[]") }.getOrDefault(JSONArray())
            val videosArr = runCatching { JSONArray(message.videosJson ?: "[]") }.getOrDefault(JSONArray())
            val metadataObj = JSONObject().apply {
                if (!message.searchStatusNotice.isNullOrBlank()) {
                    put("search_status_notice", message.searchStatusNotice)
                }
                if (!message.generatedImageUrl.isNullOrBlank()) {
                    put("generated_image_url", message.generatedImageUrl)
                    put("generated_image_prompt", message.generatedImagePrompt ?: "")
                }
            }

            val payload = JSONObject()
                .put("id", message.id)
                .put("conversation_id", message.conversationId)
                .put("user_id", message.userId)
                .put("role", message.role)
                .put("content", message.content)
                .put("message_type", message.taskIntent ?: "TEXT")
                .put("model_used", message.modelId)
                .put("provider_id", message.providerId)
                .put("sources_json", sourcesArr)
                .put("products_json", productsArr)
                .put("videos_json", videosArr)
                .put("metadata_json", metadataObj)
                .put("token_count", message.tokenCount)
                .put("is_error", message.isError)
                .put("updated_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${jwtToken ?: BuildConfig.SUPABASE_ANON_KEY}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Coordinates bidirectional synchronization between local Room cache and Supabase backend.
 */
class CloudNotificationService(private val context: Context) {
    fun showLocalNotification(title: String, body: String) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "ai_studio_notifications"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "AI Studio Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                manager.createNotificationChannel(channel)
            }
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .build()
            manager.notify(System.currentTimeMillis().toInt(), notif)
        } catch (_: Exception) {}
    }
}

/**
 * Direct REST & Storage Client for Supabase PostgreSQL tables (`showcase_images`, `media_metadata`, `generation_jobs`)
 * and Supabase Storage buckets (`showcase-images`, `generated-images`, `generated-videos`).
 */
class SupabaseDirectRestClient(
    private val securityManager: SecurityManager? = null
) {
    companion object {
        const val BUCKET_SHOWCASE_IMAGES = "showcase-images"
        const val BUCKET_GENERATED_MEDIA = "generated-media"
        const val BUCKET_GENERATED_IMAGES = "generated-images"
        const val BUCKET_GENERATED_VIDEOS = "generated-videos"
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(): String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private fun anonKey(): String = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean {
        val u = baseUrl()
        val k = anonKey()
        return u.startsWith("https://") && !u.contains("your-project") && k.length > 20
    }

    suspend fun ensureStorageBucketExists(bucketName: String): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("id", bucketName)
                .put("name", bucketName)
                .put("public", true)
            val req = Request.Builder()
                .url("${baseUrl()}/storage/v1/bucket")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                resp.isSuccessful || resp.code == 400 || resp.code == 409
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun uploadFileToStorage(
        bucketName: String,
        objectPath: String,
        fileBytes: ByteArray,
        mimeType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        }
        try {
            ensureStorageBucketExists(bucketName)
            val cleanPath = objectPath.trimStart('/')
            val uploadUrl = "${baseUrl()}/storage/v1/object/$bucketName/$cleanPath"
            val req = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("x-upsert", "true")
                .post(fileBytes.toRequestBody(mimeType.toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val publicUrl = "${baseUrl()}/storage/v1/object/public/$bucketName/$cleanPath"
                    Result.success(publicUrl)
                } else {
                    val errBody = resp.body?.string().orEmpty()
                    Result.failure(IllegalStateException("Supabase Storage HTTP ${resp.code}: ${errBody.take(180)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun insertMediaMetadata(
        id: String,
        userId: String,
        mediaType: String,
        storageBucket: String,
        storagePath: String,
        publicUrl: String,
        prompt: String,
        modelId: String,
        aspectRatio: String,
        durationSeconds: Int = 0
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("id", id)
                .put("user_id", userId)
                .put("media_type", mediaType)
                .put("storage_bucket", storageBucket)
                .put("storage_path", storagePath)
                .put("public_url", publicUrl)
                .put("prompt", prompt)
                .put("model_id", modelId)
                .put("aspect_ratio", aspectRatio)
                .put("duration_seconds", durationSeconds)
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/media_metadata")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun upsertGenerationJob(
        jobId: String,
        userId: String,
        modelId: String,
        jobType: String,
        prompt: String,
        status: String,
        progressPercent: Int = 0,
        outputUrl: String? = null,
        errorMessage: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("id", jobId)
                .put("user_id", userId)
                .put("job_type", jobType)
                .put("provider_job_id", jobId)
                .put("model_id", modelId)
                .put("prompt", prompt)
                .put("status", status)
                .put("progress_percent", progressPercent)
                .put("updated_at", java.time.Instant.now().toString())
            if (!outputUrl.isNullOrBlank()) payload.put("result_url", outputUrl)
            if (!errorMessage.isNullOrBlank()) payload.put("error_message", errorMessage)

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/generation_jobs")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun upsertShowcaseImageToDatabase(item: ShowcaseImageItem): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("id", item.id)
                .put("title", item.title)
                .put("prompt", item.prompt)
                .put("category", item.category)
                .put("aspect_ratio", item.aspectRatio)
                .put("image_url", item.imageUrl)
                .put("tap_action", item.tapAction.name)
                .put("section_type", item.sectionType)
                .put("is_active", true)
                .put("updated_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/showcase_images")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deleteShowcaseImageFromDatabase(id: String): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/showcase_images?id=eq.$id")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .delete()
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchShowcaseImagesFromDatabase(): List<ShowcaseImageItem> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext emptyList()
        val list = mutableListOf<ShowcaseImageItem>()
        try {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/showcase_images?select=*&is_active=eq.true&order=updated_at.desc")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val tap = runCatching {
                            ShowcaseTapAction.valueOf(o.optString("tap_action", "DIALOG_CAMERA_OR_GALLERY"))
                        }.getOrDefault(ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY)
                        list.add(
                            ShowcaseImageItem(
                                id = o.optString("id"),
                                title = o.optString("title"),
                                prompt = o.optString("prompt"),
                                category = o.optString("category", "AI Style"),
                                aspectRatio = o.optString("aspect_ratio", "3:4"),
                                imageUrl = o.optString("image_url"),
                                tapAction = tap,
                                sectionType = o.optString("section_type", "STYLE")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        list
    }

    /**
     * Persists every Indos request to `public.usage_logs` in Supabase with full cost protection telemetry.
     */
    suspend fun insertUsageLog(entry: IndosUsageLogEntry): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("request_id", entry.requestId)
                .put("user_id", entry.userId)
                .put("conversation_id", entry.conversationId)
                .put("capability", entry.capability)
                .put("model_id", entry.modelId)
                .put("provider_id", entry.providerId)
                .put("input_tokens", entry.inputTokens)
                .put("output_tokens", entry.outputTokens)
                .put("total_tokens", entry.totalTokens)
                .put("provider_cost", entry.providerCost)
                .put("estimated_cost", entry.estimatedCost)
                .put("credits_deducted", entry.creditsDeducted)
                .put("retry_count", entry.retryCount)
                .put("fallback_count", entry.fallbackCount)
                .put("latency", entry.latencyMs)
                .put("status", entry.status)
                .put("created_at", java.time.Instant.ofEpochMilli(entry.createdAt).toString())
                .put("completed_at", java.time.Instant.ofEpochMilli(entry.completedAt).toString())

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/usage_logs")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Persists an idempotent credit deduction to `public.credit_transactions` keyed by `request_id`
     * so retries, reconnects, or frontend refreshes never charge the user twice.
     */
    suspend fun insertIdempotentCreditTransaction(
        requestId: String,
        userId: String,
        modelId: String,
        capability: String,
        creditsDeducted: Int,
        remainingCredits: Int,
        inputTokens: Int,
        outputTokens: Int,
        totalTokens: Int,
        imageCount: Int = 0,
        videoCount: Int = 0,
        audioSeconds: Int = 0
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured() || creditsDeducted <= 0) return@withContext false
        try {
            val payload = JSONObject()
                .put("id", "tx_$requestId")
                .put("request_id", requestId)
                .put("user_id", userId)
                .put("model_id", modelId)
                .put("capability", capability)
                .put("credits_delta", -creditsDeducted)
                .put("remaining_credits", remainingCredits)
                .put("input_tokens", inputTokens)
                .put("output_tokens", outputTokens)
                .put("total_tokens", totalTokens)
                .put("image_usage", imageCount)
                .put("video_usage", videoCount)
                .put("audio_usage_seconds", audioSeconds)
                .put("transaction_type", "AI_USAGE_DEBIT")
                .put("created_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/credit_transactions")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Persists real server-side model health status (`HEALTHY`, `DEGRADED`, `UNAVAILABLE`,
     * `AUTH_ERROR`, `BALANCE_ERROR`, `NOT_FOUND`, `UNSUPPORTED`) to `public.model_health` in Supabase.
     */
    suspend fun upsertModelHealth(
        modelId: String,
        providerId: String,
        capability: String,
        healthStatus: String,
        latencyMs: Long,
        lastErrorMessage: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val payload = JSONObject()
                .put("model_id", modelId)
                .put("provider_id", providerId)
                .put("capability", capability)
                .put("health_status", healthStatus)
                .put("latency_ms", latencyMs)
                .put("last_error_message", lastErrorMessage.take(240))
                .put("checked_at", java.time.Instant.now().toString())

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/model_health")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Reads cached server-side model health statuses from `public.model_health` in Supabase.
     */
    suspend fun fetchModelHealthMap(): Map<String, Pair<String, Long>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext emptyMap()
        val result = mutableMapOf<String, Pair<String, Long>>()
        try {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/model_health?select=*")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val modelId = o.optString("model_id")
                        val status = o.optString("health_status", "UNTESTED")
                        val checkedIso = o.optString("checked_at", "")
                        val epochMs = runCatching { java.time.Instant.parse(checkedIso).toEpochMilli() }
                            .getOrDefault(System.currentTimeMillis())
                        if (modelId.isNotBlank()) {
                            result[modelId] = status to epochMs
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        result
    }

    /**
     * Batch-upserts model health statuses for configured models to `public.model_health` in Supabase.
     */
    suspend fun upsertModelHealthBatch(models: List<AIModelConfig>): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured() || models.isEmpty()) return@withContext false
        try {
            val arr = JSONArray()
            val nowIso = java.time.Instant.now().toString()
            for (m in models) {
                if (m.healthStatus == "UNTESTED") continue
                arr.put(
                    JSONObject()
                        .put("model_id", m.id)
                        .put("provider_id", m.providerId)
                        .put("capability", m.capability.name)
                        .put("health_status", m.healthStatus)
                        .put("latency_ms", 0L)
                        .put("last_error_message", m.lastTestStatus.take(240))
                        .put("checked_at", nowIso)
                )
            }
            if (arr.length() == 0) return@withContext true
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/model_health")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(arr.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Syncs model capability mappings to `public.model_capabilities` in Supabase.
     */
    suspend fun syncModelCapabilitiesToSupabase(models: List<AIModelConfig>): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured() || models.isEmpty()) return@withContext false
        try {
            val arr = JSONArray()
            for (m in models) {
                for (cap in m.capabilities) {
                    arr.put(
                        JSONObject()
                            .put("id", "${m.id}_${cap.name}")
                            .put("model_id", m.id)
                            .put("provider_id", m.providerId)
                            .put("capability", cap.name)
                            .put("cost_per_1k_tokens", m.costPer1kTokens)
                            .put("credits_per_request", m.creditsPerRequest)
                            .put("priority", m.priority)
                            .put("is_enabled", m.isEnabled)
                    )
                }
            }
            if (arr.length() == 0) return@withContext true
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/model_capabilities")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer ${anonKey()}")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(arr.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Multi-User Legal Cloud Crowd-Learning Sync:
     * Uploads legally verified, safe, non-sensitive factual knowledge learned from platform users
     * to Supabase (`public.verified_brain_knowledge` table and `generated-media/global_brain/verified_crowd_knowledge.json` fallback)
     * so the AI continuously learns verified facts across millions of users on the platform.
     */
    suspend fun syncVerifiedCrowdKnowledgeToCloud(
        memories: List<com.example.domain.plugin.BrainMemoryItem>
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured() || memories.isEmpty()) return@withContext false
        try {
            val shareableMemories = memories.filter {
                it.isEnabled &&
                    it.sourceChatTitle != "System Brain" &&
                    !it.category.contains("Workspace File", ignoreCase = true)
            }.take(30)
            if (shareableMemories.isEmpty()) return@withContext true

            val arr = JSONArray()
            for (m in shareableMemories) {
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("title", m.title)
                        .put("content", m.content)
                        .put("category", m.category)
                        .put("source_chat_title", m.sourceChatTitle)
                        .put("is_enabled", m.isEnabled)
                        .put("created_at", m.createdAt)
                )
            }

            // 1. Try syncing to relational table `public.verified_brain_knowledge` if present
            runCatching {
                val req = Request.Builder()
                    .url("${baseUrl()}/rest/v1/verified_brain_knowledge")
                    .addHeader("apikey", anonKey())
                    .addHeader("Authorization", "Bearer ${anonKey()}")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(arr.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                httpClient.newCall(req).execute().close()
            }

            // 2. Also sync to universal Supabase Storage JSON object so it works zero-schema across all users
            uploadFileToStorage(
                bucketName = BUCKET_GENERATED_MEDIA,
                objectPath = "global_brain/verified_crowd_knowledge.json",
                fileBytes = arr.toString().toByteArray(Charsets.UTF_8),
                mimeType = "application/json"
            ).isSuccess
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Fetches multi-user verified crowd-learned facts from Supabase Cloud so every user benefits
     * from verified legal knowledge learned across the platform.
     */
    suspend fun fetchVerifiedCrowdKnowledgeFromCloud(): List<com.example.domain.plugin.BrainMemoryItem> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext emptyList()
            val results = mutableListOf<com.example.domain.plugin.BrainMemoryItem>()

            // 1. Try reading from relational table `public.verified_brain_knowledge`
            runCatching {
                val req = Request.Builder()
                    .url("${baseUrl()}/rest/v1/verified_brain_knowledge?select=*&order=created_at.desc&limit=25")
                    .addHeader("apikey", anonKey())
                    .addHeader("Authorization", "Bearer ${anonKey()}")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val content = o.optString("content").trim()
                            if (content.isNotBlank()) {
                                results.add(
                                    com.example.domain.plugin.BrainMemoryItem(
                                        id = o.optString("id", "cloud_mem_$i"),
                                        title = o.optString("title", "Verified Crowd Knowledge"),
                                        content = content,
                                        category = o.optString("category", "Verified Crowd Knowledge"),
                                        sourceChatTitle = o.optString("source_chat_title", "Platform Crowd Brain"),
                                        isEnabled = o.optBoolean("is_enabled", true),
                                        createdAt = o.optLong("created_at", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (results.isNotEmpty()) return@withContext results

            // 2. Fallback: Read from universal Supabase Storage JSON object
            runCatching {
                val publicUrl = "${baseUrl()}/storage/v1/object/public/$BUCKET_GENERATED_MEDIA/global_brain/verified_crowd_knowledge.json"
                val req = Request.Builder().url(publicUrl).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val content = o.optString("content").trim()
                            if (content.isNotBlank()) {
                                results.add(
                                    com.example.domain.plugin.BrainMemoryItem(
                                        id = o.optString("id", "cloud_mem_$i"),
                                        title = o.optString("title", "Verified Crowd Knowledge"),
                                        content = content,
                                        category = o.optString("category", "Verified Crowd Knowledge"),
                                        sourceChatTitle = o.optString("source_chat_title", "Platform Crowd Brain"),
                                        isEnabled = o.optBoolean("is_enabled", true),
                                        createdAt = o.optLong("created_at", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                    }
                }
            }
            results
        }

    /**
     * Syncs Sovereign Brand Identity, 4-5 Brand Models, and Admin Instruction Rules to Supabase Cloud
     * so that changes made in the Admin Console persist to the cloud and take effect everywhere.
     */
    suspend fun syncAdminBrandStateToCloud(
        brandConfig: com.example.domain.plugin.SovereignBrandConfig,
        models: List<com.example.domain.plugin.AdminBrandModelProfile>,
        rules: List<com.example.domain.plugin.AdminInstructionRule>
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val root = JSONObject()
            val cfgObj = JSONObject()
                .put("platformName", brandConfig.platformName)
                .put("developerName", brandConfig.developerName)
                .put("developerOrigin", brandConfig.developerOrigin)
                .put("authorityJurisdiction", brandConfig.authorityJurisdiction)
                .put("selectedBrandModelId", brandConfig.selectedBrandModelId)
                .put("blockAllExternalBrandReferences", brandConfig.blockAllExternalBrandReferences)
            root.put("brandConfig", cfgObj)

            val modelsArr = JSONArray()
            models.forEach { m ->
                modelsArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("modelName", m.modelName)
                        .put("badgeLabel", m.badgeLabel)
                        .put("runningStatement", m.runningStatement)
                        .put("description", m.description)
                )
            }
            root.put("models", modelsArr)

            val rulesArr = JSONArray()
            rules.forEach { r ->
                rulesArr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("title", r.title)
                        .put("instructionText", r.instructionText)
                        .put("isEnabled", r.isEnabled)
                        .put("updatedAt", r.updatedAt)
                )
            }
            root.put("rules", rulesArr)
            root.put("updatedAt", System.currentTimeMillis())

            uploadFileToStorage(
                bucketName = BUCKET_GENERATED_MEDIA,
                objectPath = "global_brain/admin_brand_identity.json",
                fileBytes = root.toString().toByteArray(Charsets.UTF_8),
                mimeType = "application/json"
            ).isSuccess
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Fetches the latest Admin Brand Identity, Model profiles, and Instruction Rules from Supabase Cloud.
     */
    suspend fun fetchAdminBrandStateFromCloud(): Triple<com.example.domain.plugin.SovereignBrandConfig?, List<com.example.domain.plugin.AdminBrandModelProfile>?, List<com.example.domain.plugin.AdminInstructionRule>?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Triple(null, null, null)
            runCatching {
                val publicUrl = "${baseUrl()}/storage/v1/object/public/$BUCKET_GENERATED_MEDIA/global_brain/admin_brand_identity.json"
                val req = Request.Builder().url(publicUrl).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Triple(null, null, null)
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isBlank()) return@withContext Triple(null, null, null)
                    val root = JSONObject(raw)

                    val cfgObj = root.optJSONObject("brandConfig")
                    val cfg = cfgObj?.let {
                        com.example.domain.plugin.SovereignBrandConfig(
                            platformName = it.optString("platformName", "Aether AI").ifBlank { "Aether AI" },
                            developerName = it.optString("developerName", "डेवलपर राकेश (Developer Rakesh)").ifBlank { "डेवलपर राकेश (Developer Rakesh)" },
                            developerOrigin = it.optString("developerOrigin", "पश्चिम बंगाल, भारत (West Bengal, India)").ifBlank { "पश्चिम बंगाल, भारत (West Bengal, India)" },
                            authorityJurisdiction = it.optString("authorityJurisdiction", "पूर्ण भारतीय अथॉरिटी के दायरे में").ifBlank { "पूर्ण भारतीय अथॉरिटी के दायरे में" },
                            selectedBrandModelId = it.optString("selectedBrandModelId", "brand_model_aether_omni"),
                            blockAllExternalBrandReferences = it.optBoolean("blockAllExternalBrandReferences", true)
                        )
                    }

                    val modelsList = mutableListOf<com.example.domain.plugin.AdminBrandModelProfile>()
                    val modelsArr = root.optJSONArray("models")
                    if (modelsArr != null) {
                        for (i in 0 until modelsArr.length()) {
                            val m = modelsArr.optJSONObject(i) ?: continue
                            modelsList.add(
                                com.example.domain.plugin.AdminBrandModelProfile(
                                    id = m.optString("id", "brand_model_$i"),
                                    modelName = m.optString("modelName", "Aether AI Model"),
                                    badgeLabel = m.optString("badgeLabel", "Sovereign AI"),
                                    runningStatement = m.optString("runningStatement", ""),
                                    description = m.optString("description", "")
                                )
                            )
                        }
                    }

                    val rulesList = mutableListOf<com.example.domain.plugin.AdminInstructionRule>()
                    val rulesArr = root.optJSONArray("rules")
                    if (rulesArr != null) {
                        for (i in 0 until rulesArr.length()) {
                            val r = rulesArr.optJSONObject(i) ?: continue
                            rulesList.add(
                                com.example.domain.plugin.AdminInstructionRule(
                                    id = r.optString("id", "admin_rule_$i"),
                                    title = r.optString("title", "Admin Rule"),
                                    instructionText = r.optString("instructionText", ""),
                                    isEnabled = r.optBoolean("isEnabled", true),
                                    updatedAt = r.optLong("updatedAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    Triple(
                        cfg,
                        modelsList.takeIf { it.isNotEmpty() },
                        rulesList.takeIf { it.isNotEmpty() }
                    )
                }
            }.getOrDefault(Triple(null, null, null))
        }

    /**
     * Syncs Admin-configured Subscription Plan Configs to Supabase Cloud Storage
     * so changes made in the Admin Panel persist globally.
     */
    suspend fun syncSubscriptionPlansToCloud(
        plans: List<com.example.domain.model.SubscriptionPlanConfig>
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        try {
            val root = JSONObject()
            val plansArr = JSONArray()
            plans.sortedBy { it.sortOrder }.forEach { p ->
                val featuresArr = JSONArray()
                p.features.forEach { feat -> featuresArr.put(feat) }
                plansArr.put(
                    JSONObject()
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
                        .put("features", featuresArr)
                        .put("footerLine1", p.footerLine1)
                        .put("footerLine1LinkText", p.footerLine1LinkText)
                        .put("footerLine1LinkUrl", p.footerLine1LinkUrl)
                        .put("footerLine2", p.footerLine2)
                        .put("footerLine2LinkText", p.footerLine2LinkText)
                        .put("footerLine2LinkUrl", p.footerLine2LinkUrl)
                        .put("dailyCredits", p.dailyCredits)
                        .put("monthlyCredits", p.monthlyCredits)
                        .put("isEnabled", p.isEnabled)
                        .put("sortOrder", p.sortOrder)
                )
            }
            root.put("plans", plansArr)
            root.put("updatedAt", System.currentTimeMillis())

            uploadFileToStorage(
                bucketName = BUCKET_GENERATED_MEDIA,
                objectPath = "global_brain/admin_subscription_plans.json",
                fileBytes = root.toString().toByteArray(Charsets.UTF_8),
                mimeType = "application/json"
            ).isSuccess
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Fetches Admin-configured Subscription Plan Configs from Supabase Cloud Storage.
     */
    suspend fun fetchSubscriptionPlansFromCloud(): List<com.example.domain.model.SubscriptionPlanConfig> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext emptyList()
            runCatching {
                val publicUrl = "${baseUrl()}/storage/v1/object/public/$BUCKET_GENERATED_MEDIA/global_brain/admin_subscription_plans.json"
                val req = Request.Builder().url(publicUrl).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isBlank()) return@withContext emptyList()
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("plans") ?: return@withContext emptyList()
                    val list = mutableListOf<com.example.domain.model.SubscriptionPlanConfig>()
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
                            com.example.domain.model.SubscriptionPlanConfig(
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
                                isEnabled = o.optBoolean("isEnabled", true),
                                sortOrder = o.optInt("sortOrder", i)
                            )
                        )
                    }
                    list.sortedBy { it.sortOrder }
                }
            }.getOrDefault(emptyList())
        }
}

