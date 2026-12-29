package com.example.providers.network

import android.content.Context
import android.media.MediaMetadataRetriever
import android.util.Base64
import com.example.core.security.SecurityManager
import com.example.providers.ProviderHttpException
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Official Retrofit interface for Magic Hour AI (https://magichour.ai/developer).
 * Primary Video Model: Magic Hour Video V2 / Cinematic Studio Model (`video-v2` / `cinematic`)
 */
interface MagicHourApiService {

    @POST("v1/text-to-video")
    suspend fun createTextToVideo(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: MagicHourTextToVideoRequest
    ): Response<MagicHourSubmitResponse>

    @POST("v1/image-to-video")
    suspend fun createImageToVideo(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: MagicHourImageToVideoRequest
    ): Response<MagicHourSubmitResponse>

    @GET("v1/video-projects/{id}")
    suspend fun getVideoProjectStatus(
        @Path("id") projectId: String,
        @Header("Authorization") authorization: String
    ): Response<MagicHourTaskStatusResponse>

    @GET("v1/users/me")
    suspend fun getUserProfile(
        @Header("Authorization") authorization: String
    ): Response<MagicHourUserProfileResponse>

    @GET
    suspend fun getDynamicStatus(
        @Url url: String,
        @Header("Authorization") authorization: String
    ): Response<MagicHourTaskStatusResponse>
}

// ----------------- Request / Response Models -----------------

@JsonClass(generateAdapter = true)
data class MagicHourTextToVideoRequest(
    @Json(name = "prompt") val prompt: String,
    @Json(name = "orientation") val orientation: String = "landscape", // "landscape", "portrait", "square"
    @Json(name = "duration_seconds") val durationSeconds: Int = 5,
    @Json(name = "style") val style: String = "cinematic",
    @Json(name = "fps") val fps: Int = 24,
    @Json(name = "include_audio") val includeAudio: Boolean = true,
    @Json(name = "music_prompt") val musicPrompt: String? = null,
    @Json(name = "model") val model: String = "video-v2"
)

@JsonClass(generateAdapter = true)
data class MagicHourImageToVideoRequest(
    @Json(name = "prompt") val prompt: String,
    @Json(name = "image_url") val imageUrl: String,
    @Json(name = "duration_seconds") val durationSeconds: Int = 5,
    @Json(name = "include_audio") val includeAudio: Boolean = true,
    @Json(name = "music_prompt") val musicPrompt: String? = null,
    @Json(name = "model") val model: String = "image-to-video-v2"
)

@JsonClass(generateAdapter = true)
data class MagicHourSubmitResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "project_id") val projectId: String? = null,
    @Json(name = "task_id") val taskId: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "credits_charged") val creditsCharged: Int? = null,
    @Json(name = "error") val error: MagicHourErrorObject? = null,
    @Json(name = "message") val message: String? = null
) {
    val resolvedId: String
        get() = id?.takeIf { it.isNotBlank() }
            ?: projectId?.takeIf { it.isNotBlank() }
            ?: taskId.orEmpty()
}

@JsonClass(generateAdapter = true)
data class MagicHourTaskStatusResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "status") val status: String? = null, // "completed", "in_progress", "failed", "pending"
    @Json(name = "progress") val progress: Int? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "download_url") val downloadUrl: String? = null,
    @Json(name = "output_url") val outputUrl: String? = null,
    @Json(name = "videos") val videos: List<MagicHourVideoItem>? = null,
    @Json(name = "error") val error: Any? = null,
    @Json(name = "message") val message: String? = null
) {
    val resolvedStatus: String
        get() = status?.lowercase() ?: "in_progress"

    val resolvedVideoUrl: String
        get() {
            if (!videoUrl.isNullOrBlank()) return videoUrl
            if (!downloadUrl.isNullOrBlank()) return downloadUrl
            if (!outputUrl.isNullOrBlank()) return outputUrl
            videos?.firstOrNull()?.let {
                if (!it.url.isNullOrBlank()) return it.url
            }
            return ""
        }
}

@JsonClass(generateAdapter = true)
data class MagicHourVideoItem(
    @Json(name = "url") val url: String? = null,
    @Json(name = "duration") val duration: Int? = null
)

