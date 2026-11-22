package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageSnifferTest {

    @Test
    fun testCleanImageUrl_xiaohongshu() {
        val xhsThumbnail =
            "https://sns-webpic-qc.xhscdn.com/265/01027c014e7t4k0s01001000000000000000000!nd_dft_wl_te_webp_3"
        val expected =
            "https://sns-webpic-qc.xhscdn.com/1000/01027c014e7t4k0s01001000000000000000000"
        assertEquals(expected, ImageSniffer.cleanImageUrl(xhsThumbnail))

        val xhsWithQuery =
            "https://sns-img-qc.xhscdn.com/1040/01027c014e7t4k0s?imageView2/2/w/1080/format/webp"
        val expectedQueryCleaned = "https://sns-img-qc.xhscdn.com/1040/01027c014e7t4k0s"
        assertEquals(expectedQueryCleaned, ImageSniffer.cleanImageUrl(xhsWithQuery))
    }

    @Test
    fun testCleanImageUrl_weibo() {
        val weiboThumbnail = "https://wx1.sinaimg.cn/mw690/006X0Ywaly1h8zabc123j30u011h4qp.jpg"
        val expected = "https://wx1.sinaimg.cn/large/006X0Ywaly1h8zabc123j30u011h4qp.jpg"
        assertEquals(expected, ImageSniffer.cleanImageUrl(weiboThumbnail))

        val weiboThumb150 = "https://wx2.sinaimg.cn/thumb150/test_hash.jpg"
        assertEquals("https://wx2.sinaimg.cn/large/test_hash.jpg", ImageSniffer.cleanImageUrl(weiboThumb150))
    }

    @Test
    fun testCleanImageUrl_bilibili() {
        val biliScaled = "https://i0.hdslb.com/bfs/article/abc1234567.jpg@518w_...webp"
        val expected = "https://i0.hdslb.com/bfs/article/abc1234567.jpg"
        assertEquals(expected, ImageSniffer.cleanImageUrl(biliScaled))
    }

    @Test
    fun testCleanImageUrl_twitter() {
        val twitterSmall = "https://pbs.twimg.com/media/F9abcdefg.jpg?format=jpg&name=small"
        val expected = "https://pbs.twimg.com/media/F9abcdefg.jpg?format=jpg&name=orig"
        assertEquals(expected, ImageSniffer.cleanImageUrl(twitterSmall))
    }

    @Test
    fun testIsTargetImage_validContentImages() {
        assertTrue(ImageSniffer.isTargetImage("https://sns-webpic-qc.xhscdn.com/1000/photo123"))
        assertTrue(ImageSniffer.isTargetImage("https://wx1.sinaimg.cn/large/photo.jpg"))
        assertTrue(ImageSniffer.isTargetImage("https://i0.hdslb.com/bfs/article/image.png"))
        assertTrue(ImageSniffer.isTargetImage("https://example.com/photos/high_res.webp"))
    }

    @Test
    fun testIsTargetImage_filterOutAvatarsAndIcons() {
        assertFalse(ImageSniffer.isTargetImage("https://example.com/user_avatar_128.jpg"))
        assertFalse(ImageSniffer.isTargetImage("https://example.com/assets/logo.svg"))
        assertFalse(ImageSniffer.isTargetImage("data:image/png;base64,iVBORw0KGgoAAAANSUhEUg..."))
        assertFalse(ImageSniffer.isTargetImage("https://example.com/icons/download_icon.png"))
        assertFalse(ImageSniffer.isTargetImage("https://example.com/badge_gold.png"))
        assertFalse(ImageSniffer.isTargetImage(""))
    }

    @Test
    fun testResolveReferer_antiHotlinkingDomains() {
        assertEquals(
            "https://weibo.com/",
            ImageDownloadUtil.resolveReferer("https://wx1.sinaimg.cn/large/abc.jpg"),
        )
        assertEquals(
            "https://www.bilibili.com/",
            ImageDownloadUtil.resolveReferer("https://i0.hdslb.com/bfs/article/123.jpg"),
        )
        assertEquals(
            "https://www.xiaohongshu.com/",
            ImageDownloadUtil.resolveReferer("https://sns-webpic-qc.xhscdn.com/1000/xyz"),
        )
        assertEquals(
            "https://custom.site/post/1",
            ImageDownloadUtil.resolveReferer("https://cdn.custom.site/img.jpg", "https://custom.site/post/1"),
        )
    }
}
