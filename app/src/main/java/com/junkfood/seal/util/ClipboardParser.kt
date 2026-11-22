package com.junkfood.seal.util

object ClipboardParser {
    // Regex matching standard HTTP / HTTPS URLs, excluding whitespace, Chinese/fullwidth characters, and common brackets
    private val HTTP_URL_REGEX = Regex("""https?://[a-zA-Z0-9\-._~:/?#\[\]@!$&'()*+,;=%]+""")

    // Fallback regex matching domain-like URLs without protocol (e.g., v.douyin.com/xxx or b23.tv/xxx)
    private val SCHEMELESS_URL_REGEX =
        Regex("""(?<![a-zA-Z0-9])(?:(?:www\.|v\.|m\.)?[a-zA-Z0-9\-]+(?:\.[a-zA-Z0-9\-]+)+/[a-zA-Z0-9\-._~:/?#\[\]@!$&'()*+,;=%]*)""")

    private val TRAILING_TRIM_CHARS =
        charArrayOf('.', ',', ';', '!', '?', '"', '\'', '>', '`', '，', '。', '！', '？', '；', '：', '、', '”', '’', '》', '」', '』')

    /**
     * Extracts a clean HTTP/HTTPS URL from raw clipboard or share text (such as verbose share
     * texts from Douyin, Bilibili, Xiaohongshu, Kuaishou, etc.).
     *
     * @param rawText Verbose clipboard or shared text.
     * @return Clean extracted URL string, or null if no valid URL is found.
     */
    fun extractCleanUrl(rawText: String): String? {
        if (rawText.isBlank()) return null
        val trimmed = rawText.trim()

        // 1. Try matching standard http:// or https:// URL
        val match = HTTP_URL_REGEX.find(trimmed)
        if (match != null) {
            val cleaned = cleanUrl(match.value)
            if (cleaned.isNotBlank()) {
                return cleaned
            }
        }

        // 2. Fallback: match schemeless URL
        val schemelessMatch = SCHEMELESS_URL_REGEX.find(trimmed)
        if (schemelessMatch != null) {
            val cleaned = cleanUrl(schemelessMatch.value)
            if (cleaned.isNotBlank() && cleaned.contains('.')) {
                return "https://$cleaned"
            }
        }

        return null
    }

    private fun cleanUrl(raw: String): String {
        var url = raw
        while (url.isNotEmpty()) {
            val lastChar = url.last()
            if (lastChar in TRAILING_TRIM_CHARS) {
                url = url.dropLast(1)
            } else if (lastChar == ')' && url.count { it == ')' } > url.count { it == '(' }) {
                url = url.dropLast(1)
            } else if (lastChar == ']' && url.count { it == ']' } > url.count { it == '[' }) {
                url = url.dropLast(1)
            } else if (lastChar == '}' && url.count { it == '}' } > url.count { it == '{' }) {
                url = url.dropLast(1)
            } else {
                break
            }
        }
        return url
    }
}
