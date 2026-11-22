package com.junkfood.seal.util

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray

object ImageSniffer {

    private const val TAG = "ImageSniffer"

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    val JS_EXTRACTOR_SCRIPT =
        """
        (function() {
            try {
                const urls = new Set();
                
                // 1. Gather <img> tags
                document.querySelectorAll('img').forEach(function(img) {
                    const src = img.currentSrc || img.src || img.getAttribute('data-src') || img.getAttribute('data-original');
                    if (src && !src.startsWith('data:')) urls.add(src);
                    
                    const srcset = img.getAttribute('srcset');
                    if (srcset) {
                        srcset.split(',').forEach(function(item) {
                            const part = item.trim().split(' ')[0];
                            if (part && !part.startsWith('data:')) urls.add(part);
                        });
                    }
                });

                // 2. Gather background-image styles
                document.querySelectorAll('*').forEach(function(el) {
                    try {
                        const bg = window.getComputedStyle(el).backgroundImage;
                        if (bg && bg.indexOf('url(') !== -1) {
                            const match = bg.match(/url\(['"]?(.*?)['"]?\)/);
                            if (match && match[1] && !match[1].startsWith('data:')) {
                                urls.add(match[1]);
                            }
                        }
                    } catch (e) {}
                });

                // 3. Platform specific initial states (Xiaohongshu / Bilibili / Weibo)
                try {
                    if (window.__INITIAL_STATE__ && window.__INITIAL_STATE__.note && window.__INITIAL_STATE__.note.note) {
                        const imgList = window.__INITIAL_STATE__.note.note.imageList;
                        if (Array.isArray(imgList)) {
                            imgList.forEach(function(item) {
                                if (item.urlDefault) urls.add(item.urlDefault);
                                if (Array.isArray(item.infoList)) {
                                    item.infoList.forEach(function(info) {
                                        if (info.url) urls.add(info.url);
                                    });
                                }
                            });
                        }
                    }
                } catch(e) {}

                return JSON.stringify(Array.from(urls));
            } catch (err) {
                return JSON.stringify([]);
            }
        })();
        """.trimIndent()

    /**
     * Cleans URLs from known platforms to obtain original, watermark-free and high-resolution images.
     */
    fun cleanImageUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        if (url.startsWith("//")) {
            url = "https:$url"
        }

        val lower = url.lowercase(Locale.ROOT)

        // 1. 小红书 (Xiaohongshu)
        // Thumbnail URL example: https://sns-webpic-qc.xhscdn.com/265/xxx!nd_dft_wl_te_webp_3
        // Watermark-free original: strip !nd_... and replace thumbnail width
        if (lower.contains("xhscdn.com")) {
            val bangIndex = url.indexOf('!')
            if (bangIndex != -1) {
                url = url.substring(0, bangIndex)
            }
            val questionIndex = url.indexOf('?')
            if (questionIndex != -1) {
                url = url.substring(0, questionIndex)
            }
            // Replace small size paths with high-res path
            url = url.replace(Regex("""/(\d{2,3})/(?=[a-zA-Z0-9])"""), "/1000/")
        }

        // 2. 新浪微博 (Weibo / Sina)
        // e.g. https://wx1.sinaimg.cn/mw690/xxx.jpg -> oslarge or large
        else if (lower.contains("sinaimg.cn")) {
            url = url.replace("/mw690/", "/large/")
                .replace("/thumb150/", "/large/")
                .replace("/thumb180/", "/large/")
                .replace("/bmiddle/", "/large/")
        }

        // 3. 哔哩哔哩 (Bilibili)
        // e.g. https://i0.hdslb.com/bfs/article/xxx.jpg@518w_...webp -> strip @...
        else if (lower.contains("hdslb.com")) {
            val atIndex = url.indexOf('@')
            if (atIndex != -1) {
                url = url.substring(0, atIndex)
            }
        }

        // 4. Twitter / X (pbs.twimg.com)
        // e.g. https://pbs.twimg.com/media/xxx?format=jpg&name=small -> name=orig
        else if (lower.contains("twimg.com")) {
            url = url.replace(Regex("""name=\w+"""), "name=orig")
        }

        // 5. 抖音 / 字节跳动图片 CDN (douyinpic.com / byteimg.com)
        else if (lower.contains("douyinpic.com") || lower.contains("byteimg.com")) {
            val qIndex = url.indexOf('?')
            if (qIndex != -1) {
                url = url.substring(0, qIndex)
            }
        }

