package com.example.domain.engine

import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ChatGenerationMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.TaskIntentType
import java.util.Locale

data class DetectedTaskIntent(
    val intentType: TaskIntentType,
    val primaryPrompt: String,
    val videoDurationSeconds: Int = 5,
    val aspectRatio: String = "1:1",
    val videoStyle: String = "Cinematic 4K",
    val cameraMotion: String = "Smooth dynamic camera glide with 24fps motion coherence",
    val isImageToVideo: Boolean = false,
    val sourceImageBase64: String? = null,
    val sourceImagePrompt: String? = null,
    val isImageEditing: Boolean = false,
    val editInstruction: String? = null,
    val codingLanguage: String? = null,
    val frameworkOrTopic: String? = null
)

/**
 * Intelligent Unified Natural-Language AI Routing Engine.
 *
 * Automatically detects user intent, extracts parameters (aspect ratio, duration,
 * visual styles, camera motion, coding language), and strips conversational fluff
 * without requiring slash commands like `/image` or `/video`.
 */
object IntentRoutingEngine {

    fun detectIntent(
        rawPrompt: String,
        attachments: List<AttachmentItem> = emptyList()
    ): DetectedTaskIntent = analyzeIntent(rawPrompt, attachments, emptyList(), ChatGenerationMode.AUTO)

