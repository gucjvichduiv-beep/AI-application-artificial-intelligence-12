package com.example.ui.components

import com.example.domain.download.DownloadedFileManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AetherCyan80
import com.example.ui.theme.AetherEmerald80
import com.example.ui.theme.AetherIndigo80
import com.example.ui.theme.CodeBlockBackground
import com.example.ui.theme.CodeBlockBorder
import com.example.ui.theme.JetBrainsMonoFamily

private sealed class MarkdownSegment {
    data class TextBlock(val lines: List<String>) : MarkdownSegment()
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment()
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MarkdownSegment()
}

/**
 * Full-featured Jetpack Compose Markdown & Syntax-Highlighted Code Block Renderer.
 * Supports:
 * - Headings (#, ##, ###)
 * - Bold (**text**), Italic (*text*), Inline Code (`code`), Links ([title](url))
 * - Bullet & Numbered Lists
 * - Blockquotes (> quote)
 * - Markdown Tables
 * - Fenced Code Blocks with syntax highlighting and one-tap Copy Code button
 */
@Composable
fun MarkdownRenderer(
    markdown: String,
    onCopyCode: (String) -> Unit,
    onModifyWithAi: ((fileName: String, fileContent: String, instruction: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTabsUriHandler = remember(context, markdown) {
        object : UriHandler {
            override fun openUri(uri: String) {
                handleLinkOrDownload(context, uri, "", markdown)
            }
        }
    }
    val segments = remember(markdown) { parseMarkdownSegments(markdown) }

    CompositionLocalProvider(LocalUriHandler provides customTabsUriHandler) {
        SelectionContainer {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                segments.forEach { segment ->
                    when (segment) {
                        is MarkdownSegment.CodeBlock -> {
                            CodeBlockCard(
                                language = segment.language,
                                code = segment.code,
                                onCopyCode = onCopyCode,
                                onModifyWithAi = onModifyWithAi
                            )
                        }
                        is MarkdownSegment.TableBlock -> {
                            MarkdownTableCard(
                                headers = segment.headers,
                                rows = segment.rows
                            )
                        }
                        is MarkdownSegment.TextBlock -> {
                            segment.lines.forEach { line ->
                                RenderMarkdownLine(line, markdown)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DetectedInlineLink(
    val label: String,
    val url: String
)

private fun isDownloadUrlOrLabel(rawUrl: String, label: String): Boolean {
    val urlLower = rawUrl.lowercase().trim()
    val labelLower = label.lowercase().trim()
    return urlLower.startsWith("download:") ||
        urlLower.startsWith("file:") ||
        urlLower.startsWith("#download") ||
        urlLower.endsWith(".html") ||
        urlLower.endsWith(".swb") ||
        urlLower.endsWith(".kt") ||
        urlLower.endsWith(".java") ||
        urlLower.endsWith(".py") ||
        urlLower.endsWith(".js") ||
        labelLower.contains("download", ignoreCase = true) ||
        labelLower.contains("डाउनलोड", ignoreCase = true)
}

private fun extractCodeFromMarkdown(markdown: String, preferredFileName: String? = null): String {
    val segments = parseMarkdownSegments(markdown)
    val codeBlocks = segments.filterIsInstance<MarkdownSegment.CodeBlock>()
    if (codeBlocks.isEmpty()) return ""

    if (!preferredFileName.isNullOrBlank()) {
        val matching = codeBlocks.firstOrNull { block ->
            val blockFileName = resolveCodeFileName(block.language, block.code)
            blockFileName.equals(preferredFileName, ignoreCase = true) ||
                block.code.contains(preferredFileName, ignoreCase = true)
        }
        if (matching != null) return matching.code
    }
    return codeBlocks.first().code
}

private fun handleLinkOrDownload(
    context: android.content.Context,
    url: String,
    label: String,
    fullMarkdown: String
) {
    if (isDownloadUrlOrLabel(url, label)) {
        val extractedFileName = when {
            url.startsWith("download:", ignoreCase = true) -> url.removePrefix("download:").trim()
            url.contains(".html") || url.contains(".swb") || url.contains(".kt") || url.contains(".java") || url.contains(".py") -> {
                url.substringAfterLast('/').substringAfterLast(':').trim()
            }
            else -> resolveCodeFileName("", label)
        }
        val codeToSave = extractCodeFromMarkdown(fullMarkdown, extractedFileName)
        val finalCode = if (codeToSave.isNotBlank()) {
            codeToSave
        } else {
            if (extractedFileName.endsWith(".html", ignoreCase = true)) {
                "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>$label</title>\n</head>\n<body>\n  <h1>$label</h1>\n</body>\n</html>"
            } else {
                "// $label\n"
            }
        }
        downloadCodeFile(context, "", finalCode, extractedFileName)
    } else {
        openUrlSafely(context, url)
    }
}

private fun normalizeMarketplaceOrWebUrl(rawUrl: String, labelHint: String = ""): String {
    val trimmed = rawUrl.trim().trimEnd('.', ',', ';', ')')
    if (isDownloadUrlOrLabel(trimmed, labelHint)) {
        return trimmed
    }
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (trimmed.startsWith("www.", ignoreCase = true) ||
        trimmed.startsWith("flipkart.com", ignoreCase = true) ||
        trimmed.startsWith("amazon.in", ignoreCase = true) ||
        trimmed.startsWith("amazon.com", ignoreCase = true) ||
        trimmed.startsWith("myntra.com", ignoreCase = true)
    ) {
        return "https://$trimmed"
    }
    val cleanQuery = labelHint.ifBlank { trimmed }.replace(Regex("[\\[\\]()]"), "").trim()
    val encoded = java.net.URLEncoder.encode(cleanQuery.ifBlank { "Flipkart deals" }, "UTF-8")
    return when {
        trimmed.contains("amazon", ignoreCase = true) || labelHint.contains("amazon", ignoreCase = true) ->
            "https://www.amazon.in/s?k=$encoded"
        else ->
            "https://www.flipkart.com/search?q=$encoded"
    }
}

private fun extractLinksFromLine(line: String): List<DetectedInlineLink> {
    val results = mutableListOf<DetectedInlineLink>()
    val mdLinkRegex = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    mdLinkRegex.findAll(line).forEach { match ->
        val label = match.groupValues[1].trim()
        val rawUrl = match.groupValues[2].trim()
        // Do not convert download links into shopping pills
        if (!isDownloadUrlOrLabel(rawUrl, label)) {
            val finalUrl = normalizeMarketplaceOrWebUrl(rawUrl, label)
            if (finalUrl.isNotBlank()) {
                results.add(DetectedInlineLink(label.ifBlank { finalUrl }, finalUrl))
            }
        }
    }

    val strippedLine = mdLinkRegex.replace(line, " ")
    val rawUrlRegex = Regex("(https?://\\S+|www\\.\\S+|(?:flipkart\\.com|amazon\\.in|amazon\\.com|myntra\\.com)/\\S+)", RegexOption.IGNORE_CASE)
    rawUrlRegex.findAll(strippedLine).forEach { match ->
        val rawUrl = match.value.trimEnd('.', ',', ';', ')', ']')
        val finalUrl = normalizeMarketplaceOrWebUrl(rawUrl, "")
        val hostLabel = runCatching {
            val host = android.net.Uri.parse(finalUrl).host.orEmpty().removePrefix("www.")
            when {
                host.contains("flipkart", ignoreCase = true) -> "View on Flipkart"
                host.contains("amazon", ignoreCase = true) -> "View on Amazon"
                host.contains("myntra", ignoreCase = true) -> "View on Myntra"
                host.isNotBlank() -> "Open $host"
                else -> "Open Link"
            }
        }.getOrDefault("Open Link")
        if (results.none { it.url == finalUrl }) {
            results.add(DetectedInlineLink(hostLabel, finalUrl))
        }
    }
    return results
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenderMarkdownLine(rawLine: String, fullMarkdown: String = "") {
    val trimmed = rawLine.trim()
    if (trimmed.isEmpty()) {
        Spacer(modifier = Modifier.height(2.dp))
        return
    }
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val detectedLinks = remember(rawLine) { extractLinksFromLine(rawLine) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when {
            trimmed == "---" || trimmed == "***" -> {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
            trimmed.startsWith("### ") -> {
                Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("### "), primaryColor, codeBg, context),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }
            trimmed.startsWith("## ") -> {
                Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("## "), primaryColor, codeBg, context),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                )
            }
            trimmed.startsWith("# ") -> {
                Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("# "), primaryColor, codeBg, context),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            trimmed.startsWith("> ") -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("> "), primaryColor, codeBg, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                Row(
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = parseInlineMarkdown(trimmed.substring(2), primaryColor, codeBg, context, fullMarkdown),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Regex("^\\d+\\.\\s+.*").matches(trimmed) -> {
                val dotIndex = trimmed.indexOf('.')
                val numPrefix = trimmed.substring(0, dotIndex + 1)
                val rest = trimmed.substring(dotIndex + 1).trimStart()
                Row(
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = numPrefix,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = parseInlineMarkdown(rest, primaryColor, codeBg, context, fullMarkdown),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            (trimmed.startsWith("⬇️") || trimmed.startsWith("📥")) && (trimmed.contains("download", ignoreCase = true) || trimmed.contains("डाउनलोड", ignoreCase = true) || trimmed.contains("file", ignoreCase = true) || trimmed.contains("फाइल", ignoreCase = true)) -> {
                val cleanLine = trimmed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x1F38BDF8))
                        .clickable {
                            handleLinkOrDownload(context, cleanLine, cleanLine, fullMarkdown)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (cleanLine.startsWith("⬇️")) "⬇️" else "📥",
                        fontSize = 17.sp
                    )
                    Text(
                        text = parseInlineMarkdown(cleanLine.removePrefix("⬇️").removePrefix("📥").trim(), primaryColor, codeBg, context, fullMarkdown),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            else -> {
                Text(
                    text = parseInlineMarkdown(rawLine, primaryColor, codeBg, context, fullMarkdown),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (detectedLinks.isNotEmpty()) {
            DisableSelection {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedLinks.forEach { linkItem ->
                        val isMarketplace = linkItem.url.contains("flipkart", ignoreCase = true) ||
                            linkItem.url.contains("amazon", ignoreCase = true) ||
                            linkItem.url.contains("myntra", ignoreCase = true)
                        Surface(
                            onClick = { openUrlSafely(context, linkItem.url) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMarketplace) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isMarketplace) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMarketplace) Icons.Default.ShoppingBag else Icons.Default.Language,
                                    contentDescription = null,
                                    tint = if (isMarketplace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = linkItem.label.take(36),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isMarketplace) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class CodeBlockType {
    SIMPLE_SNIPPET,     // Short snippet, simple commands (< 22 lines, no explicit project file header)
    HEAVY_FILE,         // Substantial code file (22-64 lines, or explicit file comment like // filename: ...)
    ULTRA_HEAVY_FILE    // Very large code file (>= 65 lines)
}

private val KNOWN_PROGRAMMING_LANGUAGES = setOf(
    "kotlin", "kt", "java", "python", "py", "javascript", "js", "typescript", "ts",
    "html", "htm", "xml", "css", "c", "cpp", "c++", "csharp", "cs", "php", "sql",
    "sh", "bash", "shell", "json", "yaml", "yml", "swift", "go", "rust", "dart",
    "ruby", "rb", "r", "scala", "groovy", "lua", "perl", "graphql", "dockerfile",
    "assembly", "asm", "swb"
)

private fun isRealCodeSnippet(language: String, code: String): Boolean {
    val langClean = language.lowercase().trim().substringBefore(' ').substringBefore(':')

    // Explicit non-code language indicators
    if (langClean in setOf("text", "txt", "plaintext", "none", "md", "markdown", "idea", "ideas", "business", "note", "notes", "prompt", "steps")) {
        return false
    }

    if (langClean in KNOWN_PROGRAMMING_LANGUAGES) {
        val hasSyntaxChars = code.contains("{") || code.contains("}") ||
            code.contains(";") || code.contains("=") ||
            code.contains("(") || code.contains(")") ||
            code.contains("<") || code.contains(">") ||
            code.contains("//") || code.contains("/*") ||
            code.contains("<!--") || code.contains("#!")
        return hasSyntaxChars
    }

    val strongCodePatterns = listOf(
        Regex("^\\s*(import|package|class|fun|def|function|public|private|protected|val|var|const|let)\\s+[A-Za-z0-9_]+", RegexOption.MULTILINE),
        Regex("^\\s*<(!DOCTYPE|html|div|xml|script|style|body|head|template)", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)),
        Regex("^\\s*(SELECT|INSERT|UPDATE|DELETE|CREATE TABLE)\\s+", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)),
        Regex("^\\s*(#include|#define|using namespace)", RegexOption.MULTILINE),
        Regex("^\\s*\\{[\\s\\S]*\"[a-zA-Z0-9_-]+\"\\s*:[\\s\\S]*\\}\\s*$")
    )

    return strongCodePatterns.any { it.containsMatchIn(code) }
}

private fun determineCodeBlockType(code: String): CodeBlockType {
    val lineCount = code.lineSequence().count()
    val hasExplicitFileNameComment = code.lineSequence().take(3).any { line ->
        line.contains("filename:", ignoreCase = true) || line.contains("file:", ignoreCase = true)
    }

    return when {
        lineCount >= 65 || code.length >= 3000 -> CodeBlockType.ULTRA_HEAVY_FILE
        lineCount >= 22 || hasExplicitFileNameComment -> CodeBlockType.HEAVY_FILE
        else -> CodeBlockType.SIMPLE_SNIPPET
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopyCode: (String) -> Unit,
    onModifyWithAi: ((fileName: String, fileContent: String, instruction: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedFileName = remember(language, code) { resolveCodeFileName(language, code) }
    val lineCount = remember(code) { code.lineSequence().count() }
    val blockType = remember(code) { determineCodeBlockType(code) }
    var showEditCodeDialog by remember { mutableStateOf(false) }
    var isExpanded by remember(blockType) { mutableStateOf(blockType != CodeBlockType.ULTRA_HEAVY_FILE) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // ULTRA HEAVY FILE: Collapsible controller & inline download line
        if (blockType == CodeBlockType.ULTRA_HEAVY_FILE) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0C1F33),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.InsertDriveFile,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$resolvedFileName ($lineCount lines)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFE0F2FE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DisableSelection {
                            TextButton(
                                onClick = { isExpanded = !isExpanded },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text(
                                    text = if (isExpanded) "Hide code" else "Preview code",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7DD3FC)
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Direct clickable text hyperlink line as explicitly requested
                    Row(
                        modifier = Modifier
                            .clickable { downloadCodeFile(context, language, code, resolvedFileName) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "📥 Tap here to download $resolvedFileName directly",
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }

        // Code surface (shown for SIMPLE_SNIPPET, HEAVY_FILE, and when ULTRA_HEAVY_FILE is expanded)
        if (isExpanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CodeBlockBorder, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = CodeBlockBackground
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF131C31))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${language.ifBlank { "code" }.uppercase()} • $resolvedFileName",
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherCyan80,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        DisableSelection {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showEditCodeDialog = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit and Copy Code",
                                        tint = Color(0xFFA7F3D0),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        downloadCodeFile(context, language, code, resolvedFileName)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Download code file",
                                        tint = Color(0xFF22D3EE),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyCode(code) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy code block",
                                        tint = Color(0xFFCBD5E1),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = highlightCodeSyntax(code),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }

        // ChatGPT-Style In-Chat File Download Pill Card (Screenshots 1 & 2)
        Surface(
            onClick = { downloadCodeFile(context, language, code, resolvedFileName) },
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("chatgpt_file_pill_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (resolvedFileName.endsWith(".html", true) || resolvedFileName.endsWith(".htm", true)) {
                            Icons.Default.Language
                        } else {
                            Icons.Default.InsertDriveFile
                        },
                        contentDescription = null,
                        tint = if (resolvedFileName.endsWith(".html", true)) Color(0xFF2563EB) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = resolvedFileName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = "Download $resolvedFileName",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showEditCodeDialog) {
        var editableCode by remember(code) { mutableStateOf(code) }
        var editableFileName by remember(resolvedFileName) { mutableStateOf(resolvedFileName) }
        var aiModifyInstruction by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEditCodeDialog = false },
            title = {
                Text(
                    text = "Open, Modify & Download File",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editableFileName,
                        onValueChange = { editableFileName = it },
                        label = { Text("File Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editableCode,
                        onValueChange = { editableCode = it },
                        label = { Text("Source Code (Edit / Modify Directly)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                    )
                    if (onModifyWithAi != null) {
                        OutlinedTextField(
                            value = aiModifyInstruction,
                            onValueChange = { aiModifyInstruction = it },
                            label = { Text("Ask AI Assistant to Modify This File") },
                            placeholder = { Text("e.g., Add new feature, fix bug, redesign UI…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onModifyWithAi != null) {
                        Button(
                            onClick = {
                                val targetName = editableFileName.ifBlank { resolvedFileName }
                                val instr = aiModifyInstruction.ifBlank {
                                    "Inspect and upgrade `$targetName`, fix any issues, and output the complete modified file."
                                }
                                showEditCodeDialog = false
                                onModifyWithAi(targetName, editableCode, instr)
                            }
                        ) {
                            Text("AI Modify")
                        }
                    }
                    Button(
                        onClick = {
                            onCopyCode(editableCode)
                            showEditCodeDialog = false
                        }
                    ) {
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            downloadCodeFile(context, language, editableCode, editableFileName.ifBlank { resolvedFileName })
                            showEditCodeDialog = false
                        }
                    ) {
                        Text("Download")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditCodeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MarkdownTableCard(
    headers: List<String>,
    rows: List<List<String>>
) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val isTwoColumnTable = headers.size == 2 && rows.all { it.size <= 2 }

    if (isTwoColumnTable) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = parseInlineMarkdown(headers.getOrElse(0) { "" }, primaryColor, codeBg, context),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(0.42f)
                        .padding(end = 12.dp)
                )
                Text(
                    text = parseInlineMarkdown(headers.getOrElse(1) { "" }, primaryColor, codeBg, context),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(0.58f)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = parseInlineMarkdown(row.getOrElse(0) { "" }, primaryColor, codeBg, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(0.42f)
                            .padding(end = 12.dp)
                    )
                    Text(
                        text = parseInlineMarkdown(row.getOrElse(1) { "" }, primaryColor, codeBg, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.58f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
        }
        return
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                    .padding(vertical = 8.dp, horizontal = 10.dp)
            ) {
                headers.forEach { header ->
                    Text(
                        text = parseInlineMarkdown(header, primaryColor, codeBg, context),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .width(150.dp)
                            .padding(end = 8.dp)
                    )
                }
            }
            rows.forEachIndexed { idx, row ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
                Row(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                ) {
                    row.forEach { cell ->
                        Text(
                            text = parseInlineMarkdown(cell, primaryColor, codeBg, context),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .width(150.dp)
                                .padding(end = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun parseMarkdownSegments(markdown: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val lines = markdown.lines()
    var i = 0
    val currentTextLines = mutableListOf<String>()

    fun flushTextLines() {
        if (currentTextLines.isNotEmpty()) {
            result.add(MarkdownSegment.TextBlock(currentTextLines.toList()))
            currentTextLines.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.startsWith("```")) {
            flushTextLines()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            val rawCode = codeLines.joinToString("\n")
            if (isRealCodeSnippet(lang, rawCode)) {
                result.add(MarkdownSegment.CodeBlock(lang, rawCode))
            } else {
                // Not computer code: business ideas, strategies, steps, notes, or explanations
                // Render as regular text lines with clean typography and spacing!
                currentTextLines.addAll(codeLines)
            }
            i++
            continue
        }

        if (trimmed.startsWith("|") && trimmed.endsWith("|") && i + 1 < lines.size && lines[i + 1].trim().startsWith("|")) {
            flushTextLines()
            val headers = trimmed.trim('|').split("|").map { it.trim() }
            i++ // move to separator or first row
            if (i < lines.size && lines[i].contains("---")) {
                i++
            }
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                val cells = lines[i].trim().trim('|').split("|").map { it.trim() }
                rows.add(cells)
                i++
            }
            result.add(MarkdownSegment.TableBlock(headers, rows))
            continue
        }

        currentTextLines.add(line)
        i++
    }
    flushTextLines()
    return result
}

private fun parseInlineMarkdown(
    text: String,
    primaryColor: Color,
    codeBgColor: Color,
    context: android.content.Context,
    fullMarkdown: String = ""
): AnnotatedString {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = primaryColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.SemiBold
        )
    )
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text.startsWith("`", i) -> {
                    val end = text.indexOf("`", i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFamily,
                                background = codeBgColor,
                                color = primaryColor
                            )
                        ) {
                            append(" " + text.substring(i + 1, end) + " ")
                        }
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text.startsWith("*", i) && !text.startsWith("**", i) -> {
                    val end = text.indexOf("*", i + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text.startsWith("[", i) -> {
                    val closeBracket = text.indexOf("](", i)
                    val closeParen = if (closeBracket != -1) text.indexOf(")", closeBracket + 2) else -1
                    if (closeBracket != -1 && closeParen != -1) {
                        val label = text.substring(i + 1, closeBracket)
                        val rawUrl = text.substring(closeBracket + 2, closeParen)
                        val isDownload = isDownloadUrlOrLabel(rawUrl, label)
                        val resolvedUrl = if (isDownload) rawUrl else normalizeMarketplaceOrWebUrl(rawUrl, label)
                        val linkAnnotation = LinkAnnotation.Url(
                            url = resolvedUrl,
                            styles = if (isDownload) {
                                TextLinkStyles(
                                    style = SpanStyle(
                                        color = Color(0xFF38BDF8),
                                        textDecoration = TextDecoration.Underline,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            } else {
                                linkStyles
                            },
                            linkInteractionListener = {
                                handleLinkOrDownload(context, resolvedUrl, label, fullMarkdown)
                            }
                        )
                        withLink(linkAnnotation) {
                            val displayLabel = label.ifBlank { resolvedUrl }
                            if (!isDownload && !displayLabel.endsWith("↗")) {
                                append("$displayLabel ↗")
                            } else {
                                append(displayLabel)
                            }
                        }
                        i = closeParen + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text.startsWith("http://", i, ignoreCase = true) ||
                    text.startsWith("https://", i, ignoreCase = true) ||
                    text.startsWith("www.", i, ignoreCase = true) ||
                    text.startsWith("flipkart.com/", i, ignoreCase = true) ||
                    text.startsWith("amazon.in/", i, ignoreCase = true) -> {
                    var end = i
                    while (end < text.length && !text[end].isWhitespace() && text[end] !in charArrayOf(')', ']', '>', '"', '\'')) {
                        end++
                    }
                    while (end > i && text[end - 1] in charArrayOf('.', ',', ';', ':')) {
                        end--
                    }
                    val rawUrl = text.substring(i, end)
                    val resolvedUrl = normalizeMarketplaceOrWebUrl(rawUrl, "")
                    val displayLabel = runCatching {
                        val host = android.net.Uri.parse(resolvedUrl).host.orEmpty().removePrefix("www.")
                        when {
                            host.contains("flipkart", ignoreCase = true) -> "Flipkart Product Link"
                            host.contains("amazon", ignoreCase = true) -> "Amazon Product Link"
                            else -> rawUrl
                        }
                    }.getOrDefault(rawUrl)
                    val linkAnnotation = LinkAnnotation.Url(
                        url = resolvedUrl,
                        styles = linkStyles,
                        linkInteractionListener = { openUrlSafely(context, resolvedUrl) }
                    )
                    withLink(linkAnnotation) {
                        append(displayLabel)
                    }
                    i = end
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

private fun highlightCodeSyntax(code: String): AnnotatedString {
    val keywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var",
        "return", "if", "else", "when", "for", "while", "suspend", "override",
        "private", "public", "internal", "data", "sealed", "true", "false", "null",
        "CREATE", "TABLE", "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE", "POLICY"
    )
    return buildAnnotatedString {
        val lines = code.lines()
        lines.forEachIndexed { lineIdx, line ->
            val trimmed = line.trimStart()
            if (trimmed.startsWith("//") || trimmed.startsWith("--") || trimmed.startsWith("#")) {
                withStyle(SpanStyle(color = Color(0xFF64748B), fontStyle = FontStyle.Italic)) {
                    append(line)
                }
            } else {
                val tokens = Regex("(\".*?\"|\\b[A-Za-z_][A-Za-z0-9_]*\\b|\\S+|\\s+)").findAll(line)
                tokens.forEach { match ->
                    val token = match.value
                    when {
                        token.startsWith("\"") && token.endsWith("\"") -> {
                            withStyle(SpanStyle(color = AetherEmerald80)) { append(token) }
                        }
                        token in keywords -> {
                            withStyle(SpanStyle(color = AetherIndigo80, fontWeight = FontWeight.SemiBold)) { append(token) }
                        }
                        token.firstOrNull()?.isUpperCase() == true -> {
                            withStyle(SpanStyle(color = AetherCyan80)) { append(token) }
                        }
                        else -> append(token)
                    }
                }
            }
            if (lineIdx < lines.lastIndex) append("\n")
        }
    }
}

private fun resolveCodeFileName(language: String, code: String): String {
    val langLower = language.lowercase().trim()
    // Check if language tag itself has a filename like `html:fixed_index.html` or `java MainActivity.java`
    val langParts = language.split(Regex("[:\\s]+")).filter { it.isNotBlank() }
    if (langParts.size >= 2) {
        val candidate = langParts.last().replace(Regex("[^a-zA-Z0-9._-]"), "")
        if (candidate.contains(".")) return candidate
    }

    val ext = when {
        langLower.contains("html") || code.contains("<!DOCTYPE html", true) || code.contains("<html", true) -> "html"
        langLower.contains("xml") || code.trimStart().startsWith("<?xml") || code.contains("xmlns:android") -> "xml"
        langLower.contains("json") -> "json"
        langLower.contains("py") -> "py"
        langLower.contains("ts") -> "ts"
        langLower.contains("js") || langLower.contains("javascript") -> "js"
        langLower.contains("md") -> "md"
        langLower.contains("css") -> "css"
        langLower.contains("java") -> "java"
        langLower.contains("kt") || langLower.contains("kotlin") -> "kt"
        langLower.contains("sql") -> "sql"
        langLower.contains("php") -> "php"
        else -> "txt"
    }

    // Inspect first 3 lines for explicit filename comments like `<!-- filename: fixed_index.html -->` or `// File: MainActivity.java`
    val topLines = code.lineSequence().take(3).toList()
    val fileRegex = Regex("([a-zA-Z0-9_\\-]+\\.(html|htm|xml|java|kt|js|ts|css|py|json|php|sql|swb|md|txt))", RegexOption.IGNORE_CASE)
    for (line in topLines) {
        val m = fileRegex.find(line)
        if (m != null) {
            return m.value
        }
    }

    // If Java or Kotlin class declaration exists, use ClassName.java / ClassName.kt
    if (ext == "java" || ext == "kt") {
        val classMatch = Regex("\\bclass\\s+([A-Za-z0-9_]+)").find(code)
        if (classMatch != null) {
            return "${classMatch.groupValues[1]}.$ext"
        }
    }

    return when (ext) {
        "html" -> "index.html"
        "xml" -> "activity_main.xml"
        "java" -> "MainActivity.java"
        "kt" -> "MainScreen.kt"
        "json" -> "data.json"
        "py" -> "script.py"
        "js" -> "app.js"
        "css" -> "styles.css"
        "sql" -> "schema.sql"
        "php" -> "index.php"
        else -> "code_file.$ext"
    }
}

private fun downloadCodeFile(
    context: android.content.Context,
    language: String,
    code: String,
    explicitFileName: String? = null
) {
    val fileName = explicitFileName?.takeIf { it.isNotBlank() } ?: resolveCodeFileName(language, code)

    try {
        DownloadedFileManager.startDownload(context, fileName, code)
    } catch (e: Exception) {
        try {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(fileName, code))
            android.widget.Toast.makeText(context, "Copied $fileName to clipboard", android.widget.Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {}
    }
}