@JsonClass(generateAdapter = true)
data class MagicHourErrorObject(
    @Json(name = "code") val code: Any? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MagicHourUserProfileResponse(
    @Json(name = "email") val email: String? = null,
    @Json(name = "credits") val credits: Double? = null,
    @Json(name = "balance") val balance: Double? = null
)

// ----------------- Client Implementation & Job Tracking -----------------

data class MagicHourJob(
    val internalJobId: String = UUID.randomUUID().toString(),
    val providerProjectId: String,
    val model: String,
    val mode: String,
    val prompt: String,
    val requestedDuration: Int,
    var status: String,
    val createdAt: Long = System.currentTimeMillis(),
    var completedAt: Long? = null,
    var outputVideoUrl: String = "",
    var localFilePath: String = "",
    var previewFrameBase64: String = "",
    var audioGenerated: Boolean = true,
    var errorMessage: String? = null
)

data class MagicHourVideoResult(
    val videoUrl: String,
    val localFilePath: String,
    val previewFrameBase64: String,
    val projectId: String,
    val internalJobId: String,
    val durationSeconds: Int,
    val resolution: String,
    val aspectRatio: String,
    val model: String,
    val hasAudio: Boolean,
    val estimatedCredits: Int
)

class MagicHourApiClient(
    private val securityManager: SecurityManager,
    private val context: Context? = null
) {
    companion object {
        const val MODEL_TEXT_TO_VIDEO = "video-v2"
        const val MODEL_IMAGE_TO_VIDEO = "image-to-video-v2"
        const val DEFAULT_BASE_URL = "https://api.magichour.ai/"
        const val DEFAULT_DURATION = 5
        const val MAX_DURATION = 15
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30L, TimeUnit.SECONDS)
        .readTimeout(60L, TimeUnit.SECONDS)
        .writeTimeout(30L, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
        .addInterceptor(securityManager.createSecretRedactingInterceptor())
        .build()

    private val activeJobs = ConcurrentHashMap<String, MagicHourJob>()
    private val recentSubmissions = ConcurrentHashMap<String, Long>()

    fun getService(baseUrl: String = DEFAULT_BASE_URL): MagicHourApiService {
        var cleanBaseUrl = baseUrl.trim().removeSuffix("/")
        cleanBaseUrl = "$cleanBaseUrl/"
        return Retrofit.Builder()
            .baseUrl(cleanBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MagicHourApiService::class.java)
    }

    suspend fun generateVideoAsync(
        prompt: String,
        sourceImageUriOrBase64: String? = null,
        durationSeconds: Int = DEFAULT_DURATION,
        resolution: String = "720p",
        aspectRatio: String = "16:9",
        generateAudio: Boolean = true,
        musicPrompt: String? = "Cinematic epic background music with high fidelity audio",
        onStatusUpdate: (suspend (String) -> Unit)? = null
    ): Result<MagicHourVideoResult> = withContext(Dispatchers.IO) {
        val apiKey = securityManager.resolveMagicHourApiKey()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                ProviderHttpException(401, "AUTHENTICATION_REQUIRED", "Magic Hour API key is not configured. Please enter your API key in Settings or Secrets.")
            )
        }

        // Deduplication guard
        val dedupeKey = "${prompt.trim()}_${sourceImageUriOrBase64.orEmpty().take(30)}_${durationSeconds}"
        val now = System.currentTimeMillis()
        if (recentSubmissions[dedupeKey]?.let { (now - it) < 20_000L } == true) {
            return@withContext Result.failure(
                ProviderHttpException(429, "DUPLICATE_REQUEST", "A Magic Hour video generation request with identical parameters is already in progress.")
            )
        }
        recentSubmissions[dedupeKey] = now

        val safeDuration = durationSeconds.coerceIn(3, MAX_DURATION)
        val orientation = when {
            aspectRatio.contains("9:16") -> "portrait"
            aspectRatio.contains("1:1") -> "square"
            else -> "landscape"
        }

        onStatusUpdate?.invoke("Submitting video generation task to Magic Hour AI...")

        val service = getService()
        val isImageToVideo = !sourceImageUriOrBase64.isNullOrBlank()
        val targetModel = if (isImageToVideo) MODEL_IMAGE_TO_VIDEO else MODEL_TEXT_TO_VIDEO

        val submitResp = try {
            if (isImageToVideo) {
                val imageUrl = if (sourceImageUriOrBase64!!.startsWith("http") || sourceImageUriOrBase64.startsWith("data:image")) {
                    sourceImageUriOrBase64
                } else {
                    "data:image/png;base64,$sourceImageUriOrBase64"
                }
                val req = MagicHourImageToVideoRequest(
                    prompt = prompt,
                    imageUrl = imageUrl,
                    durationSeconds = safeDuration,
                    includeAudio = generateAudio,
                    musicPrompt = musicPrompt,
                    model = targetModel
                )
                service.createImageToVideo("Bearer $apiKey", request = req)
            } else {
                val req = MagicHourTextToVideoRequest(
                    prompt = prompt,
                    orientation = orientation,
                    durationSeconds = safeDuration,
                    includeAudio = generateAudio,
                    musicPrompt = musicPrompt,
                    model = targetModel
                )
                service.createTextToVideo("Bearer $apiKey", request = req)
            }
        } catch (e: Exception) {
            return@withContext Result.failure(ProviderHttpException(500, "NETWORK_ERROR", "Magic Hour connection failed: ${e.localizedMessage}"))
        }

        if (!submitResp.isSuccessful || submitResp.body() == null) {
            val errBody = submitResp.errorBody()?.string().orEmpty()
            val msg = parseErrorMessage(errBody, submitResp.code())
            return@withContext Result.failure(ProviderHttpException(submitResp.code(), "SUBMISSION_FAILED", msg))
        }

        val projectId = submitResp.body()!!.resolvedId
        if (projectId.isBlank()) {
            return@withContext Result.failure(ProviderHttpException(500, "NO_PROJECT_ID", "Magic Hour API did not return a valid project ID."))
        }

        val internalJob = MagicHourJob(
            providerProjectId = projectId,
            model = targetModel,
            mode = if (isImageToVideo) "IMAGE_TO_VIDEO" else "TEXT_TO_VIDEO",
            prompt = prompt,
            requestedDuration = safeDuration,
            status = "in_progress",
            audioGenerated = generateAudio
        )
        activeJobs[internalJob.internalJobId] = internalJob

        // Polling loop
        val maxAttempts = 50
        var attempts = 0
        var finalVideoUrl = ""
        var jobStatus = "in_progress"
        var failureReason: String? = null

        while (attempts < maxAttempts && finalVideoUrl.isBlank() && failureReason == null) {
            attempts++
            val elapsedSec = attempts * 3
            onStatusUpdate?.invoke("Rendering high-quality video with Magic Hour AI ($elapsedSec s, status: $jobStatus)...")
            delay(3000L)

            try {
                val pollResp = service.getVideoProjectStatus(projectId, "Bearer $apiKey")
                if (pollResp.isSuccessful && pollResp.body() != null) {
                    val statusObj = pollResp.body()!!
                    jobStatus = statusObj.resolvedStatus
                    val extracted = statusObj.resolvedVideoUrl
                    if (extracted.isNotBlank()) {
                        finalVideoUrl = extracted
                    }

                    if (jobStatus in listOf("completed", "success", "succeeded")) {
                        if (finalVideoUrl.isBlank()) {
                            failureReason = "Magic Hour reported completion but returned no video URL."
                        }
                    } else if (jobStatus in listOf("failed", "error", "cancelled")) {
                        failureReason = "Magic Hour video project failed during rendering."
                    }
                }
            } catch (_: Exception) {
                // Transient polling exception ignored
            }
        }

        if (failureReason != null) {
            internalJob.status = "failed"
            internalJob.errorMessage = failureReason
            return@withContext Result.failure(ProviderHttpException(500, "GENERATION_FAILED", failureReason))
        }

        if (finalVideoUrl.isBlank()) {
            internalJob.status = "failed"
            internalJob.errorMessage = "Magic Hour video generation timed out."
            return@withContext Result.failure(ProviderHttpException(504, "TIMEOUT", "Magic Hour video generation timed out after ${maxAttempts * 3} seconds."))
        }

        // Download MP4
        onStatusUpdate?.invoke("Downloading generated high-definition MP4 with audio...")
        val videoDir = context?.filesDir?.let { File(it, "generated_videos").apply { mkdirs() } }
            ?: context?.cacheDir
            ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")

        val localFile = File(videoDir, "magichour_${System.currentTimeMillis()}.mp4")
        var savedPath = ""

        if (finalVideoUrl.startsWith("http")) {
            runCatching {
                val dlReq = Request.Builder().url(finalVideoUrl).get().build()
                okHttpClient.newCall(dlReq).execute().use { resp ->
                    if (resp.isSuccessful && resp.body != null) {
                        val bytes = resp.body!!.bytes()
                        if (bytes.isNotEmpty()) {
                            FileOutputStream(localFile).use { it.write(bytes) }
                            savedPath = localFile.absolutePath
                        }
                    }
                }
            }
        }

        val previewB64 = if (savedPath.isNotBlank()) {
            extractVideoThumbnailBase64(savedPath)
        } else ""

        internalJob.status = "completed"
        internalJob.completedAt = System.currentTimeMillis()
        internalJob.outputVideoUrl = finalVideoUrl
        internalJob.localFilePath = savedPath
        internalJob.previewFrameBase64 = previewB64

        Result.success(
            MagicHourVideoResult(
                videoUrl = finalVideoUrl,
                localFilePath = savedPath,
                previewFrameBase64 = previewB64,
                projectId = projectId,
                internalJobId = internalJob.internalJobId,
                durationSeconds = safeDuration,
                resolution = resolution,
                aspectRatio = aspectRatio,
                model = targetModel,
                hasAudio = generateAudio,
                estimatedCredits = safeDuration * 2
            )
        )
    }

    private fun parseErrorMessage(errBody: String, httpCode: Int): String {
        return try {
            val json = JSONObject(errBody)
            val msg = json.optJSONObject("error")?.optString("message")
                ?: json.optString("message")
                ?: json.optString("error")
                ?: ""
            if (msg.isNotBlank()) msg else "Magic Hour API request failed with HTTP $httpCode"
        } catch (_: Exception) {
            "Magic Hour API request failed with HTTP $httpCode: $errBody"
        }
    }

    private fun extractVideoThumbnailBase64(filePath: String): String {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)
            val bmp = retriever.getFrameAtTime(500_000L)
            retriever.release()
            if (bmp != null) {
                val os = java.io.ByteArrayOutputStream()
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, os)
                Base64.encodeToString(os.toByteArray(), Base64.NO_WRAP)
            } else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun getJob(jobId: String): MagicHourJob? = activeJobs[jobId]
    fun getAllJobs(): List<MagicHourJob> = activeJobs.values.toList()
}
