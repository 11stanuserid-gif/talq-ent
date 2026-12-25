package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

private val URL_REGEX = Regex("""https?://[^\s<>"]+""")
private val FORMAT_TOKEN_REGEX = Regex("""(\*\*[^*\n]+\*\*|`[^`\n]+`|\*[^*\n]+\*|https?://[^\s<>"]+)""")

data class LinkPreviewData(
    val url: String,
    val domain: String,
    val pathTitle: String
)

/**
 * Extracts the first HTTP/HTTPS URL in a message and prepares a lightweight local preview card.
 */
fun extractFirstLinkPreview(text: String): LinkPreviewData? {
    val match = URL_REGEX.find(text) ?: return null
    val rawUrl = match.value.trimEnd('.', ',', ')', ']')
    val withoutScheme = rawUrl.substringAfter("://", rawUrl)
    val host = withoutScheme.substringBefore('/').removePrefix("www.").ifBlank { withoutScheme }
    val pathPart = withoutScheme.substringAfter('/', "").substringBefore('?').substringBefore('#')
    val cleanTitle = pathPart
        .split('/', '-', '_')
        .filter { it.isNotBlank() }
        .joinToString(" ") { seg -> seg.replaceFirstChar { it.uppercase() } }
        .take(56)
        .ifBlank { "Open link on $host" }
    return LinkPreviewData(
        url = rawUrl,
        domain = host.lowercase(),
        pathTitle = cleanTitle
    )
}

/**
 * Parses lightweight markdown (**bold**, *italic*, `code`) and URLs into a styled AnnotatedString.
 */
fun formatRichMessageText(
    raw: String,
    textColor: Color,
    codeBgColor: Color,
    linkColor: Color
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    FORMAT_TOKEN_REGEX.findAll(raw).forEach { m ->
        if (m.range.first > cursor) {
            append(raw.substring(cursor, m.range.first))
        }
        val token = m.value
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                val inner = token.substring(2, token.length - 2)
                val start = length
                append(inner)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                val inner = token.substring(1, token.length - 1)
                val start = length
                append(" $inner ")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = textColor,
                        fontWeight = FontWeight.Medium
                    ),
                    start,
                    length
                )
            }
            token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                val inner = token.substring(1, token.length - 1)
                val start = length
                append(inner)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            token.startsWith("http://") || token.startsWith("https://") -> {
                val cleanUrl = token.trimEnd('.', ',', ')', ']')
                val start = length
                append(cleanUrl)
                addStyle(
                    SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Medium
                    ),
                    start,
                    length
                )
                addStringAnnotation("URL", cleanUrl, start, length)
                if (token.length > cleanUrl.length) {
                    append(token.substring(cleanUrl.length))
                }
            }
            else -> append(token)
        }
        cursor = m.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}

/**
 * Converts a disappearing timer label ("10s", "1m", "1h", "24h") into milliseconds (0 = Off).
 */
fun timerLabelToMillis(label: String): Long = when (label.trim().lowercase()) {
    "10s" -> 10_000L
    "1m" -> 60_000L
    "1h" -> 3_600_000L
    "24h" -> 86_400_000L
    else -> 0L
}

fun formatRemainingTimer(expiresAtMs: Long, nowMs: Long): String? {
    if (expiresAtMs <= 0L) return null
    val remMs = expiresAtMs - nowMs
    if (remMs <= 0L) return "0s"
    val totalSec = (remMs + 999L) / 1000L
    return when {
        totalSec < 60L -> "${totalSec}s"
        totalSec < 3600L -> "${totalSec / 60L}m"
        else -> "${totalSec / 3600L}h"
    }
}
