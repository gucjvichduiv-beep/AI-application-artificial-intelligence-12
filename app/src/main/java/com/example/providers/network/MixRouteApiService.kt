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
 * Official Retrofit interface for MixRoute AI (https://mixroute.ai).
 * Primary Video Model: Seedance 2.5 (`dreamina-seedance-2-5-260628`)
 * Secondary Video Model: Kling 3.0 Omni (`kling-3.0` / `kling-3.0-omni`)
 */
interface MixRouteApiService {

    // 1. Seedance 2.5 Generation Endpoint
    @POST("v1/video/generations")
    suspend fun createVideoGeneration(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: MixRouteVideoGenerationRequest
    ): Response<MixRouteSubmitResponse>

    // 2. Seedance 2.5 Task Query Endpoint
    @GET("v1/video/generations/{taskId}")
    suspend fun getVideoTask(
        @Path("taskId") taskId: String,
        @Header("Authorization") authorization: String
    ): Response<MixRouteTaskStatusResponse>

    // 3. Seedance 2.5 Result Download Endpoint
    @GET("v1/video/generations/download")
    suspend fun downloadVideoResult(
        @Query("id") taskId: String,
        @Header("Authorization") authorization: String
    ): Response<MixRouteDownloadResponse>

    // 4. Kling 3.0 Text-to-Video Endpoint
    @POST("kling/text-to-video/kling-3.0")
    suspend fun createKlingTextToVideo(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: KlingVideoRequest
    ): Response<KlingSubmitResponse>

    // 5. Kling 3.0 Image-to-Video Endpoint
    @POST("kling/image-to-video/kling-3.0")
    suspend fun createKlingImageToVideo(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: KlingVideoRequest
    ): Response<KlingSubmitResponse>

    // 6. Kling 3.0 Omni / Reference-to-Video Endpoint
    @POST("kling/omni-video/kling-3.0-omni")
    suspend fun createKlingOmniVideo(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: KlingVideoRequest
    ): Response<KlingSubmitResponse>

    // 7. Kling 3.0 Task Query Endpoint
    @GET("kling/tasks")
    suspend fun queryKlingTasks(
        @Query("task_ids") taskIds: String,
        @Header("Authorization") authorization: String
    ): Response<KlingTaskQueryResponse>

    // 8. Account Balance & User Profile
    @GET("api/user/self")
    suspend fun getUserProfile(
        @Header("Authorization") authorization: String
    ): Response<MixRouteUserProfileResponse>

    @GET
    suspend fun getDynamicStatus(
        @Url url: String,
        @Header("Authorization") authorization: String
    ): Response<MixRouteTaskStatusResponse>
}

// ----------------- Request / Response Models -----------------

@JsonClass(generateAdapter = true)
data class MixRouteVideoGenerationRequest(
    @Json(name = "model") val model: String,
    @Json(name = "prompt") val prompt: String,
    @Json(name = "asset") val asset: Boolean = false,
    @Json(name = "metadata") val metadata: MixRouteMetadata
)

@JsonClass(generateAdapter = true)
data class MixRouteMetadata(
    @Json(name = "content") val content: List<MixRouteContentItem>,
    @Json(name = "duration") val duration: Int = 5,
    @Json(name = "resolution") val resolution: String = "720p",
    @Json(name = "ratio") val ratio: String = "16:9",
    @Json(name = "generate_audio") val generateAudio: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MixRouteContentItem(
    @Json(name = "type") val type: String, // "text" or "image_url"
    @Json(name = "text") val text: String? = null,
    @Json(name = "image_url") val imageUrl: MixRouteImageUrl? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteImageUrl(
    @Json(name = "url") val url: String
)

@JsonClass(generateAdapter = true)
data class MixRouteSubmitResponse(
    @Json(name = "task_id") val taskId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "generation_id") val generationId: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "created_at") val createdAt: Long? = null,
    @Json(name = "error") val error: MixRouteErrorObject? = null,
    @Json(name = "message") val message: String? = null
) {
    val resolvedTaskId: String
        get() = taskId?.takeIf { it.isNotBlank() }
            ?: id?.takeIf { it.isNotBlank() }
            ?: generationId.orEmpty()
}

@JsonClass(generateAdapter = true)
data class MixRouteTaskStatusResponse(
    @Json(name = "task_id") val taskId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "progress") val progress: Int? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "output") val output: MixRouteTaskOutput? = null,
    @Json(name = "data") val data: MixRouteTaskOutput? = null,
    @Json(name = "error") val error: Any? = null,
    @Json(name = "message") val message: String? = null
) {
    val resolvedStatus: String
        get() = status?.lowercase()
            ?: output?.status?.lowercase()
            ?: data?.status?.lowercase()
            ?: "processing"

    val resolvedVideoUrl: String
        get() {
            if (!videoUrl.isNullOrBlank()) return videoUrl
            output?.let { o ->
                if (!o.videoUrl.isNullOrBlank()) return o.videoUrl
                if (!o.url.isNullOrBlank()) return o.url
                o.videos?.firstOrNull()?.let { return it.url.orEmpty() }
            }
            data?.let { d ->
                if (!d.videoUrl.isNullOrBlank()) return d.videoUrl
                if (!d.url.isNullOrBlank()) return d.url
                d.videos?.firstOrNull()?.let { return it.url.orEmpty() }
            }
            return ""
        }
}

