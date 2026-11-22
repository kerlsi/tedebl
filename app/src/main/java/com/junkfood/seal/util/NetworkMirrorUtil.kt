package com.junkfood.seal.util

import java.net.URI

object NetworkMirrorUtil {

    const val DIRECT_CONNECTION = "官方直连"

    val DEFAULT_MIRRORS: List<String> =
        listOf(
            "https://ghproxy.net/",
            "https://mirror.ghproxy.com/",
            "https://gh-proxy.com/",
            DIRECT_CONNECTION,
        )

    private val DOMESTIC_DOMAINS =
        setOf(
            "bilibili.com",
            "b23.tv",
            "douyin.com",
            "iesdouyin.com",
            "kuaishou.com",
            "gifshow.com",
            "weibo.com",
            "weibo.cn",
            "xiaohongshu.com",
            "xhslink.com",
            "zhihu.com",
            "qq.com",
            "youku.com",
        )

    /**
     * Prepends mirror prefix to a raw URL if prefix is provided and not set to direct connection.
     * Prevents duplicate prepending if rawUrl already starts with mirrorPrefix.
     */
    fun wrapUrlWithMirror(rawUrl: String, mirrorPrefix: String): String {
        val trimmedPrefix = mirrorPrefix.trim()
        val trimmedUrl = rawUrl.trim()

        if (trimmedUrl.isEmpty() || trimmedPrefix.isEmpty() || trimmedPrefix == DIRECT_CONNECTION) {
            return rawUrl
        }

        if (trimmedUrl.startsWith(trimmedPrefix)) {
            return rawUrl
        }

        val prefixWithSlash = if (trimmedPrefix.endsWith("/")) trimmedPrefix else "$trimmedPrefix/"
        return "$prefixWithSlash$trimmedUrl"
    }

    /**
     * Checks whether a given URL belongs to domestic Chinese media/video hosts.
     * Useful for bypassing proxies to achieve direct, high-speed CDN downloads.
     */
    fun isDomesticHost(url: String): Boolean {
        if (url.isBlank()) return false
        val trimmed = url.trim()

        val host =
            try {
                val urlWithScheme =
                    if (
                        !trimmed.startsWith("http://", ignoreCase = true) &&
                            !trimmed.startsWith("https://", ignoreCase = true)
                    ) {
                        "https://$trimmed"
                    } else {
                        trimmed
                    }
                URI(urlWithScheme).host?.lowercase()
            } catch (_: Throwable) {
                null
            }
                ?: run {
                    val withoutScheme =
                        trimmed.replaceFirst(Regex("""^https?://""", RegexOption.IGNORE_CASE), "")
                    val hostPart =
                        withoutScheme
                            .substringBefore('/')
                            .substringBefore('?')
                            .substringBefore('#')
                            .substringBefore(':')
                    hostPart.lowercase().ifBlank { null }
                } ?: return false

        return DOMESTIC_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }
    }
}
