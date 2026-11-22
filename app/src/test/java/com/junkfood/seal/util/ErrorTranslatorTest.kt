package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorTranslatorTest {

    @Test
    fun testTranslate_botVerification() {
        val ytBotError = "ERROR: [youtube] dQw4w9WgXcQ: Sign in to confirm you’re not a bot. This helps protect our community."
        assertEquals(ErrorTranslator.ERROR_BOT_VERIFICATION, ErrorTranslator.translate(ytBotError))

        val captchaError = "Exception: Captcha required to proceed."
        assertEquals(ErrorTranslator.ERROR_BOT_VERIFICATION, ErrorTranslator.translate(captchaError))

        val poTokenError = "Please pass po token or cookies to solve challenge"
        assertEquals(ErrorTranslator.ERROR_BOT_VERIFICATION, ErrorTranslator.translate(poTokenError))

        val unusualTrafficError = "Google returned 429: Unusual traffic detected"
        assertEquals(ErrorTranslator.ERROR_BOT_VERIFICATION, ErrorTranslator.translate(unusualTrafficError))
    }

    @Test
    fun testTranslate_forbidden403() {
        val http403Error = "HTTP Error 403: Forbidden"
        assertEquals(ErrorTranslator.ERROR_FORBIDDEN_403, ErrorTranslator.translate(http403Error))

        val accessForbiddenError = "Server returned forbidden status code"
        assertEquals(ErrorTranslator.ERROR_FORBIDDEN_403, ErrorTranslator.translate(accessForbiddenError))

        val yt403Error = "ERROR: [generic] https://example.com/video: 403 Forbidden"
        assertEquals(ErrorTranslator.ERROR_FORBIDDEN_403, ErrorTranslator.translate(yt403Error))
    }

    @Test
    fun testTranslate_timeout() {
        val readTimeoutError = "urllib.error.URLError: <urlopen error The read operation timed out>"
        assertEquals(ErrorTranslator.ERROR_TIMEOUT, ErrorTranslator.translate(readTimeoutError))

        val connectTimeoutError = "SocketTimeoutException: Connection timeout after 15000ms"
        assertEquals(ErrorTranslator.ERROR_TIMEOUT, ErrorTranslator.translate(connectTimeoutError))

        val timeOutError = "Request time out while connecting to host"
        assertEquals(ErrorTranslator.ERROR_TIMEOUT, ErrorTranslator.translate(timeOutError))
    }

    @Test
    fun testTranslate_fallbackOnUnknownStrings() {
        val unknownError = "An unexpected random custom exception occurred"
        assertEquals("An unexpected random custom exception occurred", ErrorTranslator.translate(unknownError))

        val unknownErrorWithPrefix = "ERROR: Internal pipeline processing failed"
        assertEquals("Internal pipeline processing failed", ErrorTranslator.translate(unknownErrorWithPrefix))

        val blankError = "   "
        assertEquals("", ErrorTranslator.translate(blankError))
    }

    @Test
    fun testTranslate_throwable() {
        val exception = RuntimeException("HTTP Error 403: Forbidden")
        assertEquals(ErrorTranslator.ERROR_FORBIDDEN_403, ErrorTranslator.translate(exception))

        val unknownException = IllegalStateException("Unexpected state error")
        assertEquals("Unexpected state error", ErrorTranslator.translate(unknownException))
    }
}
