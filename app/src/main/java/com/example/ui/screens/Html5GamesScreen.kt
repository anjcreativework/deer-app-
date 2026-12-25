package com.example.ui.screens

import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.runtime.*
import com.google.firebase.firestore.ListenerRegistration
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ADMIN_BOOTSTRAP_EMAILS
import com.example.data.CloudflareMediaUploader
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

private data class Html5Game(
    val id: String,
    val title: String,
    val description: String,
    val logoUrl: String,
    val category: String,
    val publisherId: String,
    val publisherName: String,
    val sourceType: String,
    val sourceUrl: String,
    val zipObject: String,
    val playUrl: String,
    val status: String
)

@Composable
fun Html5GamesScreen(isAdmin: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)) }
    val signedInUser = Firebase.auth.currentUser
    val uid = signedInUser?.uid.orEmpty()
    // Keep the bootstrap administrator visible even if the ViewModel admin check is still refreshing.
    val canManageGames = isAdmin || (signedInUser?.isEmailVerified == true && signedInUser.email.orEmpty().lowercase(Locale.ROOT) in ADMIN_BOOTSTRAP_EMAILS)
    val scope = rememberCoroutineScope()
    var games by remember { mutableStateOf<List<Html5Game>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Html5Game?>(null) }
    var section by remember { mutableStateOf("Games") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var logoName by remember { mutableStateOf("") }
    var gameToDelete by remember { mutableStateOf<Html5Game?>(null) }
    var category by remember { mutableStateOf("Arcade") }
    var hostedUrl by remember { mutableStateOf("") }
    var zipUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var zipName by remember { mutableStateOf("") }
    var publishingUrls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        logoUri = uri
        logoName = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selected image"
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        zipUri = uri
        zipName = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selected ZIP"
    }

    DisposableEffect(uid, canManageGames) {
        val registrations = mutableListOf<ListenerRegistration>()
        val approved = linkedMapOf<String, Html5Game>()
        val own = linkedMapOf<String, Html5Game>()
        fun parse(d: com.google.firebase.firestore.DocumentSnapshot): Html5Game = Html5Game(
            d.id, d.getString("title").orEmpty(), d.getString("description").orEmpty(),
            d.getString("logoUrl").orEmpty(), d.getString("category").orEmpty(), d.getString("publisherId").orEmpty(),
            d.getString("publisherName").orEmpty(), d.getString("sourceType").orEmpty(),
            d.getString("sourceUrl").orEmpty(), d.getString("zipObject").orEmpty(),
            d.getString("playUrl").orEmpty(), d.getString("status").orEmpty())
        fun publish() { games = (approved.values + own.values).distinctBy { it.id }; loading = false }
        if (uid.isBlank()) {
            loading = false
            message = "Please sign in to use DEER Games."
        } else try {
            if (canManageGames) {
                registrations += db.collection("html5_games").addSnapshotListener { snap, err ->
                    if (err != null) {
                        loading = false
                        message = err.localizedMessage ?: "Unable to load admin submissions."
                    } else {
                        games = snap?.documents.orEmpty().map(::parse)
                        loading = false
                        message = null
                    }
                }
            } else {
                registrations += db.collection("html5_games").whereEqualTo("status", "approved").addSnapshotListener { snap, err ->
                    if (err != null) {
                        loading = false
                        message = err.localizedMessage ?: "Unable to load approved games."
                    } else {
                        approved.clear()
                        snap?.documents.orEmpty().map(::parse).forEach { approved[it.id] = it }
                        publish()
                    }
                }
                registrations += db.collection("html5_games").whereEqualTo("publisherId", uid).addSnapshotListener { snap, err ->
                    if (err != null) {
                        loading = false
                        message = err.localizedMessage ?: "Unable to load your submissions."
                    } else {
                        own.clear()
                        snap?.documents.orEmpty().map(::parse).forEach { own[it.id] = it }
                        publish()
                    }
                }
            }
        } catch (e: Exception) {
            loading = false
            message = e.localizedMessage ?: "Unable to connect to DEER Games."
        }
        onDispose { registrations.forEach { it.remove() } }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Games", "Publisher").plus(if (canManageGames) listOf("Admin") else emptyList()).forEach { tab ->
                FilterChip(selected = section == tab, onClick = { section = tab }, label = { Text(tab) })
            }
        }
        when (section) {
            "Games" -> {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (games.filter { it.status == "approved" && it.playUrl.isNotBlank() }.isEmpty()) {
                    Text("No approved games are available yet.", color = DeerTextSecondary, modifier = Modifier.padding(16.dp))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(games.filter { it.status == "approved" && it.playUrl.isNotBlank() }, key = { it.id }) { game ->
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    if (game.logoUrl.isNotBlank()) AsyncImage(model = game.logoUrl, contentDescription = "${game.title} logo", contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(game.title, style = MaterialTheme.typography.titleMedium, color = DeerCyan)
                                        Text(game.description, color = DeerTextPrimary)
                                    }
                                }
                                Text("${game.category} · Publisher: ${game.publisherName}", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        selected = game
                                        scope.launch {
                                            runCatching {
                                                db.collection("html5_games").document(game.id).update(
                                                    "playCount", com.google.firebase.firestore.FieldValue.increment(1),
                                                    "lastPlayedAt", com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                ).await()
                                            }
                                        }
                                    }, modifier = Modifier.weight(1f)) { Text("Play") }
                                    OutlinedButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Play ${game.title} on DEER Games: ${game.playUrl}")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Invite friends to DEER Games"))
                                        scope.launch {
                                            runCatching {
                                                db.collection("game_invites").add(mapOf(
                                                    "gameId" to game.id, "inviterId" to uid,
                                                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                    "channel" to "share_sheet"
                                                )).await()
                                            }
                                        }
                                    }) { Text("Invite") }
                                }
                            }
                        }
                    }
                }
            }
            "Publisher" -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    item {
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Submit a HTML5 game", style = MaterialTheme.typography.titleMedium)
                                Text("Submit a hosted HTTPS game URL or upload a ZIP package. Every submission stays private until admin approval.", color = DeerTextSecondary)
                                OutlinedTextField(title, { title = it.take(70) }, label = { Text("Game title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(description, { description = it.take(400) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (logoUri == null) "Upload game logo (JPG / PNG / WebP)" else "Logo selected: $logoName")
                                }
                                if (logoUri != null) AsyncImage(model = logoUri, contentDescription = "Selected game logo", contentScale = ContentScale.Crop, modifier = Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)))
                                Text("Optional game logo · Maximum 8 MB.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Arcade", "Puzzle", "Racing", "Strategy", "Casual").forEach { c ->
                                        FilterChip(
                                            modifier = Modifier.widthIn(min = 94.dp),
                                            selected = category == c,
                                            onClick = { category = c },
                                            label = { Text(c, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                OutlinedTextField(hostedUrl, { hostedUrl = it.trim() }, label = { Text("Hosted game HTTPS URL (optional)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedButton(onClick = { picker.launch("application/zip") }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (zipUri == null) "Choose HTML5 ZIP package" else "ZIP selected: $zipName")
                                }
                                Text("ZIP limit: 50 MB. ZIP files are stored as private submissions; an administrator must inspect, extract and publish them to the approved game host before they can be played.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
                                Button(enabled = !busy && title.isNotBlank() && description.isNotBlank() &&
                                    (hostedUrl.isNotBlank() || zipUri != null) &&
                                    (hostedUrl.isBlank() || isSafeGameUrl(hostedUrl)),
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            try {
                                                val user = Firebase.auth.currentUser ?: error("Please sign in again.")
                                                var objectKey = ""
                                                val logoUrl = if (logoUri != null) CloudflareMediaUploader.upload(logoUri!!, "community-avatar") else ""
                                                if (zipUri != null) {
                                                    objectKey = CloudflareMediaUploader.uploadGameZip(zipUri!!, zipName)
                                                }
                                                val ref = db.collection("html5_games").document()
                                                ref.set(mapOf(
                                                    "title" to title.trim(), "description" to description.trim(),
                                                    "category" to category, "logoUrl" to logoUrl, "publisherId" to user.uid,
                                                    "publisherName" to (user.displayName ?: user.email ?: "Publisher"),
                                                    "sourceType" to if (zipUri != null && hostedUrl.isNotBlank()) "both" else if (zipUri != null) "zip" else "url",
                                                    "sourceUrl" to hostedUrl.trim(), "zipObject" to objectKey,
                                                    "playUrl" to "", "status" to "pending", "playCount" to 0L,
                                                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                )).await()
                                                title = ""; description = ""; hostedUrl = ""; zipUri = null; zipName = ""; logoUri = null; logoName = ""
                                                message = "Game submitted. It will appear after admin approval and publishing."
                                            } catch (e: Exception) { message = e.localizedMessage ?: "Submission failed." }
                                            finally { busy = false }
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Submitting…" else "Submit for Admin Approval") }
                            }
                        }
                    }
                    item { Text("Your submissions", style = MaterialTheme.typography.titleMedium) }
                    items(games.filter { it.publisherId == uid }, key = { "mine_${it.id}" }) { game ->
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    if (game.logoUrl.isNotBlank()) AsyncImage(model = game.logoUrl, contentDescription = "${game.title} logo", contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)))
                                    Column { Text(game.title, color = DeerTextPrimary); Text("Status: ${game.status}", color = DeerTextSecondary) }
                                }
                            }
                        }
                    }
                }
            }
            "Admin" -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    item {
                        val pendingCount = games.count { it.status == "pending" }
                        Text("Pending approval ($pendingCount)", style = MaterialTheme.typography.titleMedium, color = DeerCyan)
                        if (pendingCount == 0) Text("No pending game submissions.", color = DeerTextSecondary)
                    }
                    items(games.sortedWith(compareBy<Html5Game> { if (it.status == "pending") 0 else 1 }.thenBy { it.title.lowercase() }), key = { "admin_${it.id}" }) { game ->
                        var publishUrl by remember(game.id) { mutableStateOf(game.playUrl) }
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    if (game.logoUrl.isNotBlank()) AsyncImage(model = game.logoUrl, contentDescription = "${game.title} logo", contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
                                    Column(Modifier.weight(1f)) {
                                        Text(game.title, style = MaterialTheme.typography.titleMedium)
                                        Text("Publisher: ${game.publisherName} · Source: ${game.sourceType} · Status: ${game.status}", color = DeerTextSecondary)
                                    }
                                }
                                TextButton(onClick = { if (canManageGames) gameToDelete = game }) { Text("Delete game", color = MaterialTheme.colorScheme.error) }
                                Text(game.description, color = DeerTextPrimary)
                                if (game.zipObject.isNotBlank()) {
                                    Text("Private ZIP submission attached", style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(onClick = {
                                        busy = true
                                        scope.launch {
                                            runCatching {
                                                CloudflareMediaUploader.downloadGameZip(context, game.zipObject)
                                                message = "Private ZIP download started. Check your Downloads notification."
                                            }.onFailure { message = it.localizedMessage ?: "Unable to open private ZIP." }
                                            busy = false
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("Review / Download ZIP") }
                                }
                                OutlinedTextField(publishUrl, { publishUrl = it.trim() }, label = { Text("Approved hosted play URL") }, modifier = Modifier.fillMaxWidth())
                                Text("For ZIP submissions, inspect and extract the archive safely, then enter the deployed HTTPS URL. Never run untrusted ZIP contents directly inside the app.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (game.status == "approved") {
                                        OutlinedButton(enabled = !busy, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { db.collection("html5_games").document(game.id).update(
                                                    mapOf("status" to "suspended",
                                                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                        "reviewedBy" to uid)).await()
                                                }.onFailure { message = it.localizedMessage ?: "Suspend failed." }
                                                busy = false
                                            }
                                        }, modifier = Modifier.weight(1f)) { Text("Suspend game") }
                                    } else {
                                        OutlinedButton(enabled = !busy, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { db.collection("html5_games").document(game.id).update(
                                                    mapOf("status" to "rejected", "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                        "reviewedBy" to uid)).await()
                                                }.onFailure { message = it.localizedMessage ?: "Reject failed." }
                                                busy = false
                                            }
                                        }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                        Button(enabled = !busy && isSafeGameUrl(publishUrl), onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { db.collection("html5_games").document(game.id).update(
                                                    mapOf("status" to "approved", "playUrl" to publishUrl,
                                                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                        "reviewedBy" to uid)).await()
                                                }.onFailure { message = it.localizedMessage ?: "Approval failed." }
                                                busy = false
                                            }
                                        }, modifier = Modifier.weight(1f)) { Text("Approve & Publish") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        message?.let { Text(it, color = DeerTextSecondary, modifier = Modifier.padding(6.dp)) }
    }


    gameToDelete?.let { game ->
        AlertDialog(
            onDismissRequest = { if (!busy) gameToDelete = null },
            title = { Text("Delete game permanently?") },
            text = { Text("This removes the game from DEER Games. This action cannot be undone.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    if (!canManageGames) { gameToDelete = null; return@TextButton }
                    busy = true
                    scope.launch {
                        try {
                            db.collection("html5_games").document(game.id).delete().await()
                            message = "Game deleted successfully."
                        } catch (e: Exception) {
                            message = e.localizedMessage ?: "Unable to delete this game."
                        } finally {
                            busy = false
                            gameToDelete = null
                        }
                    }
                }) { Text(if (busy) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { gameToDelete = null }) { Text("Cancel") } }
        )
    }

    selected?.let { game ->
        var gameLoading by remember(game.id) { mutableStateOf(true) }
        var gameLoadError by remember(game.id) { mutableStateOf<String?>(null) }
        var gameWebView by remember(game.id) { mutableStateOf<WebView?>(null) }
        var gameReady by remember(game.id) { mutableStateOf(false) }
        DisposableEffect(game.id) {
            onDispose {
                gameWebView?.let { webView ->
                    runCatching {
                        webView.stopLoading()
                        webView.loadUrl("about:blank")
                        webView.removeAllViews()
                        webView.destroy()
                    }
                }
                gameWebView = null
            }
        }
        Dialog(onDismissRequest = { selected = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().padding(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(game.title, color = DeerTextPrimary, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { selected = null }) { Text("Close") }
                }
                if (gameLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                gameLoadError?.let { error ->
                    Text("Game load failed: $error", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
                    TextButton(onClick = { gameLoadError = null; gameLoading = true; gameWebView?.reload() }) { Text("Retry") }
                }
                AndroidView(
                    // Keep the WebView inside the remaining Column space so diagnostic
                    // messages and Retry controls remain visible above it.
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            // Bundled games are loaded with an HTTPS base origin rather than file://.
                            // This avoids Android WebView file-origin restrictions and enables DOM storage.
                            val isLocalGame = game.sourceType.equals("builtin", ignoreCase = true) || game.id == "builtin_bubble_shooter" || game.title.trim().equals("Bubble Shooter", ignoreCase = true)
                            gameWebView = this
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.safeBrowsingEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.mediaPlaybackRequiresUserGesture = false
                            // Never expose file:// access. Bundled assets are served through
                            // WebViewAssetLoader under the virtual HTTPS appassets origin.
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.allowFileAccessFromFileURLs = false
                            settings.allowUniversalAccessFromFileURLs = false
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage): Boolean {
                                    android.util.Log.e("DEER_GAME_WEB", "${consoleMessage.message()} -- ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()}")
                                    return true
                                }
                            }
                            if (isLocalGame) {
                                addJavascriptInterface(object {
                                    @JavascriptInterface
                                    fun onGameReady() {
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            gameReady = true
                                            gameLoading = false
                                            gameLoadError = null
                                        }
                                    }
                                    @JavascriptInterface
                                    fun onGameError(error: String, line: Int) {
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            gameLoading = false
                                            gameLoadError = "Game JavaScript error: $error (line $line)"
                                        }
                                    }
                                }, "DEER_NATIVE")
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                                    gameLoading = true
                                    gameLoadError = null
                                    gameReady = false
                                    if (isLocalGame) view.postDelayed({
                                        if (!gameReady && gameLoadError == null) {
                                            gameLoading = false
                                            gameLoadError = "Timed out waiting for the bundled game. URL: " + (view.url ?: url)
                                        }
                                    }, 12000)
                                }
                                override fun onPageFinished(view: WebView, url: String) {
                                    if (!isLocalGame) {
                                        // WebView may finish a request with an empty document.
                                        // Detect it instead of silently leaving a blank game surface.
                                        gameLoading = false
                                        view.postDelayed({
                                            if (gameLoadError == null && view.url == url) {
                                                view.evaluateJavascript("(function(){var b=document.body;return !b || (b.children.length===0 && !b.innerText.trim())})()") { result ->
                                                    if (result == "true" && gameLoadError == null) {
                                                        gameLoadError = "The game URL opened, but the page is empty. Check that the approved URL points directly to the game's index.html file."
                                                    }
                                                }
                                            }
                                        }, 2500)
                                    } else view.postDelayed({
                                        if (!gameReady && gameLoadError == null) {
                                            view.evaluateJavascript("(function(){return JSON.stringify({ready:document.readyState,title:document.title,body:document.body?document.body.innerText.slice(0,180):'no body',canvas:!!document.querySelector('canvas'),start:!!document.querySelector('button')})})()") { result ->
                                                gameLoading = false
                                                gameLoadError = "Game did not initialize. WebView check: $result"
                                            }
                                        }
                                    }, 8000)
                                }
                                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                                    if (request.isForMainFrame) {
                                        gameLoading = false
                                        gameLoadError = "Page load error: ${error.description} (code ${error.errorCode})"
                                    }
                                }
                                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: android.webkit.WebResourceResponse) {
                                    if (request.isForMainFrame && response.statusCode >= 400) {
                                        gameLoading = false
                                        gameLoadError = "HTTP ${response.statusCode} ${response.reasonPhrase}"
                                    }
                                }
                                override fun onReceivedSslError(view: WebView, handler: android.webkit.SslErrorHandler, error: android.net.http.SslError) {
                                    handler.cancel()
                                    gameLoading = false
                                    gameLoadError = "Secure connection failed. Check the game's HTTPS certificate."
                                }
                                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                                    gameLoading = false
                                    gameLoadError = "The game renderer stopped unexpectedly. Tap Retry to reload."
                                    return true
                                }
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val target = request.url
                                    if (isLocalGame) {
                                        val blocked = target.scheme != "https" || target.host != "appassets.androidplatform.net"
                                        if (blocked) {
                                            gameLoading = false
                                            gameLoadError = "Blocked unsafe navigation: $target"
                                        }
                                        return blocked
                                    }
                                    val blocked = target.scheme != "https"
                                    if (blocked) {
                                        gameLoading = false
                                        gameLoadError = "Blocked non-HTTPS game redirect: $target"
                                    }
                                    return blocked
                                }
                            }
                            if (isLocalGame) {
                                // Read the bundled asset directly and provide a secure HTTPS
                                // base origin. This avoids WebViewAssetLoader interception
                                // differences across Android System WebView versions.
                                val assetPath = when {
                                    game.id == "builtin_bubble_shooter_fresh" || game.id == "builtin_bubble_shooter" || game.title.trim().equals("Bubble Shooter", ignoreCase = true) ->
                                        "games/bubble-shooter-new/index.html"
                                    game.id == "builtin_tap_test" || game.title.trim().equals("DEER Tap Test", ignoreCase = true) ->
                                        "games/tap-test/index.html"
                                    else -> {
                                        gameLoading = false
                                        gameLoadError = "This built-in game is not available in this app version."
                                        return@apply
                                    }
                                }
                                android.util.Log.i("DEER_GAME_WEB", "Loading built-in game id=${game.id}, title=${game.title}, asset=$assetPath")
                                val assetDirectory = assetPath.substringBeforeLast('/') + "/"
                                val html = ctx.assets.open(assetPath)
                                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                                loadDataWithBaseURL(
                                    "https://appassets.androidplatform.net/assets/$assetDirectory",
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            } else {
                                loadUrl(game.playUrl)
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun isSafeGameUrl(raw: String): Boolean {
    val uri = runCatching { android.net.Uri.parse(raw.trim()) }.getOrNull() ?: return false
    val host = uri.host?.lowercase(Locale.ROOT) ?: return false
    return uri.scheme == "https" && host.isNotBlank() &&
        !host.endsWith(".local") && !host.endsWith(".localhost") &&
        !host.contains("youtube.com") && !host.contains("youtu.be")
}
