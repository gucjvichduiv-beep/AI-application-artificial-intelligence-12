package com.example.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Production Firebase Cloud Messaging (FCM) Service for Aether AI.
 * Handles device registration tokens and incoming push notifications.
 * Automatically synchronizes device tokens with Supabase PostgreSQL (public.user_device_tokens)
 * to support personalized and system-wide notifications.
 */
class AetherFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val TAG = "AetherFCM"
        const val CHANNEL_ID = "aether_push_notifications"
        const val CHANNEL_NAME = "Aether AI Notifications"
        const val PREFS_NAME = "aether_fcm_prefs"
        const val KEY_FCM_TOKEN = "device_fcm_token"

        fun getSavedToken(context: Context): String? {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_FCM_TOKEN, null)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Device Token received: ${token.take(12)}...")

        // Save token locally
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FCM_TOKEN, token)
            .apply()

        // Sync token to Supabase user_device_tokens if user is authenticated
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
            ?: getSharedPreferences("aether_auth_session", Context.MODE_PRIVATE).getString("uid", null)

        if (!currentUserId.isNullOrBlank()) {
            serviceScope.launch {
                try {
                    val supabaseRepo = SupabaseServiceRepository(applicationContext)
                    supabaseRepo.syncDeviceFcmToken(
                        token = token,
                        userId = currentUserId,
                        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
                    )
                    Log.d(TAG, "FCM token synced with Supabase for user $currentUserId")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to sync FCM token with Supabase: ${e.message}")
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "Aether AI Notification"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "You have an update from Aether AI."

        val chatId = remoteMessage.data["chatId"]
        val notificationType = remoteMessage.data["type"] ?: "system"

        showNotification(title, body, chatId, notificationType)
    }

    private fun showNotification(title: String, body: String, chatId: String?, notificationType: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create high-importance channel on Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chat messages, AI generation updates, and security alerts"
                enableLights(true)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!chatId.isNullOrBlank()) {
                putExtra("chatId", chatId)
            }
            putExtra("notificationType", notificationType)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
