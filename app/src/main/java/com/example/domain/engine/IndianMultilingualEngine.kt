package com.example.domain.engine

import java.util.Locale

data class IndianLanguageProfile(
    val code: String,
    val nameEnglish: String,
    val nameNative: String,
    val regionAndDialects: String,
    val isRomanizedPhonetic: Boolean = false
)

/**
 * Lightweight language and intent helper utilities.
 * Does NOT inject any promotional text, template responses, or system headers.
 */
object IndianMultilingualEngine {

    val supportedIndianLanguages: List<IndianLanguageProfile> = listOf(
        IndianLanguageProfile("en-IN", "English", "English", "Standard"),
        IndianLanguageProfile("hi-IN", "Hindi", "हिन्दी", "Standard"),
        IndianLanguageProfile("hi-LATN", "Hinglish", "Hinglish", "Romanized Hindi", isRomanizedPhonetic = true),
        IndianLanguageProfile("bn-IN", "Bengali", "বাংলা", "Standard"),
        IndianLanguageProfile("bn-LATN", "Banglish", "Banglish", "Romanized Bengali", isRomanizedPhonetic = true)
    )

    fun detectLanguageProfile(prompt: String): IndianLanguageProfile {
        val trimmed = prompt.trim()
        for (ch in trimmed) {
            when (ch.code) {
                in 0x0980..0x09FF -> return supportedIndianLanguages.first { it.code == "bn-IN" }
                in 0x0900..0x097F -> return supportedIndianLanguages.first { it.code == "hi-IN" }
            }
        }
        return supportedIndianLanguages.first()
    }

    fun isMultilingualVideoRequest(lower: String): Boolean {
        val videoNouns = listOf("video", "वीडियो", "ভিডিও")
        if (videoNouns.none { lower.contains(it) }) return false
        val actionVerbs = listOf("create a video", "generate a video", "make a video", "video banao", "वीडियो बनाओ", "ভিডিও বানাও", "video baniya dao")
        return actionVerbs.any { lower.contains(it) }
    }

    fun isMultilingualImageEditRequest(lower: String, hasReferenceImage: Boolean): Boolean {
        if (!hasReferenceImage) return false
        val editMarkers = listOf(
            "remove background", "change background", "edit this image", "modify this image"
        )
        return editMarkers.any { lower.contains(it) }
    }

    fun isMultilingualImageRequest(lower: String): Boolean {
        val explicitImagePhrases = listOf(
            "create an image", "generate an image", "create a photo", "generate a photo",
            "draw a ", "photo banao", "image banao", "फोटो बनाओ", "इमेज बनाओ",
            "chobi baniya dao", "ছবি বানিয়ে দাও", "একটা ছবি বানাও"
        )
        return explicitImagePhrases.any { lower.contains(it) }
    }

    fun isMultilingualCodingRequest(lower: String): Boolean {
        val explicitCodingPhrases = listOf(
            "write code", "write a function", "fix this code", "debug this",
            "kotlin code", "java code", "python script", "html code"
        )
        return explicitCodingPhrases.any { lower.contains(it) }
    }
}
