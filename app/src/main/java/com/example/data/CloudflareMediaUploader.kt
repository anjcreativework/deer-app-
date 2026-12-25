package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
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

    /**
     * Upload a publisher ZIP to private Cloudflare R2 storage through the authenticated Worker.
     * R2 credentials never leave Cloudflare.
     */
    suspend fun uploadGameZip(uri: Uri, fileName: String): String = withContext(Dispatchers.IO) {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in to submit a game.")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not verify your account. Please sign in again.")
        val resolver = Firebase.auth.app.applicationContext.contentResolver
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected ZIP file.")
        require(bytes.size >= 4 && bytes.size <= 50 * 1024 * 1024) {
            "Choose a ZIP package smaller than 50 MB."
        }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "game.zip" }
        val endpoint = Uri.parse("$API_BASE/v1/games/zip").buildUpon()
            .appendQueryParameter("name", safeName).build().toString()
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 90_000
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/zip")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val error = runCatching {
                    JSONObject(body).optString("message").ifBlank { JSONObject(body).optString("error") }
                }.getOrNull().orEmpty()
                throw IllegalStateException(error.ifBlank { "ZIP upload failed ($code)." })
            }
            val key = JSONObject(body).optString("key")
            require(key.startsWith("html5_game_submissions/${user.uid}/")) {
                "Storage returned an invalid private ZIP key."
            }
            key
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Queue an authenticated private ZIP download using Android DownloadManager.
     * The Worker checks Firebase identity and publisher/admin ownership before streaming bytes.
     */
    suspend fun downloadGameZip(context: Context, key: String): Long = withContext(Dispatchers.IO) {
        require(key.startsWith("html5_game_submissions/") && !key.contains("..")) {
            "Invalid private game ZIP reference."
        }
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in to download this ZIP.")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not verify your account. Please sign in again.")
        val endpoint = Uri.parse("$API_BASE/v1/games/zip").buildUpon()
            .appendQueryParameter("key", key).build()
        // Verify the private object and admin permission before asking DownloadManager
        // to queue it. DownloadManager hides the Worker response body, which previously
        // made 403/404 responses look like an unexplained "Game not found" failure.
        val check = (URL(endpoint.toString()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/zip, application/json")
        }
        try {
            val code = check.responseCode
            if (code !in 200..299) {
                val body = (check.errorStream ?: check.inputStream).bufferedReader().use { it.readText() }
                val error = runCatching {
                    val json = JSONObject(body)
                    json.optString("message").ifBlank { json.optString("error") }
                }.getOrNull().orEmpty()
                val message = when {
                    code == 401 -> "Your sign-in session expired. Sign in again and retry."
                    code == 403 -> "Admin permission is not accepted by the game ZIP service. Check the signed-in admin email."
                    code == 404 && error == "GAME_ZIP_NOT_FOUND" -> "The submitted ZIP is missing from Cloudflare storage. This submission must be uploaded again."
                    code == 404 -> "The game ZIP endpoint or file was not found."
                    else -> error.ifBlank { "Game ZIP review failed (HTTP $code)." }
                }
                throw IllegalStateException(message)
            }
            // Read a byte to force the response body to start successfully before queuing.
            check.inputStream.use { it.read() }
        } finally {
            check.disconnect()
        }
        val request = DownloadManager.Request(endpoint)
            .setTitle("DEER HTML5 game ZIP")
            .setDescription("Downloading private publisher submission")
            .setMimeType("application/zip")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "DEER-game-submission.zip")
            .addRequestHeader("Authorization", "Bearer $token")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
    }
}
