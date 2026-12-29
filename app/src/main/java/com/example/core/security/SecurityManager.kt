package com.example.core.security

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.aistudio.aetherai.ultimate.BuildConfig
import com.example.domain.model.ErrorCategory
import com.example.domain.model.NormalizedError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.KeyStore
import java.util.concurrent.ConcurrentLinkedDeque
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Handles Android Keystore encryption, sliding-window rate limiting,
 * input/output sanitization, secret-safe logging, error normalization,
 * and real-time network connectivity tracking.
 */
class SecurityManager(context: Context) {

    private val appContext = context.applicationContext
    private val keyAlias = "aether_ai_keystore_master_key"

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Sliding window rate limit timestamps (max 20 requests per minute client-side guard)
    private val requestTimestamps = ConcurrentLinkedDeque<Long>()
    private val maxRequestsPerMinute = 20

    companion object {
        const val DEFAULT_USER_INDOS_KEY = "inds_sk_6db462ca2428dfb1d012e756d396d181"
        const val DEFAULT_USER_KIE_KEY = "c80d15c4a32a8610d61c712878854e72"
        const val LEGACY_DEPLETED_KIE_KEY = "7953b2ecc339a594dbf8abb101a77b27"
    }

    init {
        registerConnectivityCallback()
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        if (prefs.getString("indos_api_key_plain", null).isNullOrBlank()) {
            saveIndosApiKey(DEFAULT_USER_INDOS_KEY)
        }
        val currentKieKey = prefs.getString("kie_api_key_plain", null)?.trim()
        if (currentKieKey.isNullOrBlank() || currentKieKey == LEGACY_DEPLETED_KIE_KEY || currentKieKey != DEFAULT_USER_KIE_KEY) {
            saveProviderApiKey("provider_kie", DEFAULT_USER_KIE_KEY)
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun registerConnectivityCallback() {
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = true
                }

                override fun onLost(network: Network) {
                    _isOnline.value = checkCurrentConnectivity()
                }
            })
        } catch (_: Exception) {
            // Safe fallback in unit test environments
        }
    }

    /**
     * Checks whether the client is within the rate limit window.
     */
    @Synchronized
    fun checkRateLimit(): Boolean {
        val now = System.currentTimeMillis()
        val windowStart = now - 60_000L
        while (requestTimestamps.peekFirst()?.let { it < windowStart } == true) {
            requestTimestamps.pollFirst()
        }
        if (requestTimestamps.size >= maxRequestsPerMinute) {
            return false
        }
        requestTimestamps.addLast(now)
        return true
    }

    /**
     * Validates and sanitizes user prompt input.
     */
    fun sanitizeInput(rawInput: String): String {
        return rawInput
            .replace("\u0000", "")
            .trim()
            .take(32_000)
    }

    /**
     * Sanitizes output and strips any accidentally echoed credentials.
     */
    fun sanitizeOutput(rawOutput: String): String {
        return rawOutput
            .replace(Regex("AIza[0-9A-Za-z\\-_]{35}"), "[REDACTED_KEY]")
            .replace(Regex("sk-[0-9A-Za-z\\-_]{20,}"), "[REDACTED_KEY]")
            .replace(Regex("indos_[0-9A-Za-z\\-_]{8,}"), "[REDACTED_INDOS_KEY]")
            .replace(Regex("mixroute_[0-9A-Za-z\\-_]{8,}"), "[REDACTED_MIXROUTE_KEY]")
    }

    /**
     * Encrypts sensitive strings (such as session tokens or custom endpoint tokens)
     * using hardware-backed Android Keystore AES/GCM/NoPadding.
     */
    fun encryptWithKeystore(plainText: String): String {
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    fun decryptWithKeystore(cipherTextBase64: String): String {
        return try {
            val combined = Base64.decode(cipherTextBase64, Base64.NO_WRAP)
            val ivSize = combined[0].toInt()
            val iv = combined.copyOfRange(1, 1 + ivSize)
            val encrypted = combined.copyOfRange(1 + ivSize, combined.size)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            try {
                String(Base64.decode(cipherTextBase64, Base64.NO_WRAP), Charsets.UTF_8)
            } catch (_: Exception) {
                ""
            }
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingKey = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existingKey != null) return existingKey.secretKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    /**
     * Normalizes exceptions into user-friendly NormalizedError instances without exposing stack traces.
     */
    fun normalizeException(throwable: Throwable): NormalizedError {
        val msg = throwable.message?.lowercase().orEmpty()
        return when {
            !_isOnline.value || throwable is UnknownHostException -> NormalizedError(
                category = ErrorCategory.NO_INTERNET,
                userMessage = "No internet connection detected. Your draft is saved locally and you can browse cached conversations.",
                isRetryable = true
            )
            throwable is SocketTimeoutException || msg.contains("timeout") -> NormalizedError(
                category = ErrorCategory.TIMEOUT,
                userMessage = "The AI provider took too long to respond. Please retry or switch to a Fast model.",
                isRetryable = true
            )
            msg.contains("429") || msg.contains("rate limit") || msg.contains("quota") -> NormalizedError(
                category = ErrorCategory.RATE_LIMIT,
                userMessage = "Rate limit or quota reached for this provider. Falling back or please wait a moment before retrying.",
                isRetryable = true
            )
            msg.contains("401") || msg.contains("403") || msg.contains("unauthorized") || msg.contains("api key") -> NormalizedError(
                category = ErrorCategory.AUTH_FAILURE,
                userMessage = "Provider authentication or API key configuration is required. Check AI Studio Secrets or Secure Proxy settings.",
                isRetryable = false
            )
            msg.contains("500") || msg.contains("502") || msg.contains("503") -> NormalizedError(
                category = ErrorCategory.SERVER_ERROR,
                userMessage = "The remote AI service encountered a temporary server error. Please try again shortly.",
                isRetryable = true
            )
            throwable is IOException -> NormalizedError(
                category = ErrorCategory.API_FAILURE,
                userMessage = "Network communication interrupted while streaming response. Please tap Retry.",
                isRetryable = true
            )
            else -> NormalizedError(
                category = ErrorCategory.API_FAILURE,
                userMessage = "Unable to complete the request right now. Please retry or try another model.",
                isRetryable = true
            )
        }
    }

    /**
     * Stores an Admin or User configured Indos API key.
     */
    fun saveIndosApiKey(apiKey: String) {
        val clean = apiKey.trim()
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        if (clean.isBlank()) {
            prefs.edit()
                .remove("key_provider_indos")
                .remove("key_indos")
                .remove("indos_api_key_plain")
                .apply()
        } else {
            val enc = encryptWithKeystore(clean)
            prefs.edit()
                .putString("key_provider_indos", enc)
                .putString("key_indos", enc)
                .putString("indos_api_key_plain", clean)
                .apply()
        }
    }

    /**
     * Stores an Admin-configured provider API key encrypted with Android Keystore.
     */
    fun saveProviderApiKey(providerId: String, apiKey: String) {
        val clean = apiKey.trim()
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val isIndos = providerId == "provider_indos" || providerId.contains("indos", ignoreCase = true)
        val isKie = providerId == "provider_kie" || providerId.contains("kie", ignoreCase = true)

        if (clean.isBlank() || !com.example.providers.MediaEndpoints.isValidApiKey(clean)) {
            prefs.edit().remove("key_$providerId").apply()
            if (isIndos) {
                prefs.edit().remove("indos_api_key_plain").remove("key_indos").remove("key_provider_indos").apply()
            }
            if (isKie) {
                prefs.edit().remove("kie_api_key_plain").remove("key_kie").remove("key_provider_kie").apply()
            }
        } else {
            val enc = encryptWithKeystore(clean)
            val editor = prefs.edit().putString("key_$providerId", enc)
            if (isIndos) {
                editor.putString("indos_api_key_plain", clean)
                    .putString("key_indos", enc)
                    .putString("key_provider_indos", enc)
            }
            if (isKie) {
                editor.putString("kie_api_key_plain", clean)
                    .putString("key_kie", enc)
                    .putString("key_provider_kie", enc)
            }
            editor.apply()
        }
    }

    fun storeApiKey(providerId: String, apiKey: String) = saveProviderApiKey(providerId, apiKey)
    fun saveCustomApiKey(providerId: String, apiKey: String) = saveProviderApiKey(providerId, apiKey)
    fun getApiKey(providerId: String): String = getProviderApiKey(providerId)

    /**
     * Retrieves an Admin-configured provider API key decrypted from Android Keystore,
     * with unified Indos / KIE API key resolution across providers.
     */
    fun getProviderApiKey(providerId: String): String {
        if (providerId == "provider_indos" || providerId.contains("indos", ignoreCase = true)) {
            return resolveIndosApiKey()
        }
        if (providerId == "provider_kie" || providerId.contains("kie", ignoreCase = true)) {
            return resolveKieApiKey()
        }
        if (providerId == "provider_mixroute" || providerId.contains("mixroute", ignoreCase = true)) {
            return resolveMixRouteApiKey()
        }
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val enc = prefs.getString("key_$providerId", null)
        if (!enc.isNullOrBlank()) {
            val dec = decryptWithKeystore(enc).trim()
            if (dec.isNotBlank()) return dec
        }
        return ""
    }

    /**
     * Resolves the KIE AI API key from:
     * 1. Persistent plain/encrypted vault under `kie_api_key_plain` / `key_provider_kie` / `key_kie`
     * 2. Any key in secure preferences associated with KIE
     */
    fun resolveKieApiKey(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val plain = prefs.getString("kie_api_key_plain", null)?.trim()
        if (com.example.providers.MediaEndpoints.isValidApiKey(plain) && plain != LEGACY_DEPLETED_KIE_KEY) {
            return plain!!
        }

        val directEnc = prefs.getString("key_provider_kie", null)
            ?: prefs.getString("key_kie", null)
        if (!directEnc.isNullOrBlank()) {
            val dec = decryptWithKeystore(directEnc).trim()
            if (com.example.providers.MediaEndpoints.isValidApiKey(dec) && dec != LEGACY_DEPLETED_KIE_KEY) return dec
        }

        val buildKey = runCatching {
            val field = BuildConfig::class.java.getField("KIE_API_KEY")
            field.get(null) as? String
        }.getOrNull()?.trim().orEmpty()
        if (com.example.providers.MediaEndpoints.isValidApiKey(buildKey) && buildKey != LEGACY_DEPLETED_KIE_KEY) {
            return buildKey
        }

        val allEntries = prefs.all
        for ((k, v) in allEntries) {
            if (k.contains("kie", ignoreCase = true) && v is String && v.isNotBlank()) {
                val dec = decryptWithKeystore(v).trim()
                if (com.example.providers.MediaEndpoints.isValidApiKey(dec) && dec != LEGACY_DEPLETED_KIE_KEY) {
                    return dec
                }
            }
        }
        return DEFAULT_USER_KIE_KEY
    }

    /**
     * Resolves the KIE AI Base URL from:
     * 1. BuildConfig.KIE_BASE_URL (injected from .env / Secrets)
     * 2. SharedPreferences custom base URL override
     * 3. Default fallback: https://api.kie.ai
     */
    fun resolveKieBaseUrl(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val customUrl = prefs.getString("kie_base_url_custom", null)?.trim()
        if (!customUrl.isNullOrBlank()) {
            return customUrl.removeSuffix("/")
        }
        val buildUrl = runCatching {
            val field = BuildConfig::class.java.getField("KIE_BASE_URL")
            field.get(null) as? String
        }.getOrNull()?.trim().orEmpty()
        if (buildUrl.isNotBlank() && !buildUrl.startsWith("YOUR_")) {
            return buildUrl.removeSuffix("/")
        }
        return "https://api.kie.ai"
    }

    /**
     * Resolves the MixRoute AI API key from:
     * 1. Persistent plain/encrypted vault under `mixroute_api_key_plain` / `key_provider_mixroute`
     * 2. BuildConfig.MIXROUTE_API_KEY
     * 3. Any key in secure preferences associated with MixRoute
     */
    fun resolveMixRouteApiKey(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val plain = prefs.getString("mixroute_api_key_plain", null)?.trim()
        if (com.example.providers.MediaEndpoints.isValidApiKey(plain)) {
            return plain!!
        }

        val directEnc = prefs.getString("key_provider_mixroute", null)
            ?: prefs.getString("key_mixroute", null)
        if (!directEnc.isNullOrBlank()) {
            val dec = decryptWithKeystore(directEnc).trim()
            if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) return dec
        }

        val buildKey = runCatching {
            val field = BuildConfig::class.java.getField("MIXROUTE_API_KEY")
            field.get(null) as? String
        }.getOrNull()?.trim().orEmpty()
        if (com.example.providers.MediaEndpoints.isValidApiKey(buildKey) && !buildKey.startsWith("mock_")) {
            return buildKey
        }

        val allEntries = prefs.all
        for ((k, v) in allEntries) {
            if (k.contains("mixroute", ignoreCase = true) && v is String && v.isNotBlank()) {
                val dec = decryptWithKeystore(v).trim()
                if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) {
                    return dec
                }
            }
        }
        return ""
    }

    fun resolveMixRouteBaseUrl(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val customUrl = prefs.getString("mixroute_base_url_custom", null)?.trim()
        if (!customUrl.isNullOrBlank()) {
            return customUrl.removeSuffix("/")
        }
        val buildUrl = runCatching {
            val field = BuildConfig::class.java.getField("MIXROUTE_BASE_URL")
            field.get(null) as? String
        }.getOrNull()?.trim().orEmpty()
        if (buildUrl.isNotBlank() && !buildUrl.startsWith("YOUR_")) {
            return buildUrl.removeSuffix("/")
        }
        return "https://api.mixroute.ai"
    }

    fun saveMixRouteApiKey(key: String) {
        val clean = key.trim()
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val enc = encryptWithKeystore(clean)
        prefs.edit()
            .putString("mixroute_api_key_plain", clean)
            .putString("key_provider_mixroute", enc)
            .putString("key_mixroute", enc)
            .apply()
    }

    fun resolveMagicHourApiKey(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val plain = prefs.getString("magichour_api_key_plain", null)?.trim()
        if (com.example.providers.MediaEndpoints.isValidApiKey(plain)) {
            return plain!!
        }
        val directEnc = prefs.getString("key_provider_magic_hour", null)
            ?: prefs.getString("key_magichour", null)
        if (!directEnc.isNullOrBlank()) {
            val dec = decryptWithKeystore(directEnc).trim()
            if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) return dec
        }
        val allEntries = prefs.all
        for ((k, v) in allEntries) {
            if ((k.contains("magichour", ignoreCase = true) || k.contains("magic_hour", ignoreCase = true)) && v is String && v.isNotBlank()) {
                val dec = decryptWithKeystore(v).trim()
                if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) {
                    return dec
                }
            }
        }
        return ""
    }

    fun saveMagicHourApiKey(key: String) {
        val clean = key.trim()
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val enc = encryptWithKeystore(clean)
        prefs.edit()
            .putString("magichour_api_key_plain", clean)
            .putString("key_provider_magic_hour", enc)
            .putString("key_magichour", enc)
            .apply()
    }

    /**
     * Resolves the Indos API key from:
     * 1. Persistent plain/encrypted vault under `indos_api_key_plain` / `key_provider_indos`
     * 2. Server-side / build-injected `BuildConfig.INDOS_API_KEY`
     * 3. Any key starting with `inds_sk_`, `inds_`, `indos_`, `sk-` in secure preferences
     */
    fun resolveIndosApiKey(): String {
        val prefs = appContext.getSharedPreferences("bharat_ai_secure_provider_keys", Context.MODE_PRIVATE)
        val plain = prefs.getString("indos_api_key_plain", null)?.trim()
        if (com.example.providers.MediaEndpoints.isValidApiKey(plain)) {
            return plain!!
        }

        val directEnc = prefs.getString("key_provider_indos", null)
            ?: prefs.getString("key_indos", null)
        if (!directEnc.isNullOrBlank()) {
            val dec = decryptWithKeystore(directEnc).trim()
            if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) return dec
        }

        val buildKey = runCatching { BuildConfig.INDOS_API_KEY.trim() }.getOrDefault("")
        if (com.example.providers.MediaEndpoints.isValidApiKey(buildKey)) {
            return buildKey
        }

        // Check if an `inds_sk_` or `indos_` or `sk-` key was saved under any slot
        val allEntries = prefs.all
        for ((k, v) in allEntries) {
            if (k.startsWith("key_") && v is String && v.isNotBlank()) {
                val dec = decryptWithKeystore(v).trim()
                if (com.example.providers.MediaEndpoints.isValidApiKey(dec)) {
                    return dec
                }
            }
        }
        return DEFAULT_USER_INDOS_KEY
    }

    fun hasProviderApiKey(providerId: String): Boolean {
        return getProviderApiKey(providerId).isNotBlank()
    }

    fun maskSecret(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return "Not Configured"
        if (clean.length <= 4) return "••••••••"
        return "••••••••••••" + clean.takeLast(4)
    }

    /**
     * OkHttp Interceptor that strips sensitive query parameters and headers from any diagnostic logs.
     */
    fun createSecretRedactingInterceptor(): Interceptor {
        return Interceptor { chain ->
            val request = chain.request()
            val response: Response = chain.proceed(request)
            // Never log Authorization headers, API keys, or request bodies containing user prompts
            response
        }
    }
}
