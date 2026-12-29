package com.example.providers

import android.content.Context
import com.example.core.security.SecurityManager
import com.example.domain.model.ApiTestResult
import com.example.domain.model.ExternalApiIntegrationConfig
import com.example.domain.model.ProductCatalogCardItem
import com.example.domain.model.WebSourceCardItem
import com.example.domain.model.YouTubeVideoCardItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Locale
import java.util.UUID

interface SearchProvider {
    suspend fun searchWeb(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<WebSourceCardItem>>

    suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult
}

interface ProductProvider {
    suspend fun searchProducts(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<ProductCatalogCardItem>>

    suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult
}

interface YouTubeProvider {
    suspend fun searchVideos(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<YouTubeVideoCardItem>>

    suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult
}

class DynamicWebSearchProvider(
    private val securityManager: SecurityManager
) : SearchProvider {

    private val httpClient by lazy { ProviderHttpClient.create(securityManager, 30L) }

    override suspend fun searchWeb(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<WebSourceCardItem>> = withContext(Dispatchers.IO) {
        if (!config.isEnabled) {
            return@withContext Result.failure(
                IllegalStateException("Live Web Search integration is disabled in Admin Panel.")
            )
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Web Search API key is not configured. Configure it in Admin Panel > Search & Product APIs.")
            )
        }

        val baseUrl = config.baseUrl.trim()
        try {
            if (baseUrl.contains("googleapis.com/customsearch")) {
                val urlBuilder = baseUrl.toHttpUrlOrNull()?.newBuilder()
                    ?: return@withContext Result.failure(IllegalArgumentException("Invalid Google Custom Search URL"))
                urlBuilder.addQueryParameter("key", cleanKey)
                if (config.engineIdOrCx.isNotBlank()) {
                    urlBuilder.addQueryParameter("cx", config.engineIdOrCx.trim())
                }
                urlBuilder.addQueryParameter("q", query)
                urlBuilder.addQueryParameter("num", "6")

                val reqBuilder = Request.Builder().url(urlBuilder.build()).get()
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Web Search HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val items = json.optJSONArray("items") ?: JSONArray()
                    val results = parseWebItemsFromJsonArray(items)
                    Result.success(results)
                }
            } else if (baseUrl.contains("tavily.com")) {
                val payload = JSONObject()
                    .put("api_key", cleanKey)
                    .put("query", query)
                    .put("max_results", 6)
                val reqBuilder = Request.Builder()
                    .url(baseUrl)
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Tavily Search HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val items = json.optJSONArray("results") ?: JSONArray()
                    Result.success(parseWebItemsFromJsonArray(items))
                }
            } else {
                // Default: Serper.dev / REST JSON Search endpoint
                val payload = JSONObject()
                    .put("q", query)
                    .put("num", 6)
                val reqBuilder = Request.Builder()
                    .url(baseUrl)
                    .addHeader("X-API-KEY", cleanKey)
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Web Search HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val items = json.optJSONArray("organic")
                        ?: json.optJSONArray("results")
                        ?: json.optJSONArray("items")
                        ?: JSONArray()
                    Result.success(parseWebItemsFromJsonArray(items))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult {
        val startMs = System.currentTimeMillis()
        val res = searchWeb("latest technology news", config.copy(isEnabled = true), apiKey)
        val latency = System.currentTimeMillis() - startMs
        return res.fold(
            onSuccess = { items ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = true,
                    statusTitle = "Connected / Working",
                    message = "Connected / Working (${items.size} live web sources returned in ${latency}ms)",
                    latencyMs = latency
                )
            },
            onFailure = { err ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = false,
                    statusTitle = "Failed",
                    message = "Failed: ${err.message ?: "Unable to connect to Web Search API"}",
                    latencyMs = latency
                )
            }
        )
    }

    private fun parseWebItemsFromJsonArray(arr: JSONArray): List<WebSourceCardItem> {
        val list = mutableListOf<WebSourceCardItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("link").ifBlank { obj.optString("url") }.trim()
            if (!url.startsWith("http")) continue
            val title = obj.optString("title").ifBlank { extractDomain(url) }
            val snippet = obj.optString("snippet")
                .ifBlank { obj.optString("content") }
                .ifBlank { obj.optString("description") }
            val domain = extractDomain(url)
            list.add(
                WebSourceCardItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    domain = domain,
                    description = snippet,
                    url = url,
                    faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=64"
                )
            )
        }
        return list
    }
}

class DynamicProductSearchProvider(
    private val securityManager: SecurityManager
) : ProductProvider {

    private val httpClient by lazy { ProviderHttpClient.create(securityManager, 30L) }

    override suspend fun searchProducts(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<ProductCatalogCardItem>> = withContext(Dispatchers.IO) {
        if (!config.isEnabled) {
            return@withContext Result.failure(
                IllegalStateException("Live Product Search API is disabled in Admin Panel.")
            )
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Product Search API key is not configured. Configure it in Admin Panel > Search & Product APIs.")
            )
        }

        val baseUrl = config.baseUrl.trim()
        try {
            if (baseUrl.contains("googleapis.com/customsearch")) {
                val urlBuilder = baseUrl.toHttpUrlOrNull()?.newBuilder()
                    ?: return@withContext Result.failure(IllegalArgumentException("Invalid Product Search URL"))
                urlBuilder.addQueryParameter("key", cleanKey)
                if (config.engineIdOrCx.isNotBlank()) {
                    urlBuilder.addQueryParameter("cx", config.engineIdOrCx.trim())
                }
                urlBuilder.addQueryParameter("q", query)
                urlBuilder.addQueryParameter("num", "8")

                val reqBuilder = Request.Builder().url(urlBuilder.build()).get()
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Product API HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val items = json.optJSONArray("items") ?: JSONArray()
                    Result.success(parseProductItems(items))
                }
            } else {
                // Serper Shopping API or Custom Product JSON Endpoint
                val payload = JSONObject()
                    .put("q", query)
                    .put("gl", "in")
                    .put("hl", "en")
                    .put("num", 8)
                val reqBuilder = Request.Builder()
                    .url(baseUrl)
                    .addHeader("X-API-KEY", cleanKey)
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Product Search HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val shopping = json.optJSONArray("shopping")
                        ?: json.optJSONArray("products")
                        ?: json.optJSONArray("results")
                        ?: json.optJSONArray("items")
                        ?: JSONArray()
                    Result.success(parseProductItems(shopping))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult {
        val startMs = System.currentTimeMillis()
        val res = searchProducts("smartphone", config.copy(isEnabled = true), apiKey)
        val latency = System.currentTimeMillis() - startMs
        return res.fold(
            onSuccess = { items ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = true,
                    statusTitle = "Connected / Working",
                    message = "Connected / Working (${items.size} live products returned in ${latency}ms)",
                    latencyMs = latency
                )
            },
            onFailure = { err ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = false,
                    statusTitle = "Failed",
                    message = "Failed: ${err.message ?: "Unable to connect to Product Search API"}",
                    latencyMs = latency
                )
            }
        )
    }

    private fun parseProductItems(arr: JSONArray): List<ProductCatalogCardItem> {
        val list = mutableListOf<ProductCatalogCardItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("title").ifBlank { obj.optString("name") }.trim()
            if (name.isBlank()) continue
            var productUrl = obj.optString("link")
                .ifBlank { obj.optString("product_url") }
                .ifBlank { obj.optString("url") }
                .trim()
            if (productUrl.isBlank()) {
                productUrl = "https://www.flipkart.com/search?q=${java.net.URLEncoder.encode(name, "UTF-8")}"
            } else if (!productUrl.startsWith("http")) {
                productUrl = "https://$productUrl"
            }
            val price = obj.optString("price")
                .ifBlank { obj.optString("extracted_price") }
                .ifBlank { "Check Price" }
            val store = obj.optString("source")
                .ifBlank { obj.optString("store") }
                .ifBlank { obj.optString("merchant") }
                .ifBlank { extractDomain(productUrl) }
            val rating = obj.optString("rating").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val reviews = obj.optString("ratingCount")
                .ifBlank { obj.optString("reviews") }
                .takeIf { it.isNotBlank() && it != "null" }
                .orEmpty()
            val imageUrl = obj.optString("imageUrl")
                .ifBlank { obj.optString("thumbnail") }
                .ifBlank { obj.optString("image") }
                .trim()
            val shortInfo = obj.optString("delivery")
                .ifBlank { obj.optString("snippet") }
                .ifBlank { obj.optString("description") }
                .trim()

            list.add(
                ProductCatalogCardItem(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    price = price,
                    storeName = store,
                    rating = rating,
                    reviewCount = reviews,
                    shortInfo = shortInfo,
                    imageUrl = imageUrl,
                    productUrl = productUrl
                )
            )
        }
        return list
    }
}

