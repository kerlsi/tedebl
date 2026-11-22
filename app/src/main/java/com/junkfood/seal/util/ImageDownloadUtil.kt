package com.junkfood.seal.util

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.R
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object ImageDownloadUtil {

    private const val TAG = "ImageDownloadUtil"
    private const val MAX_CONCURRENT_DOWNLOADS = 4

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Resolves an appropriate Referer header for strict anti-hotlinking CDNs (Weibo, Bilibili, Xiaohongshu, etc.).
     */
    internal fun resolveReferer(imageUrl: String, pageUrl: String? = null): String {
        val lower = imageUrl.lowercase(Locale.ROOT)
        return when {
            lower.contains("sinaimg.cn") -> "https://weibo.com/"
            lower.contains("hdslb.com") -> "https://www.bilibili.com/"
            lower.contains("xhscdn.com") -> "https://www.xiaohongshu.com/"
            lower.contains("twimg.com") -> "https://x.com/"
            lower.contains("douyinpic.com") || lower.contains("byteimg.com") -> "https://www.douyin.com/"
            !pageUrl.isNullOrBlank() -> pageUrl
            else -> imageUrl
        }
    }

    /**
     * Downloads a list of image URLs concurrently on Dispatchers.IO and saves them to Pictures/Seal/<title>.
     * Scans each file into MediaStore so it appears immediately in the device's Gallery.
     */
    suspend fun downloadImages(
        appContext: Context = context,
        imageUrls: List<String>,
        albumTitle: String = "Images",
        pageUrl: String? = null,
        onProgress: ((current: Int, total: Int) -> Unit)? = null,
    ): List<File> = withContext(Dispatchers.IO) {
        if (imageUrls.isEmpty()) return@withContext emptyList()

        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val sealDir = File(picturesDir, "Seal")
        val cleanAlbumName = albumTitle.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().ifEmpty { "Images" }
        val targetFolder = File(sealDir, cleanAlbumName).apply { mkdirs() }

        val total = imageUrls.size
        val completedCount = AtomicInteger(0)
        val semaphore = Semaphore(MAX_CONCURRENT_DOWNLOADS)
        val batchTimestamp = System.currentTimeMillis()

        ToastUtil.makeToastSuspend(
            appContext.getString(R.string.downloading_images, 1, total)
        )

        val downloadedFiles = coroutineScope {
            imageUrls.mapIndexed { index, url ->
                async {
                    semaphore.withPermit {
                        var savedFile: File? = null
                        try {
                            val extension = detectExtension(url)
                            val fileName = "img_${batchTimestamp}_${index + 1}$extension"
                            val destFile = File(targetFolder, fileName)
                            val referer = resolveReferer(url, pageUrl)

                            val request = Request.Builder()
                                .url(url)
                                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")
                                .header("Referer", referer)
                                .build()

                            client.newCall(request).execute().use { response ->
                                if (response.isSuccessful) {
                                    response.body?.byteStream()?.use { input ->
                                        FileOutputStream(destFile).use { output ->
                                            input.copyTo(output)
                                        }
                                    }
                                    savedFile = destFile
                                    MediaScannerConnection.scanFile(
                                        appContext,
                                        arrayOf(destFile.absolutePath),
                                        null,
                                        null
                                    )
                                } else {
                                    Log.w(TAG, "Failed to download image: $url HTTP ${response.code}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error downloading image: $url", e)
                        } finally {
                            val current = completedCount.incrementAndGet()
                            onProgress?.invoke(current, total)
                        }
                        savedFile
                    }
                }
            }.awaitAll().filterNotNull()
        }

        if (downloadedFiles.isNotEmpty()) {
            ToastUtil.makeToastSuspend(
                appContext.getString(R.string.images_download_success, downloadedFiles.size)
            )
        }

        downloadedFiles
    }

    private fun detectExtension(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains(".png") -> ".png"
            lower.contains(".webp") -> ".webp"
            lower.contains(".gif") -> ".gif"
            lower.contains(".heic") -> ".heic"
            lower.contains(".bmp") -> ".bmp"
            else -> ".jpg"
        }
    }
}