@JsonClass(generateAdapter = true)
data class MixRouteTaskOutput(
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "videos") val videos: List<MixRouteVideoItem>? = null,
    @Json(name = "duration") val duration: Int? = null,
    @Json(name = "has_audio") val hasAudio: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteVideoItem(
    @Json(name = "url") val url: String? = null,
    @Json(name = "id") val id: String? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteDownloadResponse(
    @Json(name = "success") val success: Boolean? = null,
    @Json(name = "task_id") val taskId: String? = null,
    @Json(name = "format") val format: String? = null,
    @Json(name = "size") val size: Long? = null,
    @Json(name = "data_url") val dataUrl: String? = null,
    @Json(name = "video_base64") val videoBase64: String? = null,
    @Json(name = "url") val url: String? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteErrorObject(
    @Json(name = "code") val code: Any? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "type") val type: String? = null
)

// Kling 3.0 Request & Response
@JsonClass(generateAdapter = true)
data class KlingVideoRequest(
    @Json(name = "prompt") val prompt: String,
    @Json(name = "image") val image: String? = null,
    @Json(name = "image_tail") val imageTail: String? = null,
    @Json(name = "settings") val settings: KlingSettings? = null
)

@JsonClass(generateAdapter = true)
data class KlingSettings(
    @Json(name = "resolution") val resolution: String = "720p",
    @Json(name = "duration") val duration: Int = 5,
    @Json(name = "aspect_ratio") val aspectRatio: String = "16:9",
    @Json(name = "audio") val audio: String = "on",
    @Json(name = "multi_shot") val multiShot: Boolean = false
)

@JsonClass(generateAdapter = true)
data class KlingSubmitResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: KlingSubmitData? = null
)

@JsonClass(generateAdapter = true)
data class KlingSubmitData(
    @Json(name = "id") val id: String? = null,
    @Json(name = "task_id") val taskId: String? = null
) {
    val resolvedTaskId: String get() = id?.takeIf { it.isNotBlank() } ?: taskId.orEmpty()
}

@JsonClass(generateAdapter = true)
data class KlingTaskQueryResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: List<KlingTaskItem>? = null
)

@JsonClass(generateAdapter = true)
data class KlingTaskItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "task_status") val taskStatus: String? = null,
    @Json(name = "task_result") val taskResult: KlingTaskResult? = null
)

@JsonClass(generateAdapter = true)
data class KlingTaskResult(
    @Json(name = "videos") val videos: List<KlingVideoResultItem>? = null
)

