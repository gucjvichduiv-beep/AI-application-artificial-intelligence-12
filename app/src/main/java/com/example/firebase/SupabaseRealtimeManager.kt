package com.example.firebase

import android.content.Context
import android.util.Log
import com.aistudio.aetherai.ultimate.BuildConfig
import com.example.data.local.AetherDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Production Supabase Realtime Manager for Live Chat Synchronization.
 * Connects via WebSocket to Supabase Realtime (Phoenix protocol) to listen for
 * live database inserts and updates on 'conversations' and 'messages'.
 * Automatically reflects remote changes into the local Room cache (AetherDao).
 */
class SupabaseRealtimeManager(
    private val dao: AetherDao
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // No read timeout for long-lived WebSocket
        .build()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private val refCounter = AtomicInteger(1)

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    companion object {
        private const val TAG = "AetherRealtime"
    }

    fun isConfigured(): Boolean {
        val url = BuildConfig.SUPABASE_URL
        val key = BuildConfig.SUPABASE_ANON_KEY
        return url.isNotBlank() &&
            !url.contains("your-project.supabase.co") &&
            !url.contains("mock.supabase.co") &&
            key.isNotBlank() &&
            key != "YOUR_SUPABASE_ANON_PUBLIC_KEY" &&
            key != "mock_supabase_anon_key"
    }

    fun connect() {
        if (!isConfigured() || _isConnected.value) return

        val httpUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val wsBaseUrl = if (httpUrl.startsWith("https://")) {
            httpUrl.replaceFirst("https://", "wss://")
        } else {
            httpUrl.replaceFirst("http://", "ws://")
        }
        val wsUrl = "$wsBaseUrl/realtime/v1/websocket?apikey=${BuildConfig.SUPABASE_ANON_KEY}&vsn=1.0.0"

        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "Connected to Supabase Realtime WebSocket")
                _isConnected.value = true
                startHeartbeat()
                joinChannel("realtime:public:messages", "messages")
                joinChannel("realtime:public:conversations", "conversations")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "Closing Supabase Realtime: $code - $reason")
                _isConnected.value = false
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "Supabase Realtime failure: ${t.message}")
                _isConnected.value = false
                heartbeatJob?.cancel()
                scheduleReconnect()
            }
        })
    }

    fun disconnect() {
        heartbeatJob?.cancel()
        webSocket?.close(1000, "App closed")
        webSocket = null
        _isConnected.value = false
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && _isConnected.value) {
                delay(25_000)
                try {
                    val heartbeat = JSONObject()
                        .put("topic", "phoenix")
                        .put("event", "heartbeat")
                        .put("payload", JSONObject())
                        .put("ref", refCounter.incrementAndGet().toString())
                    webSocket?.send(heartbeat.toString())
                } catch (e: Exception) {
                    Log.e(TAG, "Heartbeat send error: ${e.message}")
                }
            }
        }
    }

    private fun joinChannel(topic: String, table: String) {
        val payload = JSONObject().apply {
            val config = JSONObject().apply {
                put("broadcast", JSONObject().put("self", false))
                put("presence", JSONObject().put("key", ""))
                val changes = org.json.JSONArray().apply {
                    put(JSONObject().put("event", "INSERT").put("schema", "public").put("table", table))
                    put(JSONObject().put("event", "UPDATE").put("schema", "public").put("table", table))
                }
                put("postgres_changes", changes)
            }
            put("config", config)
        }

        val joinMsg = JSONObject()
            .put("topic", topic)
            .put("event", "phx_join")
            .put("payload", payload)
            .put("ref", refCounter.incrementAndGet().toString())

        webSocket?.send(joinMsg.toString())
    }

    private fun scheduleReconnect() {
        scope.launch {
            delay(5000)
            if (!_isConnected.value) {
                connect()
            }
        }
    }

    private fun handleIncomingMessage(text: String) {
        try {
            val json = JSONObject(text)
            val event = json.optString("event")
            val payload = json.optJSONObject("payload") ?: return

            if (event == "postgres_changes") {
                val data = payload.optJSONObject("data") ?: return
                val table = data.optString("table")
                val record = data.optJSONObject("record") ?: return

                when (table) {
                    "messages" -> parseAndUpsertMessage(record)
                    "conversations" -> parseAndUpsertConversation(record)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error handling realtime message: ${e.message}")
        }
    }

    private fun parseAndUpsertMessage(record: JSONObject) {
        scope.launch {
            try {
                val id = record.optString("id", "")
                val convId = record.optString("conversation_id", "")
                val userId = record.optString("user_id", "")
                val role = record.optString("role", "assistant")
                val content = record.optString("content", "")
                val modelId = record.optString("model_id", "gemini-2.5-flash")
                val providerId = record.optString("provider_id", "google")
                val tokenCount = record.optInt("token_count", 0)

                if (id.isNotBlank() && convId.isNotBlank()) {
                    val existing = dao.getMessageById(id)
                    val messageEntity = MessageEntity(
                        id = id,
                        conversationId = convId,
                        userId = userId,
                        role = role,
                        content = content,
                        modelId = modelId,
                        providerId = providerId,
                        tokenCount = tokenCount,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    dao.upsertMessage(messageEntity)
                    Log.d(TAG, "Live synced message $id for conversation $convId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upsert realtime message: ${e.message}")
            }
        }
    }

    private fun parseAndUpsertConversation(record: JSONObject) {
        scope.launch {
            try {
                val id = record.optString("id", "")
                val userId = record.optString("user_id", "")
                val title = record.optString("title", "New Conversation")
                val modelId = record.optString("selected_model_id", "gemini-2.5-flash")
                val providerId = record.optString("provider_id", "google")
                val isPinned = record.optBoolean("is_pinned", false)
                val isArchived = record.optBoolean("is_archived", false)

                if (id.isNotBlank()) {
                    val existing = dao.getConversationById(id)
                    val convEntity = ConversationEntity(
                        id = id,
                        userId = userId,
                        title = title,
                        selectedModelId = modelId,
                        providerId = providerId,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                        syncStatus = "SYNCED"
                    )
                    dao.upsertConversation(convEntity)
                    Log.d(TAG, "Live synced conversation $id: $title")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upsert realtime conversation: ${e.message}")
            }
        }
    }
}
