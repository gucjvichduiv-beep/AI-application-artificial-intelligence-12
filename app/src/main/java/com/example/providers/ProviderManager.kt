package com.example.providers

import android.content.Context
import android.util.Base64
import com.aistudio.aetherai.ultimate.BuildConfig
import com.example.core.security.SecurityManager
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.ApiTestResult
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ModelCapability
import com.example.domain.model.ModelRoutingConfig
import com.example.domain.model.ModelTier
import com.example.domain.model.NormalizedError
import com.example.domain.model.ProviderType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class RoutingPolicy(val label: String, val description: String) {
    PRIORITY_ORDER(
        label = "Priority order",
        description = "Always start at top key, move down on failure"
    ),
    ROUND_ROBIN(
        label = "Round-robin",
        description = "Rotate between all enabled keys"
    )
}

/**
 * Dynamic AI Provider & Model Registry + Unified Gateway Manager.
 *
 * Supports:
 * - OpenAI (https://api.openai.com/v1)
 * - Indos (https://indos.tech/v1)
 * - OpenRouter (https://openrouter.ai/api/v1)
 * - Aether Neural Engine
 * - Custom OpenAI-compatible providers
 *
 * Persists all provider, model, and routing configurations locally and syncs with backend
 * so models and providers can be added, edited, enabled, disabled, duplicated, reordered,
 * tested, or discovered dynamically from the Admin Panel without changing code.
 */
