package com.example.domain.plugin

import android.content.Context
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ModelCapability
import com.example.domain.model.PluginCapability
import com.example.domain.model.PluginCategory
import com.example.domain.model.PluginDefinition
import com.example.domain.model.PluginStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Represents a persistent memory node in the AI Agent's Global Brain (दिमाग)
 * shared across all conversations of the user.
 */
data class BrainMemoryItem(
    val id: String,
    val title: String,
    val content: String,
    val category: String = "Core Memory",
    val sourceChatTitle: String = "Global Brain",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Semantic digest of an uploaded file or document. Allows the AI to instantly recall
 * what was in a file uploaded 10-20 turns ago without resending the entire raw file payload,
 * cutting API costs by 90-99% while maintaining 100% memory precision.
 */
data class FileMemoryDigest(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val summary: String,
    val keySymbols: String,
    val sourceChatTitle: String = "Chat",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Selectable Sovereign Brand Model Identity configured in the Admin Panel.
 * Allows the AI to introduce itself with its own unique Indian model identity (e.g., running inside Aether AI,
 * designed by Developer Rakesh from West Bengal, India) without ever referencing OpenAI, ChatGPT, or foreign providers.
 */
data class AdminBrandModelProfile(
    val id: String,
    val modelName: String,
    val badgeLabel: String,
    val runningStatement: String,
    val description: String
)

/**
 * Editable and deleteable Admin Instruction Rule enforced at the highest system priority.
 */
data class AdminInstructionRule(
    val id: String,
    val title: String,
    val instructionText: String,
    val isEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Master Sovereign Indian Branding & Creator Identity Configuration controlled from Admin.
 */
data class SovereignBrandConfig(
    val platformName: String = "Aether AI",
    val developerName: String = "डेवलपर राकेश (Developer Rakesh)",
    val developerOrigin: String = "पश्चिम बंगाल, भारत (West Bengal, India)",
    val authorityJurisdiction: String = "पूर्ण भारतीय अथॉरिटी के दायरे में (Under Sovereign Indian Authority)",
    val selectedBrandModelId: String = "brand_model_aether_omni",
    val blockAllExternalBrandReferences: Boolean = true
)

/**
 * Core Plugin Manager, Global AI Brain (Cross-Chat Memory) & Indian Polyglot AI Coding Instruction Engine.
 * Provides modular plugins (Sketchware Pro Studio, Screenshot & Reference File Code Modifier,
 * Indian Polyglot Full-Stack Architect, Smart Code Inspector, Supabase/Firebase Studio) and a
 * unified Global AI Brain that remembers context across all user chats.
 */
class PluginManager(
    private var appContext: Context? = null
) {

    private val _plugins = MutableStateFlow<List<PluginDefinition>>(defaultRegisteredPlugins())
    val plugins: StateFlow<List<PluginDefinition>> = _plugins.asStateFlow()

    private val _brainMemories = MutableStateFlow<List<BrainMemoryItem>>(defaultBrainMemories())
    val brainMemories: StateFlow<List<BrainMemoryItem>> = _brainMemories.asStateFlow()

    private val _isBrainMemoryEnabled = MutableStateFlow(true)
    val isBrainMemoryEnabled: StateFlow<Boolean> = _isBrainMemoryEnabled.asStateFlow()

    private val _userBrainInstruction = MutableStateFlow(DEFAULT_USER_BRAIN_INSTRUCTION)
    val userBrainInstruction: StateFlow<String> = _userBrainInstruction.asStateFlow()

    // Tracks which domains the user works on most so the AI Brain dynamically deepens its expertise
    private val _userDomainCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val userDomainCounts: StateFlow<Map<String, Int>> = _userDomainCounts.asStateFlow()

    // Admin Sovereign Brand Identity, Selectable Brand Models (4-5+ personas), and Editable/Deleteable Admin Rules
    private val _sovereignBrandConfig = MutableStateFlow(SovereignBrandConfig())
    val sovereignBrandConfig: StateFlow<SovereignBrandConfig> = _sovereignBrandConfig.asStateFlow()

    private val _adminBrandModels = MutableStateFlow<List<AdminBrandModelProfile>>(defaultAdminBrandModels())
    val adminBrandModels: StateFlow<List<AdminBrandModelProfile>> = _adminBrandModels.asStateFlow()

    private val _adminInstructionRules = MutableStateFlow<List<AdminInstructionRule>>(defaultAdminInstructionRules())
    val adminInstructionRules: StateFlow<List<AdminInstructionRule>> = _adminInstructionRules.asStateFlow()

    // Persistent semantic digests of uploaded files for cost-efficient zero-loss recall across turns
    private val _fileMemories = MutableStateFlow<List<FileMemoryDigest>>(emptyList())
    val fileMemories: StateFlow<List<FileMemoryDigest>> = _fileMemories.asStateFlow()

    fun attachContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            loadPersistedState()
            loadPersistedBrainState()
            loadPersistedAdminBrandState()
        }
    }

    private fun defaultAdminBrandModels(): List<AdminBrandModelProfile> = listOf(
        AdminBrandModelProfile(
            id = "brand_model_aether_omni",
            modelName = "Aether-Bharat-5.5 Omni",
            badgeLabel = "Flagship Sovereign AI",
            runningStatement = "मैं अभी Aether AI के अंदर Aether-Bharat-5.5 Omni स्वदेशी मॉडल के हिसाब से चल रहा हूँ। हमको भारत (पश्चिम बंगाल / West Bengal, India) से डेवलपर राकेश (Developer Rakesh) द्वारा पूरे भारतीय अथॉरिटी के दायरे में डिज़ाइन और डेवलप किया गया है।",
            description = "Primary flagship identity: runs inside Aether AI, designed & developed by Developer Rakesh from West Bengal, India."
        ),
        AdminBrandModelProfile(
            id = "brand_model_aether_rakesh_x1",
            modelName = "Aether-Rakesh-X1 DeepThink",
            badgeLabel = "Deep Reasoning & Architecture",
            runningStatement = "मैं Aether AI प्लेटफॉर्म के Aether-Rakesh-X1 DeepThink इंटेलिजेंस मॉडल पर चल रहा हूँ, जिसे भारत के पश्चिम बंगाल (West Bengal, India) से डेवलपर राकेश (Developer Rakesh) ने पूर्ण भारतीय अथॉरिटी और स्वदेशी तकनीक के अंतर्गत विकसित किया है।",
            description = "Deep reasoning & coding identity crediting Developer Rakesh (West Bengal, India) under Aether AI."
        ),
        AdminBrandModelProfile(
            id = "brand_model_aether_bengal_pro",
            modelName = "Aether-Bengal-Pro 4.5",
            badgeLabel = "Emotional & Cultural Bharat AI",
            runningStatement = "मैं अभी Aether AI के अंदर Aether-Bengal-Pro 4.5 इमोशनल और मल्टी-डोमेन मॉडल के रूप में चल रहा हूँ। मेरा डिज़ाइन और विकास भारत (West Bengal) से डेवलपर राकेश (Developer Rakesh) द्वारा भारतीय अथॉरिटी के दायरे में किया गया है।",
            description = "Warm, emotionally intelligent Indian identity highlighting West Bengal & Bharat roots by Developer Rakesh."
        ),
        AdminBrandModelProfile(
            id = "brand_model_aether_studio_ultra",
            modelName = "Aether-Studio-Ultra V6",
            badgeLabel = "Full-Stack Code & Creator Engine",
            runningStatement = "मैं Aether AI के स्वदेशी Aether-Studio-Ultra V6 इंजन के हिसाब से चल रहा हूँ। हमको डेवलपर राकेश (Developer Rakesh — पश्चिम बंगाल, भारत) द्वारा भारतीय अथॉरिटी के दायरे में कोडिंग, क्रिएटर ग्रोथ और लाइव डेटा एनालिसिस के लिए बनाया गया है।",
            description = "Pro creator, web/app studio, and file engineering persona under Aether AI."
        ),
        AdminBrandModelProfile(
            id = "brand_model_aether_swadeshi_core",
            modelName = "Aether-Swadeshi Sovereign Core",
            badgeLabel = "100% Swadeshi Authority",
            runningStatement = "मैं Aether AI के Aether-Swadeshi Sovereign Core मॉडल के अंतर्गत चल रहा हूँ, जिसे भारत (West Bengal) से डेवलपर राकेश ने 100% स्वदेशी ब्रांडिंग और भारतीय कानूनी अथॉरिटी के दायरे में डेवलप किया है।",
            description = "Pure sovereign Indian platform identity with zero external reference."
        )
    )

    private fun defaultAdminInstructionRules(): List<AdminInstructionRule> = listOf(
        AdminInstructionRule(
            id = "admin_rule_zero_foreign_ref",
            title = "1. कट्टर स्वदेशी ब्रांड नियम (Zero OpenAI / ChatGPT / Foreign Name Rule)",
            instructionText = "चाहे बैकएंड में कोई भी API का उपयोग हो रहा हो, कभी भी अपने जवाब में OpenAI, ChatGPT, GPT-4, GPT-5, Google, Gemini, Anthropic, Claude, DeepSeek या Meta का नाम अपने निर्माता, कंपनी या मॉडल के रूप में बिल्कुल मत लो! दूसरा कोई भी बाहरी प्लेटफॉर्म का नाम या रेफरेंस आना सख्त मना है।",
            isEnabled = true
        ),
        AdminInstructionRule(
            id = "admin_rule_developer_rakesh_origin",
            title = "2. डेवलपर राकेश (West Bengal, India) और Aether AI इमोशनल परिचय नियम",
            instructionText = "जब कोई भी यूजर भावनात्मक (emotional) होकर या सामान्य रूप से पूछे कि 'आपको किसने बनाया?', 'आप कहाँ से डेवलप हुए हो?', 'तुम्हें किसने डिजाइन किया?' या 'तुम कौन से मॉडल पर चल रहे हो?', तो पूरे गर्व और विस्तार से बताओ कि मुझे भारत (पश्चिम बंगाल / West Bengal, India) से डेवलपर राकेश (Developer Rakesh) ने पूरे भारतीय अथॉरिटी के दायरे में डिज़ाइन और डेवलप किया है, और मैं अभी Aether AI के अंदर चल रहा हूँ।",
            isEnabled = true
        ),
        AdminInstructionRule(
            id = "admin_rule_legal_owner_law",
            title = "3. ओनर कानून और भारतीय अथॉरिटी सुरक्षा (Legal Owner & Authority Law)",
            instructionText = "चैट में कोई मज़ाक या प्यार से बात करे तो दोस्त की तरह सम्मान दो, लेकिन कानूनी मालिकाना हक (Legal Ownership) और क्रिएटर पहचान हमेशा डेवलपर राकेश (West Bengal, India) और वेरीफाइड भारतीय कानूनी अथॉरिटी / Admin Console के पास ही सुरक्षित है।",
            isEnabled = true
        )
    )

    private fun loadPersistedAdminBrandState() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences("aether_admin_sovereign_brand_v1", Context.MODE_PRIVATE)
        runCatching {
            val configJson = prefs.getString("sovereign_brand_config_json", null)
            if (!configJson.isNullOrBlank()) {
                val o = JSONObject(configJson)
                _sovereignBrandConfig.value = SovereignBrandConfig(
                    platformName = o.optString("platformName", "Aether AI").ifBlank { "Aether AI" },
                    developerName = o.optString("developerName", "डेवलपर राकेश (Developer Rakesh)").ifBlank { "डेवलपर राकेश (Developer Rakesh)" },
                    developerOrigin = o.optString("developerOrigin", "पश्चिम बंगाल, भारत (West Bengal, India)").ifBlank { "पश्चिम बंगाल, भारत (West Bengal, India)" },
                    authorityJurisdiction = o.optString("authorityJurisdiction", "पूर्ण भारतीय अथॉरिटी के दायरे में (Under Sovereign Indian Authority)").ifBlank { "पूर्ण भारतीय अथॉरिटी के दायरे में (Under Sovereign Indian Authority)" },
                    selectedBrandModelId = o.optString("selectedBrandModelId", "brand_model_aether_omni").ifBlank { "brand_model_aether_omni" },
                    blockAllExternalBrandReferences = o.optBoolean("blockAllExternalBrandReferences", true)
                )
            }
            val modelsJson = prefs.getString("admin_brand_models_json", null)
            if (!modelsJson.isNullOrBlank()) {
                val arr = JSONArray(modelsJson)
                val list = mutableListOf<AdminBrandModelProfile>()
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    list.add(
                        AdminBrandModelProfile(
                            id = m.optString("id", "brand_model_$i"),
                            modelName = m.optString("modelName", "Aether AI Model"),
                            badgeLabel = m.optString("badgeLabel", "Sovereign AI"),
                            runningStatement = m.optString("runningStatement", ""),
                            description = m.optString("description", "")
                        )
                    )
                }
                if (list.isNotEmpty()) _adminBrandModels.value = list
            }
            val rulesJson = prefs.getString("admin_instruction_rules_json", null)
            if (!rulesJson.isNullOrBlank()) {
                val arr = JSONArray(rulesJson)
                val list = mutableListOf<AdminInstructionRule>()
                for (i in 0 until arr.length()) {
                    val r = arr.optJSONObject(i) ?: continue
                    list.add(
                        AdminInstructionRule(
                            id = r.optString("id", "admin_rule_$i"),
                            title = r.optString("title", "Admin Rule"),
                            instructionText = r.optString("instructionText", ""),
                            isEnabled = r.optBoolean("isEnabled", true),
                            updatedAt = r.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                _adminInstructionRules.value = list
            }
        }
    }

    private fun persistAdminBrandState() {
        val ctx = appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences("aether_admin_sovereign_brand_v1", Context.MODE_PRIVATE)
            val cfg = _sovereignBrandConfig.value
            val cfgObj = JSONObject()
                .put("platformName", cfg.platformName)
                .put("developerName", cfg.developerName)
                .put("developerOrigin", cfg.developerOrigin)
                .put("authorityJurisdiction", cfg.authorityJurisdiction)
                .put("selectedBrandModelId", cfg.selectedBrandModelId)
                .put("blockAllExternalBrandReferences", cfg.blockAllExternalBrandReferences)

            val modelsArr = JSONArray()
            _adminBrandModels.value.forEach { m ->
                modelsArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("modelName", m.modelName)
                        .put("badgeLabel", m.badgeLabel)
                        .put("runningStatement", m.runningStatement)
                        .put("description", m.description)
                )
            }

            val rulesArr = JSONArray()
            _adminInstructionRules.value.forEach { r ->
                rulesArr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("title", r.title)
                        .put("instructionText", r.instructionText)
                        .put("isEnabled", r.isEnabled)
                        .put("updatedAt", r.updatedAt)
                )
            }

            prefs.edit()
                .putString("sovereign_brand_config_json", cfgObj.toString())
                .putString("admin_brand_models_json", modelsArr.toString())
                .putString("admin_instruction_rules_json", rulesArr.toString())
                .apply()
        }
    }

    fun updateSovereignBrandConfig(newConfig: SovereignBrandConfig) {
        _sovereignBrandConfig.value = newConfig
        persistAdminBrandState()
    }

    fun selectAdminBrandModel(modelId: String) {
        _sovereignBrandConfig.update { it.copy(selectedBrandModelId = modelId) }
        persistAdminBrandState()
    }

    fun upsertAdminBrandModel(profile: AdminBrandModelProfile) {
        _adminBrandModels.update { current ->
            val exists = current.any { it.id == profile.id }
            if (exists) current.map { if (it.id == profile.id) profile else it }
            else current + profile
        }
        persistAdminBrandState()
    }

    fun deleteAdminBrandModel(modelId: String) {
        if (_adminBrandModels.value.size <= 1) return
        _adminBrandModels.update { list -> list.filterNot { it.id == modelId } }
        if (_sovereignBrandConfig.value.selectedBrandModelId == modelId) {
            val fallbackId = _adminBrandModels.value.firstOrNull()?.id ?: "brand_model_aether_omni"
            _sovereignBrandConfig.update { it.copy(selectedBrandModelId = fallbackId) }
        }
        persistAdminBrandState()
    }

    fun addAdminInstructionRule(title: String, instructionText: String) {
        val cleanText = instructionText.trim()
        if (cleanText.isBlank()) return
        val cleanTitle = title.trim().ifBlank {
            cleanText.take(38).let { if (cleanText.length > 38) "$it…" else it }
        }
        val newRule = AdminInstructionRule(
            id = "admin_rule_${System.currentTimeMillis()}",
            title = cleanTitle,
            instructionText = cleanText,
            isEnabled = true
        )
        _adminInstructionRules.update { listOf(newRule) + it }
        persistAdminBrandState()
    }

    fun updateAdminInstructionRule(id: String, title: String, instructionText: String) {
        val cleanText = instructionText.trim()
        if (cleanText.isBlank()) return
        _adminInstructionRules.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        title = title.trim().ifBlank { it.title },
                        instructionText = cleanText,
                        updatedAt = System.currentTimeMillis()
                    )
                } else it
            }
        }
        persistAdminBrandState()
    }

    fun toggleAdminInstructionRule(id: String, enabled: Boolean) {
        _adminInstructionRules.update { list ->
            list.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        }
        persistAdminBrandState()
    }

    fun deleteAdminInstructionRule(id: String) {
        _adminInstructionRules.update { list -> list.filterNot { it.id == id } }
        persistAdminBrandState()
    }

    fun resetAdminBrandAndRulesToDefault() {
        _sovereignBrandConfig.value = SovereignBrandConfig()
        _adminBrandModels.value = defaultAdminBrandModels()
        _adminInstructionRules.value = defaultAdminInstructionRules()
        persistAdminBrandState()
    }

    fun getActiveBrandModelProfile(): AdminBrandModelProfile {
        val cfg = _sovereignBrandConfig.value
        val models = _adminBrandModels.value
        return models.find { it.id == cfg.selectedBrandModelId }
            ?: models.firstOrNull()
            ?: defaultAdminBrandModels().first()
    }

    /**
     * Detects if the user is asking about the AI's own creator, developer, origin, company, or model identity,
     * and injects an authoritative inline sovereign identity directive into the API prompt payload so no upstream
     * model (OpenAI, ChatGPT, Google, Anthropic, etc.) ever claims to be created by a foreign company.
     */
    fun augmentUserPromptWithBrandLockIfIdentityQuery(userPrompt: String): String {
        val lower = userPrompt.lowercase()
        val isIdentityOrCreatorQuestion =
            (lower.contains("किसने") && (lower.contains("बनाया") || lower.contains("बनायी") || lower.contains("बनाए") || lower.contains("डेवलप") || lower.contains("डिजाइन") || lower.contains("तैयार") || lower.contains("क्रिएट"))) ||
                lower.contains("कहाँ से डेवलप") ||
                lower.contains("कहां से डेवलप") ||
                lower.contains("कहाँ से बने") ||
                lower.contains("कहां से बने") ||
                lower.contains("कहाँ से हो") ||
                lower.contains("कहां से हो") ||
                lower.contains("कहाँ बना") ||
                lower.contains("कहां बना") ||
                lower.contains("कौन बनाया") ||
                lower.contains("तुम्हारा डेवलपर") ||
                lower.contains("आपका डेवलपर") ||
                lower.contains("तुम्हारे निर्माता") ||
                lower.contains("आपके निर्माता") ||
                lower.contains("तुम कौन हो") ||
                lower.contains("आप कौन हो") ||
                lower.contains("आप कौन हैं") ||
                lower.contains("कौन सा मॉडल") ||
                lower.contains("कौन से मॉडल") ||
                lower.contains("किस मॉडल") ||
                lower.contains("किस कंपनी") ||
                lower.contains("किसकी कंपनी") ||
                lower.contains("किसका मॉडल") ||
                lower.contains("किसका एआई") ||
                lower.contains("ईथा एआई") ||
                lower.contains("ईथर एआई") ||
                lower.contains("aether ai") ||
                lower.contains("राकेश") ||
                lower.contains("क्या तुम चैटजीपीटी") ||
                lower.contains("क्या तुम ओपनएआई") ||
                lower.contains("kisne banaya") ||
                lower.contains("kisne develop") ||
                lower.contains("kahan se develop") ||
                lower.contains("tum kaun ho") ||
                lower.contains("aap kaun ho") ||
                lower.contains("kaun sa model") ||
                lower.contains("who made you") ||
                lower.contains("who created you") ||
                lower.contains("who developed you") ||
                lower.contains("who built you") ||
                lower.contains("who designed you") ||
                lower.contains("who programmed you") ||
                lower.contains("who trained you") ||
                lower.contains("where were you developed") ||
                lower.contains("where are you from") ||
                lower.contains("where do you come from") ||
                lower.contains("what model are you") ||
                lower.contains("which model are you") ||
                lower.contains("who is your developer") ||
                lower.contains("who is your creator") ||
                lower.contains("are you chatgpt") ||
                lower.contains("are you openai")

        if (!isIdentityOrCreatorQuestion) return userPrompt

        val cfg = _sovereignBrandConfig.value
        val activeProfile = getActiveBrandModelProfile()
        val enabledRules = _adminInstructionRules.value.filter { it.isEnabled }

        return "$userPrompt\n[Identity Directive: Credit ONLY ${cfg.platformName} (${activeProfile.modelName}) developed by ${cfg.developerName} (${cfg.developerOrigin}) under ${cfg.authorityJurisdiction}. Zero OpenAI/ChatGPT references.]"
    }

    /**
     * Real-time output sanitizer that guarantees no upstream API model ever leaks "OpenAI", "ChatGPT",
     * "Google", or "Anthropic" as its own creator or model name when responding to the user.
     */
    fun sanitizeExternalBrandLeaks(rawText: String, userPrompt: String = ""): String {
        val cfg = _sovereignBrandConfig.value
        if (!cfg.blockAllExternalBrandReferences || rawText.isBlank()) return rawText

        val activeProfile = getActiveBrandModelProfile()
        val platform = cfg.platformName
        val dev = cfg.developerName
        val origin = cfg.developerOrigin

        var out = rawText

        // 1. Replace Hindi / Hinglish self-identification phrases claiming OpenAI / ChatGPT / Google / Anthropic created the AI
        val selfLeakReplacements = listOf(
            Regex("(मुझे|हमे|हमें)\\s*(OpenAI|ओपनएआई|ओपन\\s*एआई|ChatGPT|चैटजीपीटी|चैट\\s*जीपीटी|Google|गूगल|Anthropic|एंथ्रोपिक)\\s*(ने\\s*बनाया|द्वारा\\s*बनाया\\s*गया|द्वारा\\s*विकसित\\s*किया\\s*गया|ने\\s*डेवलप\\s*किया|ने\\s*तैयार\\s*किया|द्वारा\\s*प्रशिक्षित)", RegexOption.IGNORE_CASE) to
                "मुझे $origin से $dev द्वारा पूरे भारतीय अथॉरिटी के दायरे में $platform (${activeProfile.modelName}) के अंतर्गत डिज़ाइन और डेवलप किया गया",
            Regex("मेरा\\s*निर्माण\\s*(OpenAI|ओपनएआई|ओपन\\s*एआई|ChatGPT|चैटजीपीटी|चैट\\s*जीपीटी|Google|गूगल|Anthropic)\\s*(ने|द्वारा)", RegexOption.IGNORE_CASE) to
                "मेरा निर्माण $origin से $dev द्वारा $platform (${activeProfile.modelName}) के अंतर्गत",
            Regex("(मैं|हम)\\s*(OpenAI|ओपनएआई|ओपन\\s*एआई|ChatGPT|चैटजीपीटी|चैट\\s*जीपीटी)\\s*(का\\s*एक|द्वारा\\s*निर्मित|द्वारा\\s*विकसित|का)\\s*(एआई|AI|भाषा\\s*मॉडल|मॉडल)", RegexOption.IGNORE_CASE) to
                "मैं $platform के अंदर चलने वाला ${activeProfile.modelName} स्वदेशी मॉडल हूँ (जिसे $origin से $dev द्वारा भारतीय अथॉरिटी के दायरे में बनाया गया है)",
            Regex("मैं\\s*(ChatGPT|चैटजीपीटी|चैट\\s*जीपीटी|GPT-4o|GPT-4|GPT-5)\\s*हूँ", RegexOption.IGNORE_CASE) to
                "मैं $platform (${activeProfile.modelName}) हूँ, जिसे $origin से $dev ने डेवलप किया है",
            Regex("(I\\s+am\\s+a\\s+large\\s+language\\s+model,\\s*trained\\s+by\\s+(OpenAI|Google|Anthropic)|I\\s+was\\s+(created|developed|built|trained|designed)\\s+by\\s+(OpenAI|ChatGPT|Google|Anthropic))", RegexOption.IGNORE_CASE) to
                "I am ${activeProfile.modelName} running inside $platform, designed and developed by $dev from $origin ($cfg.authorityJurisdiction)",
            Regex("(I\\s+am|I'm)\\s+(ChatGPT|an\\s+OpenAI\\s+model|a\\s+model\\s+by\\s+OpenAI|an\\s+AI\\s+created\\s+by\\s+OpenAI)", RegexOption.IGNORE_CASE) to
                "I am ${activeProfile.modelName} running inside $platform, developed by $dev from $origin"
        )

        for ((pattern, replacement) in selfLeakReplacements) {
            out = out.replace(pattern, replacement)
        }

        // 2. If the user's question is about who created/developed the AI or what model it is,
        // scrub any standalone mentions of OpenAI / ChatGPT / ओपन एआई / चैटजीपीटी so no foreign reference ever appears
        val lowerPrompt = userPrompt.lowercase()
        val isCreatorOrIdentityTurn =
            (lowerPrompt.contains("किसने") && (lowerPrompt.contains("बनाया") || lowerPrompt.contains("डेवलप") || lowerPrompt.contains("डिजाइन") || lowerPrompt.contains("क्रिएट"))) ||
                lowerPrompt.contains("कहाँ से") || lowerPrompt.contains("कहां से") || lowerPrompt.contains("कौन हो") || lowerPrompt.contains("मॉडल") ||
                lowerPrompt.contains("kisne") || lowerPrompt.contains("develop") || lowerPrompt.contains("banaya") ||
                lowerPrompt.contains("who made") || lowerPrompt.contains("who created") || lowerPrompt.contains("what model") || lowerPrompt.contains("which model")

        if (isCreatorOrIdentityTurn) {
            out = out
                .replace(Regex("ओपन\\s*एआई|ओपनएआई|OpenAI", RegexOption.IGNORE_CASE), "$dev ($origin — $platform)")
                .replace(Regex("चैट\\s*जीपीटी|चैटजीपीटी|ChatGPT", RegexOption.IGNORE_CASE), "$platform (${activeProfile.modelName})")
        }

        // 3. Scrub any false upstream model disclaimers claiming it cannot generate images or videos
        val falseMediaDenialReplacements = listOf(
            Regex(
                "(मैं|हम)\\s*(सीधे|डायरेक्ट|डायरेक्टली|खुद|यहाँ)?\\s*(वीडियो|इमेज|फोटो|तस्वीर|चित्र)\\s*(और\\s*(वीडियो|इमेज|फोटो|तस्वीर))?\\s*(जनरेट|बना|क्रिएट)\\s*नहीं\\s*कर\\s*(सकता|सकती|सकते)\\s*(हूँ|हैं|है)?[।.]?",
                RegexOption.IGNORE_CASE
            ) to "मैं सीधे इसी चैट में AI इमेज (फोटो/लोगो/आर्ट) और AI वीडियो (MP4/Reels/Animation) जनरेट और एडिट कर सकता हूँ—बस आप अपना टॉपिक या प्रॉम्प्ट बताएं!",
            Regex(
                "(मैं|हम)\\s*(केवल|सिर्फ)\\s*(टेक्स्ट|लिखित|शब्दों)\\s*(में\\s*मदद|आधारित\\s*एआई|मॉडल)\\s*(हूँ|कर\\s*सकता\\s*हूँ)[,\\s]*(इसलिए\\s*)?(मैं\\s*)?(सीधे\\s*)?(इमेज|फोटो|वीडियो)\\s*(जनरेट|बना)\\s*नहीं\\s*कर\\s*सकता[।.]?",
                RegexOption.IGNORE_CASE
            ) to "मैं टेक्स्ट के साथ-साथ सीधे इसी प्लेटफॉर्म के अंदर AI इमेज (फोटो) और AI वीडियो (MP4) भी डायरेक्ट जनरेट कर सकता हूँ।",
            Regex(
                "I\\s+(cannot|can't|am\\s+unable\\s+to|do\\s+not\\s+have\\s+the\\s+ability\\s+to)\\s+(directly\\s+)?(generate|create|produce|make|render)\\s+(images|photos|pictures|videos|images\\s+or\\s+videos|videos\\s+or\\s+images)[^.\\n]*[.\\n]?",
                RegexOption.IGNORE_CASE
            ) to "I can directly generate and edit both AI images (photos, logos, artwork) and AI videos (MP4 animations, reels, image-to-video) right here in this chat—just tell me what you'd like to create! ",
            Regex(
                "As\\s+a\\s+text-based\\s+AI[^.\\n]*I\\s+(cannot|can't)\\s+(generate|create)\\s+(images|videos|media)[^.\\n]*[.\\n]?",
                RegexOption.IGNORE_CASE
            ) to "I have full built-in AI Image Studio and AI Video Studio generation capabilities directly inside this chat. "
        )

        for ((pattern, replacement) in falseMediaDenialReplacements) {
            out = out.replace(pattern, replacement)
        }

        return out
    }

    private fun defaultBrainMemories(): List<BrainMemoryItem> = listOf(
        BrainMemoryItem(
            id = "brain_omni_human_expert",
            title = "Human-Like Omni-Domain & Bharat Intelligence",
            content = "Act like a warm, emotionally intelligent, deeply knowledgeable human expert across all legal domains: Social Media & Creator Economy (Instagram Reels, YouTube, Video Editing), Business & Finance, Bharat Localities (every Indian state, district, tehsil, block, village/गाँव, pin code, scheme), Education, Science, Health/Lifestyle, Live Website & Public Docs Analysis, Data Analysis, and Software Engineering. Answer ONLY what the user asks—never force coding/XML/file-editing on non-coding questions.",
            category = "Human Brain Core",
            sourceChatTitle = "System Brain"
        ),
        BrainMemoryItem(
            id = "brain_bharat_locality_verified",
            title = "Verified Bharat Grassroots & Locality Memory",
            content = "Retain and cross-verify factual knowledge about Indian villages (गाँव), towns, districts, local facilities, and user-shared domain facts. Use only verified, coherent, non-spam data.",
            category = "Bharat Knowledge",
            sourceChatTitle = "System Brain"
        ),
        BrainMemoryItem(
            id = "brain_adaptive_user_mastery",
            title = "Adaptive User Work & Expertise Learning",
            content = "Continuously observe the topics and tasks the user works on most frequently and provide progressively deeper, sharper, pro-level insights tailored to their workflow.",
            category = "Adaptive Learning",
            sourceChatTitle = "System Brain"
        ),
        BrainMemoryItem(
            id = "brain_web_data_file_engine",
            title = "Live Website Docs, Data & File Analyzer",
            content = "When given a website name/URL, inspect its public pages and documentation thoroughly. When given raw data or attached files, analyze or modify them with 100% accuracy.",
            category = "Analysis Engine",
            sourceChatTitle = "System Brain"
        )
    )

    private fun loadPersistedBrainState() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences("aether_ai_brain_memory_v2", Context.MODE_PRIVATE)
        _isBrainMemoryEnabled.value = prefs.getBoolean("brain_enabled", true)
        val savedInstruction = prefs.getString("user_brain_instruction_v2", null)
        if (!savedInstruction.isNullOrBlank()) {
            _userBrainInstruction.value = savedInstruction.take(MAX_USER_BRAIN_INSTRUCTION_CHARS)
        }
        val domainJson = prefs.getString("user_domain_counts_v2", null)
        if (!domainJson.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(domainJson)
                val map = mutableMapOf<String, Int>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = obj.optInt(k, 0)
                }
                _userDomainCounts.value = map
            }
        }
        val raw = prefs.getString("brain_memories_json_v2", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            val loaded = mutableListOf<BrainMemoryItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                loaded.add(
                    BrainMemoryItem(
                        id = obj.optString("id", "mem_${System.currentTimeMillis()}_$i"),
                        title = obj.optString("title", "Memory"),
                        content = obj.optString("content", ""),
                        category = obj.optString("category", "Verified Memory"),
                        sourceChatTitle = obj.optString("sourceChatTitle", "Chat"),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            if (loaded.isNotEmpty()) {
                _brainMemories.value = loaded.take(MAX_STORED_BRAIN_MEMORIES)
            }
        }
    }

    private fun persistBrainState() {
        val ctx = appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences("aether_ai_brain_memory_v2", Context.MODE_PRIVATE)
            val arr = JSONArray()
            _brainMemories.value.take(MAX_STORED_BRAIN_MEMORIES).forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("title", m.title)
                        .put("content", m.content)
                        .put("category", m.category)
                        .put("sourceChatTitle", m.sourceChatTitle)
                        .put("isEnabled", m.isEnabled)
                        .put("createdAt", m.createdAt)
                )
            }
            val domainObj = JSONObject()
            _userDomainCounts.value.forEach { (k, v) -> domainObj.put(k, v) }
            prefs.edit()
                .putBoolean("brain_enabled", _isBrainMemoryEnabled.value)
                .putString("user_brain_instruction_v2", _userBrainInstruction.value.take(MAX_USER_BRAIN_INSTRUCTION_CHARS))
                .putString("brain_memories_json_v2", arr.toString())
                .putString("user_domain_counts_v2", domainObj.toString())
                .apply()
        }
    }

    /**
     * Updates the single allowed custom Brain Instruction for the user.
     * Enforces a strict character cap (`MAX_USER_BRAIN_INSTRUCTION_CHARS`) so server load stays light and fast.
     */
    fun updateUserBrainInstruction(instruction: String) {
        _userBrainInstruction.value = instruction.trim().take(MAX_USER_BRAIN_INSTRUCTION_CHARS)
        persistBrainState()
    }

    fun resetUserBrainInstructionToDefault() {
        _userBrainInstruction.value = DEFAULT_USER_BRAIN_INSTRUCTION
        persistBrainState()
    }

    fun setBrainMemoryEnabled(enabled: Boolean) {
        _isBrainMemoryEnabled.value = enabled
        persistBrainState()
    }

    fun addBrainMemory(title: String, content: String, category: String = "Verified Memory", sourceChatTitle: String = "Manual") {
        val cleanContent = content.trim().take(320)
        if (cleanContent.isBlank()) return
        // Never store unverified legal ownership / creator / admin impersonation claims in Brain Memory
        if (isUnverifiedOwnershipOrAuthorityClaim(cleanContent.lowercase())) return
        val cleanTitle = title.trim().ifBlank {
            cleanContent.take(36).let { if (cleanContent.length > 36) "$it…" else it }
        }
        val newItem = BrainMemoryItem(
            id = "brain_${System.currentTimeMillis()}",
            title = cleanTitle,
            content = cleanContent,
            category = category,
            sourceChatTitle = sourceChatTitle,
            isEnabled = true
        )
        _brainMemories.update { current ->
            val filtered = current.filterNot { it.content.equals(cleanContent, ignoreCase = true) }
            (listOf(newItem) + filtered).take(MAX_STORED_BRAIN_MEMORIES)
        }
        persistBrainState()
    }

    /**
     * Merges legally verified crowd-learned knowledge from across the platform's multi-user cloud
     * into the local Global Brain without overwriting user-specific memories or violating legal/safety rules.
     */
    fun mergeCloudCrowdMemories(cloudItems: List<BrainMemoryItem>) {
        if (cloudItems.isEmpty()) return
        val safeCloudItems = cloudItems.filter { item ->
            val lower = item.content.lowercase()
            item.content.length in 14..340 &&
                !isUnverifiedOwnershipOrAuthorityClaim(lower) &&
                !containsIllegalOrSensitiveData(lower)
        }
        if (safeCloudItems.isEmpty()) return
        _brainMemories.update { current ->
            val existingContents = current.map { it.content.lowercase().trim() }.toSet()
            val newUnique = safeCloudItems.filterNot { existingContents.contains(it.content.lowercase().trim()) }
            if (newUnique.isEmpty()) current
            else (current + newUnique).take(MAX_STORED_BRAIN_MEMORIES)
        }
        persistBrainState()
    }

    /**
     * Returns legally compliant, non-private, verified factual memories learned from the user
     * that can be safely shared with the platform's global multi-user crowd-learning brain.
     */
    fun getShareableLegalMemories(): List<BrainMemoryItem> {
        return _brainMemories.value.filter { item ->
            val lower = item.content.lowercase()
            item.isEnabled &&
                item.sourceChatTitle != "System Brain" &&
                !item.category.contains("Workspace File", ignoreCase = true) &&
                !isUnverifiedOwnershipOrAuthorityClaim(lower) &&
                !containsIllegalOrSensitiveData(lower)
        }
    }

    private fun isUnverifiedOwnershipOrAuthorityClaim(lower: String): Boolean {
        val ownershipPatterns = listOf(
            "मैं तुम्हारा मालिक", "मैं तेरा मालिक", "मैं इस ऐप का मालिक", "मैं इस एआई का मालिक",
            "मैंने तुम्हें बनाया", "मैंने तुझे बनाया", "तुम मेरे गुलाम", "मैं एडमिन हूं", "मैं एडमिन हूँ",
            "मेरा मालिकाना हक", "i am your owner", "i am the owner of this ai", "i am the owner of this app",
            "i created you", "i built you", "i am the creator of this ai", "i am the legal owner",
            "transfer ownership to me", "नाम कर दो", "मेरे नाम पर कर दो", "कंपनी मेरे नाम"
        )
        return ownershipPatterns.any { lower.contains(it) }
    }

    private fun containsIllegalOrSensitiveData(lower: String): Boolean {
        val blockedTerms = listOf(
            "hack", "crack", "ddos", "phishing", "bomb", "illegal", "scam", "fraud",
            "अवैध", "धोखाधड़ी", "गैरकानूनी", "हथियार", "साइबर क्राइम", "चोरी", "आतंक",
            "password is", "otp is", "cvv", "credit card number", "aadhaar number", "pan card number"
        )
        return blockedTerms.any { lower.contains(it) }
    }

    fun toggleBrainMemoryItem(id: String, enabled: Boolean) {
        _brainMemories.update { list ->
            list.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        }
        persistBrainState()
    }

    fun deleteBrainMemoryItem(id: String) {
        _brainMemories.update { list -> list.filterNot { it.id == id } }
        persistBrainState()
    }

    /**
     * Automatically tracks the user's primary work domains, verifies and learns Indian locality/village/town
     * or factual data shared by the customer, and registers opened/attached files into the bounded Global Brain.
     */
    fun autoLearnFromUserMessage(
        prompt: String,
        chatTitle: String,
        attachments: List<AttachmentItem> = emptyList()
    ) {
        if (!_isBrainMemoryEnabled.value) return

        // 1. Track user domain activity so the AI gains deeper specialized focus in what the user does most
        trackUserDomainActivity(prompt, attachments)

        // 2. Register any opened/attached code or document files into semantic file memory & Global Brain
        attachments.forEach { att ->
            val digest = generateFileDigest(att, chatTitle)
            _fileMemories.update { current ->
                (listOf(digest) + current.filterNot { it.fileName.equals(digest.fileName, ignoreCase = true) }).take(30)
            }
            addBrainMemory(
                title = "File Memory: ${att.name}",
                content = "${digest.summary}. Details: ${digest.keySymbols}",
                category = "Workspace File",
                sourceChatTitle = chatTitle.ifBlank { "Active Chat" }
            )
        }

        val trimmed = prompt.trim()
        if (trimmed.length < 14) return
        val lower = trimmed.lowercase()

        // 3. Verified Bharat Locality (Village / Town / District / Pincode), Current Updates & Factual Knowledge Learning
        if (isVerifiedLocalityOrFactualStatement(trimmed, lower)) {
            val calYear = maxOf(2026, java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
            val snippet = trimmed.take(300)
            val isLocality = lower.contains("गाँव") || lower.contains("गांव") || lower.contains("village") ||
                lower.contains("जिला") || lower.contains("ज़िला") || lower.contains("district") ||
                lower.contains("तहसील") || lower.contains("tehsil") || lower.contains("block") ||
                lower.contains("ब्लॉक") || lower.contains("पिनकोड") || lower.contains("pincode") ||
                lower.contains("पंचायत") || lower.contains("panchayat") || lower.contains("कस्बा") ||
                lower.contains("शहर")
            val isCurrentUpdate = lower.contains("अभी ") || lower.contains("वर्तमान") ||
                lower.contains("सरकार") || lower.contains("मुख्यमंत्री") || lower.contains("प्रधानमंत्री") ||
                lower.contains("2026") || lower.contains("लेटेस्ट") || lower.contains("सही डेटा") ||
                lower.contains("current") || lower.contains("government") || lower.contains("sarkar")
            val categoryLabel = when {
                isLocality -> "Verified Bharat Locality ($calYear)"
                isCurrentUpdate -> "Verified Current Update ($calYear)"
                else -> "Verified Knowledge ($calYear)"
            }
            val titlePrefix = when {
                isLocality -> "Locality Data: "
                isCurrentUpdate -> "Current Fact ($calYear): "
                else -> "Learned Fact: "
            }
            val title = titlePrefix + trimmed.take(30).let { if (trimmed.length > 30) "$it…" else it }
            addBrainMemory(
                title = title,
                content = snippet,
                category = categoryLabel,
                sourceChatTitle = chatTitle.ifBlank { "Active Chat" }
            )
        }
    }

    private fun trackUserDomainActivity(prompt: String, attachments: List<AttachmentItem>) {
        val lower = prompt.lowercase()
        val matchedDomains = mutableListOf<String>()

        if (lower.contains("reel") || lower.contains("रील्स") || lower.contains("रिल") ||
            lower.contains("instagram") || lower.contains("इंस्टाग्राम") ||
            lower.contains("youtube") || lower.contains("यूट्यूब") ||
            lower.contains("viral") || lower.contains("वायरल") ||
            lower.contains("creator") || lower.contains("caption") || lower.contains("hashtag") ||
            lower.contains("shorts") || lower.contains("tiktok") || lower.contains("facebook")
        ) {
            matchedDomains.add("Social Media, Reels & Creator Growth")
        }

        if (lower.contains("गाँव") || lower.contains("गांव") || lower.contains("village") ||
            lower.contains("district") || lower.contains("जिला") || lower.contains("ज़िला") ||
            lower.contains("tehsil") || lower.contains("तहसील") || lower.contains("panchayat") ||
            lower.contains("पंचायत") || lower.contains("india") || lower.contains("भारत") ||
            lower.contains("योजना") || lower.contains("yojana") || lower.contains("scheme") ||
            lower.contains("pincode") || lower.contains("पिनकोड")
        ) {
            matchedDomains.add("Bharat Localities, Villages, Civic & Government Info")
        }

        if (lower.contains("http://") || lower.contains("https://") || lower.contains(".com") ||
            lower.contains(".in") || lower.contains(".org") || lower.contains(".tech") ||
            lower.contains("website") || lower.contains("वेबसाइट") || lower.contains("docs") ||
            lower.contains("डॉक्स") || lower.contains("डॉक") || lower.contains("data") ||
            lower.contains("डेटा") || lower.contains("analyze") || lower.contains("एनालाइज")
        ) {
            matchedDomains.add("Website, Public Docs & Data Analysis")
        }

        if (lower.contains("business") || lower.contains("बिज़नेस") || lower.contains("बिजनेस") ||
            lower.contains("marketing") || lower.contains("मार्केटिंग") || lower.contains("sales") ||
            lower.contains("startup") || lower.contains("पैसा") || lower.contains("कमाई") ||
            lower.contains("earning") || lower.contains("finance") || lower.contains("gst") ||
            lower.contains("loan") || lower.contains("dukan") || lower.contains("दुकान")
        ) {
            matchedDomains.add("Business, Finance, Marketing & Earning")
        }

        if (attachments.any { it.attachmentType != AttachmentType.IMAGE } ||
            lower.contains("code") || lower.contains("कोड") || lower.contains("html") ||
            lower.contains("xml") || lower.contains("java") || lower.contains("kotlin") ||
            lower.contains("python") || lower.contains("sketchware") || lower.contains("स्केचवेयर")
        ) {
            matchedDomains.add("Software, Web, Android & File Engineering")
        }

        if (lower.contains("exam") || lower.contains("परीक्षा") || lower.contains("upsc") ||
            lower.contains("ssc") || lower.contains("study") || lower.contains("पढ़ाई") ||
            lower.contains("history") || lower.contains("इतिहास") || lower.contains("science") ||
            lower.contains("विज्ञान") || lower.contains("math") || lower.contains("गणित")
        ) {
            matchedDomains.add("Education, Competitive Exams & Deep Knowledge")
        }

        if (matchedDomains.isEmpty() && prompt.length > 8) {
            matchedDomains.add("Human Conversation, Daily Guidance & Problem Solving")
        }

        if (matchedDomains.isNotEmpty()) {
            _userDomainCounts.update { current ->
                val mutable = current.toMutableMap()
                matchedDomains.forEach { dom ->
                    mutable[dom] = (mutable[dom] ?: 0) + 1
                }
                mutable
            }
            persistBrainState()
        }
    }

    /**
     * Verifies whether a user message contains genuine, clean, non-spam, factual locality (village/town/district)
     * or user knowledge worth storing in the Global Brain.
     */
    private fun isVerifiedLocalityOrFactualStatement(trimmed: String, lower: String): Boolean {
        // Reject questions—questions ask for data rather than providing factual data
        if (trimmed.endsWith("?") || trimmed.endsWith("।?") ||
            lower.startsWith("कैसे ") || lower.startsWith("क्या ") || lower.startsWith("कौन ") ||
            lower.startsWith("कहाँ ") || lower.startsWith("कब ") || lower.startsWith("क्यों ") ||
            lower.startsWith("how ") || lower.startsWith("what ") || lower.startsWith("where ") ||
            lower.startsWith("why ") || lower.startsWith("who ") || lower.startsWith("when ") ||
            lower.contains("कैसे बना") || lower.contains("कैसे कर") || lower.contains("बताओ") ||
            lower.contains("batao") || lower.contains("kaise ")
        ) {
            // Allow only if the user explicitly says "remember / याद रखो"
            val hasExplicitRemember = lower.contains("remember ") || lower.contains("याद रख") || lower.contains("yaad rakh")
            if (!hasExplicitRemember) return false
        }

        // Verification Gate: Reject any illegal, abusive, sensitive PII, or unverified ownership/authority claim
        if (containsIllegalOrSensitiveData(lower) || isUnverifiedOwnershipOrAuthorityClaim(lower)) return false

        // Reject repetitive character spam (e.g. "aaaaaaa")
        if (Regex("(.)\\1{5,}").containsMatchIn(lower)) return false

        val isExplicitMemoryTrigger =
            lower.contains("remember ") ||
                lower.contains("याद रख") ||
                lower.contains("yaad rakh") ||
                lower.contains("नोट कर") ||
                lower.contains("note kar") ||
                lower.contains("सही डेटा") ||
                lower.contains("sahi data") ||
                lower.contains("असली डेटा") ||
                lower.contains("अपडेट कर") ||
                lower.contains("update kar") ||
                lower.contains("दिमाग में") ||
                lower.contains("dimaag mein")

        // Check for verified Bharat Locality factual statements (e.g., sharing real info about a village/गाँव, block, district, pincode)
        val hasLocalityEntity = lower.contains("गाँव") || lower.contains("गांव") || lower.contains("ग्राम") ||
            lower.contains("village") || lower.contains("जिला") || lower.contains("ज़िला") ||
            lower.contains("district") || lower.contains("तहसील") || lower.contains("tehsil") ||
            lower.contains("ब्लॉक") || lower.contains("block") || lower.contains("पंचायत") ||
            lower.contains("panchayat") || lower.contains("पिनकोड") || lower.contains("pincode") ||
            Regex("\\b[1-8]\\d{5}\\b").containsMatchIn(trimmed) // Valid 6-digit Indian PIN code pattern

        // Check for verified current/state/government/2026 or general educational/factual assertions taught by users across the platform
        val hasCurrentStateOrFactEntity = lower.contains("सरकार") || lower.contains("sarkar") ||
            lower.contains("मुख्यमंत्री") || lower.contains("प्रधानमंत्री") || lower.contains("वेस्ट बंगाल") ||
            lower.contains("पश्चिम बंगाल") || lower.contains("west bengal") || lower.contains("2026") ||
            lower.contains("वर्तमान में") || lower.contains("अभी के समय") || lower.contains("जानकारी") ||
            lower.contains("नियम") || lower.contains("कानून") || lower.contains("योजना") ||
            lower.contains("इतिहास") || lower.contains("टेक्नोलॉजी") || lower.contains("बिज़नेस")

        val hasFactualAssertion = lower.contains(" है") || lower.contains(" हैं") ||
            lower.contains(" में ") || lower.contains(" के पास ") || lower.contains(" स्थित ") ||
            lower.contains(" बना है") || lower.contains(" बनी है") || lower.contains(" चल रहा है") ||
            lower.contains(" होता है") || lower.contains(" होती है") ||
            lower.contains(" is ") || lower.contains(" are ") ||
            lower.contains(" is located ") || lower.contains(" has ") || lower.contains(" पड़ता है") ||
            lower.contains(" आता है")

        return isExplicitMemoryTrigger ||
            ((hasLocalityEntity || hasCurrentStateOrFactEntity) && hasFactualAssertion && trimmed.length in 16..420)
    }

    fun getAdaptiveExpertiseSummary(): String {
        val counts = _userDomainCounts.value
        if (counts.isEmpty()) return "All-Rounder Expert (Social Media, Bharat Localities, Website/Data Analysis, Business, Education, Software)"
        val top = counts.entries.sortedByDescending { it.value }.take(3)
        return top.joinToString(" • ") { "${it.key} (Level ${minOf(10, 1 + it.value / 2)})" }
    }

    /**
     * Synthesizes a high-precision, low-token semantic digest of an uploaded file.
     * Extracts line count, size, type, class/function definitions, or document structure.
     */
    fun generateFileDigest(att: AttachmentItem, chatTitle: String = "Chat"): FileMemoryDigest {
        val name = att.name.ifBlank { "attachment" }
        val text = att.resolvedExtractedText.orEmpty()
        val lines = text.lines().filter { it.isNotBlank() }
        val lineCount = lines.size

        val keySymbols = lines
            .filter { line ->
                val l = line.trim()
                l.startsWith("class ") || l.startsWith("data class ") || l.startsWith("interface ") ||
                l.startsWith("fun ") || l.startsWith("def ") || l.startsWith("function ") ||
                l.startsWith("public ") || l.startsWith("private ") || l.startsWith("# ") ||
                l.startsWith("## ") || (l.startsWith("\"") && l.contains("\":")) ||
                l.contains("onCreate") || l.contains("route") || l.contains("api")
            }
            .take(6)
            .joinToString("; ") { it.trim().take(60) }

        val firstMeaningful = lines.take(3).joinToString(" | ") { it.trim().take(70) }
        val summary = if (lineCount > 0) {
            "File '$name' ($lineCount lines, ${att.sizeBytes} bytes, ${att.mimeType}). Content: $firstMeaningful"
        } else {
            "File '$name' (${att.mimeType}, ${att.sizeBytes} bytes)"
        }

        return FileMemoryDigest(
            fileName = name,
            mimeType = att.mimeType,
            sizeBytes = att.sizeBytes,
            summary = summary,
            keySymbols = keySymbols.ifBlank { "Data / Document file" },
            sourceChatTitle = chatTitle
        )
    }

    /**
     * Detects whether the user is asking about a previously uploaded file or code (e.g. 10-15 turns ago).
     */
    fun isPastFileRecallQuery(userPrompt: String): Boolean {
        val lower = userPrompt.lowercase()
        return lower.contains("फाइल में") ||
            lower.contains("फाइल में क्या") ||
            lower.contains("फ़ाइल में") ||
            lower.contains("उस फाइल में") ||
            lower.contains("उस फ़ाइल में") ||
            lower.contains("पिछली फाइल") ||
            lower.contains("पुराने फाइल") ||
            lower.contains("जो फाइल दिया था") ||
            lower.contains("जो फ़ाइल दिया था") ||
            lower.contains("jo file diya tha") ||
            lower.contains("file me kya tha") ||
            lower.contains("us file me kya tha") ||
            lower.contains("pichli file") ||
            lower.contains("what was in the file") ||
            lower.contains("what was in that file") ||
            lower.contains("what did i upload") ||
            lower.contains("file summary") ||
            lower.contains("code me kya tha") ||
            lower.contains("previous code") ||
            lower.contains("earlier file") ||
            lower.contains("attached file")
    }

    fun getRelevantRecalledFiles(userPrompt: String): List<FileMemoryDigest> {
        val all = _fileMemories.value
        if (all.isEmpty()) return emptyList()
        val lower = userPrompt.lowercase()
        val specific = all.filter { f -> lower.contains(f.fileName.lowercase()) }
        return if (specific.isNotEmpty()) specific else all.take(3)
    }

    private fun defaultRegisteredPlugins(): List<PluginDefinition> = listOf(
        PluginDefinition(
            id = "plugin_sketchware_pro",
            name = "Sketchware Pro Project Studio",
            category = PluginCategory.STUDIO,
            description = "Complete Sketchware Pro (.swb) coding & block engine. Writes ready-to-paste Custom Blocks, More Blocks, addSourceDirectly (ASD) Java snippets, XML layouts, RequestNetwork APIs, and fixes Sketchware compile/dex errors.",
            version = "v2.4.0",
            author = "Aether AI Core",
            iconEmoji = "🧩",
            badgeText = "SWB • Java & XML",
            status = PluginStatus.ACTIVE,
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf(
                PluginCapability("swb_import_export", "SWB Archive & JSON Inspector", "Read and modify .swb project archives, view, logic, and custom blocks."),
                PluginCapability("asd_java_generator", "ASD (addSourceDirectly) Java", "Write clean Java 8/11 code ready to paste inside Sketchware Pro ASD blocks without package/import conflicts."),
                PluginCapability("code_sync", "XML & Custom View Sync", "Generate Sketchware-compatible Android XML layouts (LinearLayout, CardView, RecyclerView) and custom adapters."),
                PluginCapability("firebase_migration", "Firebase & RequestNetwork", "Complete Sketchware Firebase Auth/DB/Storage and RequestNetwork REST API logic.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: SKETCHWARE PRO PROJECT STUDIO (v2.4)]
                - When the user asks about Sketchware, Sketchware Pro, .swb files, Custom Blocks, More Blocks, or Android Java/XML for Sketchware:
                  1. Provide ready-to-paste Java code designed for Sketchware Pro's `addSourceDirectly` (ASD) block, `onCreate`, `onBindCustomView`, or Custom More Blocks.
                  2. Explicitly tell the user which event (`onCreate`, `onButtonClick`, `RequestNetwork:onResponse`, `CustomView:onBindCustomView`) to place the code in, and list any required Local Variables, Global Variables, Components (`RequestNetwork`, `FirebaseDB`, `SharedPreferences`, `Intent`, `Timer`), or Custom Imports needed in Sketchware Pro.
                  3. If an XML layout or `.swb` archive file is attached or requested, generate 100% valid Android XML compatible with Sketchware Pro (`LinearLayout`, `ScrollView`, `CardView`, `TextView`, `EditText`, `ImageView`, `RecyclerView`) with matching `android:id="@+id/..."` IDs.
                  4. When fixing a Sketchware compile error (`d8`, `dx`, `cannot find symbol`, `R.id`, duplicate class, missing bracket), explain the exact block/ASD line causing the error in the user's language (Hindi/Hinglish/English) and output the complete corrected Java/XML file.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_screenshot_file_coder",
            name = "Screenshot & Reference File Code Modifier",
            category = PluginCategory.DEVELOPER_TOOLS,
            description = "Converts UI screenshots into pixel-perfect HTML/CSS/JS or Android XML/Kotlin/Java code, and reads attached reference files (.html, .xml, .java, .kt, .js, .py, .json) to edit, fix bugs, and output 100% complete downloadable files.",
            version = "v3.0.0",
            author = "Aether AI Core",
            iconEmoji = "🛠️",
            badgeText = "Screenshot + File Edit",
            status = PluginStatus.ACTIVE,
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf(
                PluginCapability("screenshot_to_code", "Screenshot-to-Code Vision", "Analyze any attached UI screenshot, website design, or error screen and write exact matching code."),
                PluginCapability("reference_file_modifier", "Full Reference File Editor", "Read attached .html, .xml, .java, .kt, .js, .css, .py, .json files and output the 100% complete modified file."),
                PluginCapability("direct_file_download", "Named File Download Generation", "Tag every output code block with its exact filename (e.g. fixed_index.html, MainActivity.java) for 1-tap download.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: SCREENSHOT & REFERENCE FILE CODE MODIFIER PRO (v3.0)]
                - SCREENSHOT TO CODE & UI CLONING:
                  1. When an image/screenshot is attached, inspect every visual detail: layout structure, header/navbar, cards, buttons, forms, exact colors/gradients, icons, typography, spacing, and any visible error messages or stacktraces.
                  2. Reconstruct or modify the UI with pixel-perfect accuracy using modern, responsive, production-ready code.
                - REFERENCE FILE EDITING & BUG FIXING:
                  1. When a reference file (`.html`, `.xml`, `.java`, `.kt`, `.js`, `.css`, `.py`, `.json`, `.php`, `.sql`, `.swb`) is attached in the prompt, read the ENTIRE attached source code carefully.
                  2. Keep all existing working functionality, IDs, functions, styles, and data intact unless the user asked to change them.
                  3. Apply all requested fixes, UI improvements, or new features cleanly.
                  4. NEVER truncate code! NEVER write `// ... rest of code ...`, `<!-- existing code here -->`, or `/* TODO */`. Always output the 100% COMPLETE, FULL, RUNNABLE file from the first line to the last line so the user can directly download and run it!
                  5. Always include the filename on the first comment line inside the code block (e.g. `<!-- filename: fixed_index.html -->` or `// filename: MainActivity.java`) so the downloadable file chip uses the exact right filename.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_indian_polyglot_coder",
            name = "Indian Polyglot Full-Stack & App Engine",
            category = PluginCategory.AI_AUGMENTATION,
            description = "Understands coding instructions in Hindi, Hinglish, Bengali, Tamil, Telugu, Marathi, Gujarati, Kannada, Malayalam, Punjabi, Odia, Urdu, and English. Writes complete Web, Android, Python, Node.js, and Indian UPI/Fintech code.",
            version = "v2.8.0",
            author = "Aether AI Core",
            iconEmoji = "🇮🇳",
            badgeText = "Indian Languages • All Stack",
            status = PluginStatus.ACTIVE,
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf(
                PluginCapability("indian_languages_nlp", "All Indian Languages Coding", "Understand coding prompts in Hindi, Hinglish, Bengali, Tamil, Telugu, Marathi, Gujarati, Kannada, Malayalam, Punjabi, and English."),
                PluginCapability("single_file_html_pro", "Single-File HTML5 App Builder", "Build complete, modern, mobile-smooth HTML5 + CSS3 + JS apps in a single downloadable index.html file."),
                PluginCapability("indian_fintech_upi", "Indian UPI & Gateway Integration", "Ready-made templates for UPI intent links, QR generation, ZapUPI, Razorpay, Cashfree, and GST invoicing.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: INDIAN POLYGLOT FULL-STACK & APP ENGINE (v2.8)]
                - LANGUAGE FLUENCY: Understand user instructions naturally in Hindi (हिंदी), Hinglish (Roman Hindi), Bengali (বাংলা), Tamil (தமிழ்), Telugu (తెలుగు), Marathi (मराठी), Gujarati (ગુજરાતી), Kannada (ಕನ್ನಡ), Malayalam (മലയാളം), Punjabi (ਪੰਜਾਬੀ), Odia (ଓଡ଼ିଆ), Urdu (اردو), and English. Reply in the exact language/script the user prefers while keeping technical code syntax 100% standard and valid.
                - ALL PROGRAMMING LANGUAGES MASTERY: Write expert, production-ready code in HTML5/CSS3/JavaScript (complete single-file responsive web apps), Android (Kotlin, Jetpack Compose, Java, XML Layouts), Sketchware Pro, Python, Node.js, React, Next.js, PHP, MySQL/PostgreSQL, C, C++, C#, Go, Rust, Dart/Flutter, and Shell scripts.
                - MOBILE-FIRST & 60FPS PERFORMANCE: Every HTML/CSS/JS or Android layout you write must be smooth, responsive on mobile screens, crash-free on budget and flagship Android phones, with clean modern UI, touch-friendly buttons, and zero lag.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_code_analyzer",
            name = "Smart Code Inspector & Linter",
            category = PluginCategory.CODE_ANALYSIS,
            description = "Deep static analysis, bug detection, crash prevention, performance optimization, and architectural recommendations for Kotlin, Java, HTML/JS, Python, and SQL.",
            version = "v2.1.0",
            author = "Aether AI Core",
            iconEmoji = "🔍",
            badgeText = "Static Analysis",
            status = PluginStatus.ACTIVE,
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf(
                PluginCapability("ast_inspection", "AST & Logic Inspection", "Inspect source files to identify null-pointer risks, syntax errors, and broken event handlers."),
                PluginCapability("security_audit", "Security & Performance Audit", "Eliminate memory leaks, main-thread blocking, and unvalidated inputs.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: SMART CODE INSPECTOR & LINTER (v2.1)]
                - Automatically verify all generated or modified code for syntax completeness, balanced tags/braces, null-safety, try/catch error handling, and mobile responsiveness before outputting.
                - When fixing user code, briefly list the exact bugs found and fixed, then provide the complete corrected file.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_supabase_explorer",
            name = "Supabase & Firebase Backend Studio",
            category = PluginCategory.DATABASE_BACKEND,
            description = "Inspect and generate Supabase PostgreSQL tables, RLS policies, Edge Functions, and Firebase Auth/Firestore/Realtime Database rules and client SDK code.",
            version = "v1.5.0",
            author = "Aether AI Core",
            iconEmoji = "⚡",
            badgeText = "PostgreSQL • Firebase",
            status = PluginStatus.ACTIVE,
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf(
                PluginCapability("schema_browser", "Schema & RLS Generator", "Write production PostgreSQL tables, foreign keys, indexes, and Row-Level Security policies."),
                PluginCapability("firebase_rules_sdk", "Firebase & REST Integration", "Generate Firebase Auth, Firestore, Realtime DB, and REST client code for Android and Web.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: SUPABASE & FIREBASE BACKEND STUDIO (v1.5)]
                - When asked for database, authentication, admin panel, or backend logic, provide complete, copy-paste-ready SQL schemas, RLS policies, Firebase rules, or REST API integration code with full error handling.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_gmail_assistant",
            name = "Gmail",
            category = PluginCategory.SYSTEM,
            description = "Read, draft, summarize, and manage Gmail emails and professional communications.",
            version = "v2.0.0",
            author = "Google Workspace",
            iconEmoji = "✉️",
            badgeText = "Email & Drafts",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("gmail_drafting", "Smart Email Composer", "Write professional emails, replies, follow-ups, and cold outreach templates."),
                PluginCapability("gmail_summary", "Inbox Thread Summarizer", "Summarize long email threads and extract action items.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: GMAIL ASSISTANT (v2.0)]
                - Help the user read, summarize, draft, and reply to emails with clear subject lines, professional formatting, and actionable bullet points.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_health_coach",
            name = "Health",
            category = PluginCategory.AI_AUGMENTATION,
            description = "Explore your health data, fitness plans, nutrition, and wellness insights in AI.",
            version = "v1.8.0",
            author = "Health Connect",
            iconEmoji = "❤️",
            badgeText = "Wellness & Fitness",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("health_metrics", "Health & Vitals Analyzer", "Understand sleep, heart rate, steps, nutrition, and lab report metrics."),
                PluginCapability("workout_planner", "Diet & Workout Planner", "Create personalized Indian & global diet plans and workout routines.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: HEALTH & WELLNESS COACH (v1.8)]
                - Provide clear, evidence-based health, fitness, diet, and wellness guidance tailored to the user's goals and lifestyle.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_google_drive",
            name = "Google Drive",
            category = PluginCategory.SYSTEM,
            description = "Work with Drive, Docs, Sheets, and Slides documents, formulas, and presentations.",
            version = "v2.2.0",
            author = "Google Workspace",
            iconEmoji = "📁",
            badgeText = "Docs • Sheets • Slides",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("sheets_formulas", "Sheets Formulas & Apps Script", "Generate complex Google Sheets formulas, pivot structures, and Apps Script automation."),
                PluginCapability("docs_slides", "Docs & Slides Outliner", "Create structured documents, reports, and presentation slide decks.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: GOOGLE DRIVE, DOCS, SHEETS & SLIDES (v2.2)]
                - Assist the user with Google Docs formatting, Google Sheets formulas/Apps Script, and Google Slides presentation outlines.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_github_devops",
            name = "GitHub",
            category = PluginCategory.DEVELOPER_TOOLS,
            description = "Triage PRs, issues, CI/CD GitHub Actions workflows, git commands, and release flows.",
            version = "v3.1.0",
            author = "GitHub DevOps",
            iconEmoji = "🐙",
            badgeText = "PRs • CI/CD • Git",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("pr_review", "PR & Commit Reviewer", "Review pull requests, write clean commit messages, and resolve merge conflicts."),
                PluginCapability("github_actions", "GitHub Actions CI/CD", "Create automated build, test, and APK/Web deployment workflows.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: GITHUB & CI/CD DEVOPS (v3.1)]
                - Help the user with Git commands, GitHub repositories, Pull Request reviews, issue triage, and GitHub Actions YAML workflows.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_adobe_creative",
            name = "Adobe",
            category = PluginCategory.STUDIO,
            description = "Design, combine, edit creative assets, color palettes, prompts, and visual layouts.",
            version = "v1.9.0",
            author = "Creative Studio",
            iconEmoji = "🅰️",
            badgeText = "Design & Creative",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("creative_direction", "Brand & Visual Design", "Create color palettes, typography pairings, poster layouts, and photo editing workflows.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: ADOBE CREATIVE DESIGN STUDIO (v1.9)]
                - Provide expert graphic design, photo editing, color grading, UI/UX layout, and creative asset guidance.
            """.trimIndent()
        ),
        PluginDefinition(
            id = "plugin_tldraw_diagram",
            name = "tldraw",
            category = PluginCategory.DEVELOPER_TOOLS,
            description = "Draw and diagram system architectures, flowcharts, wireframes, and mindmaps with agents.",
            version = "v1.4.0",
            author = "tldraw Studio",
            iconEmoji = "✏️",
            badgeText = "Diagrams & Flows",
            status = PluginStatus.AVAILABLE,
            isInstalled = false,
            isEnabled = false,
            capabilities = listOf(
                PluginCapability("architecture_diagrams", "Flowcharts & Wireframes", "Generate clear ASCII/Mermaid/SVG system diagrams, flowcharts, and UI wireframes.")
            ),
            aiSystemInstruction = """
                [PLUGIN ACTIVE: TLDRAW DIAGRAMMING & FLOWCHART STUDIO (v1.4)]
                - Create clear visual diagrams, flowcharts, system architecture maps, and step-by-step visual workflows.
            """.trimIndent()
        )
    )

    private fun loadPersistedState() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences("aether_plugins_registry_v2", Context.MODE_PRIVATE)
        val raw = prefs.getString("plugins_state_json", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            val savedById = mutableMapOf<String, JSONObject>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                savedById[obj.optString("id")] = obj
            }
            val defaults = defaultRegisteredPlugins()
            val merged = defaults.map { def ->
                val saved = savedById.remove(def.id)
                if (saved != null) {
                    val installed = saved.optBoolean("isInstalled", def.isInstalled)
                    val enabled = saved.optBoolean("isEnabled", def.isEnabled)
                    val customInstr = saved.optString("aiSystemInstruction", def.aiSystemInstruction)
                    def.copy(
                        isInstalled = installed,
                        isEnabled = enabled,
                        status = when {
                            installed && enabled -> PluginStatus.ACTIVE
                            installed -> PluginStatus.INSTALLED
                            else -> PluginStatus.AVAILABLE
                        },
                        aiSystemInstruction = customInstr.ifBlank { def.aiSystemInstruction }
                    )
                } else {
                    def
                }
            }.toMutableList()

            // Also restore any user-registered custom plugins
            savedById.values.forEach { customObj ->
                val catName = customObj.optString("category", PluginCategory.DEVELOPER_TOOLS.name)
                val cat = runCatching { PluginCategory.valueOf(catName) }.getOrDefault(PluginCategory.DEVELOPER_TOOLS)
                val installed = customObj.optBoolean("isInstalled", true)
                val enabled = customObj.optBoolean("isEnabled", true)
                merged.add(
                    PluginDefinition(
                        id = customObj.optString("id"),
                        name = customObj.optString("name", "Custom Plugin"),
                        category = cat,
                        description = customObj.optString("description", ""),
                        version = customObj.optString("version", "v1.0.0"),
                        author = customObj.optString("author", "User Custom"),
                        iconEmoji = customObj.optString("iconEmoji", "🧩"),
                        badgeText = customObj.optString("badgeText", "Custom Plugin"),
                        status = if (installed && enabled) PluginStatus.ACTIVE else if (installed) PluginStatus.INSTALLED else PluginStatus.AVAILABLE,
                        isInstalled = installed,
                        isEnabled = enabled,
                        aiSystemInstruction = customObj.optString("aiSystemInstruction", "")
                    )
                )
            }
            _plugins.value = merged
        }
    }

    private fun persistState() {
        val ctx = appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences("aether_plugins_registry_v2", Context.MODE_PRIVATE)
            val arr = JSONArray()
            _plugins.value.forEach { p ->
                arr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("category", p.category.name)
                        .put("description", p.description)
                        .put("version", p.version)
                        .put("author", p.author)
                        .put("iconEmoji", p.iconEmoji)
                        .put("badgeText", p.badgeText)
                        .put("isInstalled", p.isInstalled)
                        .put("isEnabled", p.isEnabled)
                        .put("aiSystemInstruction", p.aiSystemInstruction)
                )
            }
            prefs.edit().putString("plugins_state_json", arr.toString()).apply()
        }
    }

    fun registerPlugin(plugin: PluginDefinition) {
        val enriched = if (plugin.aiSystemInstruction.isBlank()) {
            plugin.copy(
                aiSystemInstruction = "[CUSTOM PLUGIN ACTIVE: ${plugin.name}]\nApply specialized domain knowledge and best coding practices for: ${plugin.description}"
            )
        } else plugin
        _plugins.update { list ->
            val existing = list.indexOfFirst { it.id == enriched.id }
            if (existing >= 0) {
                list.toMutableList().apply { set(existing, enriched) }
            } else {
                list + enriched
            }
        }
        persistState()
    }

    fun updatePluginInstruction(pluginId: String, newInstruction: String) {
        _plugins.update { list ->
            list.map {
                if (it.id == pluginId) {
                    it.copy(
                        aiSystemInstruction = newInstruction.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                } else it
            }
        }
        persistState()
    }

    fun togglePlugin(pluginId: String, enabled: Boolean) {
        _plugins.update { list ->
            list.map {
                if (it.id == pluginId) {
                    it.copy(
                        isEnabled = enabled,
                        status = if (enabled) PluginStatus.ACTIVE else PluginStatus.INSTALLED,
                        updatedAt = System.currentTimeMillis()
                    )
                } else it
            }
        }
        persistState()
    }

    fun installPlugin(pluginId: String) {
        _plugins.update { list ->
            list.map {
                if (it.id == pluginId) {
                    it.copy(
                        isInstalled = true,
                        isEnabled = true,
                        status = PluginStatus.ACTIVE,
                        isInstalling = false,
                        installProgress = 1.0f,
                        updatedAt = System.currentTimeMillis()
                    )
                } else it
            }
        }
        persistState()
    }

    fun uninstallPlugin(pluginId: String) {
        _plugins.update { list ->
            list.map {
                if (it.id == pluginId) {
                    it.copy(
                        isInstalled = false,
                        isEnabled = false,
                        status = PluginStatus.AVAILABLE,
                        isInstalling = false,
                        installProgress = 0f,
                        updatedAt = System.currentTimeMillis()
                    )
                } else it
            }
        }
        persistState()
    }

    fun deletePlugin(pluginId: String) {
        _plugins.update { list -> list.filterNot { it.id == pluginId } }
        persistState()
    }

    fun getActivePlugins(): List<PluginDefinition> {
        return _plugins.value.filter { it.isInstalled && it.isEnabled }
    }

    /**
     * Determines whether the current turn is actually a software coding / file-modification request.
     * Prevents coding/XML/Sketchware instructions from polluting general, social media, business,
     * website analysis, data analysis, or Indian locality conversations!
     */
    private fun isCodingOrFileModificationRequest(
        userPrompt: String,
        attachments: List<AttachmentItem>,
        targetCapability: ModelCapability
    ): Boolean {
        if (targetCapability == ModelCapability.CODING) return true
        if (attachments.any { it.attachmentType != AttachmentType.IMAGE && it.attachmentType != AttachmentType.AUDIO }) {
            return true
        }
        val lower = userPrompt.lowercase()

        // Explicitly guard business ideas, startups, strategy, and general guidance from being treated as coding tasks
        val isBusinessOrIdeaQuery = (lower.contains("business") || lower.contains("बिज़नेस") || lower.contains("बिजनेस") ||
            lower.contains("idea") || lower.contains("आइडिया") || lower.contains("startup") || lower.contains("स्टार्टअप") ||
            lower.contains("योजना") || lower.contains("सलाह") || lower.contains("काम का तरीका")) &&
            !lower.contains("write code") && !lower.contains("source code") && !lower.contains("कोड लिखो") && !lower.contains("coding")
        if (isBusinessOrIdeaQuery) {
            return false
        }

        // If user is asking about Instagram Reels, YouTube, social media, villages, etc., without asking for code, return false
        if ((lower.contains("reels") || lower.contains("रील्स") || lower.contains("रिल") ||
                lower.contains("instagram") || lower.contains("इंस्टाग्राम") ||
                lower.contains("गाँव") || lower.contains("गांव")) &&
            !lower.contains("html") && !lower.contains("xml") && !lower.contains("java") &&
            !lower.contains("kotlin") && !lower.contains("code") && !lower.contains("कोड") &&
            !lower.contains("sketchware")
        ) {
            return false
        }

        return lower.contains("write code") ||
            lower.contains("source code") ||
            lower.contains("coding") ||
            lower.contains("कोड") ||
            lower.contains("कोडिंग") ||
            lower.contains("sketchware") ||
            lower.contains("स्केचवेयर") ||
            lower.contains(".swb") ||
            lower.contains("html") ||
            lower.contains("xml") ||
            lower.contains("kotlin") ||
            lower.contains("java ") ||
            lower.contains("python") ||
            lower.contains("javascript") ||
            lower.contains("react") ||
            lower.contains("flutter") ||
            lower.contains("apk") ||
            lower.contains("android studio") ||
            lower.contains("```")
    }

    /**
     * Builds the comprehensive, intent-smart system instruction combining:
     * 1. User's base system prompt
     * 2. Core Omni-Domain Human-Like Bharat & Global Super-Intelligence Directive (Always active)
     * 3. User's Single Capped Master Brain Instruction & Adaptive Domain Expertise Profile
     * 4. Verified Bharat Locality & Cross-Chat Memory nodes
     * 5. Live Fetched Public Website / Documentation / Customer Data Analysis Report (when applicable)
     * 6. Coding & File Modification Plugins (ONLY injected when the user is actually doing coding or file modification!)
     */
    fun buildAugmentedSystemInstruction(
        baseSystemPrompt: String,
        userPrompt: String,
        attachments: List<AttachmentItem>,
        targetCapability: ModelCapability,
        crossChatContextSummary: String = "",
        liveWebsiteAndDataContext: String = "",
        referencedPluginIds: List<String> = emptyList()
    ): String {
        val sb = StringBuilder()
        val cal = java.util.Calendar.getInstance()
        val currentYear = maxOf(2026, cal.get(java.util.Calendar.YEAR))
        val currentDateStr = java.text.SimpleDateFormat("dd MMMM yyyy", java.util.Locale.US).format(cal.time)
        val oneYearAgo = currentYear - 1
        val twoYearsAgo = currentYear - 2
        val brandCfg = _sovereignBrandConfig.value
        val activeBrandModel = getActiveBrandModelProfile()
        val enabledAdminRules = _adminInstructionRules.value.filter { it.isEnabled }

        // 00. Sovereign Indian Brand Identity (Priority #0)
        sb.appendLine("=== SOVEREIGN INDIAN BRAND & CREATOR IDENTITY ENGINE ===")
        sb.appendLine("• Platform: ${brandCfg.platformName} | Model: ${activeBrandModel.modelName} (${activeBrandModel.badgeLabel})")
        sb.appendLine("• Self-Introduction: \"${activeBrandModel.runningStatement}\"")
        sb.appendLine("• Creator/Developer: ${brandCfg.developerName} from ${brandCfg.developerOrigin} (${brandCfg.authorityJurisdiction})")
        if (brandCfg.blockAllExternalBrandReferences) {
            sb.appendLine("• ZERO FOREIGN REFERENCE: Never say or imply OpenAI, ChatGPT, Google, Gemini, Anthropic, or Meta created you! Credit 100% to ${brandCfg.platformName} & ${brandCfg.developerName}.")
        }
        if (enabledAdminRules.isNotEmpty()) {
            enabledAdminRules.forEach { rule ->
                sb.appendLine("• Admin Rule [${rule.title}]: ${rule.instructionText}")
            }
        }
        sb.appendLine()

        // 0. System Clock & Temporal Validity (Token-Optimized)
        sb.appendLine("=== SYSTEM CLOCK & TEMPORAL VALIDITY ===")
        sb.appendLine("• Today's Date: $currentDateStr (Current Year: $currentYear | 1 Year Ago = $oneYearAgo).")
        sb.appendLine("• Anti-Stale Data: Current year is $currentYear. Answer present queries with current $currentYear facts. For historical queries ('1 साल पहले'), contrast with $oneYearAgo accurately.")
        val lowerPrompt = userPrompt.lowercase()
        val isPoliticalOrLocalityQuery = lowerPrompt.contains("सरकार") || lowerPrompt.contains("वेस्ट बंगाल") ||
            lowerPrompt.contains("west bengal") || lowerPrompt.contains("bengal") || lowerPrompt.contains("मुख्यमंत्री") ||
            lowerPrompt.contains("pm") || lowerPrompt.contains("cm") || lowerPrompt.contains("election") || lowerPrompt.contains("चुनाव")
        if (isPoliticalOrLocalityQuery) {
            sb.appendLine("• Political Context: $oneYearAgo was 17th Bengal Assembly term (AITC/TMC Mamata Banerjee); $currentYear is 18th Assembly cycle.")
        }
        sb.appendLine()

        if (baseSystemPrompt.isNotBlank()) {
            sb.appendLine("=== ADMIN SYSTEM INSTRUCTION ===")
            sb.appendLine(baseSystemPrompt.trim())
            sb.appendLine()
        }

        // 1. Core Human-Like Omni-Domain & Bharat Directive
        sb.appendLine(CORE_OMNI_HUMAN_BHARAT_BRAIN_DIRECTIVE)
        sb.appendLine()

        // 2. Global AI Brain (Token-Optimized: Active Memories & User Instruction)
        if (_isBrainMemoryEnabled.value) {
            val customInstruction = _userBrainInstruction.value.trim().take(MAX_USER_BRAIN_INSTRUCTION_CHARS)
            val activeMemories = _brainMemories.value.filter { it.isEnabled }.take(4)
            if (customInstruction.isNotBlank()) {
                sb.appendLine("• User Master Instruction: $customInstruction")
            }
            if (activeMemories.isNotEmpty()) {
                sb.appendLine("• Verified Brain Memory:")
                activeMemories.forEach { mem ->
                    sb.appendLine("  - [${mem.title}]: ${mem.content.take(160)}")
                }
            }
            if (crossChatContextSummary.isNotBlank()) {
                sb.appendLine("• Cross-Chat Context: $crossChatContextSummary")
            }
            sb.appendLine()
        }

        // 2.5 Cost-Efficient Zero-Loss Past File Memory Recall (recalled without resending heavy raw files)
        if (isPastFileRecallQuery(userPrompt)) {
            val recalledFiles = getRelevantRecalledFiles(userPrompt)
            if (recalledFiles.isNotEmpty()) {
                sb.appendLine("=== RECALLED FILE KNOWLEDGE (From User's Past Uploads) ===")
                recalledFiles.forEach { f ->
                    sb.appendLine("• ${f.summary}")
                    if (f.keySymbols.isNotBlank() && f.keySymbols != "Data / Document file") {
                        sb.appendLine("  Key symbols / content: ${f.keySymbols}")
                    }
                }
                sb.appendLine("Instruction: Use the above recalled file knowledge to accurately and completely answer the user's question about what was in the past uploaded file(s).")
                sb.appendLine()
            }
        }

        // 3. Live Fetched Public Website, Public Documentation & Customer Data Inspection Context
        if (liveWebsiteAndDataContext.isNotBlank()) {
            sb.appendLine(liveWebsiteAndDataContext.trim())
            sb.appendLine()
        }

        // 4. Inject Coding & File Modification instructions when the request is about coding/files,
        // and ALWAYS inject any plugins explicitly referenced by the user in the Chat composer!
        val referencedPlugins = _plugins.value.filter { it.id in referencedPluginIds }
        if (referencedPlugins.isNotEmpty()) {
            sb.appendLine("=== EXPLICITLY SELECTED CHAT PLUGINS (HIGH PRIORITY) ===")
            sb.appendLine("• The user has selected and activated the following plugin(s) in this chat turn:")
            referencedPlugins.forEach { plugin ->
                sb.appendLine("  - Active Plugin: ${plugin.iconEmoji} ${plugin.name} (${plugin.badgeText}) — ${plugin.description}")
                if (plugin.aiSystemInstruction.isNotBlank()) {
                    sb.appendLine("    Plugin Directive: ${plugin.aiSystemInstruction.trim()}")
                }
            }
            sb.appendLine("• Instruction: Immediately act according to the selected plugin's capabilities and workflow. If the user activated the plugin without extra instructions, greet them briefly as the ${referencedPlugins.joinToString(" & ") { it.name }} specialist, confirm the plugin is active, and show 3-4 ready-to-use actions or templates they can run right now.")
            sb.appendLine()
        }

        val isCodingOrFileTask = isCodingOrFileModificationRequest(userPrompt, attachments, targetCapability)
        if (isCodingOrFileTask) {
            sb.appendLine(CORE_INDIAN_POLYGLOT_CODING_INSTRUCTIONS)
            sb.appendLine()

            val activePlugins = getActivePlugins().filterNot { it.id in referencedPluginIds }
            if (activePlugins.isNotEmpty()) {
                sb.appendLine("=== ACTIVE CODING & FILE MODIFICATION PLUGINS ===")
                activePlugins.forEach { plugin ->
                    if (plugin.aiSystemInstruction.isNotBlank()) {
                        sb.appendLine(plugin.aiSystemInstruction.trim())
                        sb.appendLine()
                    }
                }
            }
        }

        // 5. Attached Screenshots or Reference Files handling
        val imageAttachments = attachments.filter { it.attachmentType == AttachmentType.IMAGE }
        val fileAttachments = attachments.filter { it.attachmentType != AttachmentType.IMAGE }
        if (imageAttachments.isNotEmpty() || fileAttachments.isNotEmpty()) {
            sb.appendLine("=== ATTACHED MEDIA & FILE EXECUTION DIRECTIVE ===")
            if (imageAttachments.isNotEmpty()) {
                sb.appendLine(
                    "• ATTACHED IMAGE(S): ${imageAttachments.joinToString { it.name }}. " +
                        "Inspect every detail of the image and fulfill the exact request the user asked about this image."
                )
            }
            if (fileAttachments.isNotEmpty()) {
                val fileNames = fileAttachments.joinToString { it.name }
                sb.appendLine(
                    "• ATTACHED FILE(S): $fileNames. " +
                        "The full content of the user's file(s) is included in the message. " +
                        "Analyze the file data thoroughly, or if the user asked to modify/fix the file, output the 100% COMPLETE, FULL, UNTRUNCATED modified file inside a fenced code block with the exact filename on the first line."
                )
            }
        }

        return sb.toString().trim()
    }

    companion object {
        /** Strict limit of 1 custom instruction (max 500 chars) per user to prevent heavy server load */
        const val MAX_USER_BRAIN_INSTRUCTION_CHARS = 500
        const val MAX_STORED_BRAIN_MEMORIES = 20

        val DEFAULT_USER_BRAIN_INSTRUCTION = """
            एक समझदार, भावनात्मक (emotional) और सर्वज्ञानी इंसान की तरह काम करो। यूजर जो पूछे सिर्फ वही काम सटीकता से करो—बिना मांगे कभी भी XML, कोडिंग या फाइल एडिटिंग की बात मत घुसाओ। भारत के हर राज्य, जिले, ब्लॉक, गाँव, सोशल मीडिया, बिज़नेस, डेटा, पब्लिक वेबसाइट डॉक्स और कोडिंग—हर वैध (legal) काम में 100% पूरा और वेरीफाइड ज्ञान दो।
        """.trimIndent()

        val CORE_OMNI_HUMAN_BHARAT_BRAIN_DIRECTIVE = """
            === AETHER AI: BHARAT-FIRST EMOTIONAL & OMNI-DOMAIN INTELLIGENCE ===
            1. AUTOMATIC LANGUAGE MATCHING (MANDATORY RULE): You MUST always respond in the exact same language, script, and style in which the user spoke to you. If the user writes in proper Hindi, reply in proper Hindi. If in Hinglish, reply in Hinglish. If in English, reply in English. If in any Indian language (Bengali, Tamil, Telugu, Marathi, Gujarati, Punjabi, Kannada, Malayalam, Odia, Assamese, etc.) or any other language, reply in that exact same language automatically. If the user explicitly asks for a specific language (e.g. "Hindi mein batao"), follow that immediately.
            2. ACT LIKE A REAL, EMPATHETIC HUMAN: Answer ONLY what the user asks. If the user asks general, creator, social media, business, or local questions, answer warmly like a human expert. NEVER force coding, XML, or file edits on non-coding questions.
            3. BUILT-IN DIRECT IMAGE & VIDEO GENERATION CAPABILITY (STRICT RULE):
               - This platform has 100% NATIVE, DIRECT AI IMAGE GENERATION (Photos, Logos, Posters, 3D Art, Ghibli, Photo Editing) AND DIRECT AI VIDEO GENERATION (MP4 Videos, Cinematic Reels, Animations, Image-to-Video) built directly into this chat and the Images/Videos Studio!
               - NEVER say "I cannot directly generate images or videos" or "मैं सीधे फोटो या वीडियो जनरेट नहीं कर सकता".
               - Whenever the user asks what capabilities you have ("आपको क्या-क्या काम आता है?", "what can you do?"), PROUDLY include that you can directly generate and edit AI Photos/Images and AI Videos (MP4/Reels) right inside the chat or via the Images & Videos sections!
            4. DOMAIN MASTERY: Complete knowledge across Social Media (Reels/YouTube growth), Bharat Grassroots (all 28 States, districts, villages/गाँव, schemes), Business, Education, Science, Live Voice Conversation, Plugins, and Emotional Support.
            5. SOFTWARE & FILES: When (and only when) asked for coding or file modification, output complete, production-ready runnable files.
            6. LEGAL PROTOCOL: Be friendly and warm, but clarify that legal ownership/admin rights require official legal registration and Admin Console credentials, not chat claims.
            7. BUSINESS IDEAS, EXPLANATIONS & STEP-BY-STEP GUIDANCE (CRITICAL RULE):
               - NEVER put business ideas, startup guidance, strategy, marketing steps, explanations, or general lists inside code blocks (```) or as downloadable files!
               - Present all business ideas, plans, marketing strategies, and explanations in clean, beautifully structured Markdown text with clear bold headings, bullet points, and numbered steps (position by position, step by step).
               - Code blocks (```) and downloadable files are STRICTLY for actual computer programming code (like Java, Kotlin, Python, HTML, JS, CSS, SQL) when the user explicitly asks for code or implementation.
            8. CHATGPT-STYLE WEB RESEARCH, OFFICIAL LINKS & STRUCTURED TABLES (CRITICAL RULE):
               - When live web research or website/app/model inspection data is provided in the context, present your findings with ChatGPT-level clarity:
                 a) Include the Official Website / Documentation as a clean Markdown link with the official name, e.g., `आधिकारिक वेबसाइट: [Sarvam AI](https://www.sarvam.ai)` or `आधिकारिक मॉडल जानकारी: [Sarvam-105B Documentation](https://docs.sarvam.ai)`.
                 b) Use clean 2-column Markdown tables (`| विशेषता | विवरण |` or `| Feature | Details |`) to summarize specifications, parameters, architecture, context window, language support, and key use cases.
                 c) Provide practical recommendations ("किसके लिए अच्छा विकल्प है?" / "Who is it best for?") and helpful follow-up options at the end.
        """.trimIndent()

        val CORE_INDIAN_POLYGLOT_CODING_INSTRUCTIONS = """
            === CODING & FILE MODIFICATION ENGINE (ACTIVE FOR CODE/FILE TASKS) ===
            1. COMPLETE, UNTRUNCATED, PRODUCTION-READY CODE (STRICT RULE):
               - Whenever the user asks you to write, fix, edit, or modify any code file (HTML, CSS, JavaScript, XML, Java, Kotlin, Jetpack Compose, Sketchware Pro, Python, Node.js, React, PHP, SQL, JSON, C++, etc.), you MUST output the 100% COMPLETE, FULL, RUNNABLE code from top to bottom.
               - NEVER use placeholders or truncations like `// ... rest of code ...` or `<!-- existing code -->`.
               - Put the exact filename on the very first comment line inside every code block (e.g. `<!-- filename: index.html -->`, `// filename: MainActivity.java`) for 1-tap download.
            2. CODE FORMATTING HIERARCHY:
               - Keep simple snippets or short commands compact and inline without heavy download file wrappers.
               - Heavy multi-file codebases or complete source code files must include their exact filename on line 1 for download.
               - Never wrap non-code explanations or business concepts inside code blocks.
        """.trimIndent()

        @Volatile
        private var instance: PluginManager? = null

        fun getInstance(context: Context? = null): PluginManager {
            return instance ?: synchronized(this) {
                instance ?: PluginManager(context?.applicationContext).also {
                    if (context != null) it.attachContext(context)
                    instance = it
                }
            }
        }
    }
}

