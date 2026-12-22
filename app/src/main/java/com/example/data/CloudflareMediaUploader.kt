package com.example.data

import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Uploads public app images through the authenticated DEER Worker to Cloudflare R2.
 * No R2 credentials are stored in the Android application.
 */
object CloudflareMediaUploader {
    private const val API_BASE = "https://deer-reward-api.asampathdk.workers.dev"
    private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024
    private const val MAX_VIDEO_BYTES = 50 * 1024 * 1024

    suspend fun uploadVideo(uri: Uri): String = withContext(Dispatchers.IO) {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in to upload a video.")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not verify your account. Please sign in again.")
        val resolver = Firebase.auth.app.applicationContext.contentResolver
        val mimeType = (resolver.getType(uri) ?: "video/mp4").lowercase().substringBefore(';')
        require(mimeType in setOf("video/mp4", "video/webm")) { "Choose an MP4 or WebM video." }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected video.")
        require(bytes.isNotEmpty() && bytes.size <= MAX_VIDEO_BYTES) { "Choose a video smaller than 50 MB." }
        val connection = (URL("$API_BASE/v1/media/upload?scope=community-video").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 90_000
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", mimeType)
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(body).optString("message").ifBlank { JSONObject(body).optString("error") } }.getOrNull().orEmpty()
                throw IllegalStateException(message.ifBlank { "Video upload failed ($code)." })
            }
            val videoUrl = JSONObject(body).optString("url")
            require(videoUrl.startsWith("$API_BASE/media/")) { "Storage did not return a valid video URL." }
            videoUrl
        } finally {
            connection.disconnect()
        }
    }

    suspend fun upload(uri: Uri, scope: String): String = withContext(Dispatchers.IO) {
        require(scope in setOf("marketplace", "community-cover", "community-avatar", "community-post")) {
            "Unsupported image upload type."
        }
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in to upload an image.")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not verify your account. Please sign in again.")
        val resolver = Firebase.auth.app.applicationContext.contentResolver
        val mimeType = (resolver.getType(uri) ?: "image/jpeg").lowercase().substringBefore(';')
        require(mimeType in setOf("image/jpeg", "image/png", "image/webp")) {
            "Choose a JPG, PNG or WebP image."
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(bytes.isNotEmpty() && bytes.size <= MAX_IMAGE_BYTES) {
            "Choose an image smaller than 8 MB."
        }

        val connection = (URL("$API_BASE/v1/media/upload?scope=$scope").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 45_000
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", mimeType)
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching {
                    JSONObject(body).optString("message").ifBlank {
                        JSONObject(body).optString("error")
                    }
                }.getOrNull().orEmpty()
                throw IllegalStateException(message.ifBlank { "Image upload failed ($code)." })
            }
            val imageUrl = JSONObject(body).optString("url")
            require(imageUrl.startsWith("$API_BASE/media/")) {
                "Storage did not return a valid image URL."
            }
            imageUrl
        } finally {
            connection.disconnect()
        }
    }
}