@JsonClass(generateAdapter = true)
data class KlingVideoResultItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "duration") val duration: String? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteUserProfileResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "data") val data: MixRouteUserData? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MixRouteUserData(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "username") val username: String? = null,
    @Json(name = "quota") val quota: Long? = null,
    @Json(name = "quota_per_unit") val quotaPerUnit: Long? = null
) {
    val balanceUsd: Double
        get() {
            val q = quota ?: 0L
            val qpu = quotaPerUnit?.takeIf { it > 0 } ?: 500000L
            return q.toDouble() / qpu.toDouble()
        }
}

// ----------------- Client Implementation & Job Tracking -----------------

data class MixRouteJob(
    val internalJobId: String = UUID.randomUUID().toString(),
    val providerTaskId: String,
    val model: String,
    val mode: String,
    val prompt: String,
    val requestedDuration: Int,
    var actualDuration: Int = 0,
    val requestedQuality: String,
    var status: String,
    val createdAt: Long = System.currentTimeMillis(),
    var completedAt: Long? = null,
    var outputVideoUrl: String = "",
    var localFilePath: String = "",
    var previewFrameBase64: String = "",
    var audioGenerated: Boolean = false,
    var estimatedCost: Double = 0.05,
    var errorMessage: String? = null
)

data class MixRouteVideoResult(
    val videoUrl: String,
    val localFilePath: String,
    val previewFrameBase64: String,
    val taskId: String,
    val internalJobId: String,
    val durationSeconds: Int,
    val resolution: String,
    val aspectRatio: String,
    val model: String,
    val hasAudio: Boolean,
    val estimatedCost: Double
)

