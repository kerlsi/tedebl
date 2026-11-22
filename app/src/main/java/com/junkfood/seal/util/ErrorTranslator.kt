package com.junkfood.seal.util

/**
 * Utility to detect and translate common yt-dlp and network exceptions into user-friendly Chinese messages.
 */
object ErrorTranslator {

    const val ERROR_BOT_VERIFICATION = "触发防机器人验证，请配置 PO Token 或导入 Cookies"
    const val ERROR_FORBIDDEN_403 = "服务器拒绝访问 (403)，请检查代理或更新组件"
    const val ERROR_TIMEOUT = "网络连接超时，请检查网络或代理配置"
    const val ERROR_PRIVATE_VIDEO = "该视频为私享视频或已被设为私有，需要授权访问"
    const val ERROR_CONNECTION_REFUSED = "网络连接被拒绝，请检查网络或代理服务是否正常运行"
    const val ERROR_NO_SPACE = "存储空间不足，请清理设备存储空间后再试"
    const val ERROR_AGE_RESTRICTED = "视频存在年龄限制，请导入已验证年龄的 Cookies"
    const val ERROR_MEMBERS_ONLY = "此为会员专属视频，请导入具有会员权限的 Cookies"
    const val ERROR_DRM_PROTECTED = "视频受 DRM 数字版权保护，无法下载"
    const val ERROR_GEO_RESTRICTED = "视频受地区版权限制，请尝试切换代理节点重试"
    const val ERROR_UNSUPPORTED_URL = "不支持的视频链接或该平台暂未适配"
    const val ERROR_VIDEO_DELETED = "视频不可用或已被上传者删除"
    const val ERROR_LIVE_STREAM = "直播仍在进行中或尚未开始，待录播生成后方可下载"
    const val ERROR_RATE_LIMIT = "API 请求频率超限，请稍后重试或配置代理加速"

    /**
     * Translates a raw error string from yt-dlp / network calls into a clear, actionable Chinese explanation.
     *
     * @param rawError Raw error message or traceback text.
     * @return Actionable Chinese error explanation if recognized, or cleaned rawError otherwise.
     */
    @JvmStatic
    fun translate(rawError: String): String {
        if (rawError.isBlank()) return ""

        val lower = rawError.lowercase()

        return when {
            // 1. Bot / Anti-scraping / Captcha / PO Token
            lower.contains("bot") ||
                lower.contains("captcha") ||
                lower.contains("unusual traffic") ||
                lower.contains("po token") -> ERROR_BOT_VERIFICATION

            // 2. HTTP 403 Forbidden
            lower.contains("403") || lower.contains("forbidden") -> ERROR_FORBIDDEN_403

            // 3. Private / Restricted video
            lower.contains("private video") ||
                lower.contains("video is private") ||
                lower.contains("this video is private") -> ERROR_PRIVATE_VIDEO

            // 4. Connection refused
            lower.contains("connection refused") ||
                lower.contains("failed to connect") ||
                lower.contains("errno 111") ||
                lower.contains("10061") -> ERROR_CONNECTION_REFUSED

            // 5. Timed out
            lower.contains("timed out") ||
                lower.contains("timeout") ||
                lower.contains("time out") -> ERROR_TIMEOUT

            // 6. No space left
            lower.contains("no space left") ||
                lower.contains("disk full") ||
                lower.contains("errno 28") -> ERROR_NO_SPACE

            // 7. Age-restricted
            lower.contains("confirm your age") ||
                lower.contains("age-restricted") ||
                lower.contains("inappropriate for some users") -> ERROR_AGE_RESTRICTED

            // 8. Members only
            lower.contains("members-only") ||
                lower.contains("join this channel") -> ERROR_MEMBERS_ONLY

            // 9. DRM Protected
            lower.contains("drm protected") || lower.contains("drm-protected") -> ERROR_DRM_PROTECTED

            // 10. Geo-restricted
            lower.contains("not available in your country") ||
                lower.contains("georestricted") ||
                lower.contains("geo-restricted") -> ERROR_GEO_RESTRICTED

            // 11. Unsupported URL
            lower.contains("unsupported url") -> ERROR_UNSUPPORTED_URL

            // 12. Video deleted or removed
            lower.contains("video unavailable") ||
                lower.contains("has been removed") ||
                lower.contains("has been deleted") -> ERROR_VIDEO_DELETED

            // 13. Live stream in progress
            lower.contains("live stream is still in progress") ||
                lower.contains("live event will begin") -> ERROR_LIVE_STREAM

            // 14. Rate limit
            lower.contains("rate limit") -> ERROR_RATE_LIMIT

            // Fallback: clean up error if possible
            else -> cleanRawError(rawError)
        }
    }

    /**
     * Translates a Throwable into a user-friendly message.
     */
    @JvmStatic
    fun translate(throwable: Throwable): String {
        return translate(throwable.message ?: throwable.localizedMessage.orEmpty())
    }

    /**
     * Strips redundant error prefixes and returns a readable error line.
     */
    private fun cleanRawError(rawError: String): String {
        val trimmed = rawError.trim()
        val errorLine = trimmed.lines().firstOrNull { it.startsWith("ERROR:") } ?: trimmed.lines().firstOrNull() ?: trimmed
        return errorLine.removePrefix("ERROR:").trim().ifEmpty { trimmed }
    }
}