    fun analyzeIntent(
        rawPrompt: String,
        attachments: List<AttachmentItem>,
        history: List<ChatMessage> = emptyList(),
        forcedMode: ChatGenerationMode = ChatGenerationMode.AUTO
    ): DetectedTaskIntent {
        val trimmed = rawPrompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        // Explicit Negative Constraints Override (e.g. "do not generate", "dont generate", "no image", "only explain", "without generating", "mat banao")
        val hasNegativeConstraint = lower.contains("do not generate") ||
            lower.contains("don't generate") ||
            lower.contains("dont generate") ||
            lower.contains("do not create") ||
            lower.contains("dont create") ||
            lower.contains("no image") ||
            lower.contains("no video") ||
            lower.contains("without generating") ||
            lower.contains("without image") ||
            lower.contains("mat banao") ||
            lower.contains("mat generate") ||
            lower.contains("sirf explain") ||
            lower.contains("only explain") ||
            lower.contains("just explain") ||
            lower.contains("do not make") ||
            lower.contains("dont make") ||
            lower.contains("without executing") ||
            lower.contains("analyze these instructions") ||
            lower.contains("analyze the prompt") ||
            lower.contains("but do not generate") ||
            lower.contains("without generating an image")

        if (hasNegativeConstraint) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.TEXT,
                primaryPrompt = trimmed
            )
        }

        // Informational queries, announcements, explanations must route to text
        if (isInformationalQuery(lower) ||
            lower.contains("announcement") ||
            lower.contains("fallback mode") ||
            lower.contains("explaining") ||
            lower.contains("explanation") ||
            lower.contains("release notes") ||
            lower.contains("documentation") ||
            lower.contains(" zapupi ")
        ) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.TEXT,
                primaryPrompt = trimmed
            )
        }

        // Find recent image in attachments or conversation history for reference image / editing / image-to-video
        val attachedImage = attachments.firstOrNull { it.attachmentType == AttachmentType.IMAGE && !it.base64Data.isNullOrBlank() }
        val lastGeneratedImageMsg = history.lastOrNull { !it.generatedImageUrl.isNullOrBlank() }
        val referenceImageBase64 = attachedImage?.base64Data ?: lastGeneratedImageMsg?.generatedImageUrl
        val referenceImagePrompt = attachedImage?.name ?: lastGeneratedImageMsg?.generatedImagePrompt ?: lastGeneratedImageMsg?.content

        // Separate code attachments from general document attachments
        val hasCodeAttachment = attachments.any {
            it.attachmentType == AttachmentType.CODE ||
                it.name.lowercase(Locale.ROOT).let { n ->
                    n.endsWith(".kt") || n.endsWith(".py") || n.endsWith(".java") || n.endsWith(".js") ||
                        n.endsWith(".ts") || n.endsWith(".html") || n.endsWith(".css") || n.endsWith(".sql") ||
                        n.endsWith(".swb") || n.endsWith(".c") || n.endsWith(".cpp") || n.endsWith(".rs") ||
                        n.endsWith(".go") || n.endsWith(".dart") || n.endsWith(".php") || n.endsWith(".swift")
                }
        }

        val hasDocumentOrDataAttachment = attachments.any {
            it.attachmentType in listOf(AttachmentType.FILE, AttachmentType.CSV, AttachmentType.TXT, AttachmentType.JSON) ||
                it.name.lowercase(Locale.ROOT).let { n ->
                    n.endsWith(".pdf") || n.endsWith(".csv") || n.endsWith(".xlsx") || n.endsWith(".xls") ||
                        n.endsWith(".txt") || n.endsWith(".json") || n.endsWith(".doc") || n.endsWith(".docx") ||
                        n.endsWith(".log") || n.endsWith(".xml") || n.endsWith(".yaml") || n.endsWith(".yml") ||
                        n.endsWith(".zip")
                }
        }

        val durationSeconds = extractDurationSeconds(lower)
        val imageAspectRatio = extractAspectRatio(lower, defaultRatio = "1:1")
        val videoAspectRatio = extractAspectRatio(lower, defaultRatio = "16:9")
        val style = extractVisualOrVideoStyle(lower)
        val motion = extractCameraMotion(lower)
        val cleanedVisualPrompt = cleanVisualPrompt(trimmed)

        // 0. Handle Explicit Mode Selection from Composer Toolbar (if any)
        when (forcedMode) {
            ChatGenerationMode.VIDEO -> {
                val hasRef = !referenceImageBase64.isNullOrBlank() && (attachedImage != null || lower.contains("this") || lower.contains("इस") || lower.contains("photo") || lower.contains("image") || lower.contains("फोटो") || lower.contains("chobi") || lower.contains("ছবি"))
                val useRef = attachedImage != null || hasRef
                return DetectedTaskIntent(
                    intentType = if (useRef && !referenceImageBase64.isNullOrBlank()) TaskIntentType.IMAGE_TO_VIDEO else TaskIntentType.VIDEO_GENERATION,
                    primaryPrompt = cleanedVisualPrompt,
                    videoDurationSeconds = durationSeconds,
                    aspectRatio = videoAspectRatio,
                    videoStyle = style,
                    cameraMotion = motion,
                    isImageToVideo = useRef && !referenceImageBase64.isNullOrBlank(),
                    sourceImageBase64 = if (useRef) referenceImageBase64 else null,
                    sourceImagePrompt = if (useRef) referenceImagePrompt else null
                )
            }
            ChatGenerationMode.IMAGE -> {
                val hasDirectAttachment = attachedImage != null
                return if (hasDirectAttachment) {
                    DetectedTaskIntent(
                        intentType = TaskIntentType.IMAGE_EDITING,
                        primaryPrompt = cleanedVisualPrompt,
                        aspectRatio = imageAspectRatio,
                        videoStyle = style,
                        isImageEditing = true,
                        editInstruction = trimmed,
                        sourceImageBase64 = attachedImage?.base64Data,
                        sourceImagePrompt = attachedImage?.name ?: trimmed
                    )
                } else {
                    DetectedTaskIntent(
                        intentType = TaskIntentType.IMAGE_GENERATION,
                        primaryPrompt = cleanedVisualPrompt,
                        aspectRatio = imageAspectRatio,
                        videoStyle = style,
                        sourceImageBase64 = null
                    )
                }
            }
            ChatGenerationMode.CODE, ChatGenerationMode.CODE_PREVIEW -> {
                return DetectedTaskIntent(
                    intentType = TaskIntentType.CODING,
                    primaryPrompt = trimmed,
                    codingLanguage = detectCodeLanguage(lower),
                    frameworkOrTopic = extractFramework(lower)
                )
            }
            ChatGenerationMode.AUTO -> {
                // Proceed to Natural Language intent detection below
            }
        }

        // 1. Slash command overrides
        if (lower.startsWith("/video") || lower.startsWith("/animate")) {
            val isImgToVid = !referenceImageBase64.isNullOrBlank()
            return DetectedTaskIntent(
                intentType = if (isImgToVid) TaskIntentType.IMAGE_TO_VIDEO else TaskIntentType.VIDEO_GENERATION,
                primaryPrompt = cleanedVisualPrompt,
                videoDurationSeconds = durationSeconds,
                aspectRatio = videoAspectRatio,
                videoStyle = style,
                cameraMotion = motion,
                isImageToVideo = isImgToVid,
                sourceImageBase64 = if (isImgToVid) referenceImageBase64 else null,
                sourceImagePrompt = if (isImgToVid) referenceImagePrompt else null
            )
        }
        if (lower.startsWith("/image") || lower.startsWith("/img") || lower.startsWith("/photo") || lower.startsWith("/draw") || lower.startsWith("/paint")) {
            val isEdit = attachedImage != null
            return DetectedTaskIntent(
                intentType = if (isEdit) TaskIntentType.IMAGE_EDITING else TaskIntentType.IMAGE_GENERATION,
                primaryPrompt = cleanedVisualPrompt,
                aspectRatio = imageAspectRatio,
                videoStyle = style,
                isImageEditing = isEdit,
                editInstruction = if (isEdit) trimmed else null,
                sourceImageBase64 = attachedImage?.base64Data,
                sourceImagePrompt = attachedImage?.name
            )
        }
        if (lower.startsWith("/code") || lower.startsWith("/fix")) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.CODING,
                primaryPrompt = trimmed,
                codingLanguage = detectCodeLanguage(lower),
                frameworkOrTopic = extractFramework(lower)
            )
        }

        // 2. Video Generation / Image-to-Video Detection
        val isExplicitVideo = isNaturalVideoRequest(lower)
        if (isExplicitVideo) {
            val isImgToVid = (!referenceImageBase64.isNullOrBlank()) && (
                attachedImage != null ||
                    lower.contains("this image") ||
                    lower.contains("this photo") ||
                    lower.contains("reference") ||
                    lower.contains("is photo") ||
                    lower.contains("is image") ||
                    lower.contains("ei chobi") ||
                    lower.contains("chobi theke") ||
                    lower.contains("এই ছবি") ||
                    lower.contains("इस फोटो") ||
                    lower.contains("इस इमेज") ||
                    lower.contains("रेफरेंस") ||
                    lower.contains("animate") ||
                    lower.contains("turn this") ||
                    lower.contains("turn it") ||
                    lower.contains("from this")
            )
            return DetectedTaskIntent(
                intentType = if (isImgToVid) TaskIntentType.IMAGE_TO_VIDEO else TaskIntentType.VIDEO_GENERATION,
                primaryPrompt = cleanedVisualPrompt,
                videoDurationSeconds = durationSeconds,
                aspectRatio = videoAspectRatio,
                videoStyle = style,
                cameraMotion = motion,
                isImageToVideo = isImgToVid,
                sourceImageBase64 = if (isImgToVid) referenceImageBase64 else null,
                sourceImagePrompt = if (isImgToVid) referenceImagePrompt else null
            )
        }

        // 3. Image Editing / Transformation Detection
        val isImageEdit = isNaturalImageEditRequest(lower, attachedImage != null || !referenceImageBase64.isNullOrBlank())
        if (isImageEdit) {
            val srcB64 = attachedImage?.base64Data ?: referenceImageBase64
            val srcPrompt = attachedImage?.name ?: referenceImagePrompt
            return DetectedTaskIntent(
                intentType = TaskIntentType.IMAGE_EDITING,
                primaryPrompt = cleanedVisualPrompt,
                aspectRatio = imageAspectRatio,
                videoStyle = style,
                isImageEditing = true,
                editInstruction = trimmed,
                sourceImageBase64 = srcB64,
                sourceImagePrompt = srcPrompt
            )
        }

        // 4. Image Generation Detection
        val isImageGen = isNaturalImageGenerationRequest(lower)
        if (isImageGen) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.IMAGE_GENERATION,
                primaryPrompt = cleanedVisualPrompt,
                aspectRatio = imageAspectRatio,
                videoStyle = style,
                sourceImageBase64 = null
            )
        }

        // 5. Coding & Software Development Detection
        val isCoding = hasCodeAttachment || isNaturalCodingRequest(lower)
        if (isCoding) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.CODING,
                primaryPrompt = trimmed,
                codingLanguage = detectCodeLanguage(lower),
                frameworkOrTopic = extractFramework(lower)
            )
        }

        // 6. File & Document Analysis / Multimodal Vision Understanding
        val isAnalysis = hasDocumentOrDataAttachment || isFileOrDocumentAnalysisRequest(lower, attachments)
        if (isAnalysis) {
            return DetectedTaskIntent(
                intentType = TaskIntentType.ANALYSIS,
                primaryPrompt = trimmed
            )
        }

        // 7. General Text Conversation / Reasoning / Web Search
        return DetectedTaskIntent(
            intentType = TaskIntentType.TEXT,
            primaryPrompt = trimmed
        )
    }

    fun isNaturalVideoRequest(lower: String): Boolean {
        if (lower.contains("prompt") || lower.contains("प्रॉम्प्ट") || lower.contains("analyze") || lower.contains("analysis")) return false
        val videoKeywords = listOf(
            "video", "reel", "animation", "clip", "footage", "timelapse", "trailer", "short film",
            "cinematic scene", "drone footage", "sweeping crane shot", "movie scene", "motion graphic",
            "animate", "cinematic", "shot", "film",
            "वीडियो", "रील", "एनिमेशन", "ভিডিও"
        )
        return videoKeywords.any { lower.contains(it) }
    }

    fun isNaturalImageEditRequest(lower: String, hasReferenceImage: Boolean): Boolean {
        // If the user is asking a question, analysis, or ideas about the image rather than commanding an edit, return false!
        if (lower.contains("kya kya") || lower.contains("kya hai") || lower.contains("what is") ||
            lower.contains("data hai") || lower.contains("kaise") || lower.contains("idea") ||
            lower.contains("bata") || lower.contains("explain") || lower.contains("analyze") ||
            lower.contains("kya") || lower.contains("how") || lower.contains("tell") ||
            lower.contains("kya likha hai") || lower.contains("kya hai isme")
        ) {
            return false
        }

        val editKeywords = listOf(
            "remove background", "remove the background", "background remove", "bg remove",
            "transparent background", "white background", "change background", "change the background",
            "replace background", "make background", "edit image", "edit photo", "edit this photo",
            "edit this image", "modify this image", "modify this photo", "restyle this",
            "inpaint", "recolor", "retouch", "upscale", "enhance photo", "make it look like",
            "turn this photo into", "turn this image into", "make this image", "make this photo",
            "make the sky", "change sky", "make it anime", "convert to anime", "ghibli style",
            "फोटो एडिट", "इमेज एडिट", "बैकग्राउंड हटाओ", "बैकग्राउंड बदलो", "फोटो बदलो"
        )
        if (editKeywords.any { lower.contains(it) }) return true

        if (hasReferenceImage) {
            val conditionalEditPhrases = listOf(
                "make it", "change it", "turn it into", "edit it", "modify it",
                "is photo ko", "is image ko", "इस फोटो को", "इस इमेज को", "इस तस्वीर को"
            )
            return conditionalEditPhrases.any { lower.contains(it) }
        }
        return false
    }

    fun isNaturalImageGenerationRequest(lower: String): Boolean {
        if (isNaturalVideoRequest(lower) || isNaturalCodingRequest(lower)) return false
        if (isInformationalQuery(lower)) return false
        if (lower.contains("prompt") || lower.contains("प्रॉम्प्ट") || lower.contains("analyze") || lower.contains("analysis")) return false

        // Broad natural visual design, logo, artwork, and photo prompt keywords
        val visualDesignKeywords = listOf(
            "logo", "poster", "banner", "avatar", "sticker", "wallpaper", "portrait", "artwork",
            "illustration", "drawing", "painting", "sketch", "render", "photo", "image", "picture",
            "esports", "tournament", "mascot", "tiger", "dragon", "warrior", "anime", "cyberpunk",
            "4k", "8k", "hd", "photorealistic", "hyperrealistic", "dslr", "bokeh", "studio lighting",
            "cinematic lighting", "octane", "unreal engine", "drawing of", "painting of", "photo of",
            "image of", "logo of", "poster for", "design of", "फोटो", "इमेज", "तस्वीर", "लोगो", "पोस्टर", "चित्र"
        )
        return visualDesignKeywords.any { lower.contains(it) }
    }

    fun isNaturalCodingRequest(lower: String): Boolean {
        // Exclude social media video/photo editing keywords unless accompanied by explicit code terms
        if (lower.contains("reels") || lower.contains("रील्स") || lower.contains("instagram") ||
            lower.contains("video edit") || lower.contains("वीडियो एडिट")
        ) {
            val hasExplicitCodeTerm = lower.contains("html") || lower.contains("xml") ||
                lower.contains("java") || lower.contains("kotlin") || lower.contains("python") ||
                lower.contains("code") || lower.contains("कोड")
            if (!hasExplicitCodeTerm) return false
        }

        val codeActions = listOf(
            "write code", "source code", "coding", "write a function", "write a script",
            "write a program", "implement a", "fix code", "fix this code", "fix the bug",
            "debug", "refactor", "create a component", "build an api", "write a query",
            "write a class", "python script", "kotlin code", "flutter code", "react component",
            "compose screen", "tailwind css", "html and css", "landing page code", "rest api in",
            "sql query for", "dockerfile", "regex for", "regex pattern", "sketchware", "more block",
            "addsourcedirectly", "कोड लिखो", "कोडिंग"
        )
        if (codeActions.any { lower.contains(it) }) return true

        val codeLangs = listOf(
            "kotlin", "python", "javascript", "typescript", "flutter", "dart", "react",
            "java ", "c++", "rust ", "golang", "go lang", "sql", "html", "css", "swift", "php"
        )
        val codeVerbs = listOf("write", "code", "implement", "create", "build", "debug", "fix", "refactor")
        val hasVerb = codeVerbs.any { lower.contains(it) }
        val hasLang = codeLangs.any { lower.contains(it) }

        return (hasVerb && hasLang) || lower.contains("```")
    }

    fun isFileOrDocumentAnalysisRequest(lower: String, attachments: List<AttachmentItem>): Boolean {
        if (attachments.any { it.attachmentType == AttachmentType.IMAGE }) {
            // If image is attached without edit intent, treat as vision analysis
            return true
        }
        val hasDocAttachment = attachments.any {
            it.attachmentType in listOf(AttachmentType.FILE, AttachmentType.CSV, AttachmentType.TXT, AttachmentType.JSON, AttachmentType.CODE)
        }
        if (hasDocAttachment) return true

        val docPhrases = listOf(
            "analyze this", "summarize this document", "summarize this pdf", "explain this file",
            "read this document", "read this file", "extract table", "parse this data",
            "what does this file say", "document summary", "इस फ़ाइल को", "इस डॉक्यूमेंट को"
        )
        return docPhrases.any { lower.contains(it) }
    }

    fun cleanVisualPrompt(rawPrompt: String): String {
        var text = rawPrompt.trim()

        // 1. Remove slash commands
        text = text.replace(Regex("^/(image|img|photo|draw|paint|video|animate)\\s+", RegexOption.IGNORE_CASE), "")

        // 2. Remove politeness and conversational starters (English, Hindi, Bengali)
        val requestStarters = listOf(
            Regex("^(can you|could you|would you|will you|please|kindly|i want you to|i want an?|help me|i need an?|just)\\s+", RegexOption.IGNORE_CASE),
            Regex("^(mujhe|mere liye|humein|amake|ek|akta|ekta|kripya|please)\\s+", RegexOption.IGNORE_CASE)
        )
        for (pat in requestStarters) {
            text = text.replace(pat, "")
        }

        // 3. Clean aspect ratio and duration technical markers early so that words like "10s" don't break action verbs
        val technicalSpecs = listOf(
            Regex("(?:in|with|aspect ratio:?|ratio:?|--ar)\\s*(?:16:9|9:16|1:1|4:3|3:4|2:3|3:2)\\s*(?:aspect ratio|ratio)?", RegexOption.IGNORE_CASE),
            Regex("(?:16:9|9:16|1:1|4:3|3:4|2:3|3:2)\\s*(?:aspect ratio|ratio)", RegexOption.IGNORE_CASE),
            Regex("(?:in|with)?\\s*(?:widescreen|portrait|vertical|landscape|square)\\s*(?:aspect ratio|ratio|format|mode)?", RegexOption.IGNORE_CASE),
            Regex("(?:duration:?|length:?|for)?\\s*\\d+\\s*(?:seconds?|secs?|s)\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(?:in|at)?\\s*(?:480p|720p|1080p|4k|hd|uhd)\\s*(?:resolution)?\\b", RegexOption.IGNORE_CASE)
        )
        for (pat in technicalSpecs) {
            text = text.replace(pat, " ")
        }
        text = text.replace(Regex("\\s+"), " ").trim()

        // 4. Remove action verbs + media nouns
        val actionStarters = listOf(
            Regex("^(generate|create|make|draw|paint|render|design|illustrate|sketch|produce|craft|animate)?\\s*(a|an|the|some)?\\s*(realistic|photorealistic|cinematic|4k|8k|hd|3d|high resolution)?\\s*(image|images|photo|photos|picture|pictures|portrait|wallpaper|illustration|artwork|visual|render|logo|drawing|painting|sketch|video|clip|animation|movie|trailer|reel)\\s*(of|showing|depicting|with|featuring)?\\s*", RegexOption.IGNORE_CASE),
            Regex("^(ek|akta|ekta)?\\s*(photo|image|tasveer|picture|chobi|video|reel|clip)?\\s*(banao|bana do|banado|banaye|baniye|baniya dao|bania dao|bana de|generate karo|generate kar do|banake do)\\s*(jisme|with|showing|of)?\\s*", RegexOption.IGNORE_CASE),
            Regex("^(फोटो|इमेज|तस्वीर|चित्र|लोगो|वीडियो|रील)?\\s*(बनाओ|बना दो|बनाइए|बना दे|जनरेट करो|तैयार करो)\\s*", RegexOption.IGNORE_CASE)
        )
        for (pat in actionStarters) {
            text = text.replace(pat, "")
        }

        // Clean leftover "video of ", "image of ", "photo of "
        text = text.replace(Regex("^(video|image|photo|picture|clip)\\s+of\\s+", RegexOption.IGNORE_CASE), "")

        // 5. Clean leading article if left over
        text = text.replace(Regex("^(a|an|the)\\s+", RegexOption.IGNORE_CASE), "")

        // 6. Clean punctuation and multiple whitespace
        text = text.replace(Regex("\\s+"), " ")
            .replace(Regex("^[,;:\\-\\s]+"), "")
            .replace(Regex("[,;:\\-\\s]+$"), "")
            .trim()

        return text.ifBlank { rawPrompt.trim() }
    }

    fun extractDurationSeconds(lower: String): Int {
        val secondsMatch = Regex("(\\d+)\\s*(?:second|seconds|sec|s)\\b").find(lower)
        if (secondsMatch != null) {
            val num = secondsMatch.groupValues[1].toIntOrNull() ?: 5
            return num.coerceIn(3, 30)
        }
        return 5
    }

    fun extractAspectRatio(lower: String, defaultRatio: String = "1:1"): String {
        return when {
            lower.contains("9:16") || lower.contains("vertical") || lower.contains("portrait") ||
                lower.contains("story") || lower.contains("reel") || lower.contains("tiktok") || lower.contains("shorts") ||
                lower.contains("medium-length") || lower.contains("full body") || lower.contains("full-body") ||
                lower.contains("standing") || lower.contains("posing outdoors") -> "9:16"
            lower.contains("16:9") || lower.contains("widescreen") || lower.contains("landscape") ||
                lower.contains("cinematic") || lower.contains("youtube") || lower.contains("wallpaper") || lower.contains("banner") -> "16:9"
            lower.contains("1:1") || lower.contains("square") || lower.contains("instagram post") ||
                lower.contains("avatar") || lower.contains("logo") || lower.contains("dp") || lower.contains("icon") -> "1:1"
            lower.contains("4:3") -> "4:3"
            lower.contains("3:4") -> "3:4"
            lower.contains("2:3") -> "2:3"
            lower.contains("3:2") -> "3:2"
            else -> defaultRatio
        }
    }

    fun extractVisualOrVideoStyle(lower: String): String {
        return when {
            lower.contains("cinematic") -> "Cinematic 4K Ultra-HD"
            lower.contains("anime") || lower.contains("ghibli") || lower.contains("manga") -> "Anime Aesthetic Studio"
            lower.contains("photorealistic") || lower.contains("realistic") || lower.contains("real life") -> "Photorealistic 8K"
            lower.contains("3d render") || lower.contains("unreal engine") || lower.contains("octane") -> "3D Unreal Engine 5 Render"
            lower.contains("cyberpunk") || lower.contains("neon") -> "Cyberpunk Neon Glow"
            lower.contains("minimalist") || lower.contains("flat") || lower.contains("clean logo") -> "Minimalist Vector Brand"
            lower.contains("commercial") || lower.contains("product") -> "Commercial Studio Product Lighting"
            else -> "Cinematic 4K"
        }
    }

    fun extractCameraMotion(lower: String): String {
        return when {
            lower.contains("drone") || lower.contains("aerial") -> "Dynamic cinematic aerial drone sweep"
            lower.contains("pan") || lower.contains("horizontal") -> "Smooth 24fps horizontal tracking pan"
            lower.contains("zoom") || lower.contains("close up") -> "Slow dynamic push-in zoom"
            lower.contains("orbit") || lower.contains("360") -> "360-degree rotational orbit motion"
            lower.contains("first person") || lower.contains("fpv") -> "FPV fluid motion tracking"
            else -> "Smooth cinematic forward tracking glide"
        }
    }

    fun detectCodeLanguage(lower: String): String {
        return when {
            lower.contains("flutter") || lower.contains("dart") -> "Flutter (Dart)"
            lower.contains("compose") || lower.contains("kotlin") || lower.contains("android") -> "Kotlin / Jetpack Compose"
            lower.contains("java") -> "Java (Android)"
            lower.contains("react") || lower.contains("nextjs") || lower.contains("next.js") -> "React / Next.js (TypeScript)"
            lower.contains("python") || lower.contains("django") || lower.contains("fastapi") -> "Python"
            lower.contains("sql") || lower.contains("postgres") || lower.contains("database") -> "SQL / PostgreSQL"
            lower.contains("firebase") || lower.contains("firestore") -> "Firebase / Firestore Rules"
            lower.contains("supabase") -> "Supabase / PostgreSQL"
            lower.contains("javascript") || lower.contains("js") || lower.contains("node") -> "JavaScript / Node.js"
            lower.contains("typescript") || lower.contains("ts") -> "TypeScript"
            lower.contains("html") || lower.contains("css") || lower.contains("tailwind") -> "HTML5 / Tailwind CSS"
            lower.contains("rust") -> "Rust"
            lower.contains("golang") || lower.contains("go lang") -> "Go"
            lower.contains("c++") || lower.contains("cpp") -> "C++"
            else -> "Kotlin / Jetpack Compose"
        }
    }

    fun extractFramework(lower: String): String {
        return when {
            lower.contains("flutter") -> "Flutter Framework"
            lower.contains("compose") -> "Jetpack Compose M3"
            lower.contains("firebase") -> "Firebase SDK"
            lower.contains("supabase") -> "Supabase Database"
            lower.contains("react") -> "React.js"
            lower.contains("tailwind") -> "Tailwind CSS"
            lower.contains("fastapi") -> "FastAPI"
            lower.contains("django") -> "Django"
            else -> "Modern Android / Web"
        }
    }

    fun isInformationalQuery(lower: String): Boolean {
        val infoPatterns = listOf(
            "explain ", "explain how", "how does ", "how do ", "how to ",
            "what is ", "what are ", "what types of ", "what kind of ",
            "tell me about ", "describe how ", "can you explain ",
            "difference between ", "guide to ", "tips for ", "history of ",
            "kya hota hai", "kaise kaam karta hai", "kise kehte hain",
            "kaise banta hai", "kaise banate hain", "ki bhabe kaj kore"
        )
        return infoPatterns.any { lower.startsWith(it) || lower.contains(" $it") } ||
            lower.contains("how image generation works") ||
            lower.contains("how video generation works") ||
            lower.contains("how it works") ||
            lower.contains("types of video") ||
            lower.contains("types of image") ||
            lower.contains("what can you create") ||
            lower.contains("what can you do") ||
            lower.contains("how do you generate")
    }

    fun isAmbiguousMediaPrompt(prompt: String): Boolean {
        val lower = prompt.trim().lowercase(Locale.ROOT)
        val stripped = lower
            .replace(Regex("^(can you|could you|please|will you|would you|just|kindly|ek|akta|ekta|mujhe|mere liye|amake)\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(generate|create|make|draw|render|produce|banao|bana do|banado|banaye|baniye|baniya dao|bania dao)\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(for me|please|something|kuch|kichu)\\b", RegexOption.IGNORE_CASE), "")
            .trim()
        return stripped.isBlank() || stripped in listOf(
            "an image", "a photo", "a picture", "image", "photo", "pic", "picture",
            "a video", "video", "a clip", "clip", "an animation", "animation", "reel",
            "ek photo", "ek video", "photo banao", "video banao", "kuch bhi", "anything"
        )
    }
}