class DynamicYouTubeSearchProvider(
    private val securityManager: SecurityManager
) : YouTubeProvider {

    private val httpClient by lazy { ProviderHttpClient.create(securityManager, 30L) }

    override suspend fun searchVideos(
        query: String,
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): Result<List<YouTubeVideoCardItem>> = withContext(Dispatchers.IO) {
        if (!config.isEnabled) {
            return@withContext Result.failure(
                IllegalStateException("YouTube Search integration is disabled in Admin Panel.")
            )
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("YouTube API key is not configured. Configure it in Admin Panel > Search & Product APIs.")
            )
        }

        val baseUrl = config.baseUrl.trim()
        try {
            if (baseUrl.contains("googleapis.com/youtube/v3")) {
                val urlBuilder = baseUrl.toHttpUrlOrNull()?.newBuilder()
                    ?: return@withContext Result.failure(IllegalArgumentException("Invalid YouTube API URL"))
                urlBuilder.addQueryParameter("part", "snippet")
                urlBuilder.addQueryParameter("type", "video")
                urlBuilder.addQueryParameter("maxResults", "6")
                urlBuilder.addQueryParameter("q", query)
                urlBuilder.addQueryParameter("key", cleanKey)

                val reqBuilder = Request.Builder().url(urlBuilder.build()).get()
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("YouTube API HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val items = json.optJSONArray("items") ?: JSONArray()
                    val videos = mutableListOf<YouTubeVideoCardItem>()
                    for (i in 0 until items.length()) {
                        val item = items.optJSONObject(i) ?: continue
                        val idObj = item.optJSONObject("id")
                        val videoId = idObj?.optString("videoId").orEmpty()
                        if (videoId.isBlank()) continue
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val title = snippet.optString("title")
                        val channelTitle = snippet.optString("channelTitle")
                        val thumbs = snippet.optJSONObject("thumbnails")
                        val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                            ?: thumbs?.optJSONObject("medium")?.optString("url")
                            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                        videos.add(
                            YouTubeVideoCardItem(
                                id = UUID.randomUUID().toString(),
                                videoId = videoId,
                                title = title,
                                channelName = channelTitle,
                                duration = "",
                                thumbnailUrl = thumbUrl,
                                videoUrl = "https://www.youtube.com/watch?v=$videoId"
                            )
                        )
                    }
                    Result.success(videos)
                }
            } else {
                // Serper Videos API or Custom Video JSON endpoint
                val payload = JSONObject()
                    .put("q", query)
                    .put("num", 6)
                val reqBuilder = Request.Builder()
                    .url(baseUrl)
                    .addHeader("X-API-KEY", cleanKey)
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                applyCustomHeaders(reqBuilder, config.customHeadersJson)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Video Search HTTP ${resp.code}: ${extractErrorSnippet(bodyStr)}")
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val arr = json.optJSONArray("videos") ?: json.optJSONArray("items") ?: JSONArray()
                    val videos = mutableListOf<YouTubeVideoCardItem>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val link = obj.optString("link").ifBlank { obj.optString("videoUrl") }.trim()
                        if (!link.startsWith("http")) continue
                        val vidId = extractYouTubeId(link)
                        val title = obj.optString("title")
                        val channel = obj.optString("channel").ifBlank { obj.optString("source") }
                        val duration = obj.optString("duration")
                        val thumb = obj.optString("imageUrl")
                            .ifBlank { obj.optString("thumbnailUrl") }
                            .ifBlank { if (vidId.isNotBlank()) "https://i.ytimg.com/vi/$vidId/hqdefault.jpg" else "" }
                        videos.add(
                            YouTubeVideoCardItem(
                                id = UUID.randomUUID().toString(),
                                videoId = vidId,
                                title = title,
                                channelName = channel,
                                duration = duration,
                                thumbnailUrl = thumb,
                                videoUrl = link
                            )
                        )
                    }
                    Result.success(videos)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(
        config: ExternalApiIntegrationConfig,
        apiKey: String
    ): ApiTestResult {
        val startMs = System.currentTimeMillis()
        val res = searchVideos("Android Jetpack Compose tutorial", config.copy(isEnabled = true), apiKey)
        val latency = System.currentTimeMillis() - startMs
        return res.fold(
            onSuccess = { items ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = true,
                    statusTitle = "Connected / Working",
                    message = "Connected / Working (${items.size} live YouTube videos returned in ${latency}ms)",
                    latencyMs = latency
                )
            },
            onFailure = { err ->
                ApiTestResult(
                    targetId = config.id,
                    isSuccess = false,
                    statusTitle = "Failed",
                    message = "Failed: ${err.message ?: "Unable to connect to YouTube API"}",
                    latencyMs = latency
                )
            }
        )
    }
}