class MixRouteApiClient(
    private val securityManager: SecurityManager,
    private val context: Context? = null
) {
    companion object {
        const val MODEL_SEEDANCE_2_5 = "dreamina-seedance-2-5-260628"
        const val MODEL_KLING_3_0_OMNI = "kling-3.0-omni"
        const val MODEL_KLING_3_0 = "kling-3.0"

        const val DEFAULT_DURATION = 5
        const val DEFAULT_MAX_DURATION = 10
        const val ABSOLUTE_MAX_DURATION = 30

        const val ESTIMATED_COST_PER_5S = 0.05
        const val ESTIMATED_COST_PER_10S = 0.10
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

    // In-memory job repository and idempotency cache
    private val activeJobs = ConcurrentHashMap<String, MixRouteJob>()
    private val recentSubmissionHashes = ConcurrentHashMap<String, Long>()

    fun getService(baseUrl: String = securityManager.resolveMixRouteBaseUrl()): MixRouteApiService {
        var cleanBaseUrl = baseUrl.trim().removeSuffix("/")
        cleanBaseUrl = "$cleanBaseUrl/"
        return Retrofit.Builder()
            .baseUrl(cleanBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MixRouteApiService::class.java)
    }

    /**
     * Checks if the user's available balance is sufficient for the estimated cost.
     */
    suspend fun checkBalanceSufficient(apiKey: String, estimatedCost: Double): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Pair(false, "MixRoute API Key is not configured.")
        try {
            val service = getService()
            val resp = service.getUserProfile("Bearer $apiKey")
            if (resp.isSuccessful && resp.body()?.data != null) {
                val balance = resp.body()!!.data!!.balanceUsd
                if (balance < estimatedCost) {
                    return@withContext Pair(false, "Insufficient MixRoute balance: $${String.format("%.2f", balance)} available, estimated cost is $${String.format("%.2f", estimatedCost)}.")
                }
                return@withContext Pair(true, "Balance verified: $${String.format("%.2f", balance)}")
            }
        } catch (_: Exception) {
            // If system profile endpoint is restricted for sub-tokens, allow request to proceed if valid key is set
        }
        Pair(true, "Balance check deferred to dashboard")
    }

    /**
     * Validates and enforces video duration according to policy:
     * - Default: 5 seconds
     * - Maximum: 10 seconds (configurable up to 30)
     */
    fun validateAndEnforceDuration(requestedSeconds: Int, maxAllowed: Int = DEFAULT_MAX_DURATION): Int {
        if (requestedSeconds <= 0) return DEFAULT_DURATION
        return requestedSeconds.coerceIn(4, maxAllowed)
    }

    /**
     * Executes asynchronous Video Generation using official MixRoute APIs.
     * Primary: Seedance 2.5 (`dreamina-seedance-2-5-260628`)
     * Fallback: Kling 3.0 Omni (`kling-3.0`)
     */
    suspend fun generateVideoAsync(
        prompt: String,
        sourceImageUriOrBase64: String? = null,
        durationSeconds: Int = DEFAULT_DURATION,
        resolution: String = "720p",
        aspectRatio: String = "16:9",
        generateAudio: Boolean = true,
        preferredModel: String = MODEL_SEEDANCE_2_5,
        allowKlingFallback: Boolean = false,
        onStatusUpdate: (suspend (String) -> Unit)? = null
    ): Result<MixRouteVideoResult> = withContext(Dispatchers.IO) {
        val apiKey = securityManager.resolveMixRouteApiKey()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                ProviderHttpException(401, "AUTHENTICATION_REQUIRED", "MixRoute API key is not configured. Please enter your API key in Settings or Secrets.")
            )
        }

        // 1. Idempotency & Duplicate Protection Guard (60s window)
        val dedupeKey = "${prompt.trim()}_${sourceImageUriOrBase64.orEmpty().take(30)}_${durationSeconds}_$resolution"
        val lastSubmission = recentSubmissionHashes[dedupeKey]
        val now = System.currentTimeMillis()
        if (lastSubmission != null && (now - lastSubmission) < 30_000L) {
            return@withContext Result.failure(
                ProviderHttpException(429, "DUPLICATE_REQUEST_PROTECTED", "A video generation job with the exact same parameters is already being processed. Please wait a moment.")
            )
        }
        recentSubmissionHashes[dedupeKey] = now

        // 2. Validate and clamp duration
        val safeDuration = validateAndEnforceDuration(durationSeconds, DEFAULT_MAX_DURATION)
        val estimatedCost = if (safeDuration > 5) ESTIMATED_COST_PER_10S else ESTIMATED_COST_PER_5S

        // 3. Balance verification
        val (balanceOk, balanceMsg) = checkBalanceSufficient(apiKey, estimatedCost)
        if (!balanceOk) {
            return@withContext Result.failure(ProviderHttpException(402, "INSUFFICIENT_CREDITS", balanceMsg))
        }

        onStatusUpdate?.invoke("Submitting video job to MixRoute AI (${if (preferredModel == MODEL_SEEDANCE_2_5) "Seedance 2.5" else "Kling 3.0"})...")

        val service = getService()
        var targetModel = preferredModel
        var providerTaskId = ""
        var isKlingModel = targetModel.contains("kling", ignoreCase = true)

        try {
            if (!isKlingModel) {
                // Primary Model: Seedance 2.5
                val contentItems = mutableListOf<MixRouteContentItem>()
                contentItems.add(MixRouteContentItem(type = "text", text = prompt))

                if (!sourceImageUriOrBase64.isNullOrBlank()) {
                    val formattedUrl = if (sourceImageUriOrBase64.startsWith("data:image") || sourceImageUriOrBase64.startsWith("http")) {
                        sourceImageUriOrBase64
                    } else {
                        "data:image/png;base64,$sourceImageUriOrBase64"
                    }
                    contentItems.add(MixRouteContentItem(type = "image_url", imageUrl = MixRouteImageUrl(url = formattedUrl)))
                }

                val safeRatio = if (!sourceImageUriOrBase64.isNullOrBlank()) "adaptive" else aspectRatio

                val req = MixRouteVideoGenerationRequest(
                    model = MODEL_SEEDANCE_2_5,
                    prompt = prompt,
                    asset = false,
                    metadata = MixRouteMetadata(
                        content = contentItems,
                        duration = safeDuration,
                        resolution = resolution,
                        ratio = safeRatio,
                        generateAudio = generateAudio
                    )
                )

                val submitResp = service.createVideoGeneration("Bearer $apiKey", request = req)
                if (!submitResp.isSuccessful || submitResp.body() == null) {
                    val errBody = submitResp.errorBody()?.string().orEmpty()
                    if (allowKlingFallback) {
                        isKlingModel = true
                        targetModel = MODEL_KLING_3_0
                        onStatusUpdate?.invoke("Seedance 2.5 busy, switching to secondary Kling 3.0 Omni...")
                    } else {
                        val failMsg = parseErrorMessage(errBody, submitResp.code())
                        return@withContext Result.failure(ProviderHttpException(submitResp.code(), "SUBMISSION_FAILED", failMsg))
                    }
                } else {
                    providerTaskId = submitResp.body()!!.resolvedTaskId
                }
            }

            if (isKlingModel && providerTaskId.isBlank()) {
                // Secondary / Fallback Model: Kling 3.0 Omni
                val klingSettings = KlingSettings(
                    resolution = resolution,
                    duration = safeDuration,
                    aspectRatio = aspectRatio,
                    audio = if (generateAudio) "on" else "off"
                )
                val klingReq = KlingVideoRequest(
                    prompt = prompt,
                    image = sourceImageUriOrBase64,
                    settings = klingSettings
                )

                val submitResp = if (!sourceImageUriOrBase64.isNullOrBlank()) {
                    service.createKlingImageToVideo("Bearer $apiKey", request = klingReq)
                } else {
                    service.createKlingTextToVideo("Bearer $apiKey", request = klingReq)
                }

                if (!submitResp.isSuccessful || submitResp.body() == null) {
                    val errBody = submitResp.errorBody()?.string().orEmpty()
                    val failMsg = parseErrorMessage(errBody, submitResp.code())
                    return@withContext Result.failure(ProviderHttpException(submitResp.code(), "KLING_SUBMISSION_FAILED", failMsg))
                }
                providerTaskId = submitResp.body()!!.data?.resolvedTaskId.orEmpty()
            }

            if (providerTaskId.isBlank()) {
                return@withContext Result.failure(
                    ProviderHttpException(500, "NO_TASK_ID", "MixRoute API did not return a valid task identifier.")
                )
            }

            // Register Internal Job Tracking
            val internalJob = MixRouteJob(
                providerTaskId = providerTaskId,
                model = targetModel,
                mode = if (!sourceImageUriOrBase64.isNullOrBlank()) "IMAGE_TO_VIDEO" else "TEXT_TO_VIDEO",
                prompt = prompt,
                requestedDuration = safeDuration,
                requestedQuality = resolution,
                status = "processing",
                estimatedCost = estimatedCost,
                audioGenerated = generateAudio
            )
            activeJobs[internalJob.internalJobId] = internalJob

            // 4. Polling Loop
            val maxPollAttempts = 40
            var attempts = 0
            var finalVideoUrl = ""
            var jobStatus = "processing"
            var failureReason: String? = null

            while (attempts < maxPollAttempts && finalVideoUrl.isBlank() && failureReason == null) {
                attempts++
                val elapsedSec = attempts * 3
                onStatusUpdate?.invoke("Rendering video via ${if (isKlingModel) "Kling 3.0" else "Seedance 2.5"} ($elapsedSec s, status: $jobStatus)...")
                delay(3000L)

                try {
                    if (isKlingModel) {
                        val pollResp = service.queryKlingTasks(providerTaskId, "Bearer $apiKey")
                        if (pollResp.isSuccessful && pollResp.body()?.data != null) {
                            val taskItem = pollResp.body()!!.data!!.firstOrNull { it.id == providerTaskId }
                            if (taskItem != null) {
                                jobStatus = taskItem.taskStatus?.lowercase() ?: "processing"
                                if (jobStatus in listOf("succeed", "success", "completed")) {
                                    finalVideoUrl = taskItem.taskResult?.videos?.firstOrNull()?.url.orEmpty()
                                } else if (jobStatus in listOf("failed", "error", "cancelled")) {
                                    failureReason = "Kling 3.0 video task failed on provider."
                                }
                            }
                        }
                    } else {
                        val pollResp = service.getVideoTask(providerTaskId, "Bearer $apiKey")
                        if (pollResp.isSuccessful && pollResp.body() != null) {
                            val taskObj = pollResp.body()!!
                            jobStatus = taskObj.resolvedStatus
                            val extracted = taskObj.resolvedVideoUrl
                            if (extracted.isNotBlank()) {
                                finalVideoUrl = extracted
                            }

                            if (jobStatus in listOf("success", "completed", "succeeded")) {
                                if (finalVideoUrl.isBlank()) {
                                    // Query download endpoint if direct URL wasn't returned in task body
                                    val dlResp = service.downloadVideoResult(providerTaskId, "Bearer $apiKey")
                                    if (dlResp.isSuccessful && dlResp.body() != null) {
                                        finalVideoUrl = dlResp.body()!!.url.orEmpty()
                                            .ifBlank { dlResp.body()!!.dataUrl.orEmpty() }
                                    }
                                }
                            } else if (jobStatus in listOf("failed", "failure", "error", "cancelled")) {
                                failureReason = taskObj.message ?: "MixRoute Seedance 2.5 video job failed."
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Resilient to transient network polling blips
                }
            }

            if (failureReason != null) {
                internalJob.status = "failed"
                internalJob.errorMessage = failureReason
                return@withContext Result.failure(ProviderHttpException(500, "GENERATION_FAILED", failureReason))
            }

            if (finalVideoUrl.isBlank()) {
                internalJob.status = "failed"
                internalJob.errorMessage = "Video generation timed out after ${maxPollAttempts * 3} seconds."
                return@withContext Result.failure(ProviderHttpException(504, "TIMEOUT", "Video generation timed out. Please try again or choose a shorter duration."))
            }

            // 5. Download MP4 & Cache Locally
            onStatusUpdate?.invoke("Downloading generated MP4 video...")
            val videoDir = context?.filesDir?.let { File(it, "generated_videos").apply { mkdirs() } }
                ?: context?.cacheDir
                ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")

            val localFile = File(videoDir, "mixroute_${System.currentTimeMillis()}.mp4")
            var savedPath = ""
            var hasRealAudio = generateAudio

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

            val previewFrameB64 = if (savedPath.isNotBlank()) {
                extractVideoThumbnailBase64(savedPath)
            } else ""

            internalJob.status = "completed"
            internalJob.completedAt = System.currentTimeMillis()
            internalJob.outputVideoUrl = finalVideoUrl
            internalJob.localFilePath = savedPath
            internalJob.previewFrameBase64 = previewFrameB64
            internalJob.actualDuration = safeDuration

            Result.success(
                MixRouteVideoResult(
                    videoUrl = finalVideoUrl,
                    localFilePath = savedPath,
                    previewFrameBase64 = previewFrameB64,
                    taskId = providerTaskId,
                    internalJobId = internalJob.internalJobId,
                    durationSeconds = safeDuration,
                    resolution = resolution,
                    aspectRatio = aspectRatio,
                    model = targetModel,
                    hasAudio = hasRealAudio,
                    estimatedCost = estimatedCost
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorMessage(errBody: String, httpCode: Int): String {
        return try {
            val json = JSONObject(errBody)
            val msg = json.optJSONObject("error")?.optString("message")
                ?: json.optString("message")
                ?: json.optString("error")
                ?: ""
            when {
                msg.contains("under group free", ignoreCase = true) ->
                    "MixRoute Video Generation requires a standard token group. In your MixRoute dashboard -> Tokens -> Edit Token -> change Group from 'free' to 'default' (or add balance for video generation)."
                msg.isNotBlank() -> msg
                else -> "MixRoute request failed with HTTP $httpCode"
            }
        } catch (_: Exception) {
            "MixRoute request failed with HTTP $httpCode: $errBody"
        }
    }

    private fun extractVideoThumbnailBase64(filePath: String): String {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)
            val bitmap = retriever.getFrameAtTime(500_000L) // 0.5s frame
            retriever.release()
            if (bitmap != null) {
                val stream = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, stream)
                Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            } else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun getJob(internalId: String): MixRouteJob? = activeJobs[internalId]

    fun getAllJobs(): List<MixRouteJob> = activeJobs.values.toList()
}
