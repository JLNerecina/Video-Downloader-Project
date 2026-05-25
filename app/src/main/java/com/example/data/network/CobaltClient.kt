package com.example.data.network

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

class CobaltClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(CobaltRequest::class.java)
    private val responseAdapter = moshi.adapter(CobaltResponse::class.java)

    companion object {
        private const val TAG = "CobaltClient"
        
        // List of reliable public instances of Cobalt API
        val PUBLIC_INSTANCES = listOf(
            "https://api.cobalt.tools/",
            "https://cobalt.colb.co/",
            "https://cobalt-api.kwi7.dev/",
            "https://cobalt.hyper.lol/"
        )
    }

    /**
     * Submit video URL to Cobalt API to recover direct downloading streams.
     * Uses fallback instances automatically if a connection fails.
     */
    suspend fun getDownloadInfo(
        videoUrl: String,
        selectedInstance: String,
        videoQuality: String,
        audioOnly: Boolean
    ): CobaltResponse = withContext(Dispatchers.IO) {
        val requestBodyJson = requestAdapter.toJson(
            CobaltRequest(
                url = videoUrl,
                videoQuality = videoQuality,
                audioOnly = audioOnly
            )
        )
        
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = requestBodyJson.toRequestBody(mediaType)

        // Try selected instance first
        val instancesToTry = mutableListOf(selectedInstance)
        instancesToTry.addAll(PUBLIC_INSTANCES.filter { it != selectedInstance })

        var lastException: Exception? = null

        for (host in instancesToTry) {
            val fullUrl = if (host.endsWith("/")) host else "$host/"
            try {
                Log.d(TAG, "Requesting download info via: $fullUrl")
                val request = Request.Builder()
                    .url(fullUrl)
                    .post(requestBody)
                    .addHeader("Accept", "application/json")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string() ?: throw IOException("Empty response body")
                        val cobaltResponse = responseAdapter.fromJson(responseBody)
                        if (cobaltResponse != null) {
                            if (cobaltResponse.status == "error") {
                                throw IOException(cobaltResponse.text ?: cobaltResponse.error ?: "API returned unknown error")
                            }
                            return@withContext cobaltResponse
                        }
                    } else {
                        val errorMsg = response.body?.string() ?: ""
                        Log.e(TAG, "Instance $host failed with status ${response.code}: $errorMsg")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error connecting to $host", e)
                lastException = e
            }
        }

        throw lastException ?: IOException("Failed to communicate with any Cobalt API instance.")
    }

    /**
     * Stream binary bytes from direct media URL and write them straight to device gallery via MediaStore.
     */
    suspend fun downloadMedia(
        context: Context,
        mediaUrl: String,
        isAudio: Boolean,
        customTitle: String?,
        onProgress: (bytesDownloaded: Long, totalBytes: Long, speedKBps: Double) -> Unit
    ): Uri = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(mediaUrl)
            .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to stream raw file bytes ($response)")
            }

            val body = response.body ?: throw IOException("Stream content is empty")
            val totalBytes = body.contentLength()
            val inputStream: InputStream = body.byteStream()

            val title = customTitle ?: "Download_${System.currentTimeMillis()}"
            val extension = if (isAudio) "mp3" else "mp4"
            val mimeType = if (isAudio) "audio/mpeg" else "video/mp4"
            val filename = "$title.$extension"

            val resolver = context.contentResolver
            val contentUri: Uri = if (isAudio) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relativeSubPath = if (isAudio) "Music/VideoDownloader" else "Movies/VideoDownloader"
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeSubPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val targetUri = resolver.insert(contentUri, contentValues)
                ?: throw IOException("Failed to reserve media file entry in MediaStore")

            try {
                resolver.openOutputStream(targetUri)?.use { outputStream ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    var totalRead: Long = 0
                    val startTime = System.currentTimeMillis()
                    var lastUpdate = System.currentTimeMillis()

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalRead += bytesRead

                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 150) { // Throttle notifications, improves layout refresh rate
                            val elapsedSeconds = (now - startTime) / 1000.0
                            val speedKBps = if (elapsedSeconds > 0) (totalRead / 1024.0) / elapsedSeconds else 0.0
                            onProgress(totalRead, totalBytes, speedKBps)
                            lastUpdate = now
                        }
                    }

                    // Perform one final progress update
                    val elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000.0
                    val speedKBps = if (elapsedSeconds > 0) (totalRead / 1024.0) / elapsedSeconds else 0.0
                    onProgress(totalRead, totalBytes, speedKBps)
                } ?: throw IOException("Failed to open media output path stream")

                // Mark file as fully loaded on Q+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(targetUri, contentValues, null, null)
                }

                return@withContext targetUri
            } catch (e: Exception) {
                // If anything fails, clean up the incomplete reserved file
                resolver.delete(targetUri, null, null)
                throw e
            }
        }
    }
}
