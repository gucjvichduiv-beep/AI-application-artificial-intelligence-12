package com.example.providers.network

import android.content.Context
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
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Dedicated Retrofit interface for KIE.AI (https://kie.ai) asynchronous API.
 * Supports image and video generation tasks using environment variables KIE_BASE_URL and KIE_API_KEY.
 */
interface KieApiService {

    @POST("api/v1/jobs/createTask")
    suspend fun createTask(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: KieCreateTaskRequest
    ): Response<KieCreateTaskResponse>

    @GET("api/v1/jobs/recordInfo")
    suspend fun getRecordInfo(
        @Header("Authorization") authorization: String,
        @Query("taskId") taskId: String
    ): Response<KieRecordInfoResponse>

    @GET
    suspend fun getRecordInfoDynamic(
        @Url url: String,
        @Header("Authorization") authorization: String
    ): Response<KieRecordInfoResponse>
}

@JsonClass(generateAdapter = true)
data class KieCreateTaskRequest(
    @Json(name = "model") val model: String,
    @Json(name = "input") val input: Map<String, Any?>
)

@JsonClass(generateAdapter = true)
data class KieCreateTaskResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "data") val data: KieTaskData? = null
)

@JsonClass(generateAdapter = true)
data class KieTaskData(
    @Json(name = "taskId") val taskId: String? = null,
    @Json(name = "task_id") val taskIdSnake: String? = null
) {
    val resolvedTaskId: String get() = taskId?.takeIf { it.isNotBlank() } ?: taskIdSnake.orEmpty()
}

@JsonClass(generateAdapter = true)
data class KieRecordInfoResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "data") val data: KieRecordData? = null
)

@JsonClass(generateAdapter = true)
data class KieRecordData(
    @Json(name = "taskId") val taskId: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "successFlag") val successFlag: Int? = null,
    @Json(name = "progress") val progress: Int? = null,
    @Json(name = "resultUrls") val resultUrls: List<String>? = null,
    @Json(name = "resultJson") val resultJson: String? = null,
    @Json(name = "failCode") val failCode: String? = null,
    @Json(name = "failMsg") val failMsg: String? = null,
    @Json(name = "error") val error: String? = null,
    @Json(name = "msg") val msg: String? = null
)

data class KieImageGenerationResult(
    val imageUrlOrBase64: String,
    val isBase64: Boolean,
    val taskId: String,
    val model: String,
    val prompt: String
)

data class KieVideoGenerationResult(
    val videoUrl: String,
    val localFilePath: String,
    val previewFrameBase64: String,
    val taskId: String,
    val durationSeconds: Int,
    val resolution: String,
    val aspectRatio: String
)

/**
 * Dedicated KIE API Service Client for asynchronous generation workflows.
 * Reads KIE_BASE_URL and KIE_API_KEY from environment variables/BuildConfig.
 */
