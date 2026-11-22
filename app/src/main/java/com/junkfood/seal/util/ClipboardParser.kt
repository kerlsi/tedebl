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
        return extractAllCleanUrls(rawText).firstOrNull()
    }

    /**
     * Extracts all clean HTTP/HTTPS URLs from raw clipboard or share text.
     *
     * @param rawText Verbose clipboard or shared text.
     * @return List of clean extracted URLs.
     */
    fun extractAllCleanUrls(rawText: String): List<String> {
        if (rawText.isBlank()) return emptyList()
        val trimmed = rawText.trim()

        // 1. Try matching standard http:// or https:// URLs
        val httpMatches =
            HTTP_URL_REGEX.findAll(trimmed)
                .map { cleanUrl(it.value) }
                .filter { it.isNotBlank() }
                .toList()
        if (httpMatches.isNotEmpty()) {
            return httpMatches
        }

        // 2. Fallback: match schemeless URLs
        return SCHEMELESS_URL_REGEX.findAll(trimmed)
            .map { cleanUrl(it.value) }
            .filter { it.isNotBlank() && it.contains('.') }
            .map { "https://$it" }
            .toList()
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
