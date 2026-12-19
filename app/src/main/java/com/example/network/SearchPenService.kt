package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.math.max

data class SearchImageResult(
    val id: String,
    val title: String,
    val thumbUrl: String,
    val imageUrl: String,
    val width: Int,
    val height: Int,
)

/**
 * Zero-API-key internet image search powered by Wikimedia Commons public API.
 * Safe, HTTPS-only, educational-friendly photos & diagrams for smart interactive panels.
 * Downloads images downsampled to RGB_565 so older low-RAM panels stay fast and never hit OOM.
 */
object SearchPenService {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val USER_AGENT = "BoardSyncSmartBoard/1.0 (https://github.com)"

    suspend fun searchImages(query: String, limit: Int = 18): Result<List<SearchImageResult>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext Result.success(emptyList())

            runCatching {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val url =
                    "https://commons.wikimedia.org/w/api.php" +
                        "?action=query&generator=search" +
                        "&gsrsearch=$encoded" +
                        "&gsrnamespace=6" +
                        "&gsrlimit=$limit" +
                        "&prop=imageinfo" +
                        "&iiprop=url|size|mime" +
                        "&iiurlwidth=480" +
                        "&format=json"

                val body = httpGetString(url)
                val root = JSONObject(body)
                val pages = root.optJSONObject("query")?.optJSONObject("pages")
                    ?: return@runCatching emptyList()

                val results = mutableListOf<SearchImageResult>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val page = pages.optJSONObject(key) ?: continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime", "").lowercase()
                    if (mime !in listOf("image/jpeg", "image/png", "image/webp")) continue

                    val thumbUrl = info.optString("thumburl", "").ifBlank { info.optString("url", "") }
                    val fullUrl = info.optString("url", "").ifBlank { thumbUrl }
                    if (!thumbUrl.startsWith("https://") || !fullUrl.startsWith("https://")) continue

                    val rawTitle = page.optString("title", "Image")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .take(48)

                    results.add(
                        SearchImageResult(
                            id = key,
                            title = rawTitle,
                            thumbUrl = thumbUrl,
                            imageUrl = if (info.optInt("width", 0) > 1200) thumbUrl else fullUrl,
                            width = info.optInt("thumbwidth", info.optInt("width", 400)),
                            height = info.optInt("thumbheight", info.optInt("height", 300)),
                        )
                    )
                }
                results
            }
        }

    suspend fun loadThumbnailBitmap(urlString: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!urlString.startsWith("https://")) return@withContext null
        runCatching {
            val conn = openConn(urlString)
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val bytes = conn.inputStream.readBytes()
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inSampleSize = if (bytes.size > 180_000) 2 else 1
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun downloadImageToCache(
        context: Context,
        urlString: String,
        maxDimension: Int = 720,
    ): Pair<String, Pair<Float, Float>>? = withContext(Dispatchers.IO) {
        if (!urlString.startsWith("https://")) return@withContext null
        runCatching {
            val conn = openConn(urlString)
            val bytes = try {
                if (conn.responseCode !in 200..299) return@runCatching null
                conn.inputStream.readBytes()
            } finally {
                conn.disconnect()
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
                sample *= 2
            }
            val bmp = BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                },
            ) ?: return@runCatching null

            val dir = File(context.cacheDir, "board_images").apply { mkdirs() }
            val outFile = File(dir, "search_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            val ratio = bmp.height.toFloat() / max(bmp.width.toFloat(), 1f)
            val displayW = 340f
            val displayH = (displayW * ratio).coerceIn(150f, 440f)
            bmp.recycle()
            outFile.absolutePath to (displayW to displayH)
        }.getOrNull()
    }

    private fun httpGetString(urlString: String): String {
        val conn = openConn(urlString)
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConn(urlString: String): HttpURLConnection {
        if (!urlString.startsWith("https://")) throw SecurityException("HTTPS required")
        return (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json,image/*")
        }
    }
}