class ProviderManager(
    private val securityManager: SecurityManager,
    private val appContext: Context? = null
) {

    constructor(context: Context) : this(
        SecurityManager(context.applicationContext),
        context.applicationContext
    )

    private val prefs by lazy {
        appContext?.getSharedPreferences("aether_ai_indos_registry_v5", Context.MODE_PRIVATE)
    }

    private val providerInstances = mutableMapOf<String, AIProvider>()

    private val _providers = MutableStateFlow<List<AIProviderConfig>>(emptyList())
    val providers: StateFlow<List<AIProviderConfig>> = _providers.asStateFlow()

    private val _models = MutableStateFlow<List<AIModelConfig>>(emptyList())
    val models: StateFlow<List<AIModelConfig>> = _models.asStateFlow()

    private val _routingConfig = MutableStateFlow<Map<ModelCapability, ModelRoutingConfig>>(defaultRoutingMap())
    val routingConfig: StateFlow<Map<ModelCapability, ModelRoutingConfig>> = _routingConfig.asStateFlow()

    private val _routingPolicy = MutableStateFlow<RoutingPolicy>(loadPersistedRoutingPolicy())
    val routingPolicy: StateFlow<RoutingPolicy> = _routingPolicy.asStateFlow()

    fun setRoutingPolicy(policy: RoutingPolicy) {
        _routingPolicy.value = policy
        prefs?.edit()?.putString("key_routing_policy", policy.name)?.apply()
    }

    private fun loadPersistedRoutingPolicy(): RoutingPolicy {
        val saved = prefs?.getString("key_routing_policy", RoutingPolicy.PRIORITY_ORDER.name)
        return runCatching { RoutingPolicy.valueOf(saved ?: RoutingPolicy.PRIORITY_ORDER.name) }.getOrDefault(RoutingPolicy.PRIORITY_ORDER)
    }

    fun moveProviderUp(providerId: String) {
        val current = _providers.value.toMutableList()
        val index = current.indexOfFirst { it.id == providerId }
        if (index > 0) {
            val item = current.removeAt(index)
            current.add(index - 1, item)
            _providers.value = current.mapIndexed { idx, p -> p.copy(priority = idx + 1) }
            persistRegistry()
        }
    }

    fun moveProviderDown(providerId: String) {
        val current = _providers.value.toMutableList()
        val index = current.indexOfFirst { it.id == providerId }
        if (index in 0 until current.lastIndex) {
            val item = current.removeAt(index)
            current.add(index + 1, item)
            _providers.value = current.mapIndexed { idx, p -> p.copy(priority = idx + 1) }
            persistRegistry()
        }
    }


    val router: AIRequestRouter by lazy { AIRequestRouter(this, securityManager) }

    init {
        val loadedProviders = loadPersistedProviders() ?: defaultProviderConfigs()
        val defaultList = ModelManager(securityManager).defaultModels(loadedProviders.firstOrNull())
        val loadedModels = loadPersistedModels()
        val defaultById = defaultList.associateBy { it.id }
        val mergedModels = if (loadedModels != null) {
            val existingIds = loadedModels.map { it.id }.toSet()
            val missingDefaults = defaultList.filter { it.id !in existingIds }
            loadedModels.map { existing ->
                val def = defaultById[existing.id]
                if (def != null) {
                    existing.copy(
                        supportsVision = def.supportsVision,
                        supportsWebSearch = def.supportsWebSearch,
                        supportsReasoning = def.supportsReasoning,
                        inputModalities = def.inputModalities,
                        outputModalities = def.outputModalities,
                        capabilities = def.capabilities
                    )
                } else existing
            } + missingDefaults
        } else {
            defaultList
        }
        val curatedKieIds = defaultList.filter { it.providerId == "provider_kie" }.map { it.id }.toSet()
        val cleanedMergedModels = mergedModels.filterNot {
            it.providerId == "provider_kie" && it.id !in curatedKieIds
        }
        _providers.value = refreshProviderKeyStatuses(loadedProviders)
        _models.value = cleanedMergedModels.sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        registerAllProviderImplementations(_providers.value)
        persistRegistry()
    }

    private fun refreshProviderKeyStatuses(list: List<AIProviderConfig>): List<AIProviderConfig> {
        return list.map { prov ->
            val rawKey = securityManager.getProviderApiKey(prov.id)
            prov.copy(
                hasApiKey = rawKey.isNotBlank(),
                maskedApiKey = securityManager.maskSecret(rawKey)
            )
        }.sortedBy { it.priority }
    }

    private fun registerAllProviderImplementations(list: List<AIProviderConfig>) {
        list.forEach { p ->
            registerProvider(CompatibleRestAIProvider(p.id, p.name, securityManager, appContext))
        }
    }

    fun registerProvider(provider: AIProvider) {
        providerInstances[provider.providerId] = provider
    }

    fun getProvider(providerId: String): AIProvider {
        val provConfig = _providers.value.find { it.id == providerId }
        return providerInstances.getOrPut(providerId) {
            val name = provConfig?.name ?: "Indos ($providerId)"
            CompatibleRestAIProvider(providerId, name, securityManager, appContext)
        }
    }

    fun getProviderImplementation(providerId: String): AIProvider? = getProvider(providerId)

    fun setProviderApiKey(providerId: String, apiKey: String) {
        if (apiKey.isNotBlank()) {
            securityManager.storeApiKey(providerId, apiKey.trim())
            _providers.value = refreshProviderKeyStatuses(_providers.value)
            persistRegistry()
        }
    }

    fun updateProviderBaseUrl(providerId: String, baseUrl: String) {
        _providers.value = _providers.value.map {
            if (it.id == providerId) it.copy(baseUrl = baseUrl.trim(), updatedAt = System.currentTimeMillis()) else it
        }
        persistRegistry()
    }

    fun toggleProvider(providerId: String, isEnabled: Boolean = true) {
        _providers.value = _providers.value.map {
            if (it.id == providerId) it.copy(isEnabled = isEnabled, updatedAt = System.currentTimeMillis()) else it
        }
        persistRegistry()
    }

    fun toggleModelAvailability(modelId: String, isAvailable: Boolean = true) {
        _models.value = _models.value.map {
            if (it.id == modelId) it.copy(isAvailable = isAvailable, isEnabled = isAvailable) else it
        }
        persistRegistry()
    }

    fun setDefaultModel(modelId: String) {
        val target = _models.value.find { it.id == modelId }
        _models.value = _models.value.map {
            it.copy(isDefault = it.id == modelId)
        }
        if (target != null) {
            _providers.value = _providers.value.map {
                it.copy(isDefault = it.id == target.providerId)
            }
        }
        persistRegistry()
    }

    fun setDefaultProvider(providerId: String) {
        _providers.value = _providers.value.map {
            it.copy(isDefault = it.id == providerId)
        }
        persistRegistry()
    }

    fun updateProviderPriority(providerId: String, newPriority: Int) {
        val safePrio = newPriority.coerceIn(1, 999)
        _providers.value = _providers.value.map {
            if (it.id == providerId) it.copy(priority = safePrio, updatedAt = System.currentTimeMillis()) else it
        }.sortedBy { it.priority }
        persistRegistry()
    }

    fun updateModelPriority(modelId: String, newPriority: Int, newFallbackPriority: Int? = null) {
        val safePrio = newPriority.coerceIn(1, 999)
        _models.value = _models.value.map {
            if (it.id == modelId) {
                it.copy(
                    priority = safePrio,
                    fallbackPriority = (newFallbackPriority ?: it.fallbackPriority).coerceIn(1, 999)
                )
            } else it
        }.sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        persistRegistry()
    }

    fun duplicateModel(modelId: String): AIModelConfig? {
        val source = _models.value.find { it.id == modelId } ?: return null
        val copyId = "model_${UUID.randomUUID().toString().take(8)}"
        val duplicated = source.copy(
            id = copyId,
            displayName = "${source.displayName} (Copy)",
            priority = source.priority + 1,
            fallbackPriority = source.fallbackPriority + 1,
            isDefault = false,
            lastTestStatus = "Untested"
        )
        _models.value = (_models.value + duplicated).sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        persistRegistry()
        return duplicated
    }

    /**
     * Classifies an API failure into exact diagnostic health categories:
     * HEALTHY / DEGRADED / UNAVAILABLE / AUTH_ERROR / BALANCE_ERROR / NOT_FOUND / UNSUPPORTED
     */
    fun classifyModelErrorStatus(err: Throwable?, rawMessage: String): String {
        val code = (err as? ProviderHttpException)?.httpStatus
        val lower = rawMessage.lowercase()
        return when {
            code == 402 ||
                lower.contains("402") ||
                lower.contains("balance") ||
                lower.contains("depleted") ||
                lower.contains("insufficient") ||
                lower.contains("payment_required") ||
                lower.contains("quota") ||
                lower.contains("billing") -> "BALANCE_ERROR"
            code == 401 ||
                code == 403 ||
                lower.contains("401") ||
                lower.contains("403") ||
                lower.contains("upstream authentication") ||
                lower.contains("authentication failed") ||
                lower.contains("invalid_api_key") ||
                lower.contains("unauthorized") ||
                lower.contains("permission_denied") ||
                lower.contains("api key") -> "AUTH_ERROR"
            code == 404 ||
                lower.contains("404") ||
                lower.contains("not found") ||
                lower.contains("model_not_found") ||
                lower.contains("does not exist") ||
                lower.contains("no such model") -> "NOT_FOUND"
            code == 400 ||
                code == 405 ||
                code == 415 ||
                code == 422 ||
                (err as? ProviderHttpException)?.isUnsupportedParameterOrCapability == true ||
                lower.contains("not supported") ||
                lower.contains("unsupported") ||
                lower.contains("invalid_request") ||
                lower.contains("modality") -> "UNSUPPORTED"
            code == 429 ||
                lower.contains("429") ||
                lower.contains("rate limit") ||
                lower.contains("too many requests") ||
                lower.contains("timeout") ||
                lower.contains("timed out") -> "DEGRADED"
            else -> "UNAVAILABLE"
        }
    }

    /**
     * Updates provider-level and model-level health status and error telemetry after an API attempt.
     */
    fun recordProviderAndModelHealth(
        providerId: String,
        modelId: String,
        isSuccess: Boolean,
        latencyMs: Long,
        errorMessage: String = "",
        exception: Throwable? = null
    ) {
        val now = System.currentTimeMillis()
        val classifiedErrorStatus = if (isSuccess) "HEALTHY" else classifyModelErrorStatus(exception, errorMessage)
        _providers.value = _providers.value.map { prov ->
            if (prov.id != providerId) prov
            else if (isSuccess) {
                prov.copy(
                    healthStatus = "HEALTHY (${latencyMs}ms)",
                    lastSuccessfulRequestAt = now,
                    lastErrorMessage = "",
                    updatedAt = now
                )
            } else {
                val nextErrCount = prov.errorCount + 1
                prov.copy(
                    healthStatus = if (nextErrCount >= 3) classifiedErrorStatus else "DEGRADED",
                    lastFailedRequestAt = now,
                    lastErrorMessage = errorMessage.take(200),
                    errorCount = nextErrCount,
                    updatedAt = now
                )
            }
        }
        _models.value = _models.value.map { mod ->
            if (mod.id != modelId) mod
            else if (isSuccess) {
                mod.copy(
                    healthStatus = "HEALTHY (${latencyMs}ms)",
                    lastTestStatus = "HEALTHY — Verified (${latencyMs}ms)",
                    lastTestedAt = now
                )
            } else {
                mod.copy(
                    healthStatus = classifiedErrorStatus,
                    lastTestStatus = "$classifiedErrorStatus: ${errorMessage.take(140)}",
                    lastTestedAt = now
                )
            }
        }
        persistRegistry()
    }

    /**
     * Saves or updates a Provider configuration independently in the unified AI Gateway.
     */
    fun saveOrUpdateProviderConfig(
        existingProviderId: String? = null,
        name: String,
        providerType: ProviderType,
        baseUrl: String,
        apiKey: String = "",
        requestFormat: String = providerType.defaultRequestFormat,
        customHeadersJson: String = "{}",
        isEnabled: Boolean = true,
        priority: Int = 1,
        timeoutSeconds: Int = 60,
        retryCount: Int = 2,
        costInfo: String = "Standard API Tier",
        isDefault: Boolean = false
    ): AIProviderConfig {
        val cleanName = name.trim().ifBlank { providerType.label }
        val cleanUrl = baseUrl.trim().ifBlank { providerType.defaultBaseUrl }
        val provId = existingProviderId?.takeIf { it.isNotBlank() } ?: "prov_${UUID.randomUUID().toString().take(8)}"

        if (apiKey.isNotBlank()) {
            securityManager.storeApiKey(provId, apiKey.trim())
        }
        val storedKey = securityManager.getProviderApiKey(provId)
        val existing = _providers.value.find { it.id == provId }

        val updatedConfig = AIProviderConfig(
            id = provId,
            name = cleanName,
            providerType = providerType,
            baseUrl = cleanUrl,
            apiType = providerType.name,
            protocol = providerType.label,
            requestFormat = requestFormat.ifBlank { providerType.defaultRequestFormat },
            customHeadersJson = customHeadersJson.trim().ifBlank { "{}" },
            hasApiKey = storedKey.isNotBlank() || (providerType == ProviderType.GOOGLE_GEMINI),
            maskedApiKey = securityManager.maskSecret(storedKey),
            isEnabled = isEnabled,
            priority = priority.coerceIn(1, 999),
            timeoutSeconds = timeoutSeconds.coerceIn(10, 300),
            retryCount = retryCount.coerceIn(0, 5),
            costInfo = costInfo.ifBlank { "Standard API Tier" },
            healthStatus = existing?.healthStatus ?: "HEALTHY",
            lastSuccessfulRequestAt = existing?.lastSuccessfulRequestAt ?: 0L,
            lastFailedRequestAt = existing?.lastFailedRequestAt ?: 0L,
            lastErrorMessage = existing?.lastErrorMessage ?: "",
            errorCount = existing?.errorCount ?: 0,
            isDefault = isDefault,
            updatedAt = System.currentTimeMillis()
        )

        if (_providers.value.any { it.id == provId }) {
            _providers.value = _providers.value.map { if (it.id == provId) updatedConfig else it }.sortedBy { it.priority }
        } else {
            _providers.value = (_providers.value + updatedConfig).sortedBy { it.priority }
        }

        if (providerType == ProviderType.GOOGLE_GEMINI) {
            registerProvider(GoogleGeminiProvider(securityManager))
        } else {
            registerProvider(CompatibleRestAIProvider(provId, cleanName, securityManager, appContext))
        }

        persistRegistry()
        return updatedConfig
    }

    /**
     * Updates and encrypts the API key for an existing provider.
     */
    fun updateProviderApiKey(providerId: String, apiKey: String) {
        if (apiKey.isNotBlank()) {
            securityManager.storeApiKey(providerId, apiKey.trim())
            val existing = _providers.value.find { it.id == providerId }
            if (existing != null) {
                val updated = existing.copy(
                    hasApiKey = true,
                    maskedApiKey = securityManager.maskSecret(apiKey.trim()),
                    updatedAt = System.currentTimeMillis()
                )
                _providers.value = _providers.value.map { if (it.id == providerId) updated else it }
                persistRegistry()
            }
        }
    }

    /**
     * Adds or updates a dynamic AI model and its provider from the Admin Panel.
     * Supports all fields required by the Dynamic Model Registry.
     */
    fun saveOrUpdateCustomModel(
        existingModelId: String? = null,
        existingProviderId: String? = null,
        providerName: String,
        providerType: ProviderType,
        baseUrl: String,
        apiKey: String,
        modelDisplayName: String,
        modelIdentifier: String,
        capability: ModelCapability,
        capabilities: List<ModelCapability> = listOf(capability),
        tier: ModelTier = ModelTier.BALANCED,
        apiEndpoint: String = "/chat/completions",
        apiType: String = providerType.name,
        requestFormat: String = providerType.defaultRequestFormat,
        inputModalities: List<String> = listOf("text", "image"),
        outputModalities: List<String> = listOf("text"),
        customHeadersJson: String = "{}",
        priority: Int = 1,
        fallbackPriority: Int = 10,
        timeoutSeconds: Int = 60,
        retryCount: Int = 2,
        creditsPerRequest: Int = 1,
        costPer1kTokens: Double = 0.0,
        costInfo: String = "$${costPer1kTokens} / 1K tokens",
        isEnabled: Boolean = true,
        contextWindowTokens: Int = 128_000,
        maxOutputTokens: Int = 8192,
        supportsStreaming: Boolean = capability != ModelCapability.IMAGE_GENERATION && capability != ModelCapability.SPEECH_TO_TEXT && capability != ModelCapability.TEXT_TO_SPEECH,
        supportsReasoning: Boolean = capability == ModelCapability.ANALYSIS_REASONING || tier == ModelTier.ADVANCED,
        supportsVision: Boolean = capability == ModelCapability.VISION || "image" in inputModalities,
        supportsImageGeneration: Boolean = capability == ModelCapability.IMAGE_GENERATION || "image" in outputModalities,
        supportsImageEditing: Boolean = capability == ModelCapability.IMAGE_EDITING,
        supportsAudioInput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.SPEECH_TO_TEXT,
        supportsAudioOutput: Boolean = capability == ModelCapability.AUDIO || capability == ModelCapability.TEXT_TO_SPEECH,
        supportsSpeechToText: Boolean = capability == ModelCapability.SPEECH_TO_TEXT,
        supportsTextToSpeech: Boolean = capability == ModelCapability.TEXT_TO_SPEECH,
        supportsFunctionCalling: Boolean = true,
        supportsStructuredOutput: Boolean = true,
        supportsWebSearch: Boolean = capability == ModelCapability.WEB_SEARCH,
        description: String = ""
    ): Pair<AIProviderConfig, AIModelConfig> {
        val cleanProvName = providerName.trim().ifBlank { providerType.label }
        val cleanBaseUrl = baseUrl.trim().ifBlank { providerType.defaultBaseUrl }
        val cleanHeaders = customHeadersJson.trim().ifBlank { "{}" }

        val matchedProv = _providers.value.find {
            (existingProviderId != null && it.id == existingProviderId) ||
                (it.name.equals(cleanProvName, ignoreCase = true) && it.baseUrl.equals(cleanBaseUrl, ignoreCase = true))
        }
        val provId = matchedProv?.id ?: existingProviderId?.takeIf { it.isNotBlank() } ?: "prov_${UUID.randomUUID().toString().take(8)}"

        val newProviderConfig = saveOrUpdateProviderConfig(
            existingProviderId = provId,
            name = cleanProvName,
            providerType = providerType,
            baseUrl = cleanBaseUrl,
            apiKey = apiKey,
            requestFormat = requestFormat,
            customHeadersJson = cleanHeaders,
            isEnabled = true,
            priority = matchedProv?.priority ?: priority,
            timeoutSeconds = timeoutSeconds,
            retryCount = retryCount,
            costInfo = costInfo
        )

        val modId = existingModelId?.takeIf { it.isNotBlank() } ?: "model_${UUID.randomUUID().toString().take(8)}"
        val cleanModelIdentifier = modelIdentifier.trim().ifBlank { "gpt-4o-mini" }
        val cleanDisplayName = modelDisplayName.trim().ifBlank { "$cleanProvName ($cleanModelIdentifier)" }

        val resolvedCaps = (capabilities + capability).distinct()
        val resolvedEndpoint = apiEndpoint.trim().ifBlank {
            when {
                supportsSpeechToText -> "/audio/transcriptions"
                supportsTextToSpeech -> "/audio/speech"
                supportsImageGeneration && providerType != ProviderType.OPENROUTER && providerType != ProviderType.GOOGLE_GEMINI -> "/images/generations"
                else -> "/chat/completions"
            }
        }

        val newModelConfig = AIModelConfig(
            id = modId,
            providerId = provId,
            providerName = cleanProvName,
            displayName = cleanDisplayName,
            modelIdentifier = cleanModelIdentifier,
            description = description.trim().ifBlank { "${capability.label} model via $cleanProvName" },
            tier = if (supportsImageGeneration) ModelTier.IMAGE else tier,
            contextWindowTokens = contextWindowTokens.coerceAtLeast(1024),
            maxOutputTokens = maxOutputTokens.coerceAtLeast(256),
            creditsPerRequest = creditsPerRequest.coerceAtLeast(1),
            capability = capability,
            capabilities = resolvedCaps,
            apiEndpoint = resolvedEndpoint,
            apiType = apiType,
            requestFormat = requestFormat,
            inputModalities = inputModalities.ifEmpty { listOf("text") },
            outputModalities = outputModalities.ifEmpty { listOf("text") },
            customHeadersJson = cleanHeaders,
            costPer1kTokens = costPer1kTokens,
            costInfo = costInfo,
            priority = priority.coerceIn(1, 999),
            fallbackPriority = fallbackPriority.coerceIn(1, 999),
            isEnabled = isEnabled,
            isAvailable = isEnabled,
            supportsStreaming = supportsStreaming,
            supportsReasoning = supportsReasoning,
            supportsVision = supportsVision,
            supportsImageGeneration = supportsImageGeneration,
            supportsImageEditing = supportsImageEditing,
            supportsAudioInput = supportsAudioInput,
            supportsAudioOutput = supportsAudioOutput,
            supportsSpeechToText = supportsSpeechToText,
            supportsTextToSpeech = supportsTextToSpeech,
            supportsFunctionCalling = supportsFunctionCalling,
            supportsStructuredOutput = supportsStructuredOutput,
            supportsWebSearch = supportsWebSearch
        )

        if (_models.value.any { it.id == modId }) {
            _models.value = _models.value.map { if (it.id == modId) newModelConfig else it }
                .sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        } else {
            _models.value = (_models.value + newModelConfig)
                .sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        }

        router.clearIncompatibleCache()
        persistRegistry()
        return newProviderConfig to newModelConfig
    }

    /**
     * Dynamically discovers and syncs models from a provider's live `/models` catalog endpoint
     * (OpenAI, Indos, OpenRouter, Aether Neural Engine, or Custom OpenAI-compatible).
     */
    suspend fun discoverAndSyncModelsForProvider(
        providerId: String,
        overrideApiKey: String? = null
    ): Result<List<AIModelConfig>> {
        val prov = _providers.value.find { it.id == providerId }
            ?: return Result.failure(IllegalStateException("Provider '$providerId' not found"))

        if (!overrideApiKey.isNullOrBlank()) {
            setProviderApiKey(providerId, overrideApiKey.trim())
        }

        val updatedProv = _providers.value.find { it.id == providerId } ?: prov
        val providerImpl = getProvider(providerId)
        val res = providerImpl.discoverModels(updatedProv)

        res.onSuccess { discoveredList ->
            if (discoveredList.isNotEmpty()) {
                val existingByIdentifier = _models.value
                    .filter { it.providerId == providerId }
                    .associateBy { it.modelIdentifier.lowercase() }

                val mergedForProvider = discoveredList.map { disc ->
                    val existing = existingByIdentifier[disc.modelIdentifier.lowercase()]
                    if (existing != null) {
                        disc.copy(
                            id = existing.id,
                            displayName = existing.displayName,
                            priority = existing.priority,
                            fallbackPriority = existing.fallbackPriority,
                            isEnabled = existing.isEnabled,
                            isAvailable = existing.isAvailable,
                            lastTestStatus = existing.lastTestStatus,
                            lastTestedAt = existing.lastTestedAt
                        )
                    } else {
                        disc
                    }
                }

                val otherModels = _models.value.filterNot { m ->
                    m.providerId == providerId &&
                        mergedForProvider.any { it.modelIdentifier.equals(m.modelIdentifier, ignoreCase = true) }
                }
                _models.value = (otherModels + mergedForProvider)
                    .sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
                persistRegistry()
            }
        }
        return res
    }

    fun addCustomProvider(
        name: String,
        type: ProviderType,
        baseUrl: String,
        apiKey: String,
        defaultModelIdentifier: String
    ) {
        saveOrUpdateCustomModel(
            providerName = name,
            providerType = type,
            baseUrl = baseUrl,
            apiKey = apiKey,
            modelDisplayName = "${name.trim()} ($defaultModelIdentifier)",
            modelIdentifier = defaultModelIdentifier,
            capability = ModelCapability.TEXT_GENERATION
        )
    }

    fun deleteModel(modelId: String) {
        _models.value = _models.value.filterNot { it.id == modelId }
        persistRegistry()
    }

    fun deleteProvider(providerId: String) {
        _providers.value = _providers.value.filterNot { it.id == providerId }
        _models.value = _models.value.filterNot { it.providerId == providerId }
        persistRegistry()
    }

    fun setCapabilityRouting(
        capability: ModelCapability,
        modelId: String,
        fallbackModelId: String = ""
    ): ModelRoutingConfig? {
        val model = _models.value.find { it.id == modelId } ?: return null
        val resolvedFallback = fallbackModelId.ifBlank {
            _routingConfig.value[capability]?.fallbackModelId?.takeIf { it.isNotBlank() && it != modelId }
                ?: "model_provider_indos_openai_gpt_5_5"
        }
        val updated = ModelRoutingConfig(
            capability = capability,
            modelId = model.id,
            providerId = model.providerId,
            fallbackModelId = resolvedFallback,
            updatedAt = System.currentTimeMillis()
        )
        _routingConfig.value = _routingConfig.value.toMutableMap().apply {
            put(capability, updated)
        }
        persistRegistry()
        return updated
    }

    fun resolveModelForCapability(
        capability: ModelCapability,
        fallbackSelectedModel: AIModelConfig
    ): Pair<AIProviderConfig, AIModelConfig> {
        val candidates = router.buildOrderedCandidateChain(
            requiredCapability = capability,
            preferredModelId = fallbackSelectedModel.id
        )
        if (candidates.isNotEmpty()) {
            return candidates.first()
        }
        val provider = _providers.value.find { it.id == fallbackSelectedModel.providerId && it.isEnabled }
            ?: _providers.value.first()
        return provider to fallbackSelectedModel
    }

    fun applyRemoteProvidersAndModels(
        remoteProviders: List<AIProviderConfig>,
        remoteModels: List<AIModelConfig>,
        remoteRouting: List<ModelRoutingConfig>
    ) {
        if (remoteProviders.isNotEmpty()) {
            val mergedProviders = (_providers.value.associateBy { it.id } + remoteProviders.associateBy { it.id }).values.toList()
            _providers.value = refreshProviderKeyStatuses(mergedProviders)
            registerAllProviderImplementations(_providers.value)
        }
        if (remoteModels.isNotEmpty()) {
            val mergedModels = (_models.value.associateBy { it.id } + remoteModels.associateBy { it.id }).values.toList()
            _models.value = mergedModels.sortedWith(compareBy({ it.priority }, { it.fallbackPriority }))
        }
        if (remoteRouting.isNotEmpty()) {
            val nextMap = _routingConfig.value.toMutableMap()
            remoteRouting.forEach { r -> nextMap[r.capability] = r }
            _routingConfig.value = nextMap
        }
        persistRegistry()
    }

    fun recordModelTestResult(
        modelId: String,
        statusText: String,
        isHealthy: Boolean = true,
        classifiedHealthStatus: String? = null
    ) {
        val now = System.currentTimeMillis()
        val resolvedStatus = classifiedHealthStatus ?: if (isHealthy) "HEALTHY" else classifyModelErrorStatus(null, statusText)
        _models.value = _models.value.map {
            if (it.id == modelId) {
                it.copy(
                    lastTestStatus = statusText,
                    lastTestedAt = now,
                    healthStatus = resolvedStatus
                )
            } else it
        }
        persistRegistry()
    }

    /**
     * Batch tests all enabled/configured models sequentially with live progress callback.
     * Never marks any model HEALTHY unless its actual capability API test succeeds.
     */
    suspend fun testAllModelsLive(
        onlyProviderId: String? = null,
        onProgress: (testedCount: Int, totalCount: Int, latestResult: ApiTestResult) -> Unit = { _, _, _ -> }
    ): Map<String, ApiTestResult> {
        val targets = _models.value.filter { onlyProviderId == null || it.providerId == onlyProviderId }
        val results = mutableMapOf<String, ApiTestResult>()
        val total = targets.size
        targets.forEachIndexed { idx, model ->
            val res = testModelApiLive(model.id)
            results[model.id] = res
            onProgress(idx + 1, total, res)
        }
        return results
    }

    /**
     * Capability-Aware Live API Test ("Test API" button in Admin Panel).
     *
     * Tests the model using its ACTUAL configured capability and protocol:
     * - Text / Coding / Reasoning / Web Search -> minimal text generation check
     * - Vision -> tests multimodal image input using a real embedded test PNG image
     * - Image Generation -> sends an actual image-generation request
     * - Image Editing -> sends an actual image-edit request with source image input
     * - Speech-to-Text (STT) -> tests audio transcription with a valid WAV payload
     * - Text-to-Speech (TTS) -> tests speech synthesis endpoint
     */
    suspend fun testModelApiLive(
        modelId: String,
        overrideApiKey: String? = null
    ): ApiTestResult {
        val model = _models.value.find { it.id == modelId }
            ?: return ApiTestResult(modelId, false, "Failed", "Model '$modelId' not found")
        val provider = _providers.value.find { it.id == model.providerId }
            ?: return ApiTestResult(modelId, false, "Failed", "Provider '${model.providerName}' not found")

        if (!overrideApiKey.isNullOrBlank()) {
            setProviderApiKey(provider.id, overrideApiKey.trim())
        }

        val updatedProvider = _providers.value.find { it.id == provider.id } ?: provider
        val providerImpl = getProvider(updatedProvider.id)
        val startMs = System.currentTimeMillis()

        return try {
            when {
                // 1. Image Editing Test
                model.capability == ModelCapability.IMAGE_EDITING ||
                    (model.supportsImageEditing && !model.supportsImageGeneration) -> {
                    val editReq = ImageGenerationRequest(
                        prompt = "Add a subtle cyan glow to this icon",
                        aspectRatio = "1:1",
                        imageSize = "1K",
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        sourceImageBase64 = ProviderHttpClient.MINIMAL_TEST_PNG_BASE64,
                        sourceImageMimeType = "image/png",
                        isImageEdit = true
                    )
                    val res = providerImpl.generateImage(editReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = {
                            val msg = "HEALTHY — Image Editing API verified (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "Image Editing API request failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 2. Image Generation Test
                model.capability == ModelCapability.IMAGE_GENERATION ||
                    model.requestFormat.equals("OPENAI_IMAGES", ignoreCase = true) ||
                    (model.supportsImageGeneration && "text" !in model.outputModalities) -> {
                    val imgReq = ImageGenerationRequest(
                        prompt = "A minimal geometric blue circle icon on white background",
                        aspectRatio = "1:1",
                        imageSize = "1K",
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        testOnlyJobCreation = true
                    )
                    val res = providerImpl.generateImage(imgReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = {
                            val msg = "HEALTHY — Image Generation API verified (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "Image API request failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 3. Speech-to-Text (STT) Test
                model.capability == ModelCapability.SPEECH_TO_TEXT ||
                    model.requestFormat.equals("OPENAI_AUDIO_STT", ignoreCase = true) -> {
                    val wavBase64 = Base64.encodeToString(ProviderHttpClient.createMinimalTestWavBytes(), Base64.NO_WRAP)
                    val sttReq = AIRequest(
                        conversationId = "admin_stt_test",
                        prompt = "Transcribe test audio",
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        audioBase64Data = wavBase64,
                        audioMimeType = "audio/wav"
                    )
                    val res = providerImpl.generateText(sttReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = {
                            val msg = "HEALTHY — STT Audio Transcription verified (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "STT API test failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 4. Text-to-Speech (TTS) Test
                model.capability == ModelCapability.TEXT_TO_SPEECH ||
                    model.requestFormat.equals("OPENAI_AUDIO_TTS", ignoreCase = true) -> {
                    val ttsReq = AIRequest(
                        conversationId = "admin_tts_test",
                        prompt = "Aether AI voice check.",
                        modelConfig = model,
                        providerConfig = updatedProvider
                    )
                    val res = providerImpl.generateText(ttsReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = {
                            val msg = "HEALTHY — TTS Speech Synthesis verified (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "TTS API test failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 5. Vision / Image Understanding Test
                model.capability == ModelCapability.VISION -> {
                    val testImageAttachment = AttachmentItem(
                        name = "test_vision.png",
                        mimeType = "image/png",
                        sizeBytes = 68L,
                        attachmentType = AttachmentType.IMAGE,
                        base64Data = ProviderHttpClient.MINIMAL_TEST_PNG_BASE64
                    )
                    val visionReq = AIRequest(
                        conversationId = "admin_vision_test",
                        prompt = "Reply with OK if you received this image.",
                        attachments = listOf(testImageAttachment),
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        systemInstruction = "Reply with OK.",
                        temperature = 0.0f,
                        maxOutputTokens = 24
                    )
                    val res = providerImpl.generateText(visionReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = { resp ->
                            val preview = resp.text.trim().take(40)
                            val msg = "HEALTHY — Vision Multimodal verified: \"$preview\" (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "Vision test failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 6. Video Generation Test (`POST /v1/videos`)
                model.capability == ModelCapability.VIDEO_GENERATION ||
                    model.requestFormat.equals("INDOS_VIDEOS", ignoreCase = true) -> {
                    val vidReq = VideoGenerationRequest(
                        prompt = "A calm ocean wave at sunrise",
                        durationSeconds = 5,
                        resolution = "480p",
                        aspectRatio = "16:9",
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        testOnlyJobCreation = true
                    )
                    val res = providerImpl.generateVideo(vidReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = { vidResp ->
                            val msg = "HEALTHY — Indos /v1/videos Job Verified (Job ID: ${vidResp.jobId.ifBlank { "ok" }}, Status: ${vidResp.status}, ${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "Video API test failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }

                // 7. Standard Text / Coding / Reasoning / Web Search / Embedding Test
                else -> {
                    val aiReq = AIRequest(
                        conversationId = "admin_api_test",
                        prompt = "Reply with only the word OK.",
                        history = emptyList(),
                        attachments = emptyList(),
                        modelConfig = model,
                        providerConfig = updatedProvider,
                        systemInstruction = "You are an API connectivity check. Reply with OK.",
                        temperature = 0.0f,
                        maxOutputTokens = 24
                    )
                    val res = providerImpl.generateText(aiReq)
                    val latency = System.currentTimeMillis() - startMs
                    res.fold(
                        onSuccess = { resp ->
                            val preview = resp.text.trim().take(40)
                            val msg = "HEALTHY — ${model.capability.badge} Verified: \"$preview\" (${latency}ms)"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, true, latency)
                            recordModelTestResult(model.id, msg, true, "HEALTHY (${latency}ms)")
                            ApiTestResult(model.id, true, "HEALTHY", msg, latency)
                        },
                        onFailure = { err ->
                            val rawErr = err.message ?: "API request failed"
                            val cat = classifyModelErrorStatus(err, rawErr)
                            val msg = "$cat: $rawErr"
                            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, err)
                            recordModelTestResult(model.id, msg.take(140), false, cat)
                            ApiTestResult(model.id, false, cat, msg, latency)
                        }
                    )
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startMs
            val rawErr = e.message ?: "Unexpected error"
            val cat = classifyModelErrorStatus(e, rawErr)
            val msg = "$cat: $rawErr"
            recordProviderAndModelHealth(updatedProvider.id, model.id, false, latency, rawErr, e)
            recordModelTestResult(model.id, msg.take(140), false, cat)
            ApiTestResult(model.id, false, cat, msg, latency)
        }
    }

    private fun persistRegistry() {
        val sp = prefs ?: return
        runCatching {
            val provArr = JSONArray()
            _providers.value.forEach { p ->
                provArr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("providerType", p.providerType.name)
                        .put("baseUrl", p.baseUrl)
                        .put("apiType", p.apiType)
                        .put("protocol", p.protocol)
                        .put("requestFormat", p.requestFormat)
                        .put("customHeadersJson", p.customHeadersJson)
                        .put("isEnabled", p.isEnabled)
                        .put("priority", p.priority)
                        .put("timeoutSeconds", p.timeoutSeconds)
                        .put("retryCount", p.retryCount)
                        .put("costInfo", p.costInfo)
                        .put("healthStatus", p.healthStatus)
                        .put("lastSuccessfulRequestAt", p.lastSuccessfulRequestAt)
                        .put("lastFailedRequestAt", p.lastFailedRequestAt)
                        .put("lastErrorMessage", p.lastErrorMessage)
                        .put("errorCount", p.errorCount)
                        .put("isDefault", p.isDefault)
                )
            }

            val modArr = JSONArray()
            _models.value.forEach { m ->
                modArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("providerId", m.providerId)
                        .put("providerName", m.providerName)
                        .put("displayName", m.displayName)
                        .put("modelIdentifier", m.modelIdentifier)
                        .put("description", m.description)
                        .put("tier", m.tier.name)
                        .put("contextWindowTokens", m.contextWindowTokens)
                        .put("maxOutputTokens", m.maxOutputTokens)
                        .put("creditsPerRequest", m.creditsPerRequest)
                        .put("capability", m.capability.name)
                        .put("capabilities", JSONArray(m.capabilities.map { it.name }))
                        .put("apiEndpoint", m.apiEndpoint)
                        .put("apiType", m.apiType)
                        .put("requestFormat", m.requestFormat)
                        .put("inputModalities", JSONArray(m.inputModalities))
                        .put("outputModalities", JSONArray(m.outputModalities))
                        .put("customHeadersJson", m.customHeadersJson)
                        .put("costPer1kTokens", m.costPer1kTokens)
                        .put("costInfo", m.costInfo)
                        .put("priority", m.priority)
                        .put("fallbackPriority", m.fallbackPriority)
                        .put("isEnabled", m.isEnabled)
                        .put("healthStatus", m.healthStatus)
                        .put("lastTestStatus", m.lastTestStatus)
                        .put("lastTestedAt", m.lastTestedAt)
                        .put("supportsStreaming", m.supportsStreaming)
                        .put("supportsReasoning", m.supportsReasoning)
                        .put("supportsVision", m.supportsVision)
                        .put("supportsImageGeneration", m.supportsImageGeneration)
                        .put("supportsImageEditing", m.supportsImageEditing)
                        .put("supportsAudioInput", m.supportsAudioInput)
                        .put("supportsAudioOutput", m.supportsAudioOutput)
                        .put("supportsSpeechToText", m.supportsSpeechToText)
                        .put("supportsTextToSpeech", m.supportsTextToSpeech)
                        .put("supportsFunctionCalling", m.supportsFunctionCalling)
                        .put("supportsStructuredOutput", m.supportsStructuredOutput)
                        .put("supportsWebSearch", m.supportsWebSearch)
                        .put("isDefault", m.isDefault)
                )
            }

            sp.edit()
                .putString("providers_json", provArr.toString())
                .putString("models_json", modArr.toString())
                .apply()
        }
    }

    private fun loadPersistedProviders(): List<AIProviderConfig>? {
        val raw = prefs?.getString("providers_json", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return null
            val list = mutableListOf<AIProviderConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pt = runCatching { ProviderType.valueOf(o.optString("providerType", "OPENAI")) }
                    .getOrDefault(ProviderType.OPENAI_COMPATIBLE)
                val rawUrl = o.optString("baseUrl", pt.defaultBaseUrl)
                val normalizedUrl = if (pt == ProviderType.INDOS && rawUrl == "https://indos.tech/v1") {
                    "https://api.indos.tech/v1"
                } else {
                    rawUrl
                }
                list.add(
                    AIProviderConfig(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        providerType = pt,
                        baseUrl = normalizedUrl,
                        apiType = o.optString("apiType", pt.name),
                        protocol = o.optString("protocol", pt.label),
                        requestFormat = o.optString("requestFormat", pt.defaultRequestFormat),
                        customHeadersJson = o.optString("customHeadersJson", "{}"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        priority = o.optInt("priority", i + 1),
                        timeoutSeconds = o.optInt("timeoutSeconds", 60),
                        retryCount = o.optInt("retryCount", 2),
                        costInfo = o.optString("costInfo", "Standard API Tier"),
                        healthStatus = o.optString("healthStatus", "HEALTHY"),
                        lastSuccessfulRequestAt = o.optLong("lastSuccessfulRequestAt", 0L),
                        lastFailedRequestAt = o.optLong("lastFailedRequestAt", 0L),
                        lastErrorMessage = o.optString("lastErrorMessage", ""),
                        errorCount = o.optInt("errorCount", 0),
                        isDefault = o.optBoolean("isDefault", false)
                    )
                )
            }
            list.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun loadPersistedModels(): List<AIModelConfig>? {
        val raw = prefs?.getString("models_json", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return null
            val list = mutableListOf<AIModelConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cap = runCatching { ModelCapability.valueOf(o.optString("capability", "TEXT_GENERATION")) }
                    .getOrDefault(ModelCapability.TEXT_GENERATION)
                val tier = runCatching { ModelTier.valueOf(o.optString("tier", "BALANCED")) }
                    .getOrDefault(ModelTier.BALANCED)
                val capsArr = o.optJSONArray("capabilities")
                val capsList = mutableListOf<ModelCapability>()
                if (capsArr != null) {
                    for (k in 0 until capsArr.length()) {
                        runCatching { ModelCapability.valueOf(capsArr.optString(k)) }.getOrNull()?.let { capsList.add(it) }
                    }
                }
                val inModsArr = o.optJSONArray("inputModalities")
                val inMods = mutableListOf<String>()
                if (inModsArr != null) {
                    for (k in 0 until inModsArr.length()) inMods.add(inModsArr.optString(k))
                }
                val outModsArr = o.optJSONArray("outputModalities")
                val outMods = mutableListOf<String>()
                if (outModsArr != null) {
                    for (k in 0 until outModsArr.length()) outMods.add(outModsArr.optString(k))
                }
                val enabled = o.optBoolean("isEnabled", true)
                val modelIdentifier = o.optString("modelIdentifier")
                list.add(
                    AIModelConfig(
                        id = o.optString("id"),
                        providerId = o.optString("providerId"),
                        providerName = o.optString("providerName"),
                        displayName = o.optString("displayName"),
                        modelIdentifier = modelIdentifier,
                        description = o.optString("description"),
                        tier = tier,
                        contextWindowTokens = o.optInt("contextWindowTokens", 128_000),
                        maxOutputTokens = o.optInt("maxOutputTokens", 8192),
                        creditsPerRequest = o.optInt("creditsPerRequest", 1),
                        capability = cap,
                        capabilities = capsList.ifEmpty { listOf(cap) },
                        apiEndpoint = o.optString("apiEndpoint", "/chat/completions"),
                        apiType = o.optString("apiType", "OPENAI_COMPATIBLE"),
                        requestFormat = o.optString("requestFormat", "OPENAI_CHAT"),
                        inputModalities = inMods.ifEmpty { listOf("text") },
                        outputModalities = outMods.ifEmpty { listOf("text") },
                        customHeadersJson = o.optString("customHeadersJson", "{}"),
                        costPer1kTokens = o.optDouble("costPer1kTokens", 0.0),
                        costInfo = o.optString("costInfo", "$0.00 / 1K tokens"),
                        priority = o.optInt("priority", 1),
                        fallbackPriority = o.optInt("fallbackPriority", 10),
                        isEnabled = enabled,
                        isAvailable = enabled,
                        healthStatus = o.optString("healthStatus", "UNTESTED"),
                        lastTestStatus = o.optString("lastTestStatus", "Untested — Tap 'Test API' to verify live"),
                        lastTestedAt = o.optLong("lastTestedAt", 0L),
                        supportsStreaming = o.optBoolean("supportsStreaming", true),
                        supportsReasoning = o.optBoolean("supportsReasoning", false),
                        supportsVision = o.optBoolean("supportsVision", true),
                        supportsImageGeneration = o.optBoolean("supportsImageGeneration", false),
                        supportsImageEditing = o.optBoolean("supportsImageEditing", false),
                        supportsAudioInput = o.optBoolean("supportsAudioInput", false),
                        supportsAudioOutput = o.optBoolean("supportsAudioOutput", false),
                        supportsSpeechToText = o.optBoolean("supportsSpeechToText", false),
                        supportsTextToSpeech = o.optBoolean("supportsTextToSpeech", false),
                        supportsFunctionCalling = o.optBoolean("supportsFunctionCalling", true),
                        supportsStructuredOutput = o.optBoolean("supportsStructuredOutput", true),
                        supportsWebSearch = o.optBoolean("supportsWebSearch", false),
                        isDefault = o.optBoolean("isDefault", false)
                    )
                )
            }
            list.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun defaultRoutingMap(): Map<ModelCapability, ModelRoutingConfig> = mapOf(
        ModelCapability.TEXT_GENERATION to ModelRoutingConfig(ModelCapability.TEXT_GENERATION, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6"),
        ModelCapability.CODING to ModelRoutingConfig(ModelCapability.CODING, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6"),
        ModelCapability.ANALYSIS_REASONING to ModelRoutingConfig(ModelCapability.ANALYSIS_REASONING, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6"),
        ModelCapability.VISION to ModelRoutingConfig(ModelCapability.VISION, "model_provider_indos_Novita_moonshotai_kimi_k2_6", "provider_indos", "model_provider_indos_openai_gpt_5_6_luna"),
        ModelCapability.IMAGE_GENERATION to ModelRoutingConfig(ModelCapability.IMAGE_GENERATION, "model_provider_kie_nano_banana_pro", "provider_kie", "model_provider_kie_flux_3_klein_text_to_image"),
        ModelCapability.IMAGE_EDITING to ModelRoutingConfig(ModelCapability.IMAGE_EDITING, "model_provider_kie_nano_banana_pro", "provider_kie", "model_provider_kie_flux_3_klein_text_to_image"),
        ModelCapability.SPEECH_TO_TEXT to ModelRoutingConfig(ModelCapability.SPEECH_TO_TEXT, "model_provider_indos_Sarvam_sarvam_105b_conversations", "provider_indos", "model_provider_indos_Sarvam_sarvam_105b_conversations"),
        ModelCapability.TEXT_TO_SPEECH to ModelRoutingConfig(ModelCapability.TEXT_TO_SPEECH, "model_provider_indos_Sarvam_sarvam_105b_conversations", "provider_indos", "model_provider_indos_Sarvam_sarvam_105b_conversations"),
        ModelCapability.AUDIO to ModelRoutingConfig(ModelCapability.AUDIO, "model_provider_indos_Sarvam_sarvam_105b_conversations", "provider_indos", "model_provider_indos_Sarvam_sarvam_105b_conversations"),
        ModelCapability.SPEECH_VOICE to ModelRoutingConfig(ModelCapability.SPEECH_VOICE, "model_provider_indos_Sarvam_sarvam_105b_conversations", "provider_indos", "model_provider_indos_Sarvam_sarvam_105b_conversations"),
        ModelCapability.WEB_SEARCH to ModelRoutingConfig(ModelCapability.WEB_SEARCH, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6"),
        ModelCapability.VIDEO_GENERATION to ModelRoutingConfig(ModelCapability.VIDEO_GENERATION, "model_provider_kie_seedance_2_5", "provider_kie", "model_provider_magichour_video_v2"),
        ModelCapability.EMBEDDING to ModelRoutingConfig(ModelCapability.EMBEDDING, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6"),
        ModelCapability.OTHER to ModelRoutingConfig(ModelCapability.OTHER, "model_provider_indos_openai_gpt_5_6_luna", "provider_indos", "model_provider_indos_Novita_moonshotai_kimi_k2_6")
    )

    private fun defaultProviderConfigs(): List<AIProviderConfig> = listOf(
        AIProviderConfig(
            id = "provider_kie",
            name = "Kie AI (Seedance 2.5 & Studio)",
            providerType = ProviderType.KIE_AI,
            baseUrl = "https://api.kie.ai",
            apiType = "KIE_AI",
            protocol = "Kie AI Asynchronous Task Engine (https://kie.ai/seedance-2-5)",
            requestFormat = "KIE_ASYNC",
            customHeadersJson = "{}",
            isEnabled = true,
            supportsStreaming = false,
            supportsVision = true,
            supportsImageGen = true,
            supportsImageEditing = true,
            supportsAudioStt = false,
            supportsAudioTts = false,
            supportsTools = false,
            supportsWebSearch = false,
            supportedCapabilities = listOf(
                ModelCapability.IMAGE_GENERATION,
                ModelCapability.IMAGE_EDITING,
                ModelCapability.VIDEO_GENERATION
            ),
            priority = 1,
            timeoutSeconds = 240,
            retryCount = 2,
            costInfo = "Kie AI Seedance 2.5 (https://kie.ai/seedance-2-5)",
            isDefault = true
        ),
        AIProviderConfig(
            id = "provider_magichour",
            name = "Magic Hour AI (Video & Music)",
            providerType = ProviderType.MAGIC_HOUR,
            baseUrl = "https://api.magichour.ai",
            apiType = "MAGIC_HOUR",
            protocol = "Magic Hour AI Developer API (https://magichour.ai/developer)",
            requestFormat = "MAGICHOUR_VIDEO",
            customHeadersJson = "{}",
            isEnabled = true,
            supportsStreaming = false,
            supportsVision = true,
            supportsImageGen = true,
            supportsImageEditing = false,
            supportsAudioStt = false,
            supportsAudioTts = false,
            supportsTools = false,
            supportsWebSearch = false,
            supportedCapabilities = listOf(
                ModelCapability.VIDEO_GENERATION,
                ModelCapability.IMAGE_GENERATION
            ),
            priority = 2,
            timeoutSeconds = 240,
            retryCount = 2,
            costInfo = "Magic Hour AI (High Quality MP4 Music & Video)",
            isDefault = false
        ),
        AIProviderConfig(
            id = "provider_mixroute",
            name = "MixRoute AI (Official)",
            providerType = ProviderType.MIXROUTE,
            baseUrl = "https://api.mixroute.ai",
            apiType = "MIXROUTE",
            protocol = "MixRoute Video Engine (https://api.mixroute.ai)",
            requestFormat = "MIXROUTE_VIDEO",
            customHeadersJson = "{}",
            isEnabled = true,
            supportsStreaming = false,
            supportsVision = true,
            supportsImageGen = false,
            supportsImageEditing = false,
            supportsAudioStt = false,
            supportsAudioTts = false,
            supportsTools = false,
            supportsWebSearch = false,
            supportedCapabilities = listOf(
                ModelCapability.VIDEO_GENERATION
            ),
            priority = 3,
            timeoutSeconds = 240,
            retryCount = 2,
            costInfo = "MixRoute AI (Seedance 2.5 & Kling 3.0)",
            isDefault = false
        ),
        AIProviderConfig(
            id = "provider_indos",
            name = "Indos",
            providerType = ProviderType.INDOS,
            baseUrl = "https://api.indos.tech/v1",
            apiType = "INDOS",
            protocol = "Indos Unified AI Gateway (https://api.indos.tech/v1)",
            requestFormat = "OPENAI_CHAT",
            customHeadersJson = "{\"HTTP-Referer\":\"https://aether.ai\",\"X-Indos-Title\":\"Aether AI\"}",
            isEnabled = true,
            supportsStreaming = true,
            supportsVision = true,
            supportsImageGen = true,
            supportsImageEditing = true,
            supportsAudioStt = true,
            supportsAudioTts = true,
            supportsTools = true,
            supportsWebSearch = true,
            supportedCapabilities = listOf(
                ModelCapability.TEXT_GENERATION,
                ModelCapability.CODING,
                ModelCapability.ANALYSIS_REASONING,
                ModelCapability.VISION,
                ModelCapability.IMAGE_GENERATION,
                ModelCapability.IMAGE_EDITING,
                ModelCapability.VIDEO_GENERATION,
                ModelCapability.SPEECH_TO_TEXT,
                ModelCapability.TEXT_TO_SPEECH,
                ModelCapability.AUDIO,
                ModelCapability.WEB_SEARCH,
                ModelCapability.EMBEDDING
            ),
            priority = 1,
            timeoutSeconds = 120,
            retryCount = 2,
            costInfo = "Indos Unified AI Gateway (INR / Credits)",
            isDefault = true
        )
    )

    companion object {
        @Volatile
        private var instance: ProviderManager? = null

        fun getInstance(context: Context): ProviderManager {
            return instance ?: synchronized(this) {
                instance ?: ProviderManager(
                    SecurityManager(context.applicationContext),
                    context.applicationContext
                ).also { instance = it }
            }
        }
    }
}

/**
 * Complete Catalog Manager.
 */
class ModelManager(
    private val securityManager: SecurityManager
) {

    fun defaultModels(providerConfig: AIProviderConfig? = null): List<AIModelConfig> {
        val kieProvider = if (providerConfig != null && providerConfig.id == "provider_kie") {
            providerConfig
        } else {
            AIProviderConfig(
                id = "provider_kie",
                name = "Kie AI (Seedance 2.5 & Studio)",
                providerType = ProviderType.KIE_AI,
                baseUrl = "https://api.kie.ai",
                apiType = "KIE_AI",
                protocol = "Kie AI Asynchronous Task Engine (https://kie.ai/seedance-2-5)",
                requestFormat = "KIE_ASYNC",
                isDefault = true
            )
        }

        val magicHourProvider = if (providerConfig != null && providerConfig.id == "provider_magichour") {
            providerConfig
        } else {
            AIProviderConfig(
                id = "provider_magichour",
                name = "Magic Hour AI (Video & Music)",
                providerType = ProviderType.MAGIC_HOUR,
                baseUrl = "https://api.magichour.ai",
                apiType = "MAGIC_HOUR",
                protocol = "Magic Hour AI Developer API (https://magichour.ai/developer)",
                requestFormat = "MAGICHOUR_VIDEO",
                isDefault = false
            )
        }

        val mixRouteProvider = if (providerConfig != null && providerConfig.id == "provider_mixroute") {
            providerConfig
        } else {
            AIProviderConfig(
                id = "provider_mixroute",
                name = "MixRoute AI (Official)",
                providerType = ProviderType.MIXROUTE,
                baseUrl = "https://api.mixroute.ai",
                apiType = "MIXROUTE",
                protocol = "MixRoute Video Engine (https://api.mixroute.ai)",
                requestFormat = "MIXROUTE_VIDEO",
                isDefault = false
            )
        }

        val indosProvider = if (providerConfig != null && providerConfig.id == "provider_indos") {
            providerConfig
        } else {
            AIProviderConfig(
                id = "provider_indos",
                name = "Indos",
                providerType = ProviderType.INDOS,
                baseUrl = "https://api.indos.tech/v1",
                apiType = "INDOS",
                protocol = "Indos Unified AI Gateway (https://api.indos.tech/v1)",
                requestFormat = "OPENAI_CHAT",
                isDefault = true
            )
        }

        val helperKie = CompatibleRestAIProvider(
            providerId = kieProvider.id,
            providerName = kieProvider.name,
            securityManager = securityManager
        )
        val helperMagicHour = CompatibleRestAIProvider(
            providerId = magicHourProvider.id,
            providerName = magicHourProvider.name,
            securityManager = securityManager
        )
        val helperMixRoute = CompatibleRestAIProvider(
            providerId = mixRouteProvider.id,
            providerName = mixRouteProvider.name,
            securityManager = securityManager
        )
        val helperIndos = CompatibleRestAIProvider(
            providerId = indosProvider.id,
            providerName = indosProvider.name,
            securityManager = securityManager
        )

        return helperKie.curatedKieCatalog(kieProvider) +
            helperMagicHour.curatedMagicHourCatalog(magicHourProvider) +
            helperMixRoute.curatedMixRouteCatalog(mixRouteProvider) +
            helperIndos.curatedIndosCatalog(indosProvider)
    }
}

/**
 * Fallback routing manager delegating to AIRequestRouter.
 */
class FallbackManager(
    private val providerManager: ProviderManager
) {
    fun selectFallbackProvider(primaryProviderId: String): AIProvider {
        val next = providerManager.providers.value
            .filter { it.isEnabled && it.id != primaryProviderId }
            .minByOrNull { it.priority }
        return providerManager.getProvider(next?.id ?: "provider_indos")
    }
}

/**
 * Manages active streaming generation lifecycle and cancellation.
 */
class StreamingManager {
    private var activeStreamJob: Job? = null

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    fun registerJob(job: Job) {
        activeStreamJob?.cancel()
        activeStreamJob = job
        _isStreaming.value = true
        job.invokeOnCompletion {
            _isStreaming.value = false
        }
    }

    fun stopCurrentGeneration() {
        activeStreamJob?.cancel(CancellationException("Stopped by user"))
        activeStreamJob = null
        _isStreaming.value = false
    }
}

/**
 * Orchestrates request validation, rate limiting, and delegates execution to AIRequestRouter.
 */
class RequestManager(
    private val providerManager: ProviderManager,
    private val fallbackManager: FallbackManager,
    private val securityManager: SecurityManager
) {

    suspend fun executeWithRetryAndFallback(
        request: AIRequest,
        maxRetries: Int = 2
    ): Result<AIResponse> {
        if (!securityManager.isOnline.value) {
            return Result.failure(
                IllegalStateException("Device is offline. Please check your internet connection.")
            )
        }
        if (!securityManager.checkRateLimit()) {
            return Result.failure(
                IllegalStateException("Rate limit reached. Please wait a few seconds before sending another message.")
            )
        }

        return providerManager.router.routeTextRequest(
            conversationId = request.conversationId,
            prompt = request.prompt,
            history = request.history,
            attachments = request.attachments,
            preferredModel = request.modelConfig,
            systemInstruction = request.systemInstruction,
            temperature = request.temperature,
            topP = request.topP,
            maxOutputTokens = request.maxOutputTokens,
            audioBase64Data = request.audioBase64Data
        )
    }

    fun streamOrFallback(
        request: AIRequest,
        streamingPreferred: Boolean
    ): Flow<StreamChunk> {
        return providerManager.router.routeStreamRequest(
            conversationId = request.conversationId,
            prompt = request.prompt,
            history = request.history,
            attachments = request.attachments,
            preferredModel = request.modelConfig,
            systemInstruction = request.systemInstruction,
            temperature = request.temperature,
            topP = request.topP,
            maxOutputTokens = request.maxOutputTokens
        )
    }

    suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResponse> {
        if (!securityManager.isOnline.value) {
            return Result.failure(IllegalStateException("Device is offline. Cannot generate image."))
        }
        if (!securityManager.checkRateLimit()) {
            return Result.failure(IllegalStateException("Rate limit reached. Please wait a few seconds."))
        }
        return providerManager.router.routeImageRequest(
            prompt = request.prompt,
            aspectRatio = request.aspectRatio,
            imageSize = request.imageSize,
            sourceImageBase64 = request.sourceImageBase64,
            sourceImageMimeType = request.sourceImageMimeType,
            isImageEdit = request.isImageEdit,
            preferredModel = request.modelConfig
        )
    }

    suspend fun generateVideo(request: VideoGenerationRequest): Result<VideoGenerationResponse> {
        if (!securityManager.isOnline.value) {
            return Result.failure(IllegalStateException("Device is offline. Cannot generate video."))
        }
        if (!securityManager.checkRateLimit()) {
            return Result.failure(IllegalStateException("Rate limit reached. Please wait a few seconds."))
        }
        return providerManager.router.routeVideoRequest(
            prompt = request.prompt,
            durationSeconds = request.durationSeconds,
            resolution = request.resolution,
            aspectRatio = request.aspectRatio,
            inputReferenceUrlOrDataUri = request.inputReferenceUrlOrDataUri,
            preferredModel = request.modelConfig,
            onStatusUpdate = request.onStatusUpdate
        )
    }

    fun normalizeError(t: Throwable): NormalizedError = securityManager.normalizeException(t)
}