class ExternalIntegrationManager(
    context: Context,
    private val securityManager: SecurityManager
) {
    private val prefs = context.applicationContext.getSharedPreferences("external_api_integrations_prefs", Context.MODE_PRIVATE)

    val searchProvider: SearchProvider = DynamicWebSearchProvider(securityManager)
    val productProvider: ProductProvider = DynamicProductSearchProvider(securityManager)
    val youTubeProvider: YouTubeProvider = DynamicYouTubeSearchProvider(securityManager)

    private val _integrations = MutableStateFlow(loadPersistedIntegrations())
    val integrations: StateFlow<List<ExternalApiIntegrationConfig>> = _integrations.asStateFlow()

    private fun loadPersistedIntegrations(): List<ExternalApiIntegrationConfig> {
        val defaults = listOf(
            ExternalApiIntegrationConfig(
                id = "web_search",
                category = "WEB_SEARCH",
                displayName = "Web Search API",
                providerName = "Serper / Google Custom Search / Tavily",
                baseUrl = "https://google.serper.dev/search",
                isEnabled = false
            ),
            ExternalApiIntegrationConfig(
                id = "product_search",
                category = "PRODUCT_SEARCH",
                displayName = "Product & Shopping Search API",
                providerName = "Serper Shopping / Flipkart / Google Shopping",
                baseUrl = "https://google.serper.dev/shopping",
                isEnabled = false
            ),
            ExternalApiIntegrationConfig(
                id = "youtube_search",
                category = "YOUTUBE_SEARCH",
                displayName = "YouTube Video Search API",
                providerName = "YouTube Data API v3 / Serper Videos",
                baseUrl = "https://www.googleapis.com/youtube/v3/search",
                isEnabled = false
            )
        )

        return defaults.map { def ->
            val savedKey = securityManager.getProviderApiKey("integration_${def.id}")
            val hasKey = savedKey.isNotBlank()
            def.copy(
                providerName = prefs.getString("${def.id}_providerName", def.providerName) ?: def.providerName,
                baseUrl = prefs.getString("${def.id}_baseUrl", def.baseUrl) ?: def.baseUrl,
                hasApiKey = hasKey,
                maskedKeyPreview = if (hasKey) securityManager.maskSecret(savedKey) else "Not Configured",
                engineIdOrCx = prefs.getString("${def.id}_cx", "") ?: "",
                customHeadersJson = prefs.getString("${def.id}_headers", "{}") ?: "{}",
                isEnabled = prefs.getBoolean("${def.id}_enabled", hasKey),
                lastTestStatus = prefs.getString("${def.id}_lastStatus", if (hasKey) "Configured" else "Not Configured") ?: "Not Configured",
                lastTestedAt = prefs.getLong("${def.id}_lastTestedAt", 0L)
            )
        }
    }

    fun updateIntegrationConfig(
        id: String,
        providerName: String,
        baseUrl: String,
        newApiKey: String?,
        engineIdOrCx: String,
        customHeadersJson: String,
        isEnabled: Boolean
    ): ExternalApiIntegrationConfig {
        if (!newApiKey.isNullOrBlank()) {
            securityManager.saveProviderApiKey("integration_$id", newApiKey.trim())
        }
        val currentKey = securityManager.getProviderApiKey("integration_$id")
        val hasKey = currentKey.isNotBlank()
        prefs.edit().apply {
            putString("${id}_providerName", providerName.trim())
            putString("${id}_baseUrl", baseUrl.trim())
            putString("${id}_cx", engineIdOrCx.trim())
            putString("${id}_headers", customHeadersJson.trim().ifBlank { "{}" })
            putBoolean("${id}_enabled", isEnabled)
            apply()
        }
        _integrations.value = loadPersistedIntegrations()
        return _integrations.value.first { it.id == id }
    }

    fun applyRemoteIntegrations(remoteList: List<ExternalApiIntegrationConfig>) {
        if (remoteList.isEmpty()) return
        val editor = prefs.edit()
        remoteList.forEach { remote ->
            editor.putString("${remote.id}_providerName", remote.providerName)
            editor.putString("${remote.id}_baseUrl", remote.baseUrl)
            editor.putString("${remote.id}_cx", remote.engineIdOrCx)
            editor.putString("${remote.id}_headers", remote.customHeadersJson)
            editor.putBoolean("${remote.id}_enabled", remote.isEnabled)
            if (remote.lastTestStatus.isNotBlank()) {
                editor.putString("${remote.id}_lastStatus", remote.lastTestStatus)
            }
        }
        editor.apply()
        _integrations.value = loadPersistedIntegrations()
    }

    fun recordTestStatus(id: String, statusText: String) {
        val now = System.currentTimeMillis()
        prefs.edit().apply {
            putString("${id}_lastStatus", statusText)
            putLong("${id}_lastTestedAt", now)
            apply()
        }
        _integrations.value = loadPersistedIntegrations()
    }

    fun getApiKeyForIntegration(id: String): String {
        return securityManager.getProviderApiKey("integration_$id")
    }

    fun isShoppingOrProductQuery(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        // Strictly trigger ONLY when the customer explicitly asks for shopping/products/catalog/price
        return lower.contains("under ₹") ||
            lower.contains("under rs") ||
            lower.contains("under $") ||
            lower.contains("flipkart") ||
            lower.contains("amazon") ||
            lower.contains("myntra") ||
            lower.contains("product catalog") ||
            lower.contains("show me products") ||
            lower.contains("show products") ||
            lower.contains("find this product") ||
            lower.contains("smartphones under") ||
            lower.contains("phones under") ||
            lower.contains("laptops under") ||
            lower.contains("best laptops under") ||
            lower.contains("buy online") ||
            lower.contains("प्रोडक्ट दिखाओ") ||
            lower.contains("कैटलॉग दिखाओ") ||
            lower.contains("खरीदना है") ||
            (lower.contains("catalog") && (lower.contains("product") || lower.contains("shop") || lower.contains("dikhao")))
    }

    fun isYouTubeOrVideoSearchQuery(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        if (lower.startsWith("generate a video") ||
            lower.startsWith("create a video") ||
            lower.contains("animate this image") ||
            lower.contains("animate into video") ||
            lower.contains("वीडियो बनाओ") ||
            lower.contains("video banao")
        ) {
            return false
        }
        // Strictly trigger ONLY when the customer explicitly asks for YouTube or video search links
        return lower.contains("youtube") ||
            lower.contains("यूट्यूब") ||
            lower.contains("watch video") ||
            lower.contains("tutorial video") ||
            lower.contains("video tutorial") ||
            lower.contains("video link") ||
            (lower.contains("show me") && lower.contains("videos")) ||
            (lower.contains("find") && lower.contains("on youtube"))
    }

    fun isWebSourceQuery(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.ROOT).trim()
        // Strictly trigger ONLY when the customer explicitly asks for website links, sources, or live web search
        return lower.contains("search the web") ||
            lower.contains("web search") ||
            lower.contains("give me website") ||
            lower.contains("website link") ||
            lower.contains("official website link") ||
            lower.contains("sources for") ||
            lower.contains("show sources") ||
            lower.contains("वेबसाइट लिंक") ||
            lower.contains("लिंक दो") ||
            lower.contains("link do")
    }

    /**
     * Extracts real URLs explicitly present in the model's response text so they can be shown
     * as clickable source cards without inventing or fabricating any URLs.
     */
    fun extractGroundedUrlsFromText(responseText: String): List<WebSourceCardItem> {
        val results = mutableListOf<WebSourceCardItem>()
        val seenUrls = mutableSetOf<String>()

        // Match Markdown links: [Title](https://...)
        val mdRegex = Regex("\\[([^\\]]+)]\\((https?://[^\\s)]+)\\)")
        mdRegex.findAll(responseText).forEach { match ->
            val title = match.groupValues[1].trim()
            val url = match.groupValues[2].trim().trimEnd('.', ',', ';')
            if (url.startsWith("http") && seenUrls.add(url) && !url.contains("youtube.com/watch") && !url.contains("youtu.be/")) {
                val domain = extractDomain(url)
                results.add(
                    WebSourceCardItem(
                        title = title.ifBlank { domain },
                        domain = domain,
                        description = "Referenced source from $domain",
                        url = url,
                        faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=64"
                    )
                )
            }
        }
        return results.take(8)
    }

    private val publicWebInspectorClient by lazy { ProviderHttpClient.create(securityManager, 15L) }

        private val KNOWN_TECH_AND_APP_ENTITY_URLS = listOf(
            listOf("sarvam", "सर्वम", "indus") to listOf("https://www.sarvam.ai", "https://docs.sarvam.ai"),
            listOf("krutrim", "कुत्रम", "कृत्रिम", "ola krutrim") to listOf("https://ai-labs.olakrutrim.com", "https://www.olakrutrim.com"),
            listOf("bhashini", "भाषिणी") to listOf("https://bhashini.gov.in"),
            listOf("chatgpt", "openai", "gpt-") to listOf("https://openai.com"),
            listOf("claude", "anthropic") to listOf("https://www.anthropic.com"),
            listOf("deepseek", "डीपसीक") to listOf("https://www.deepseek.com"),
            listOf("gemini", "google ai") to listOf("https://deepmind.google/technologies/gemini/"),
            listOf("supabase", "सुपाबेस") to listOf("https://supabase.com/docs"),
            listOf("firebase", "फायरबेस") to listOf("https://firebase.google.com/docs"),
            listOf("razorpay", "रेज़रपे") to listOf("https://razorpay.com/docs/"),
            listOf("phonepe", "फोनपे") to listOf("https://www.phonepe.com"),
            listOf("paytm", "पेटीएम") to listOf("https://paytm.com"),
            listOf("zerodha", "ज़ेरोधा") to listOf("https://zerodha.com"),
            listOf("zomato", "ज़ोमैटो") to listOf("https://www.zomato.com"),
            listOf("swiggy", "स्विगी") to listOf("https://www.swiggy.com"),
            listOf("flipkart", "फ्लिपकार्ट") to listOf("https://www.flipkart.com"),
            listOf("jio", "जियो") to listOf("https://www.jio.com")
        )

    /**
     * Extracts any explicit URLs, domain/website names, or known major AI/app entities mentioned by the customer
     * (e.g., `https://indos.tech/docs`, `razorpay.com`, `Sarvam AI`, `Krutrim`, `supabase.com`, etc.)
     */
    fun extractWebsiteUrlsFromPrompt(prompt: String): List<String> {
        val urls = mutableListOf<String>()
        val seenHostsAndPaths = mutableSetOf<String>()

        // 1. Explicit http:// or https:// URLs
        val explicitUrlRegex = Regex("(https?://[^\\s<>\"'`,;)]+)", RegexOption.IGNORE_CASE)
        explicitUrlRegex.findAll(prompt).forEach { match ->
            val raw = match.groupValues[1].trimEnd('.', ',', ';', ')', ']', '}')
            if (raw.length > 8 && seenHostsAndPaths.add(raw.lowercase(Locale.ROOT))) {
                urls.add(raw)
            }
        }

        // 2. Domain names without scheme (e.g., `example.com`, `docs.stripe.com`, `india.gov.in`, `indos.tech/v1`)
        val bareDomainRegex = Regex(
            "(?<![@/\\w.-])((?:[a-zA-Z0-9-]+\\.)+(?:com|in|org|net|io|tech|ai|dev|co\\.in|gov\\.in|ac\\.in|nic\\.in|edu|app|xyz|me|info|biz|co|gg|sh|cloud|store|online|site|pro)(?:/[^\\s<>\"'`,;)]*)?)",
            RegexOption.IGNORE_CASE
        )
        bareDomainRegex.findAll(prompt).forEach { match ->
            val candidate = match.groupValues[1].trimEnd('.', ',', ';', ')', ']', '}')
            val lowerCand = candidate.lowercase(Locale.ROOT)
            // Ignore common file extensions that look like domains (e.g. index.html, MainActivity.java, style.css, app.py)
            val isCodeFileName = lowerCand.endsWith(".html") || lowerCand.endsWith(".java") ||
                lowerCand.endsWith(".kt") || lowerCand.endsWith(".xml") || lowerCand.endsWith(".js") ||
                lowerCand.endsWith(".css") || lowerCand.endsWith(".json") || lowerCand.endsWith(".py")
            if (!isCodeFileName && candidate.length >= 5) {
                val fullUrl = "https://$candidate"
                if (seenHostsAndPaths.none { it.contains(lowerCand) }) {
                    seenHostsAndPaths.add(lowerCand)
                    urls.add(fullUrl)
                }
            }
        }

        // 3. Named Indian & Global AI / App entities when user asks about apps, models, or comparisons
        val lowerPrompt = prompt.lowercase(Locale.ROOT)
        for ((keywords, entityUrls) in KNOWN_TECH_AND_APP_ENTITY_URLS) {
            if (keywords.any { lowerPrompt.contains(it) }) {
                for (u in entityUrls) {
                    val lowerU = u.lowercase(Locale.ROOT)
                    if (seenHostsAndPaths.add(lowerU)) {
                        urls.add(u)
                    }
                }
            }
        }

        return urls.take(4)
    }

    /**
     * Fetches and inspects all public content, metadata, headings, OpenGraph banners, and public documentation links
     * from any website URL, domain, or named app/AI entity mentioned by the customer.
     */
    suspend fun fetchAndAnalyzePublicWebsites(
        prompt: String,
        onStageUpdate: (String) -> Unit = {}
    ): Pair<String, List<WebSourceCardItem>> = withContext(Dispatchers.IO) {
        val targetUrls = extractWebsiteUrlsFromPrompt(prompt)
        if (targetUrls.isEmpty()) return@withContext "" to emptyList()

        val reportBuilder = StringBuilder()
        val discoveredSourceCards = mutableListOf<WebSourceCardItem>()
        val lowerPrompt = prompt.lowercase(Locale.ROOT)
        val wantsDocsDeepCheck = lowerPrompt.contains("doc") ||
            lowerPrompt.contains("डॉक्स") ||
            lowerPrompt.contains("डॉक") ||
            lowerPrompt.contains("api") ||
            lowerPrompt.contains("guide") ||
            lowerPrompt.contains("पब्लिक") ||
            lowerPrompt.contains("पूरा") ||
            lowerPrompt.contains("analyze") ||
            lowerPrompt.contains("एनालाइज") ||
            lowerPrompt.contains("check") ||
            lowerPrompt.contains("चेक") ||
            lowerPrompt.contains("डिटेल्स") ||
            lowerPrompt.contains("details") ||
            lowerPrompt.contains("मॉडल") ||
            lowerPrompt.contains("model") ||
            lowerPrompt.contains("llm") ||
            lowerPrompt.contains("ऐप") ||
            lowerPrompt.contains("app")

        reportBuilder.appendLine("=== LIVE PUBLIC WEBSITE & DOCUMENTATION INSPECTION REPORT ===")
        reportBuilder.appendLine("The system connected directly to the public website(s) mentioned by the user and extracted the live public content and documentation below. Use this exact verified live website data to answer the user's request:")
        reportBuilder.appendLine()

        for (url in targetUrls) {
            val domain = extractDomain(url)
            onStageUpdate("Connecting to $domain & checking public access...")
            val mainPageResult = fetchSinglePublicWebPage(url)
            if (mainPageResult != null) {
                onStageUpdate("Scanning $domain pages, headings & public docs...")
                reportBuilder.appendLine("--- WEBSITE: ${mainPageResult.finalUrl} (HTTP ${mainPageResult.statusCode}) ---")
                if (mainPageResult.title.isNotBlank()) {
                    reportBuilder.appendLine("• Page Title: ${mainPageResult.title}")
                }
                if (mainPageResult.description.isNotBlank()) {
                    reportBuilder.appendLine("• Meta Summary: ${mainPageResult.description}")
                }
                if (mainPageResult.bannerImageUrl.isNotBlank()) {
                    reportBuilder.appendLine("• Official Banner / Preview Image URL: ${mainPageResult.bannerImageUrl}")
                }
                if (mainPageResult.headings.isNotEmpty()) {
                    reportBuilder.appendLine("• Key Sections / Headings: ${mainPageResult.headings.joinToString(" | ")}")
                }
                if (mainPageResult.docAndNavLinks.isNotEmpty()) {
                    reportBuilder.appendLine("• Public Docs & Navigation Links Found:")
                    mainPageResult.docAndNavLinks.take(10).forEach { (label, href) ->
                        reportBuilder.appendLine("  - $label -> $href")
                    }
                }
                if (mainPageResult.readableText.isNotBlank()) {
                    reportBuilder.appendLine("• Extracted Public Page Content:")
                    reportBuilder.appendLine(mainPageResult.readableText.take(4500))
                }
                reportBuilder.appendLine()

                discoveredSourceCards.add(
                    WebSourceCardItem(
                        title = mainPageResult.title.ifBlank { domain },
                        domain = domain,
                        description = mainPageResult.description.ifBlank {
                            mainPageResult.readableText.take(160)
                        },
                        url = mainPageResult.finalUrl,
                        faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=64",
                        bannerImageUrl = mainPageResult.bannerImageUrl
                    )
                )

                // Also add top 3 sub-navigation / documentation links as rich source items (like ChatGPT's Sources list)
                mainPageResult.docAndNavLinks.take(3).forEach { (subLabel, subHref) ->
                    val subDomain = extractDomain(subHref)
                    discoveredSourceCards.add(
                        WebSourceCardItem(
                            title = "$subLabel | ${mainPageResult.title.ifBlank { subDomain }}",
                            domain = subDomain,
                            description = mainPageResult.description.ifBlank { "Official documentation & page on $subDomain" },
                            url = subHref,
                            faviconUrl = "https://www.google.com/s2/favicons?domain=$subDomain&sz=64",
                            bannerImageUrl = ""
                        )
                    )
                }

                // If public documentation link exists on the page and the user wants docs/deep check, fetch top doc page too
                if (wantsDocsDeepCheck) {
                    val bestDocLink = mainPageResult.docAndNavLinks.firstOrNull { (label, href) ->
                        val l = (label + " " + href).lowercase(Locale.ROOT)
                        (l.contains("doc") || l.contains("api") || l.contains("guide") || l.contains("reference") || l.contains("model") || l.contains("about")) &&
                            !href.equals(mainPageResult.finalUrl, ignoreCase = true)
                    }?.second ?: if (!url.contains("/docs")) {
                        // Try standard /docs path if none linked explicitly and user specifically asked for docs
                        if (lowerPrompt.contains("doc") || lowerPrompt.contains("डॉक्स") || lowerPrompt.contains("डॉक")) {
                            "${mainPageResult.finalUrl.trimEnd('/')}/docs"
                        } else null
                    } else null

                    if (!bestDocLink.isNullOrBlank()) {
                        onStageUpdate("Inspecting public documentation on $domain...")
                        val docPageResult = fetchSinglePublicWebPage(bestDocLink)
                        if (docPageResult != null && docPageResult.statusCode in 200..299 && docPageResult.readableText.length > 80) {
                            reportBuilder.appendLine("--- PUBLIC DOCUMENTATION / SUB-PAGE: ${docPageResult.finalUrl} ---")
                            if (docPageResult.title.isNotBlank()) {
                                reportBuilder.appendLine("• Docs Title: ${docPageResult.title}")
                            }
                            if (docPageResult.headings.isNotEmpty()) {
                                reportBuilder.appendLine("• Docs Headings: ${docPageResult.headings.joinToString(" | ")}")
                            }
                            reportBuilder.appendLine("• Public Documentation Content:")
                            reportBuilder.appendLine(docPageResult.readableText.take(3500))
                            reportBuilder.appendLine()

                            discoveredSourceCards.add(
                                WebSourceCardItem(
                                    title = docPageResult.title.ifBlank { "$domain Docs" },
                                    domain = extractDomain(docPageResult.finalUrl),
                                    description = docPageResult.description.ifBlank { docPageResult.readableText.take(160) },
                                    url = docPageResult.finalUrl,
                                    faviconUrl = "https://www.google.com/s2/favicons?domain=${extractDomain(docPageResult.finalUrl)}&sz=64",
                                    bannerImageUrl = docPageResult.bannerImageUrl
                                )
                            )
                        }
                    }
                }
            } else {
                reportBuilder.appendLine("--- WEBSITE: $url ---")
                reportBuilder.appendLine("• Live HTTP connection note: Public endpoint did not return readable HTML directly or requires browser JS rendering. Provide analysis based on verified domain knowledge for $domain.")
                reportBuilder.appendLine()
                discoveredSourceCards.add(
                    WebSourceCardItem(
                        title = domain.replaceFirstChar { it.uppercase() },
                        domain = domain,
                        description = "Official website & documentation for $domain",
                        url = url,
                        faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=64"
                    )
                )
            }
        }

        reportBuilder.toString().trim() to discoveredSourceCards.distinctBy { it.url }
    }

    private data class PublicWebPageSnapshot(
        val finalUrl: String,
        val statusCode: Int,
        val title: String,
        val description: String,
        val bannerImageUrl: String,
        val headings: List<String>,
        val docAndNavLinks: List<Pair<String, String>>,
        val readableText: String
    )

    private fun fetchSinglePublicWebPage(url: String): PublicWebPageSnapshot? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .addHeader(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                .addHeader("Accept", "text/html,application/xhtml+xml,application/json,text/plain;q=0.9,*/*;q=0.8")
                .addHeader("Accept-Language", "en-IN,en-US;q=0.9,hi-IN;q=0.8")
                .get()
                .build()

            publicWebInspectorClient.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (rawBody.isBlank()) return@use null
                val finalUrl = resp.request.url.toString()
                val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)

                if (contentType.contains("application/json") || rawBody.trimStart().startsWith("{") || rawBody.trimStart().startsWith("[")) {
                    return@use PublicWebPageSnapshot(
                        finalUrl = finalUrl,
                        statusCode = resp.code,
                        title = "Public JSON / API Endpoint ($finalUrl)",
                        description = "Live JSON response from $finalUrl",
                        bannerImageUrl = "",
                        headings = emptyList(),
                        docAndNavLinks = emptyList(),
                        readableText = rawBody.take(5000)
                    )
                }

                val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(rawBody)?.groupValues?.getOrNull(1)
                    ?.let { decodeHtmlEntities(it).trim() }
                    .orEmpty()

                val metaDesc = Regex("<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                    .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: Regex("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+name=[\"']description[\"']", RegexOption.IGNORE_CASE)
                        .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: Regex("<meta[^>]+property=[\"']og:description[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                        .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: ""

                val baseUri = runCatching { URI(finalUrl) }.getOrNull()

                val rawOgImage = Regex("<meta[^>]+property=[\"']og:image[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                    .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: Regex("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:image[\"']", RegexOption.IGNORE_CASE)
                        .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: Regex("<meta[^>]+name=[\"']twitter:image[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                        .find(rawBody)?.groupValues?.getOrNull(1)
                    ?: ""

                val resolvedBannerImage = runCatching {
                    val trimmedImg = decodeHtmlEntities(rawOgImage).trim()
                    when {
                        trimmedImg.isBlank() -> ""
                        trimmedImg.startsWith("http://") || trimmedImg.startsWith("https://") -> trimmedImg
                        baseUri != null -> baseUri.resolve(trimmedImg).toString()
                        else -> ""
                    }
                }.getOrDefault("")

                val headings = Regex("<h[1-3][^>]*>(.*?)</h[1-3]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .findAll(rawBody)
                    .map { match ->
                        decodeHtmlEntities(match.groupValues[1].replace(Regex("<[^>]+>"), " "))
                            .replace(Regex("\\s+"), " ")
                            .trim()
                    }
                    .filter { it.length in 2..120 }
                    .distinct()
                    .take(15)
                    .toList()

                val links = Regex("<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .findAll(rawBody)
                    .mapNotNull { match ->
                        val rawHref = match.groupValues[1].trim()
                        val label = decodeHtmlEntities(match.groupValues[2].replace(Regex("<[^>]+>"), " "))
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        if (rawHref.startsWith("javascript:") || rawHref.startsWith("mailto:") || rawHref.startsWith("tel:")) {
                            return@mapNotNull null
                        }
                        val resolvedHref = runCatching {
                            when {
                                rawHref.startsWith("http://") || rawHref.startsWith("https://") -> rawHref
                                baseUri != null -> baseUri.resolve(rawHref).toString()
                                else -> ""
                            }
                        }.getOrDefault("")
                        if (resolvedHref.startsWith("http") && label.length in 2..60) {
                            label to resolvedHref
                        } else null
                    }
                    .distinctBy { it.second }
                    .sortedByDescending { (label, href) ->
                        val combined = (label + " " + href).lowercase(Locale.ROOT)
                        when {
                            combined.contains("doc") || combined.contains("api") || combined.contains("guide") -> 3
                            combined.contains("feature") || combined.contains("pricing") || combined.contains("about") -> 2
                            else -> 1
                        }
                    }
                    .take(12)
                    .toList()

                val cleanedText = rawBody
                    .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("<noscript[^>]*>.*?</noscript>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("<svg[^>]*>.*?</svg>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("</(p|div|li|tr|h1|h2|h3|h4|section|article|br)>", RegexOption.IGNORE_CASE), "\n")
                    .replace(Regex("<[^>]+>"), " ")
                    .let { decodeHtmlEntities(it) }
                    .lines()
                    .map { it.replace(Regex("\\s+"), " ").trim() }
                    .filter { it.length > 2 }
                    .joinToString("\n")

                PublicWebPageSnapshot(
                    finalUrl = finalUrl,
                    statusCode = resp.code,
                    title = title,
                    description = decodeHtmlEntities(metaDesc).trim(),
                    bannerImageUrl = resolvedBannerImage,
                    headings = headings,
                    docAndNavLinks = links,
                    readableText = cleanedText.take(6000)
                )
            }
        }.getOrNull()
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
    }

    /**
     * Inspects if the customer pasted structured data, metrics, records, JSON, CSV, or tabular values
     * in their message and produces a pre-analysis profile so the AI analyzes the exact data accurately.
     */
    fun analyzeCustomerProvidedData(prompt: String): String {
        val trimmed = prompt.trim()
        if (trimmed.length < 45) return ""
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }

        val looksLikeJson = (trimmed.contains("{") && trimmed.contains("}") && trimmed.contains(":")) ||
            (trimmed.contains("[") && trimmed.contains("]") && trimmed.contains(":"))
        val csvLines = lines.count { it.count { ch -> ch == ',' || ch == '\t' || ch == '|' } >= 2 }
        val looksLikeCsvOrTable = csvLines >= 2
        val numberMatches = Regex("-?\\b\\d+(?:,\\d{3})*(?:\\.\\d+)?\\b")
            .findAll(trimmed)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .toList()
        val hasMultipleDataPoints = lines.size >= 3 && numberMatches.size >= 4

        if (!looksLikeJson && !looksLikeCsvOrTable && !hasMultipleDataPoints) return ""

        return buildString {
            appendLine("=== CUSTOMER PROVIDED DATA PRE-ANALYSIS PROFILE ===")
            appendLine("• Total Non-Empty Lines / Records: ${lines.size}")
            when {
                looksLikeJson -> appendLine("• Detected Data Format: Structured JSON / Key-Value Payload")
                looksLikeCsvOrTable -> appendLine("• Detected Data Format: Tabular / CSV / Delimited Dataset ($csvLines structured rows)")
                else -> appendLine("• Detected Data Format: Multi-point Numeric / Textual Dataset")
            }
            if (numberMatches.size >= 3) {
                val sum = numberMatches.sum()
                val avg = sum / numberMatches.size
                val minVal = numberMatches.minOrNull() ?: 0.0
                val maxVal = numberMatches.maxOrNull() ?: 0.0
                appendLine(
                    String.format(
                        Locale.US,
                        "• Numeric Values Detected: %d numbers (Min: %.2f, Max: %.2f, Sum: %.2f, Mean: %.2f)",
                        numberMatches.size,
                        minVal,
                        maxVal,
                        sum,
                        avg
                    )
                )
            }
            appendLine("• Directive: Carefully analyze every data point, pattern, anomaly, or question in the customer's provided data above and give a clear, accurate breakdown.")
        }.trim()
    }

    data class TemporalQueryResolution(
        val currentYear: Int,
        val currentDateFormatted: String,
        val targetYear: Int,
        val isHistoricalQuery: Boolean,
        val yearsAgoRequested: Int?,
        val temporalSummaryDirective: String
    )

    /**
     * Resolves the exact temporal intent of the customer's message:
     * - Distinguishes between CURRENT / RECENT requests ("अभी", "वर्तमान", "abhi", "current", "latest", "2026", or default present-tense questions)
     *   and HISTORICAL / PAST requests ("एक साल पहले", "1 saal pehle", "1 year ago", "पिछले साल", "2025 का बताओ", "2024 में", etc.).
     */
    fun resolveTemporalIntent(prompt: String): TemporalQueryResolution {
        val cal = java.util.Calendar.getInstance()
        val rawSystemYear = cal.get(java.util.Calendar.YEAR)
        val currentYear = maxOf(2026, rawSystemYear)
        val dateFormat = java.text.SimpleDateFormat("dd MMMM yyyy", Locale.US)
        val currentDateFormatted = dateFormat.format(cal.time)
        val lower = prompt.lowercase(Locale.ROOT).trim()

        // Check for relative "N years ago / N साल पहले / पिछले साल" expressions
        val relativeYearsAgo: Int? = when {
            lower.contains("एक साल पहले") || lower.contains("एक साल पहला") ||
                lower.contains("1 साल पहले") || lower.contains("1 साल पहला") ||
                lower.contains("1 saal pehle") || lower.contains("1 saal pehla") ||
                lower.contains("ek saal pehle") || lower.contains("ek saal pehla") ||
                lower.contains("पिछले साल") || lower.contains("pichle saal") ||
                lower.contains("last year") || lower.contains("1 year ago") ||
                lower.contains("one year ago") -> 1
            lower.contains("दो साल पहले") || lower.contains("2 साल पहले") ||
                lower.contains("2 saal pehle") || lower.contains("do saal pehle") ||
                lower.contains("2 years ago") || lower.contains("two years ago") -> 2
            lower.contains("तीन साल पहले") || lower.contains("3 साल पहले") ||
                lower.contains("3 saal pehle") || lower.contains("teen saal pehle") ||
                lower.contains("3 years ago") || lower.contains("three years ago") -> 3
            lower.contains("चार साल पहले") || lower.contains("4 साल पहले") ||
                lower.contains("4 saal pehle") || lower.contains("4 years ago") -> 4
            lower.contains("पांच साल पहले") || lower.contains("पाँच साल पहले") ||
                lower.contains("5 साल पहले") || lower.contains("5 saal pehle") ||
                lower.contains("5 years ago") -> 5
            lower.contains("दस साल पहले") || lower.contains("10 साल पहले") ||
                lower.contains("10 saal pehle") || lower.contains("10 years ago") -> 10
            else -> {
                val regexNumYears = Regex("(\\d{1,2})\\s*(?:साल पहले|साल पहला|वर्ष पहले|saal pehle|saal pehla|years? ago)", RegexOption.IGNORE_CASE)
                regexNumYears.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }
        }

        // Check for an explicit 4-digit year in the prompt (e.g., 2020, 2024, 2025, 2026)
        val explicitYears = Regex("\\b(19\\d{2}|20\\d{2})\\b")
            .findAll(lower)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 1947..(currentYear + 2) }
            .toList()

        val targetYear: Int
        val isHistorical: Boolean
        val directive: String

        if (relativeYearsAgo != null && relativeYearsAgo > 0) {
            targetYear = currentYear - relativeYearsAgo
            isHistorical = true
            directive = "HISTORICAL / PAST DATA REQUESTED: The user explicitly asked for data from $relativeYearsAgo year(s) ago (Target Year: $targetYear, whereas the current year is $currentYear). You MUST provide the accurate historical details specifically for the year $targetYear ($relativeYearsAgo year(s) ago), and also briefly note how it compares to the current $currentYear status so the answer is 100% clear and complete."
        } else if (explicitYears.isNotEmpty() && explicitYears.all { it < currentYear }) {
            targetYear = explicitYears.last()
            val diff = currentYear - targetYear
            isHistorical = true
            directive = "SPECIFIC YEAR ($targetYear) DATA REQUESTED: The user explicitly asked about the year $targetYear ($diff year(s) before current year $currentYear). Provide accurate verified details for $targetYear, and clearly distinguish $targetYear historical facts from current $currentYear status."
        } else {
            targetYear = currentYear
            isHistorical = false
            directive = "CURRENT / REAL-TIME ($currentYear) DATA REQUESTED: Today's real date is $currentDateFormatted (Current Year: $currentYear). The user is asking for CURRENT / RECENT / LATEST valid data as of $currentYear. NEVER say 'वर्तमान समय (2025)' or present stale 2024/2025 data as current! Always ground your answer in $currentYear valid facts, live web search results, Admin instructions, and verified learned Brain memory."
        }

        return TemporalQueryResolution(
            currentYear = currentYear,
            currentDateFormatted = currentDateFormatted,
            targetYear = targetYear,
            isHistoricalQuery = isHistorical,
            yearsAgoRequested = relativeYearsAgo,
            temporalSummaryDirective = directive
        )
    }

    /**
     * Determines whether a user prompt is asking a factual, temporal, current-events, political/government,
     * AI/technology ranking, or India/world knowledge question that benefits from live internet grounding.
     */
    fun shouldFetchLiveCurrentKnowledge(prompt: String): Boolean {
        val trimmed = prompt.trim()
        if (trimmed.length < 5) return false
        val lower = trimmed.lowercase(Locale.ROOT)

        // Skip pure coding/image/video commands
        if (lower.startsWith("/image") || lower.startsWith("/video") || lower.startsWith("/code")) return false

        val hasTemporalOrCurrentCue =
            lower.contains("अभी") || lower.contains("वर्तमान") || lower.contains("आज") ||
                lower.contains("साल पहले") || lower.contains("साल पहला") || lower.contains("पिछले साल") ||
                lower.contains("abhi") || lower.contains("vartaman") || lower.contains("current") ||
                lower.contains("latest") || lower.contains("recent") || lower.contains("now") ||
                lower.contains("today") || lower.contains("saal pehle") || lower.contains("year ago") ||
                lower.contains("years ago") || lower.contains("2026") || lower.contains("2025") ||
                lower.contains("2024")

        val hasFactualOrEntityCue =
            lower.contains("कौन है") || lower.contains("किसकी सरकार") || lower.contains("सरकार कौन") ||
                lower.contains("मुख्यमंत्री") || lower.contains("प्रधानमंत्री") || lower.contains("राष्ट्रपति") ||
                lower.contains("राज्यपाल") || lower.contains("चुनाव") || lower.contains("सरकार") ||
                lower.contains("वेस्ट बंगाल") || lower.contains("पश्चिम बंगाल") || lower.contains("बंगाल") ||
                lower.contains("इंडिया") || lower.contains("भारत") || lower.contains("दुनिया") ||
                lower.contains("वर्ल्ड") || lower.contains("सबसे पावरफुल") || lower.contains("सबसे शक्तिशाली") ||
                lower.contains("सबसे बड़ा") || lower.contains("सबसे अच्छा") || lower.contains("सबसे बेहतरीन") ||
                lower.contains("बेहतरीन") || lower.contains("बेस्ट") || lower.contains("कौन सा") ||
                lower.contains("डिटेल्स") || lower.contains("मॉडल") || lower.contains("ऐप") ||
                lower.contains("वेबसाइट") || lower.contains("सर्वम") || lower.contains("कुत्रम") ||
                lower.contains("कृत्रिम") || lower.contains("सरवम") || lower.contains("रिसर्च") ||
                lower.contains("रिचार्ज") || lower.contains("तुलना") || lower.contains("जानकारी") ||
                lower.contains("kaun hai") || lower.contains("kon hai") || lower.contains("kiski sarkar") ||
                lower.contains("sarkar kaun") || lower.contains("sarkar kon") || lower.contains("government") ||
                lower.contains("chief minister") || lower.contains("prime minister") || lower.contains("president") ||
                lower.contains("election") || lower.contains("west bengal") || lower.contains("bengal") ||
                lower.contains("sabse powerful") || lower.contains("most powerful") || lower.contains("best ai") ||
                lower.contains("top ai") || lower.contains("powerful ai") || lower.contains("who is") ||
                lower.contains("what is the current") || lower.contains("news") || lower.contains("update") ||
                lower.contains("sarvam") || lower.contains("krutrim") || lower.contains("indus") ||
                lower.contains("llm") || lower.contains("model") || lower.contains("details") ||
                lower.contains("compare") || lower.contains("comparison") || lower.contains("best app") ||
                lower.contains("website") || lower.contains("research") || lower.contains("source") ||
                lower.contains("गाँव") || lower.contains("गांव") || lower.contains("जिला") ||
                lower.contains("district") || lower.contains("village") || lower.contains("pincode")

        return hasTemporalOrCurrentCue || hasFactualOrEntityCue
    }

    /**
     * Live Multi-Source Current & Temporal Knowledge Grounding Engine:
     * Fetches real-time verified facts from Google News RSS (India & World), Wikipedia Live Search API
     * (English & Hindi), and Admin Web Search API (if enabled) tailored to the exact target year (2026 or requested historical year).
     */
    suspend fun fetchLiveTemporalAndWorldKnowledge(
        prompt: String,
        onStageUpdate: (String) -> Unit = {}
    ): Pair<String, List<WebSourceCardItem>> = withContext(Dispatchers.IO) {
        val temporal = resolveTemporalIntent(prompt)
        if (!shouldFetchLiveCurrentKnowledge(prompt)) {
            return@withContext "" to emptyList()
        }

        val discoveredSources = mutableListOf<WebSourceCardItem>()
        val report = StringBuilder()

        val stageLabel = if (temporal.isHistoricalQuery) {
            "Searching verified ${temporal.targetYear} historical & ${temporal.currentYear} records..."
        } else {
            "Fetching live ${temporal.currentYear} current data & verified news..."
        }
        onStageUpdate(stageLabel)

        // Build clean search query tailored to the temporal target year
        val cleanedQuery = prompt
            .replace(Regex("[?।!\"']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(140)

        val effectiveSearchQuery = if (cleanedQuery.contains(temporal.targetYear.toString())) {
            cleanedQuery
        } else {
            "$cleanedQuery ${temporal.targetYear}"
        }

        // 1. If Admin Web Search API is enabled & configured, query it first
        val webConfig = _integrations.value.find { it.id == "web_search" }
        val webKey = getApiKeyForIntegration("web_search")
        val adminSearchItems = if (webConfig?.isEnabled == true && webKey.isNotBlank()) {
            searchProvider.searchWeb(effectiveSearchQuery, webConfig, webKey).getOrNull().orEmpty()
        } else {
            emptyList()
        }

        // 2. Query Live Google News RSS (works zero-key 24/7 for real-time current events, politics, AI, India & World)
        val liveNewsItems = fetchGoogleNewsRssItems(effectiveSearchQuery)

        // 3. Query Wikipedia Live Search API (English + Hindi) for authoritative entity/state/government/AI facts
        val wikiSnippets = fetchWikipediaLiveSnippets(cleanedQuery)

        if (adminSearchItems.isEmpty() && liveNewsItems.isEmpty() && wikiSnippets.isEmpty()) {
            return@withContext "" to emptyList()
        }

        report.appendLine("=== LIVE REAL-TIME INTERNET & TEMPORAL KNOWLEDGE GROUNDING (${temporal.currentDateFormatted}) ===")
        report.appendLine("• Temporal Resolution: ${temporal.temporalSummaryDirective}")
        report.appendLine("• Search Query Executed: \"$effectiveSearchQuery\"")
        report.appendLine()

        if (adminSearchItems.isNotEmpty()) {
            report.appendLine("--- VERIFIED LIVE WEB SEARCH RESULTS ---")
            adminSearchItems.take(5).forEachIndexed { idx, item ->
                report.appendLine("${idx + 1}. ${item.title} (${item.domain})")
                if (item.description.isNotBlank()) {
                    report.appendLine("   Summary: ${item.description}")
                }
                report.appendLine("   URL: ${item.url}")
                discoveredSources.add(item)
            }
            report.appendLine()
        }

        if (liveNewsItems.isNotEmpty()) {
            report.appendLine("--- LIVE GOOGLE NEWS & CURRENT UPDATES (INDIA & GLOBAL) ---")
            liveNewsItems.take(6).forEachIndexed { idx, news ->
                report.appendLine("${idx + 1}. ${news.title}${if (news.pubDate.isNotBlank()) " [Published: ${news.pubDate}]" else ""}${if (news.sourceName.isNotBlank()) " — Source: ${news.sourceName}" else ""}")
                if (news.description.isNotBlank()) {
                    report.appendLine("   Snippet: ${news.description}")
                }
                if (news.link.startsWith("http")) {
                    val domain = extractDomain(news.link)
                    discoveredSources.add(
                        WebSourceCardItem(
                            title = news.title,
                            domain = news.sourceName.ifBlank { domain },
                            description = news.description.ifBlank { news.pubDate.ifBlank { "Live News Update" } },
                            url = news.link,
                            faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=64"
                        )
                    )
                }
            }
            report.appendLine()
        }

        if (wikiSnippets.isNotEmpty()) {
            report.appendLine("--- VERIFIED ENCYCLOPEDIC & OFFICIAL REFERENCE SNIPPETS ---")
            wikiSnippets.take(4).forEachIndexed { idx, wiki ->
                report.appendLine("${idx + 1}. ${wiki.title}: ${wiki.snippet}")
                discoveredSources.add(
                    WebSourceCardItem(
                        title = wiki.title,
                        domain = wiki.domain,
                        description = wiki.snippet.take(150),
                        url = wiki.url,
                        faviconUrl = "https://www.google.com/s2/favicons?domain=${wiki.domain}&sz=64"
                    )
                )
            }
            report.appendLine()
        }

        report.appendLine("CRITICAL GROUNDING INSTRUCTION: Combine these live internet findings with Admin Instructions and Verified Learned Brain Memory. Ensure the year, facts, and timeline strictly match the user's requested timeframe (${temporal.targetYear}).")
        report.toString().trim() to discoveredSources.distinctBy { it.url }.take(12)
    }

    private data class LiveNewsRssItem(
        val title: String,
        val link: String,
        val pubDate: String,
        val sourceName: String,
        val description: String
    )

    private fun fetchGoogleNewsRssItems(query: String): List<LiveNewsRssItem> {
        return runCatching {
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val hasDevanagari = query.any { it in '\u0900'..'\u097F' }
            val rssUrl = if (hasDevanagari) {
                "https://news.google.com/rss/search?q=$encoded&hl=hi&gl=IN&ceid=IN:hi"
            } else {
                "https://news.google.com/rss/search?q=$encoded&hl=en-IN&gl=IN&ceid=IN:en"
            }
            val req = Request.Builder()
                .url(rssUrl)
                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0.0.0 Mobile Safari/537.36")
                .get()
                .build()

            publicWebInspectorClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val xml = resp.body?.string().orEmpty()
                if (xml.isBlank()) return@use emptyList()

                val items = mutableListOf<LiveNewsRssItem>()
                val itemRegex = Regex("<item>(.*?)</item>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                for (match in itemRegex.findAll(xml).take(6)) {
                    val block = match.groupValues[1]
                    val title = Regex("<title>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(block)?.groupValues?.getOrNull(1)
                        ?.let { decodeHtmlEntities(it.replace("<![CDATA[", "").replace("]]>", "")).trim() }
                        .orEmpty()
                    val link = Regex("<link>(.*?)</link>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    val pubDate = Regex("<pubDate>(.*?)</pubDate>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    val source = Regex("<source[^>]*>(.*?)</source>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(block)?.groupValues?.getOrNull(1)
                        ?.let { decodeHtmlEntities(it).trim() }
                        .orEmpty()
                    val rawDesc = Regex("<description>(.*?)</description>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(block)?.groupValues?.getOrNull(1)
                        ?.let {
                            decodeHtmlEntities(it.replace("<![CDATA[", "").replace("]]>", ""))
                                .replace(Regex("<[^>]+>"), " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                        }
                        .orEmpty()
                    if (title.isNotBlank()) {
                        items.add(
                            LiveNewsRssItem(
                                title = title,
                                link = link,
                                pubDate = pubDate,
                                sourceName = source,
                                description = if (rawDesc != title) rawDesc.take(220) else ""
                            )
                        )
                    }
                }
                items
            }
        }.getOrDefault(emptyList())
    }

    private data class WikiLiveSnippet(
        val title: String,
        val snippet: String,
        val url: String,
        val domain: String
    )

    private fun fetchWikipediaLiveSnippets(query: String): List<WikiLiveSnippet> {
        return runCatching {
            val hasDevanagari = query.any { it in '\u0900'..'\u097F' }
            val wikiHost = if (hasDevanagari) "hi.wikipedia.org" else "en.wikipedia.org"
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val apiUrl = "https://$wikiHost/w/api.php?action=query&list=search&srsearch=$encoded&utf8=&format=json&srlimit=4"
            val req = Request.Builder()
                .url(apiUrl)
                .addHeader("User-Agent", "IndosAiBrain/2.6 (Android; Verified Knowledge Engine)")
                .get()
                .build()

            publicWebInspectorClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val json = JSONObject(body)
                val searchArr = json.optJSONObject("query")?.optJSONArray("search") ?: return@use emptyList()
                val results = mutableListOf<WikiLiveSnippet>()
                for (i in 0 until searchArr.length()) {
                    val obj = searchArr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val rawSnippet = obj.optString("snippet")
                        .replace(Regex("<[^>]+>"), " ")
                        .let { decodeHtmlEntities(it) }
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    if (title.isNotBlank() && rawSnippet.isNotBlank()) {
                        val pageSlug = java.net.URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
                        results.add(
                            WikiLiveSnippet(
                                title = title,
                                snippet = rawSnippet,
                                url = "https://$wikiHost/wiki/$pageSlug",
                                domain = wikiHost
                            )
                        )
                    }
                }
                results
            }
        }.getOrDefault(emptyList())
    }
}

private fun applyCustomHeaders(builder: Request.Builder, customHeadersJson: String) {
    if (customHeadersJson.isBlank() || customHeadersJson == "{}") return
    runCatching {
        val obj = JSONObject(customHeadersJson)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) {
                builder.addHeader(k.trim(), v.trim())
            }
        }
    }
}

private fun extractDomain(url: String): String {
    return runCatching {
        URI(url).host?.removePrefix("www.") ?: url
    }.getOrDefault(url)
}

private fun extractYouTubeId(url: String): String {
    return runCatching {
        val uri = URI(url)
        val query = uri.query.orEmpty()
        val vParam = query.split("&").firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
        if (!vParam.isNullOrBlank()) vParam
        else uri.path?.trim('/')?.substringAfterLast('/').orEmpty()
    }.getOrDefault("")
}

private fun extractErrorSnippet(body: String): String {
    if (body.isBlank()) return "Empty error response"
    return runCatching {
        val json = JSONObject(body)
        json.optJSONObject("error")?.optString("message")
            ?.ifBlank { json.optString("message") }
            ?.ifBlank { body.take(180) }
            ?: body.take(180)
    }.getOrDefault(body.take(180))
}
