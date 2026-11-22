package com.junkfood.seal.util

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object ImageDownloadUtil {

    private const val TAG = "ImageDownloadUtil"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Downloads a list of image URLs concurrently on Dispatchers.IO and saves them to Pictures/Seal/<title>.
     * Scans each file into MediaStore so it appears immediately in the device's Gallery.
     */
    suspend fun downloadImages(
        appContext: Context = context,
        imageUrls: List<String>,
        albumTitle: String = "Images",
        onProgress: ((current: Int, total: Int) -> Unit)? = null,
    ): List<File> = withContext(Dispatchers.IO) {
        if (imageUrls.isEmpty()) return@withContext emptyList()

        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val sealDir = File(picturesDir, "Seal")
        val cleanAlbumName = albumTitle.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().ifEmpty { "Images" }
        val targetFolder = File(sealDir, cleanAlbumName).apply { mkdirs() }

        val downloadedFiles = ArrayList<File>()
        val total = imageUrls.size

        ToastUtil.makeToastSuspend(
            appContext.getString(R.string.downloading_images, 1, total)
        )

        imageUrls.forEachIndexed { index, url ->
            try {
                val extension = detectExtension(url)
                val fileName = "img_${System.currentTimeMillis()}_${index + 1}$extension"
                val destFile = File(targetFolder, fileName)

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    .header("Referer", url)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        response.body?.byteStream()?.use { input ->
                            FileOutputStream(destFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        downloadedFiles.add(destFile)
                        // Scan into gallery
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
            }

            onProgress?.invoke(index + 1, total)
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
