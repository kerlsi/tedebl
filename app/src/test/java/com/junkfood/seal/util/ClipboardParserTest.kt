package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardParserTest {

    @Test
    fun testExtractCleanUrl_douyinShareText() {
        val douyinShareTextWithEmoji =
            "7.12 复制打开抖音，看看【可爱猫咪的作品】 🐱 https://v.douyin.com/i8aBcDe/ 复制此链接，打开Douyin搜索，直接观看视频！"
        val expectedDouyinUrl = "https://v.douyin.com/i8aBcDe/"
        assertEquals(expectedDouyinUrl, ClipboardParser.extractCleanUrl(douyinShareTextWithEmoji))

        val douyinShareTextShort =
            "2.30 08/13 n@q.pK 复制打开抖音 https://v.douyin.com/abcdefg/ 精彩内容等你来"
        assertEquals("https://v.douyin.com/abcdefg/", ClipboardParser.extractCleanUrl(douyinShareTextShort))
    }

    @Test
    fun testExtractCleanUrl_bilibiliShareText() {
        val bilibiliShareText =
            "【【官方双语】全新视界-哔哩哔哩】 https://b23.tv/BV1xx411c7mD"
        val expectedBiliUrl = "https://b23.tv/BV1xx411c7mD"
        assertEquals(expectedBiliUrl, ClipboardParser.extractCleanUrl(bilibiliShareText))

        val bilibiliShortShare =
            "【某某视频来看看吧】 https://b23.tv/xyz789 "
        assertEquals("https://b23.tv/xyz789", ClipboardParser.extractCleanUrl(bilibiliShortShare))
    }

    @Test
    fun testExtractCleanUrl_rawUrl() {
        val rawHttpsUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(rawHttpsUrl, ClipboardParser.extractCleanUrl(rawHttpsUrl))

        val rawHttpUrl = "http://example.com/video/sample.mp4"
        assertEquals(rawHttpUrl, ClipboardParser.extractCleanUrl(rawHttpUrl))

        val urlWithLeadingAndTrailingSpaces = "   https://github.com/junkfood02/Seal   "
        assertEquals("https://github.com/junkfood02/Seal", ClipboardParser.extractCleanUrl(urlWithLeadingAndTrailingSpaces))
    }

    @Test
    fun testExtractCleanUrl_invalidText() {
        assertNull(ClipboardParser.extractCleanUrl(""))
        assertNull(ClipboardParser.extractCleanUrl("   "))
        assertNull(ClipboardParser.extractCleanUrl("这是一段没有任何URL链接的普通文本"))
        assertNull(ClipboardParser.extractCleanUrl("Just a plain text message without any links."))
        assertNull(ClipboardParser.extractCleanUrl("1234567890!@#$%^&*()"))
    }

    @Test
    fun testExtractAllCleanUrls_multipleLinks() {
        val multiShare =
            "推荐两个视频：1. https://b23.tv/BV1xx411c7mD，2. (https://v.douyin.com/i8aBcDe/)！"
        val urls = ClipboardParser.extractAllCleanUrls(multiShare)
        assertEquals(listOf("https://b23.tv/BV1xx411c7mD", "https://v.douyin.com/i8aBcDe/"), urls)
    }
}
