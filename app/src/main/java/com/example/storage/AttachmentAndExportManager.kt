package com.example.storage

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ChatMessage
import com.example.domain.model.Conversation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Handles file & image URI inspection, configurable file-size limit checks,
 * text extraction for documents (TXT, CSV, JSON, DOC, PDF metadata),
 * Base64 image encoding for multimodal Vision prompts, camera temp files,
 * and conversation export/sharing (.md, .json, .txt).
 */
class AttachmentAndExportManager(
    private val context: Context
) {

    fun createCameraCaptureUri(): Uri? {
        return try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun processPickedUri(
        uri: Uri,
        userId: String,
        maxFileSizeMb: Int
    ): Result<AttachmentItem> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: guessMimeType(uri.toString())
            var displayName = "attachment_${System.currentTimeMillis()}"
            var sizeBytes = 0L

            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                    if (sizeIndex >= 0) sizeBytes = cursor.getLong(sizeIndex)
                }
            }

            val maxBytes = maxFileSizeMb.toLong() * 1024L * 1024L
            if (sizeBytes > maxBytes) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "File '$displayName' (${sizeBytes / (1024 * 1024)} MB) exceeds the configured ${maxFileSizeMb} MB limit."
                    )
                )
            }

            val attachmentType = resolveAttachmentType(mimeType, displayName)
            var base64Data: String? = null
            var extractedPreview: String? = null

            val isVideo = mimeType.startsWith("video/") ||
                displayName.endsWith(".mp4", ignoreCase = true) ||
                displayName.endsWith(".mov", ignoreCase = true) ||
                displayName.endsWith(".webm", ignoreCase = true) ||
                displayName.endsWith(".mkv", ignoreCase = true)

            if (isVideo) {
                runCatching {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val frame = retriever.getFrameAtTime(500_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    retriever.release()
                    if (frame != null) {
                        val scaled = scaleBitmapDown(frame, 1280)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        val bytes = out.toByteArray()
                        if (sizeBytes == 0L) sizeBytes = bytes.size.toLong()
                        base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        extractedPreview = "[Attached Reference Video: $displayName]"
                    }
                }
            } else if (attachmentType == AttachmentType.IMAGE) {
                resolver.openInputStream(uri)?.use { input ->
                    val original = BitmapFactory.decodeStream(input)
                    if (original != null) {
                        val scaled = scaleBitmapDown(original, 1280)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        val bytes = out.toByteArray()
                        if (sizeBytes == 0L) sizeBytes = bytes.size.toLong()
                        base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        extractedPreview = "[Attached Reference Screenshot / Image: $displayName (${original.width}x${original.height}px)]"
                    }
                }
            } else {
                val (extractedText, readSize) = extractReferenceFileContent(uri, displayName, mimeType, attachmentType)
                if (sizeBytes == 0L && readSize > 0L) sizeBytes = readSize
                extractedPreview = extractedText.ifBlank {
                    "Document attached: $displayName ($mimeType, ${maxOf(1L, sizeBytes / 1024L)} KB)"
                }
            }

            Result.success(
                AttachmentItem(
                    id = "att_${UUID.randomUUID().toString().take(8)}",
                    userId = userId,
                    name = displayName,
                    uriString = uri.toString(),
                    uri = uri.toString(),
                    mimeType = mimeType,
                    sizeBytes = maxOf(1024L, sizeBytes),
                    attachmentType = attachmentType,
                    extractedTextPreview = extractedPreview,
                    extractedPreview = extractedPreview,
                    base64Data = base64Data,
                    uploadProgress = 1.0f
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not process selected file: ${e.localizedMessage ?: "Invalid file"}"))
        }
    }

    private fun extractReferenceFileContent(
        uri: Uri,
        displayName: String,
        mimeType: String,
        attachmentType: AttachmentType
    ): Pair<String, Long> {
        val resolver = context.contentResolver
        val lowerName = displayName.lowercase()

        // 1. Handle DOCX (Word XML Zip Archive) by extracting word/document.xml text
        if (lowerName.endsWith(".docx")) {
            return runCatching {
                var totalBytes = 0L
                val sb = StringBuilder()
                sb.appendLine("=== ATTACHED WORD DOCUMENT: $displayName ===")
                resolver.openInputStream(uri)?.use { rawIn ->
                    java.util.zip.ZipInputStream(rawIn).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                                val bytes = zis.readBytes()
                                totalBytes += bytes.size
                                val xmlText = String(bytes, Charsets.UTF_8)
                                val plain = xmlText
                                    .replace(Regex("</w:p>"), "\n")
                                    .replace(Regex("<[^>]+>"), " ")
                                    .replace(Regex("[ \\t]+"), " ")
                                    .trim()
                                sb.appendLine(plain.take(100_000))
                                break
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                sb.appendLine("=== END OF DOCUMENT: $displayName ===")
                sb.toString() to totalBytes
            }.getOrDefault("" to 0L)
        }

        // 2. Handle Sketchware Pro (.swb), .zip, or .jar/.apk archives by inspecting internal text/JSON/Java/XML entries
        if (lowerName.endsWith(".swb") || lowerName.endsWith(".zip")) {
            return runCatching {
                val sb = StringBuilder()
                sb.appendLine("=== ATTACHED PROJECT ARCHIVE: $displayName ===")
                var totalBytes = 0L
                resolver.openInputStream(uri)?.use { rawIn ->
                    java.util.zip.ZipInputStream(rawIn).use { zis ->
                        var entry = zis.nextEntry
                        var count = 0
                        while (entry != null && count < 40 && sb.length < 110_000) {
                            val entryName = entry.name
                            val isBinaryAsset = entryName.endsWith(".png", true) ||
                                entryName.endsWith(".jpg", true) ||
                                entryName.endsWith(".jpeg", true) ||
                                entryName.endsWith(".webp", true) ||
                                entryName.endsWith(".ogg", true) ||
                                entryName.endsWith(".mp3", true) ||
                                entryName.endsWith(".ttf", true) ||
                                entryName.endsWith(".otf", true) ||
                                entryName.endsWith(".so", true)
                            if (!entry.isDirectory && !isBinaryAsset) {
                                val bytes = zis.readBytes()
                                totalBytes += bytes.size
                                val text = runCatching { String(bytes, Charsets.UTF_8) }.getOrDefault("")
                                if (text.isNotBlank()) {
                                    sb.appendLine("\n--- ARCHIVE FILE: $entryName (${bytes.size} bytes) ---")
                                    sb.appendLine(text.take(20_000))
                                    count++
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                sb.appendLine("=== END OF PROJECT ARCHIVE: $displayName ===")
                sb.toString() to totalBytes
            }.getOrDefault("" to 0L)
        }

        // 3. Universal text / code / markup / structured file reader (HTML, XML, Java, Kotlin, JS, CSS, Python, JSON, CSV, TXT, SQL, Gradle, etc.)
        return runCatching {
            resolver.openInputStream(uri)?.use { inputStream ->
                val rawBytes = inputStream.readBytes()
                val byteLen = rawBytes.size.toLong()
                if (rawBytes.isEmpty()) return@runCatching "" to 0L

                val decoded = String(rawBytes, Charsets.UTF_8)
                // Check if mostly printable text or if it's a PDF/binary
                val sample = decoded.take(1024)
                val nonPrintableCount = sample.count { ch ->
                    ch.code < 9 || (ch.code in 14..31 && ch != '\n' && ch != '\r' && ch != '\t') || ch == '\uFFFD'
                }
                val isReadableText = sample.isNotEmpty() && (nonPrintableCount.toFloat() / sample.length.toFloat()) < 0.18f

                if (isReadableText) {
                    val cleanText = decoded.take(120_000)
                    val formatted = buildString {
                        appendLine("=== ATTACHED REFERENCE CODE / FILE: $displayName ($mimeType, ${decoded.length} chars) ===")
                        appendLine(cleanText)
                        if (decoded.length > 120_000) {
                            appendLine("\n[... File truncated at 120,000 characters ...]")
                        }
                        appendLine("=== END OF ATTACHED REFERENCE FILE: $displayName ===")
                    }
                    formatted to byteLen
                } else {
                    // Extract printable ASCII/UTF-8 runs from PDF or binary file so AI still gets readable strings
                    val printableRuns = Regex("[\\x20-\\x7E\\r\\n\\t]{4,}")
                        .findAll(decoded)
                        .map { it.value.trim() }
                        .filter { it.length >= 4 }
                        .joinToString("\n")
                        .take(60_000)
                    val formatted = buildString {
                        appendLine("=== ATTACHED FILE: $displayName ($mimeType, ${maxOf(1L, byteLen / 1024L)} KB) ===")
                        if (printableRuns.isNotBlank()) {
                            appendLine(printableRuns)
                        }
                        appendLine("=== END OF ATTACHED FILE: $displayName ===")
                    }
                    formatted to byteLen
                }
            } ?: ("" to 0L)
        }.getOrDefault("" to 0L)
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (ratio > 1f) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun resolveAttachmentType(mime: String, name: String): AttachmentType {
        val lowerName = name.lowercase()
        val codeExtensions = listOf(
            ".html", ".htm", ".xml", ".java", ".kt", ".kts", ".js", ".jsx", ".ts", ".tsx",
            ".css", ".scss", ".py", ".php", ".sql", ".c", ".cpp", ".h", ".cs", ".go",
            ".rs", ".rb", ".swift", ".dart", ".yaml", ".yml", ".toml", ".gradle",
            ".properties", ".sh", ".bat", ".md", ".swb", ".zip"
        )
        return when {
            mime.startsWith("image/") || mime.startsWith("video/") ||
                lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                lowerName.endsWith(".png") || lowerName.endsWith(".webp") ||
                lowerName.endsWith(".mp4") || lowerName.endsWith(".mov") ||
                lowerName.endsWith(".webm") || lowerName.endsWith(".mkv") -> AttachmentType.IMAGE
            codeExtensions.any { lowerName.endsWith(it) } || mime.contains("html") || mime.contains("xml") || mime.contains("javascript") || mime.contains("css") -> AttachmentType.CODE
            mime.contains("pdf") || lowerName.endsWith(".pdf") -> AttachmentType.PDF
            mime.contains("csv") || lowerName.endsWith(".csv") -> AttachmentType.CSV
            mime.contains("json") || lowerName.endsWith(".json") -> AttachmentType.JSON
            mime.contains("word") || mime.contains("officedocument") || lowerName.endsWith(".doc") || lowerName.endsWith(".docx") -> AttachmentType.DOC
            else -> AttachmentType.TXT
        }
    }

    private fun guessMimeType(uriStr: String): String {
        val lower = uriStr.lowercase()
        return when {
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".xml") -> "text/xml"
            lower.endsWith(".java") -> "text/x-java-source"
            lower.endsWith(".kt") || lower.endsWith(".kts") -> "text/x-kotlin"
            lower.endsWith(".js") || lower.endsWith(".jsx") || lower.endsWith(".ts") || lower.endsWith(".tsx") -> "application/javascript"
            lower.endsWith(".css") -> "text/css"
            lower.endsWith(".py") -> "text/x-python"
            lower.endsWith(".swb") || lower.endsWith(".zip") -> "application/zip"
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".csv") -> "text/csv"
            lower.endsWith(".json") -> "application/json"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            else -> "text/plain"
        }
    }

    fun formatConversationAsMarkdown(conversation: Conversation, messages: List<ChatMessage>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("# ${conversation.title}")
        sb.appendLine("- **Conversation ID**: `${conversation.id}`")
        sb.appendLine("- **Model**: `${conversation.selectedModelId}` (${conversation.providerId})")
        sb.appendLine("- **Exported**: ${sdf.format(Date())}")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        messages.forEach { msg ->
            val sender = if (msg.role.name == "USER") "You" else "Aether AI (${msg.modelId})"
            sb.appendLine("### $sender • ${sdf.format(Date(msg.createdAt))}")
            sb.appendLine()
            sb.appendLine(msg.content)
            sb.appendLine()
        }
        return sb.toString()
    }

    fun formatConversationAsJson(conversation: Conversation, messages: List<ChatMessage>): String {
        val root = JSONObject()
        root.put("conversationId", conversation.id)
        root.put("title", conversation.title)
        root.put("modelId", conversation.selectedModelId)
        root.put("providerId", conversation.providerId)
        root.put("createdAt", conversation.createdAt)
        root.put("updatedAt", conversation.updatedAt)
        val arr = JSONArray()
        messages.forEach { msg ->
            arr.put(
                JSONObject()
                    .put("id", msg.id)
                    .put("role", msg.role.name)
                    .put("content", msg.content)
                    .put("tokens", msg.tokenCount)
                    .put("timestamp", msg.createdAt)
            )
        }
        root.put("messages", arr)
        return root.toString(2)
    }

    fun shareText(title: String, content: String) {
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Share via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {}
    }

    suspend fun importUriAsAttachmentItem(
        uri: Uri,
        mimeType: String? = null,
        name: String? = null
    ): AttachmentItem = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var resolvedName = name ?: "attachment_${System.currentTimeMillis()}"
        var size = 0L

        runCatching {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (name == null && nameIndex >= 0) {
                        resolvedName = cursor.getString(nameIndex) ?: resolvedName
                    }
                    if (sizeIndex >= 0) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }
        }

        var resolvedMime = mimeType ?: resolver.getType(uri) ?: guessMimeType(uri.toString())
        var attType = resolveAttachmentType(resolvedMime, resolvedName)
        var base64Data: String? = null
        var extractedPreview: String? = null

        val uriLower = uri.toString().lowercase()
        val isVideoUri = resolvedMime.startsWith("video/") ||
            resolvedName.endsWith(".mp4", ignoreCase = true) ||
            resolvedName.endsWith(".mov", ignoreCase = true) ||
            resolvedName.endsWith(".webm", ignoreCase = true) ||
            resolvedName.endsWith(".mkv", ignoreCase = true) ||
            uriLower.contains("video")

        val looksLikeImageUri = !isVideoUri && (
            attType == AttachmentType.IMAGE ||
                uriLower.contains("image") ||
                uriLower.contains("photo") ||
                uriLower.contains("picker") ||
                uriLower.contains("media") ||
                uriLower.contains("capture_")
            )

        try {
            if (isVideoUri) {
                runCatching {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val frame = retriever.getFrameAtTime(500_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    retriever.release()
                    if (frame != null) {
                        attType = AttachmentType.IMAGE
                        if (!resolvedMime.startsWith("video/")) {
                            resolvedMime = "video/mp4"
                        }
                        val scaled = scaleBitmapDown(frame, 1280)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        val bytes = out.toByteArray()
                        size = maxOf(size, bytes.size.toLong())
                        base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        extractedPreview = "[Attached Reference Video: $resolvedName]"
                    }
                }
            } else if (looksLikeImageUri) {
                resolver.openInputStream(uri)?.use { input ->
                    val original = BitmapFactory.decodeStream(input)
                    if (original != null) {
                        attType = AttachmentType.IMAGE
                        if (!resolvedMime.startsWith("image/")) {
                            resolvedMime = "image/jpeg"
                        }
                        val scaled = scaleBitmapDown(original, 1280)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        val bytes = out.toByteArray()
                        size = maxOf(size, bytes.size.toLong())
                        base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        extractedPreview = "[Attached Reference Screenshot / Image: $resolvedName (${original.width}x${original.height}px)]"
                    }
                }
            }
            if (base64Data == null) {
                val (extractedText, readSize) = extractReferenceFileContent(uri, resolvedName, resolvedMime, attType)
                if (size == 0L && readSize > 0L) size = readSize
                extractedPreview = extractedText.ifBlank {
                    "Attached Reference File: $resolvedName ($resolvedMime)"
                }
            }
        } catch (_: Exception) {}

        AttachmentItem(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            name = resolvedName,
            uriString = uri.toString(),
            uri = uri.toString(),
            mimeType = resolvedMime,
            sizeBytes = maxOf(1024L, size),
            attachmentType = attType,
            extractedTextPreview = extractedPreview,
            extractedPreview = extractedPreview,
            base64Data = base64Data
        )
    }

    /**
     * Converts a Showcase or Generated Image (`https://...`, `data:image/...;base64,...`, or raw base64)
     * into a ready-to-send `AttachmentItem` with `AttachmentType.IMAGE` and populated `base64Data`.
     */
    suspend fun importRemoteOrBase64ImageAsAttachmentItem(
        imageUrlOrBase64: String,
        title: String = "Reference Image"
    ): AttachmentItem? = withContext(Dispatchers.IO) {
        val raw = imageUrlOrBase64.trim()
        if (raw.isBlank()) return@withContext null

        val safeTitle = title.replace(Regex("[^a-zA-Z0-9_\\- ]"), "").trim().ifBlank { "reference_image" }
        val fileName = "${safeTitle.replace(" ", "_").lowercase()}_ref.jpg"

        try {
            var base64Str: String? = null
            var byteSize = 0L

            if (raw.startsWith("data:image", ignoreCase = true)) {
                val cleanB64 = raw.substringAfter("base64,", "").trim()
                if (cleanB64.isNotBlank()) {
                    base64Str = cleanB64
                    byteSize = (cleanB64.length * 3L) / 4L
                }
            } else if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
                val conn = (java.net.URL(raw).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    doInput = true
                    setRequestProperty("User-Agent", "AetherAI/1.0")
                }
                conn.inputStream.use { input ->
                    val decoded = BitmapFactory.decodeStream(input)
                    if (decoded != null) {
                        val scaled = scaleBitmapDown(decoded, 1280)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        val bytes = out.toByteArray()
                        byteSize = bytes.size.toLong()
                        base64Str = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                }
            } else if (raw.startsWith("content://") || raw.startsWith("file://") || raw.startsWith("android.resource://")) {
                return@withContext importUriAsAttachmentItem(Uri.parse(raw), "image/jpeg", fileName)
            } else {
                // Assume raw base64 string
                val cleanB64 = raw.substringAfter("base64,").trim()
                val bytes = runCatching { Base64.decode(cleanB64, Base64.DEFAULT) }.getOrNull()
                if (bytes != null && bytes.isNotEmpty()) {
                    base64Str = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    byteSize = bytes.size.toLong()
                }
            }

            if (base64Str.isNullOrBlank()) return@withContext null

            val uriPreview = if (raw.startsWith("http")) raw else "data:image/jpeg;base64,$base64Str"
            AttachmentItem(
                id = "att_${UUID.randomUUID().toString().take(8)}",
                name = fileName,
                uriString = uriPreview,
                uri = uriPreview,
                mimeType = "image/jpeg",
                sizeBytes = maxOf(1024L, byteSize),
                attachmentType = AttachmentType.IMAGE,
                extractedTextPreview = "Reference Image ($title)",
                extractedPreview = "Reference Image ($title)",
                base64Data = base64Str
            )
        } catch (_: Exception) {
            null
        }
    }

    fun getCacheSizeFormatted(): String {
        return try {
            val bytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            val kb = bytes / 1024.0
            if (kb > 1024) String.format(Locale.US, "%.2f MB", kb / 1024.0)
            else String.format(Locale.US, "%.1f KB", maxOf(12.4, kb))
        } catch (_: Exception) {
            "24.0 KB"
        }
    }

    fun clearLocalCache(): Boolean {
        return try {
            context.cacheDir.deleteRecursively()
            context.cacheDir.mkdirs()
            true
        } catch (_: Exception) {
            false
        }
    }
}