        return url
    }

    /**
     * Filters out non-content image URLs such as tracking pixels, avatars, UI icons, and emojis.
     */
    fun isTargetImage(url: String): Boolean {
        if (url.isBlank()) return false
        val lower = url.lowercase(Locale.ROOT)

        // Ignore data URLs and SVGs
        if (lower.startsWith("data:") || lower.endsWith(".svg") || lower.contains(".svg?")) {
            return false
        }

        // Filter out common avatars, icons, badges, UI elements
        val ignoredKeywords = listOf(
            "avatar", "head", "icon", "logo", "badge", "emoji", "pixel",
            "spacer", "analytics", "banner_ad", "spinner", "placeholder"
        )
        if (ignoredKeywords.any { lower.contains(it) }) {
            return false
        }

        // Check for known image host or extensions
        val isKnownHost = lower.contains("xhscdn.com") ||
                lower.contains("sinaimg.cn") ||
                lower.contains("hdslb.com") ||
                lower.contains("twimg.com") ||
                lower.contains("douyinpic.com") ||
                lower.contains("byteimg.com") ||
                lower.contains("instagram") ||
                lower.contains("cdninstagram")

        val hasImageExt = lower.contains(".jpg") ||
                lower.contains(".jpeg") ||
                lower.contains(".png") ||
                lower.contains(".webp") ||
                lower.contains(".heic") ||
                lower.contains(".bmp")

        return isKnownHost || hasImageExt
    }

    /**
     * Coroutine suspend wrapper for [sniffImages].
     */
    suspend fun sniffImagesSuspend(
        context: Context,
        pageUrl: String,
        timeoutMs: Long = 12000L,
    ): List<String> = suspendCancellableCoroutine { continuation ->
        sniffImages(context = context, pageUrl = pageUrl, timeoutMs = timeoutMs) { images ->
            if (continuation.isActive) {
                continuation.resume(images)
            }
        }
    }

    /**
     * Executes headless/background WebView extraction on MainThread to collect high-res images from a web page.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun sniffImages(
        context: Context,
        pageUrl: String,
        timeoutMs: Long = 12000L,
        onResult: (List<String>) -> Unit,
    ) {
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            var webView: WebView? = null
            var hasCallbackFired = false
            var evaluateRunnable: Runnable? = null

            fun finishWithImages(rawList: List<String>) {
                if (hasCallbackFired) return
                hasCallbackFired = true
                evaluateRunnable?.let { mainHandler.removeCallbacks(it) }

                val cleanedList = rawList
                    .asSequence()
                    .map { cleanImageUrl(it) }
                    .filter { isTargetImage(it) }
                    .distinct()
                    .toList()

                Log.d(TAG, "Sniffed ${cleanedList.size} clean images from $pageUrl")

                try {
                    webView?.stopLoading()
                    webView?.destroy()
                } catch (e: Throwable) {
                    Log.e(TAG, "Error cleaning up WebView", e)
                }

                onResult(cleanedList)
            }

            try {
                webView = WebView(context.applicationContext).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = false // Save bandwidth
                    settings.blockNetworkImage = true // Don't download image bodies in WebView
                    settings.userAgentString = USER_AGENT
                    settings.cacheMode = WebSettings.LOAD_DEFAULT

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url == "about:blank") return
                            // Debounce across redirect hops and wait for SPA hydration
                            evaluateRunnable?.let { mainHandler.removeCallbacks(it) }
                            val runnable = Runnable {
                                view?.evaluateJavascript(JS_EXTRACTOR_SCRIPT) { value ->
                                    try {
                                        val cleanValue = if (value != null && value.startsWith("\"") && value.endsWith("\"")) {
                                            org.json.JSONTokener(value).nextValue().toString()
                                        } else {
                                            value ?: "[]"
                                        }
                                        val jsonArray = JSONArray(cleanValue)
                                        val resultUrls = ArrayList<String>()
                                        for (i in 0 until jsonArray.length()) {
                                            resultUrls.add(jsonArray.getString(i))
                                        }
                                        finishWithImages(resultUrls)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Failed to parse JS result", e)
                                        finishWithImages(emptyList())
                                    }
                                }
                            }
                            evaluateRunnable = runnable
                            mainHandler.postDelayed(runnable, 1400)
                        }
                    }
                    loadUrl(pageUrl)
                }

                // Safety timeout
                mainHandler.postDelayed({
                    if (!hasCallbackFired) {
                        Log.w(TAG, "WebView sniffing timed out for $pageUrl")
                        finishWithImages(emptyList())
                    }
                }, timeoutMs)

            } catch (e: Throwable) {
                Log.e(TAG, "Failed to initialize WebView for image sniffing", e)
                finishWithImages(emptyList())
            }
        }
    }
}