class KieApiClient(
    private val securityManager: SecurityManager,
    private val context: Context? = null
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30L, TimeUnit.SECONDS)
        .readTimeout(60L, TimeUnit.SECONDS)
        .writeTimeout(30L, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .protocols(listOf(Protocol.HTTP_1_1))
        .addInterceptor(securityManager.createSecretRedactingInterceptor())
        .build()

    fun getService(baseUrl: String = securityManager.resolveKieBaseUrl()): KieApiService {
        var cleanBaseUrl = baseUrl.trim().removeSuffix("/")
        if (cleanBaseUrl.endsWith("/api/v1")) {
            cleanBaseUrl = cleanBaseUrl.removeSuffix("/api/v1")
        }
        cleanBaseUrl = "$cleanBaseUrl/"
        val retrofit = Retrofit.Builder()
            .baseUrl(cleanBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        return retrofit.create(KieApiService::class.java)
    }

    /**
     * Executes image generation on KIE.AI using the asynchronous task model:
     * 1. Submits creation task via Retrofit with `Authorization: Bearer <API_KEY>`
     * 2. Retrieves `taskId`
     * 3. Polls task progress via `getRecordInfo` until completed/failed
     * 4. Resolves and returns the resulting image
     */
    suspend fun generateImageAsync(
        prompt: String,
        model: String = "nano-banana-pro",
        aspectRatio: String = "1:1",
        sourceImageBase64: String? = null,
        sourceImageMimeType: String = "image/jpeg",
        customBaseUrl: String? = null,
        customApiKey: String? = null,
        testOnlyJobCreation: Boolean = false,
        maxPollAttempts: Int = 75,
        pollIntervalMs: Long = 2500L,
        onProgress: (suspend (status: String, progress: Int) -> Unit)? = null
    ): Result<KieImageGenerationResult> = withContext(Dispatchers.IO) {
        val apiKey = customApiKey?.takeIf { it.isNotBlank() } ?: securityManager.resolveKieApiKey()
        if (apiKey.isBlank() || apiKey.startsWith("YOUR_")) {
            return@withContext Result.failure(
                ProviderHttpException(
                    401,
                    "KIE_MISSING_API_KEY",
                    "KIE API Key is not configured. Please enter your KIE API key from https://kie.ai/api-key in Settings."
                )
            )
        }

        val baseUrl = customBaseUrl?.takeIf { it.isNotBlank() } ?: securityManager.resolveKieBaseUrl()
        val service = getService(baseUrl)
        val authHeader = "Bearer $apiKey"

        val enrichedPrompt = if (!prompt.contains("8k", ignoreCase = true) &&
            !prompt.contains("photorealistic", ignoreCase = true) &&
            !prompt.contains("masterpiece", ignoreCase = true) &&
            !prompt.contains("typography", ignoreCase = true)
        ) {
            "${prompt.trim()}, crisp typography, highly detailed, clean composition, studio lighting, 8k render, masterpiece"
        } else {
            prompt.trim()
        }

        val inputMap = mutableMapOf<String, Any?>(
            "prompt" to enrichedPrompt,
            "aspect_ratio" to aspectRatio.ifBlank { "1:1" }
        )

        if (!sourceImageBase64.isNullOrBlank()) {
            val clean = sourceImageBase64.trim()
            val validRef = when {
                clean.startsWith("http://", true) || clean.startsWith("https://", true) -> clean
                clean.startsWith("data:image", true) && clean.length > 80 -> clean
                !clean.contains("://") && clean.length > 80 -> {
                    val mime = sourceImageMimeType.ifBlank { "image/jpeg" }
                    "data:$mime;base64,$clean"
                }
                else -> null
            }
            if (validRef != null) {
                inputMap["image_url"] = validRef
                inputMap["input_image"] = validRef
                inputMap["image"] = validRef
                inputMap["image_urls"] = listOf(validRef)
            }
        }

        val resolvedModel = when (model.trim()) {
            "4o-image-api", "gpt-4o", "dall-e-3", "chatgpt" -> "4o-image-api"
            "nano-banana-pro", "nano-banana-2" -> "nano-banana-pro"
            "google/imagen4", "imagen4" -> "google/imagen4"
            "google/imagen4-fast" -> "google/imagen4-fast"
            "flux-3/klein-text-to-image", "flux-3", "flux", "flux3" -> "flux-3/klein-text-to-image"
            "qwen2/text-to-image", "qwen2", "qwen" -> "qwen2/text-to-image"
            "grok-imagine/text-to-image", "grok" -> "grok-imagine/text-to-image"
            else -> model.ifBlank { "4o-image-api" }
        }

        // If source image is provided but model is text-to-image, switch to nano-banana-pro
        val finalModel = if (!sourceImageBase64.isNullOrBlank() && (resolvedModel.contains("text-to-image") || resolvedModel == "flux-3/klein-text-to-image")) {
            "nano-banana-pro"
        } else {
            resolvedModel
        }

        if (finalModel.contains("text-to-image") || finalModel == "flux-3/klein-text-to-image") {
            inputMap.remove("image_url")
            inputMap.remove("input_image")
            inputMap.remove("image")
            inputMap.remove("image_urls")
        }

        val createRequest = KieCreateTaskRequest(
            model = finalModel,
            input = inputMap
        )

        // Step 1: Create Task via Retrofit
        var createResponse = runCatching {
            service.createTask(
                authorization = authHeader,
                request = createRequest
            )
        }.getOrElse { e ->
            return@withContext Result.failure(
                ProviderHttpException(0, "KIE_NETWORK_ERROR", "Failed to connect to KIE API at $baseUrl: ${e.message}")
            )
        }

        if (!createResponse.isSuccessful) {
            val errBody = createResponse.errorBody()?.string().orEmpty()
            return@withContext Result.failure(
                ProviderHttpException(createResponse.code(), "KIE_HTTP_ERROR", "KIE createTask failed (HTTP ${createResponse.code()}): $errBody")
            )
        }

        var createBody = createResponse.body()
        var code = createBody?.code ?: 200
        var msg = createBody?.msg.orEmpty()

        val isInsufficient = code == 402 || msg.contains("insufficient", true) || msg.contains("credit", true) || msg.contains("balance", true) || msg.contains("not enough", true)
        val isUnsupportedImage = msg.contains("image_urls is not supported", true) || msg.contains("not supported", true)

        // Fallback on insufficient credits or unsupported parameter
        if ((isInsufficient || isUnsupportedImage) && finalModel != "nano-banana-pro") {
            onProgress?.invoke("Switching to nano-banana-pro due to credits/model constraints...", 5)
            if (isUnsupportedImage) {
                inputMap.remove("image_url")
                inputMap.remove("input_image")
                inputMap.remove("image")
                inputMap.remove("image_urls")
            }
            val fallbackRequest = KieCreateTaskRequest(
                model = "nano-banana-pro",
                input = inputMap
            )
            val fallbackResp = runCatching {
                service.createTask(
                    authorization = authHeader,
                    request = fallbackRequest
                )
            }.getOrNull()
            if (fallbackResp?.isSuccessful == true) {
                createResponse = fallbackResp
                createBody = fallbackResp.body()
                code = createBody?.code ?: 200
                msg = createBody?.msg.orEmpty()
            }
        }

        if (code != 200) {
            val msg = createBody?.msg ?: "Error from KIE AI"
            return@withContext Result.failure(
                ProviderHttpException(code, "KIE_API_ERROR", msg)
            )
        }

        val taskId = createBody?.data?.resolvedTaskId.orEmpty()
        if (taskId.isBlank()) {
            return@withContext Result.failure(
                ProviderHttpException(500, "KIE_MISSING_TASK_ID", "No taskId returned from KIE.AI createTask response.")
            )
        }

        if (testOnlyJobCreation) {
            return@withContext Result.success(
                KieImageGenerationResult(
                    imageUrlOrBase64 = "",
                    isBase64 = false,
                    taskId = taskId,
                    model = resolvedModel,
                    prompt = prompt
                )
            )
        }

        onProgress?.invoke("Task submitted (ID: $taskId), waiting for generation...", 10)

        val cleanRootUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        // Step 2: Asynchronous Resilient Polling (OkHttp + JSONObject)
        var attempts = 0
        while (attempts < maxPollAttempts) {
            attempts++
            delay(pollIntervalMs)

            val json = pollRecordRaw(cleanRootUrl, authHeader, taskId) ?: continue
            val dataObj = json.optJSONObject("data")
            val state = (dataObj?.optCleanString("state")
                ?: dataObj?.optCleanString("status")
                ?: (if (dataObj?.optInt("successFlag", 0) == 1) "success" else "")).lowercase()
            val isSuccess = state == "success" || state == "completed" || state == "succeeded" || dataObj?.optInt("successFlag", 0) == 1
            val failCode = dataObj?.optCleanString("failCode")
            val failMsg = dataObj?.optCleanString("failMsg")
                ?: dataObj?.optCleanString("error")
                ?: dataObj?.optCleanString("msg")
                ?: json.optCleanString("msg")

            val isFailed = state == "fail" || state == "failed" || state == "error" ||
                dataObj?.optInt("successFlag", 0) == -1 ||
                failCode != null ||
                (failMsg != null && !isSuccess && state != "waiting" && state != "processing" && state != "queued")

            val progress = if (dataObj != null && dataObj.has("progress") && !dataObj.isNull("progress")) {
                dataObj.optInt("progress")
            } else {
                (15 + (attempts * 4).coerceAtMost(82))
            }

            onProgress?.invoke("Generating image ($state)...", progress)

            if (isSuccess) {
                val urls = extractMediaUrls(dataObj)
                val finalUrl = urls.firstOrNull { it.isNotBlank() }.orEmpty()

                if (finalUrl.isNotBlank()) {
                    var localSavedRef = finalUrl
                    val downloadedBytes = downloadUrlToBytes(finalUrl)
                    if (downloadedBytes != null && downloadedBytes.isNotEmpty()) {
                        if (context != null) {
                            val localFile = saveBytesToDisk(context, downloadedBytes, taskId, "png")
                            if (localFile != null && localFile.exists() && localFile.length() > 0) {
                                localSavedRef = localFile.absolutePath
                            }
                        }
                    }

                    return@withContext Result.success(
                        KieImageGenerationResult(
                            imageUrlOrBase64 = localSavedRef,
                            isBase64 = false,
                            taskId = taskId,
                            model = resolvedModel,
                            prompt = prompt
                        )
                    )
                }
            } else if (isFailed) {
                val errorMsg = failMsg ?: "KIE AI image task reported state '$state'"
                return@withContext Result.failure(
                    ProviderHttpException(500, "KIE_TASK_FAILED", "KIE Image generation failed: $errorMsg")
                )
            }
        }

        Result.failure(
            ProviderHttpException(
                408,
                "KIE_TIMEOUT",
                "KIE image generation timed out waiting for task '$taskId' after ${(maxPollAttempts * pollIntervalMs) / 1000}s."
            )
        )
    }

    /**
     * Executes video generation on KIE.AI using the asynchronous task model:
     * 1. Submits video creation task via Retrofit
     * 2. Asynchronously polls task progress until complete
     * 3. Resolves and returns video MP4 URL and metadata
     */
    suspend fun generateVideoAsync(
        prompt: String,
        model: String = "wan/2-2-a14b-text-to-video-turbo",
        durationSeconds: Int = 5,
        resolution: String = "720p",
        aspectRatio: String = "16:9",
        inputReferenceUrlOrDataUri: String? = null,
        customBaseUrl: String? = null,
        customApiKey: String? = null,
        testOnlyJobCreation: Boolean = false,
        maxPollAttempts: Int = 80,
        pollIntervalMs: Long = 3000L,
        onStatusUpdate: (suspend (String) -> Unit)? = null
    ): Result<KieVideoGenerationResult> = withContext(Dispatchers.IO) {
        val apiKey = customApiKey?.takeIf { it.isNotBlank() } ?: securityManager.resolveKieApiKey()
        if (apiKey.isBlank() || apiKey.startsWith("YOUR_")) {
            return@withContext Result.failure(
                ProviderHttpException(401, "KIE_MISSING_API_KEY", "KIE API Key is not configured for video generation.")
            )
        }

        val baseUrl = customBaseUrl?.takeIf { it.isNotBlank() } ?: securityManager.resolveKieBaseUrl()
        val service = getService(baseUrl)
        val authHeader = "Bearer $apiKey"

        onStatusUpdate?.invoke("Submitting video job to KIE AI ($model)...")

        val inputMap = mutableMapOf<String, Any?>(
            "prompt" to prompt.trim(),
            "aspect_ratio" to aspectRatio.ifBlank { "16:9" }
        )

        val refInput = inputReferenceUrlOrDataUri?.trim().orEmpty()
        val validRef = when {
            refInput.startsWith("http://", true) || refInput.startsWith("https://", true) -> refInput
            refInput.startsWith("data:", true) && refInput.length > 80 -> refInput
            !refInput.contains("://") && refInput.length > 80 -> "data:image/jpeg;base64,$refInput"
            else -> null
        }
        if (validRef != null) {
            inputMap["image_url"] = validRef
        }

        val targetModel = when {
            model.isNotBlank() && model.contains("seedance", ignoreCase = true) -> "seedance-2-5"
            model.isNotBlank() &&
                !model.contains("bytedance", ignoreCase = true) &&
                model != "kling-3.0" &&
                !model.contains("kling", ignoreCase = true) &&
                model != "wan-2.1" &&
                model != "runway-gen4-turbo" -> model.trim()
            validRef != null -> "wan/2-2-a14b-image-to-video-turbo"
            else -> "seedance-2-5"
        }

        val createRequest = KieCreateTaskRequest(
            model = targetModel,
            input = inputMap
        )

        val createResp = runCatching {
            service.createTask(
                authorization = authHeader,
                request = createRequest
            )
        }.getOrElse { e ->
            return@withContext Result.failure(
                ProviderHttpException(0, "KIE_NETWORK_ERROR", "Failed to connect to KIE API at $baseUrl: ${e.message}")
            )
        }

        if (!createResp.isSuccessful) {
            val errBody = createResp.errorBody()?.string().orEmpty()
            val isCreditErr = createResp.code() == 402 || errBody.contains("insufficient", ignoreCase = true)
            val customMsg = if (isCreditErr) {
                "KIE.AI Video credits insufficient. Video generation requires at least 6–25 credits. Please top up your KIE account balance at https://kie.ai to generate videos."
            } else {
                "KIE video createTask failed (HTTP ${createResp.code()}): $errBody"
            }
            return@withContext Result.failure(
                ProviderHttpException(createResp.code(), "KIE_CREATE_ERROR", customMsg)
            )
        }

        val createBody = createResp.body()
        val code = createBody?.code ?: 200
        if (code != 200) {
            val rawMsg = createBody?.msg ?: "Error from KIE AI"
            val msg = if (code == 402 || rawMsg.contains("insufficient", ignoreCase = true)) {
                "KIE.AI Video credits insufficient. Video generation requires at least 6–25 credits. Please top up your KIE account balance at https://kie.ai."
            } else rawMsg
            return@withContext Result.failure(
                ProviderHttpException(code, "KIE_CREATE_ERROR", msg)
            )
        }

        val taskId = createBody?.data?.resolvedTaskId.orEmpty()
        if (taskId.isBlank()) {
            return@withContext Result.failure(
                ProviderHttpException(500, "KIE_MISSING_TASK_ID", "No taskId returned from KIE.AI video createTask.")
            )
        }

        if (testOnlyJobCreation) {
            return@withContext Result.success(
                KieVideoGenerationResult(
                    videoUrl = "",
                    localFilePath = "",
                    previewFrameBase64 = "",
                    taskId = taskId,
                    durationSeconds = durationSeconds,
                    resolution = resolution,
                    aspectRatio = aspectRatio
                )
            )
        }

        onStatusUpdate?.invoke("Video task queued (#$taskId). Rendering MP4 frames...")

        val cleanRootUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        var attempts = 0
        while (attempts < maxPollAttempts) {
            attempts++
            delay(pollIntervalMs)

            val json = pollRecordRaw(cleanRootUrl, authHeader, taskId) ?: continue
            val dataObj = json.optJSONObject("data")
            val state = (dataObj?.optCleanString("state")
                ?: dataObj?.optCleanString("status")
                ?: (if (dataObj?.optInt("successFlag", 0) == 1) "success" else "")).lowercase()
            val isSuccess = state == "success" || state == "completed" || state == "succeeded" || dataObj?.optInt("successFlag", 0) == 1
            val failCode = dataObj?.optCleanString("failCode")
            val failMsg = dataObj?.optCleanString("failMsg")
                ?: dataObj?.optCleanString("error")
                ?: dataObj?.optCleanString("msg")
                ?: json.optCleanString("msg")

            val isFailed = state == "fail" || state == "failed" || state == "error" ||
                dataObj?.optInt("successFlag", 0) == -1 ||
                failCode != null ||
                (failMsg != null && !isSuccess && state != "waiting" && state != "processing" && state != "queued")

            val progress = if (dataObj != null && dataObj.has("progress") && !dataObj.isNull("progress")) {
                dataObj.optInt("progress")
            } else {
                (10 + (attempts * 3).coerceAtMost(85))
            }

            onStatusUpdate?.invoke("Rendering video progress: $progress% ($state)...")

            if (isSuccess) {
                val urls = extractMediaUrls(dataObj)
                val finalUrl = urls.firstOrNull { it.isNotBlank() }.orEmpty()

                if (finalUrl.isNotBlank()) {
                    onStatusUpdate?.invoke("Video ready! Finalizing metadata...")
                    return@withContext Result.success(
                        KieVideoGenerationResult(
                            videoUrl = finalUrl,
                            localFilePath = finalUrl,
                            previewFrameBase64 = "",
                            taskId = taskId,
                            durationSeconds = durationSeconds,
                            resolution = resolution,
                            aspectRatio = aspectRatio
                        )
                    )
                }
            } else if (isFailed) {
                val errorMsg = failMsg ?: "KIE AI video rendering reported state '$state'"
                return@withContext Result.failure(
                    ProviderHttpException(500, "KIE_TASK_FAILED", "KIE Video generation failed: $errorMsg")
                )
            }
        }

        Result.failure(
            ProviderHttpException(
                408,
                "KIE_TIMEOUT",
                "KIE video generation timed out while rendering task '$taskId' after ${(maxPollAttempts * pollIntervalMs) / 1000}s."
            )
        )
    }

    private fun pollRecordRaw(cleanBaseUrl: String, authHeader: String, taskId: String): JSONObject? {
        val root = cleanBaseUrl.trim()
            .removeSuffix("/")
            .removeSuffix("/api/v1")
            .removeSuffix("/v1")
            .trimEnd('/')
        val pollUrl = "$root/api/v1/jobs/recordInfo?taskId=$taskId"
        return runCatching {
            val req = Request.Builder()
                .url(pollUrl)
                .addHeader("Authorization", authHeader)
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val str = resp.body?.string().orEmpty()
                    if (str.isNotBlank()) JSONObject(str) else null
                } else {
                    android.util.Log.w("KieApi", "pollRecordRaw HTTP ${resp.code} for $pollUrl")
                    null
                }
            }
        }.onFailure { e ->
            android.util.Log.w("KieApi", "pollRecordRaw network error: ${e.message}")
        }.getOrNull()
    }

    private fun extractMediaUrls(dataObj: JSONObject?): List<String> {
        if (dataObj == null) return emptyList()
        val urls = mutableListOf<String>()

        // 1. Direct response object (returned by KIE.AI)
        val respObj = dataObj.optJSONObject("response")
        if (respObj != null) {
            val respUrls = respObj.optJSONArray("resultUrls") ?: respObj.optJSONArray("result_urls")
            if (respUrls != null) {
                for (i in 0 until respUrls.length()) {
                    val u = respUrls.optString(i)
                    if (u.isNotBlank()) urls.add(u)
                }
            }
            listOf("url", "resultUrl", "videoUrl", "output", "imageUrl").forEach { key ->
                val v = respObj.optString(key)
                if (v.isNotBlank() && (v.startsWith("http") || v.startsWith("data:"))) {
                    urls.add(v)
                }
            }
        }

        // 2. Direct dataObj resultUrls array
        val resultUrlsArr = dataObj.optJSONArray("resultUrls") ?: dataObj.optJSONArray("result_urls")
        if (resultUrlsArr != null) {
            for (i in 0 until resultUrlsArr.length()) {
                val u = resultUrlsArr.optString(i)
                if (u.isNotBlank()) urls.add(u)
            }
        }

        // 3. Direct string keys
        listOf("resultUrl", "result_url", "url", "videoUrl", "video_url", "output", "imageUrl", "image_url").forEach { key ->
            val v = dataObj.optString(key)
            if (v.isNotBlank() && (v.startsWith("http") || v.startsWith("data:"))) {
                urls.add(v)
            }
        }

        // 4. Nested string inside resultJson (e.g. {"resultUrls":["https:..."]})
        if (dataObj.has("resultJson")) {
            val resultJsonObj = dataObj.optJSONObject("resultJson")
                ?: runCatching { JSONObject(dataObj.optString("resultJson")) }.getOrNull()
            if (resultJsonObj != null) {
                val innerArr = resultJsonObj.optJSONArray("resultUrls")
                    ?: resultJsonObj.optJSONArray("result_urls")
                    ?: resultJsonObj.optJSONArray("images")
                    ?: resultJsonObj.optJSONArray("videos")
                    ?: resultJsonObj.optJSONArray("urls")
                if (innerArr != null) {
                    for (i in 0 until innerArr.length()) {
                        val u = innerArr.optString(i)
                        if (u.isNotBlank()) urls.add(u)
                    }
                }
                listOf("url", "resultUrl", "videoUrl", "output", "imageUrl").forEach { key ->
                    val v = resultJsonObj.optString(key)
                    if (v.isNotBlank() && (v.startsWith("http") || v.startsWith("data:"))) {
                        urls.add(v)
                    }
                }
            }
        }

        listOf("images", "videos").forEach { key ->
            val arr = dataObj.optJSONArray(key)
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    if (item is String && item.isNotBlank()) {
                        urls.add(item)
                    } else if (item is JSONObject) {
                        val u = item.optString("url").ifBlank { item.optString("resultUrl") }
                        if (u.isNotBlank()) urls.add(u)
                    }
                }
            }
        }

        // 5. Ultimate fallback: Regex extract any https URL to media (tempfile.aiquickdraw.com, .jpg, .png, .mp4, etc.)
        if (urls.isEmpty()) {
            val rawStr = dataObj.toString()
            val matcher = java.util.regex.Pattern.compile("https?://[^\"'\\s\\\\,]+\\.(jpg|jpeg|png|webp|mp4|mov)[^\"'\\s\\\\,]*", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(rawStr)
            while (matcher.find()) {
                val found = matcher.group()
                if (found.isNotBlank()) {
                    urls.add(found)
                }
            }
            if (urls.isEmpty() && rawStr.contains("tempfile.aiquickdraw.com")) {
                val tempfileMatcher = java.util.regex.Pattern.compile("https?://tempfile\\.aiquickdraw\\.com/[^\"'\\s\\\\,]+").matcher(rawStr)
                while (tempfileMatcher.find()) {
                    urls.add(tempfileMatcher.group())
                }
            }
        }

        return urls.distinct()
    }

    private fun downloadUrlToBytes(url: String): ByteArray? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0")
                .header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.bytes()
                } else {
                    android.util.Log.w("KieApi", "downloadUrlToBytes failed HTTP ${resp.code} for $url")
                    null
                }
            }
        }.getOrNull()
    }

    private fun saveBytesToDisk(ctx: Context, bytes: ByteArray, taskId: String, ext: String): File? {
        return runCatching {
            val dir = File(ctx.filesDir, "generated_images").apply { mkdirs() }
            val cleanId = taskId.ifBlank { System.currentTimeMillis().toString() }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "kie_${cleanId}.$ext")
            FileOutputStream(file).use { it.write(bytes) }
            file
        }.getOrNull()
    }

    private fun downloadUrlToBase64(url: String): String {
        return runCatching {
            val req = Request.Builder().url(url).build()
            val resp = okHttpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                val bytes = resp.body?.bytes()
                if (bytes != null && bytes.isNotEmpty()) {
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                } else ""
            } else ""
        }.getOrDefault("")
    }

    private fun JSONObject.optCleanString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key).trim()
        return if (v.isEmpty() || v.equals("null", ignoreCase = true)) null else v
    }
}
