package com.example.domain.download

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class DownloadStatus {
    STARTING,
    COMPLETE
}

data class DownloadedFileNotice(
    val fileName: String,
    val fileUri: Uri? = null,
    val mimeType: String = "text/plain",
    val isHtml: Boolean = false,
    val status: DownloadStatus = DownloadStatus.COMPLETE,
    val timestamp: Long = System.currentTimeMillis()
)

object DownloadedFileManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _currentNotice = MutableStateFlow<DownloadedFileNotice?>(null)
    val currentNotice: StateFlow<DownloadedFileNotice?> = _currentNotice.asStateFlow()

    fun dismiss() {
        _currentNotice.value = null
    }

    /**
     * Initiates the full 2-step download lifecycle:
     * 1. Displays "Starting download" bottom bar (Screenshot 1).
     * 2. Saves file silently to MediaStore Downloads and app cache.
     * 3. Transitions bottom bar to "Download complete" + "Open" (Screenshot 2).
     * 4. Posts "Download Manager" notification in Android notification shade (Screenshot 3).
     */
    fun startDownload(
        context: Context,
        rawFileName: String,
        code: String,
        explicitMimeType: String? = null
    ) {
        val fileName = rawFileName.trim().ifBlank { "downloaded_file.txt" }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val isHtml = ext in setOf("html", "htm")
        val mimeType = explicitMimeType ?: when (ext) {
            "html", "htm" -> "text/html"
            "xml" -> "text/xml"
            "json" -> "application/json"
            "css" -> "text/css"
            "js" -> "text/javascript"
            "swb" -> "application/octet-stream"
            "py" -> "text/x-python"
            "kt" -> "text/x-kotlin"
            "java" -> "text/x-java-source"
            "sql" -> "application/sql"
            "php" -> "text/x-php"
            else -> "text/plain"
        }

        // Step 1: Immediately show "Starting download" (Screenshot 1)
        _currentNotice.value = DownloadedFileNotice(
            fileName = fileName,
            fileUri = null,
            mimeType = mimeType,
            isHtml = isHtml,
            status = DownloadStatus.STARTING
        )

        // Step 2 & 3: Save to storage & notify in background (Screenshot 2 & 3)
        scope.launch(Dispatchers.IO) {
            delay(500L) // Realistic transition delay

            try {
                // 1. Cache exports dir for reliable FileProvider sharing & opening
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val cacheFile = File(exportsDir, fileName)
                cacheFile.writeText(code, Charsets.UTF_8)

                val shareableUri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cacheFile
                )

                // 2. Save to public MediaStore Downloads
                try {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        }
                    }
                    val mediaUri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                    if (mediaUri != null) {
                        resolver.openOutputStream(mediaUri)?.use { out ->
                            out.write(code.toByteArray(Charsets.UTF_8))
                        }
                    }
                } catch (_: Exception) {}

                // 3. Post system notification in Android notification drawer (Screenshot 3)
                postDownloadNotification(context, fileName, shareableUri, mimeType, isHtml)

                // 4. Update in-app bottom bar to "Download complete" + "Open" (Screenshot 2)
                _currentNotice.value = DownloadedFileNotice(
                    fileName = fileName,
                    fileUri = shareableUri,
                    mimeType = mimeType,
                    isHtml = isHtml,
                    status = DownloadStatus.COMPLETE
                )
            } catch (e: Exception) {
                _currentNotice.value = null
            }
        }
    }

    /**
     * Backward-compatible synchronous/immediate save helper.
     */
    fun saveAndNotify(
        context: Context,
        rawFileName: String,
        code: String,
        explicitMimeType: String? = null
    ): Uri? {
        val fileName = rawFileName.trim().ifBlank { "downloaded_file.txt" }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val isHtml = ext in setOf("html", "htm")
        val mimeType = explicitMimeType ?: when (ext) {
            "html", "htm" -> "text/html"
            "xml" -> "text/xml"
            "json" -> "application/json"
            "css" -> "text/css"
            "js" -> "text/javascript"
            "swb" -> "application/octet-stream"
            "py" -> "text/x-python"
            "kt" -> "text/x-kotlin"
            "java" -> "text/x-java-source"
            "sql" -> "application/sql"
            "php" -> "text/x-php"
            else -> "text/plain"
        }

        startDownload(context, fileName, code, mimeType)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cacheFile = File(exportsDir, fileName)
        cacheFile.writeText(code, Charsets.UTF_8)
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Posts system notification in Android notification shade (Screenshot 3).
     */
    fun postDownloadNotification(
        context: Context,
        fileName: String,
        uri: Uri,
        mimeType: String,
        isHtml: Boolean
    ) {
        val channelId = "downloads_manager_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Download Manager",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Download Manager notifications for downloaded files"
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = if (isHtml) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        } else {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }

        val chooser = Intent.createChooser(intent, "Open $fileName")
        val pendingIntent = PendingIntent.getActivity(
            context,
            fileName.hashCode(),
            chooser,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
        )

        val badgeBitmap = createDownloadBadgeBitmap()

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setLargeIcon(badgeBitmap)
            .setSubText("Download Manager")
            .setContentTitle(fileName)
            .setContentText("Download complete.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(fileName.hashCode(), notification)
        } catch (_: SecurityException) {}
    }

    /**
     * Creates a circular blue badge with download icon matching Screenshot 3.
     */
    private fun createDownloadBadgeBitmap(): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Blue circle background (#1D64D8)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(29, 100, 216)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, circlePaint)

        // White arrow & tray
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            strokeWidth = 6f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val cx = size / 2f
        // Vertical arrow shaft
        canvas.drawLine(cx, 26f, cx, 54f, whitePaint)
        // Arrow head
        canvas.drawLine(cx - 14f, 42f, cx, 56f, whitePaint)
        canvas.drawLine(cx + 14f, 42f, cx, 56f, whitePaint)
        // Tray line at bottom
        canvas.drawLine(cx - 16f, 68f, cx + 16f, 68f, whitePaint)

        return bitmap
    }

    /**
     * Opens the downloaded file in the browser (for HTML) or appropriate viewer app.
     */
    fun openFile(context: Context, notice: DownloadedFileNotice) {
        val targetUri = notice.fileUri ?: return
        try {
            if (notice.isHtml) {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(targetUri, "text/html")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "Open ${notice.fileName} in Browser"))
                    return
                } catch (_: Exception) {
                    val browserIntent = Intent(Intent.ACTION_VIEW, targetUri).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (context !is Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    context.startActivity(browserIntent)
                    return
                }
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, notice.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            try {
                context.startActivity(Intent.createChooser(intent, "Open ${notice.fileName}"))
                return
            } catch (_: Exception) {
                val wildcardIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(targetUri, "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(Intent.createChooser(wildcardIntent, "Open ${notice.fileName}"))
                return
            }
        } catch (e: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    data = targetUri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallback)
            } catch (_: Exception) {}
        }
    }
}
