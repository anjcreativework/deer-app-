package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CloudflareHtml5Game(
    val id: String, val title: String, val description: String, val category: String,
    val publisherId: String, val publisherName: String, val sourceType: String,
    val sourceUrl: String, val zipObject: String, val playUrl: String,
    val status: String, val iconUrl: String = "", val playCount: Long = 0
)

object CloudflareGamesApi {
    private const val BASE = "https://deer-reward-api.asampathdk.workers.dev"

    private suspend fun request(path: String, method: String = "GET", body: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        val user = Firebase.auth.currentUser ?: error("Please sign in again.")
        val token = user.getIdToken(true).await().token ?: error("Could not verify your DEER account.")
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val result = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                val detail = result.optString("message").ifBlank { result.optString("error") }.ifBlank { "HTTP $code" }
                error("Cloudflare Games API: $detail")
            }
            result
        } finally { connection.disconnect() }
    }

    private fun parse(o: JSONObject) = CloudflareHtml5Game(
        o.optString("id"), o.optString("title"), o.optString("description"), o.optString("category"),
        o.optString("publisherId"), o.optString("publisherName"), o.optString("sourceType"),
        o.optString("sourceUrl"), o.optString("zipObject"), o.optString("playUrl"),
        o.optString("status"), o.optString("iconUrl"), o.optLong("playCount")
    )

    suspend fun list(scope: String): List<CloudflareHtml5Game> {
        val result = request("/v1/games?scope=$scope")
        val array = result.optJSONArray("games") ?: JSONArray()
        return (0 until array.length()).map { parse(array.getJSONObject(it)) }
    }

    suspend fun submit(title: String, description: String, category: String, publisherName: String,
                       sourceUrl: String, zipObject: String, iconUrl: String): CloudflareHtml5Game {
        val body = JSONObject().put("title", title).put("description", description)
            .put("category", category).put("publisherName", publisherName)
            .put("sourceUrl", sourceUrl).put("zipObject", zipObject).put("iconUrl", iconUrl)
        return parse(request("/v1/games", "POST", body).getJSONObject("game"))
    }

    suspend fun delete(id: String) { request("/v1/games/${java.net.URLEncoder.encode(id, "UTF-8")}", "DELETE") }
    suspend fun review(id: String, status: String, playUrl: String = "") {
        request("/v1/games/${java.net.URLEncoder.encode(id, "UTF-8")}/review", "POST",
            JSONObject().put("status", status).put("playUrl", playUrl))
    }
    suspend fun played(id: String) {
        request("/v1/games/${java.net.URLEncoder.encode(id, "UTF-8")}/play", "POST", JSONObject())
    }
}
