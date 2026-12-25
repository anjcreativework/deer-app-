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
import androidx.compose.runtime.*
import com.google.firebase.firestore.ListenerRegistration
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CloudflareMediaUploader
import coil.compose.AsyncImage
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.tasks.await
import java.util.Locale

private data class Html5Game(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val publisherId: String,
    val publisherName: String,
    val sourceType: String,
    val sourceUrl: String,
    val zipObject: String,
    val playUrl: String,
    val status: String,
    val iconUrl: String = ""
)

@Composable
fun Html5GamesScreen(isAdmin: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember { Firebase.firestore }
    val uid = Firebase.auth.currentUser?.uid.orEmpty()
    val scope = rememberCoroutineScope()
    var games by remember { mutableStateOf<List<Html5Game>>(emptyList()) }
    var adminGames by remember { mutableStateOf<List<Html5Game>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Html5Game?>(null) }
    var section by remember { mutableStateOf("Games") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Arcade") }
    var hostedUrl by remember { mutableStateOf("") }
    var zipUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var zipName by remember { mutableStateOf("") }
    var iconUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var iconName by remember { mutableStateOf("") }
    var publishingUrls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Html5Game?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        zipUri = uri
        zipName = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selected ZIP"
    }

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        iconUri = uri
        iconName = uri?.lastPathSegment?.substringAfterLast('/') ?: "Selected game icon"
    }

    DisposableEffect(uid, isAdmin) {
        val registrations = mutableListOf<ListenerRegistration>()
        val approved = linkedMapOf<String, Html5Game>()
        val own = linkedMapOf<String, Html5Game>()
        fun parse(d: com.google.firebase.firestore.DocumentSnapshot): Html5Game = Html5Game(
            d.id, d.getString("title").orEmpty(), d.getString("description").orEmpty(),
            d.getString("category").orEmpty(), d.getString("publisherId").orEmpty(),
            d.getString("publisherName").orEmpty(), d.getString("sourceType").orEmpty(),
            d.getString("sourceUrl").orEmpty(), d.getString("zipObject").orEmpty(),
            d.getString("playUrl").orEmpty(), d.getString("status").orEmpty(),
            d.getString("iconUrl").orEmpty())
        fun publish() { games = (approved.values + own.values).distinctBy { it.id }; loading = false }
        if (isAdmin) {
            loading = true
            registrations += db.collection("html5_games")
                .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snap, err ->
                    if (err != null) {
                        message = "Admin review queue could not refresh: " + (err.localizedMessage ?: "Firestore permission/network error")
                    } else if (snap != null) {
                        val allGames = snap.documents.map(::parse)
                        adminGames = allGames.sortedByDescending { it.status == "pending" }
                        // Admin accounts can also publish games. Keep approved games in Games
                        // and this account's own submissions in Publisher.
                        games = (allGames.filter { it.status == "approved" } +
                            allGames.filter { it.publisherId == uid }).distinctBy { it.id }
                        loading = false
                        // Preserve submission errors: a successful listener snapshot must not
                        // clear the message after Firestore rolls back a rejected local write.
                    }
                }
        } else {
            registrations += db.collection("html5_games").whereEqualTo("status", "approved").addSnapshotListener { snap, err ->
                if (err != null) message = err.localizedMessage ?: "Unable to load approved games."
                else { approved.clear(); snap?.documents.orEmpty().map(::parse).forEach { approved[it.id] = it }; publish() }
            }
            registrations += db.collection("html5_games").whereEqualTo("publisherId", uid).addSnapshotListener { snap, err ->
                if (err != null) message = err.localizedMessage ?: "Unable to load your submissions."
                else { own.clear(); snap?.documents.orEmpty().map(::parse).forEach { own[it.id] = it }; publish() }
            }
        }
        onDispose { registrations.forEach { it.remove() } }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Games", "Publisher").plus(if (isAdmin) listOf("Admin") else emptyList()).forEach { tab ->
                FilterChip(selected = section == tab, onClick = { section = tab }, label = { Text(tab) })
            }
        }
        when (section) {
            "Games" -> {
                ExploreNativeAd()
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (games.filter { it.status == "approved" && it.playUrl.isNotBlank() }.isEmpty()) {
                    Text("No approved games are available yet.", color = DeerTextSecondary, modifier = Modifier.padding(16.dp))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(games.filter { it.status == "approved" && it.playUrl.isNotBlank() && !isRetiredBuiltInGame(it) }, key = { it.id }) { game ->
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (game.iconUrl.isNotBlank()) {
                                        AsyncImage(model = game.iconUrl, contentDescription = "${game.title} logo", modifier = Modifier.size(76.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    } else {
                                        Surface(modifier = Modifier.size(76.dp), shape = MaterialTheme.shapes.large, color = DeerCyan.copy(alpha = 0.12f)) {
                                            Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                                Text(game.title.take(1).uppercase(Locale.ROOT), color = DeerCyan, style = MaterialTheme.typography.headlineLarge)
                                            }
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(game.title, style = MaterialTheme.typography.titleLarge, color = DeerCyan)
                                        Text(game.category.uppercase(Locale.ROOT), color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(game.description, color = DeerTextPrimary)
                                Text("By ${game.publisherName}", color = DeerTextSecondary, style = MaterialTheme.typography.labelSmall)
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
                                OutlinedButton(onClick = { iconPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (iconUri == null) "Choose Game Logo / Icon (optional)" else "Game icon selected: $iconName")
                                }
                                Text("JPG, PNG or WebP. Maximum 8 MB.", color = DeerTextSecondary, style = MaterialTheme.typography.bodySmall)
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
                                            var submitStage = "Starting submission"
                                            try {
                                                if (title.trim().length < 2) error("Game title must contain at least 2 characters.")
                                                if (description.trim().isEmpty() || description.length > 400) error("Game description must contain 1–400 characters.")
                                                if (hostedUrl.isNotBlank() && !isSafeGameUrl(hostedUrl)) error("Enter a valid HTTPS game URL.")
                                                if (hostedUrl.isBlank() && zipUri == null) error("Choose a hosted HTTPS URL or a ZIP package.")
                                                submitStage = "Checking your DEER account"
                                                message = "$submitStage…"
                                                val user = Firebase.auth.currentUser
                                                    ?: error("You are not signed in. Please log in again and retry.")
                                                user.getIdToken(true).await()
                                                submitStage = "Preparing your game files"
                                                message = "$submitStage…"
                                                // Optional logo upload must not block the game submission.
                                                val gameIconUrl = iconUri?.let { imageUri ->
                                                    withTimeoutOrNull(15_000L) {
                                                        runCatching {
                                                            CloudflareMediaUploader.upload(imageUri, "community-post")
                                                        }.onFailure {
                                                            message = "Logo upload skipped: ${it.localizedMessage ?: "image service unavailable"}. Submitting without a logo."
                                                        }.getOrNull()
                                                    } ?: run {
                                                        message = "Logo upload timed out. Submitting without a logo."
                                                        null
                                                    }
                                                }.orEmpty()
                                                var objectKey = ""
                                                var zipUploadWarning: String? = null
                                                if (zipUri != null) {
                                                    submitStage = "Uploading private ZIP package"
                                                    message = "$submitStage…"
                                                    try {
                                                        objectKey = CloudflareMediaUploader.uploadGameZip(zipUri!!, zipName)
                                                    } catch (zipError: Exception) {
                                                        // If a hosted HTTPS URL was also supplied, do not discard the whole
                                                        // submission because the optional private ZIP service is unavailable.
                                                        if (hostedUrl.isBlank()) throw zipError
                                                        zipUploadWarning = zipError.localizedMessage ?: "Private ZIP upload failed"
                                                        android.util.Log.w("DEER_GAME_SUBMIT", "ZIP upload failed; submitting hosted URL only", zipError)
                                                    }
                                                }
                                                val hasPrivateZip = objectKey.isNotBlank()
                                                submitStage = "Checking your DEER profile"
                                                message = "$submitStage…"
                                                // Use the DEER account username, not the Google account display name.
                                                val accountProfile = db.collection("user_profiles").document(user.uid).get().await()
                                                val deerUsername = accountProfile.getString("displayName")?.trim().orEmpty()
                                                if (!accountProfile.exists() || deerUsername.isBlank()) {
                                                    error("Please add your name to your DEER profile before publishing a game.")
                                                }
                                                val ref = db.collection("html5_games").document()
                                                val submission = hashMapOf<String, Any>(
                                                    "title" to title.trim(),
                                                    "description" to description.trim(),
                                                    "category" to category,
                                                    "publisherId" to user.uid,
                                                    "publisherName" to deerUsername.take(160),
                                                    "sourceType" to if (hasPrivateZip && hostedUrl.isNotBlank()) "both" else if (hasPrivateZip) "zip" else "url",
                                                    "sourceUrl" to hostedUrl.trim(),
                                                    "zipObject" to objectKey,
                                                    "playUrl" to "",
                                                    "status" to "pending",
                                                    "playCount" to 0L,
                                                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                )
                                                // Only include optional logo metadata when a valid URL was uploaded.
                                                if (gameIconUrl.isNotBlank()) submission["iconUrl"] = gameIconUrl
                                                submitStage = "Saving your game to Firestore"
                                                message = "$submitStage…"
                                                withTimeoutOrNull(30_000L) { ref.set(submission).await() }
                                                    ?: error("Firebase did not confirm the save within 30 seconds. Check your internet connection and retry.")
                                                submitStage = "Verifying the saved game on the server"
                                                message = "$submitStage…"
                                                val saved = withTimeoutOrNull(15_000L) { ref.get(com.google.firebase.firestore.Source.SERVER).await() }
                                                    ?: error("Submission could not be verified by the server. Your form was kept; please retry.")
                                                if (!saved.exists() || saved.getString("status") != "pending") {
                                                    error("Submission was not stored as pending. Your form was kept; please retry.")
                                                }
                                                val logoWasSkipped = iconUri != null && gameIconUrl.isBlank()
                                                title = ""; description = ""; hostedUrl = ""; zipUri = null; zipName = ""; iconUri = null; iconName = ""
                                                message = when {
                                                    zipUploadWarning != null -> "Game submitted successfully using the hosted URL. ZIP upload failed: $zipUploadWarning. Admin approval is required."
                                                    logoWasSkipped -> "Game submitted successfully without its logo. Admin approval is required before it appears in Games."
                                                    else -> "Game submitted successfully. It will appear after admin approval and publishing."
                                                }
                                            } catch (e: Exception) {
                                                val detail = e.localizedMessage ?: e.message ?: "Unknown error"
                                                val firestoreCode = (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code?.name
                                                val codeText = firestoreCode?.let { " [$it]" }.orEmpty()
                                                message = "Game submission failed during: $submitStage$codeText. $detail".take(900)
                                                android.util.Log.e("DEER_GAME_SUBMIT", "Game submission failed", e)
                                            }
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
                                Text(game.title, color = DeerTextPrimary)
                                Text("Status: ${game.status}", color = DeerTextSecondary)
                                OutlinedButton(enabled = !busy, onClick = { pendingDelete = game }, modifier = Modifier.fillMaxWidth()) { Text("Delete my game") }
                            }
                        }
                    }
                }
            }
            "Admin" -> {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (!loading && adminGames.isEmpty()) {
                    Text("No game submissions are waiting for review.", color = DeerTextSecondary, modifier = Modifier.padding(16.dp))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(adminGames, key = { "admin_${it.id}" }) { game ->
                        var publishUrl by remember(game.id) { mutableStateOf(game.playUrl) }
                        GlassCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(game.title, style = MaterialTheme.typography.titleMedium)
                                Text("Publisher: ${game.publisherName} · Source: ${game.sourceType} · Status: ${game.status}", color = DeerTextSecondary)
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
                                    OutlinedButton(enabled = !busy, onClick = { pendingDelete = game }, modifier = Modifier.weight(1f)) { Text("Delete") }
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
        message?.let {
            Text(
                it,
                color = if (it.startsWith("Game submission failed") || it.startsWith("Firebase blocked")) MaterialTheme.colorScheme.error else DeerTextSecondary,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    pendingDelete?.let { game ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingDelete = null },
            title = { Text("Delete " + game.title + "?") },
            text = { Text("This permanently removes the game listing from DEER Games. The private ZIP object in Cloudflare R2 is not deleted.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            db.collection("html5_games").document(game.id).delete().await()
                            if (selected?.id == game.id) selected = null
                            message = "Game deleted."
                            pendingDelete = null
                        }.onFailure { message = it.localizedMessage ?: "Delete failed. Check Firestore permissions." }
                        busy = false
                    }
                }) { Text(if (busy) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    selected?.let { game ->
        var gameLoading by remember(game.id) { mutableStateOf(true) }
        var gameLoadError by remember(game.id) { mutableStateOf<String?>(null) }
        var gameWebView by remember(game.id) { mutableStateOf<WebView?>(null) }
        var gameReady by remember(game.id) { mutableStateOf(false) }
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
                                    if (!isLocalGame) gameLoading = false
                                    else view.postDelayed({
                                        if (!gameReady && gameLoadError == null) {
                                            view.evaluateJavascript("(function(){return JSON.stringify({ready:document.readyState,title:document.title,body:document.body?document.body.innerText.slice(0,180):'no body',canvas:!!document.getElementById('game'),start:!!document.getElementById('start')})})()") { result ->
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
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val target = request.url
                                    if (isLocalGame) return target.scheme != "https" || target.host != "appassets.androidplatform.net"
                                    return target.scheme != "https"
                                }
                            }
                            if (isLocalGame) {
                                // Read the bundled asset directly and provide a secure HTTPS
                                // base origin. This avoids WebViewAssetLoader interception
                                // differences across Android System WebView versions.
                                val assetPath = when {
                                    game.id == "builtin_bubble_shooter" || game.title.trim().equals("Bubble Shooter", ignoreCase = true) ->
                                        "games/bubble-shooter/index.html"
                                    game.id == "builtin_tap_test" || game.title.trim().equals("DEER Tap Test", ignoreCase = true) ->
                                        "games/tap-test/index.html"
                                    else -> throw IllegalStateException("Unknown built-in game: id=${game.id}, title=${game.title}")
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

/**
 * Retired built-in test games. Keep their historical Firestore records intact,
 * but do not expose these bundled test entries in the public Games catalogue.
 * Admin can still inspect/remove the records from the Admin submissions list.
 */
private fun isRetiredBuiltInGame(game: Html5Game): Boolean {
    val normalizedTitle = game.title.trim().lowercase(Locale.ROOT)
    return game.id in setOf("builtin_bubble_shooter", "builtin_tap_test") ||
        normalizedTitle in setOf("bubble shooter", "deer tap test")
}

private fun isSafeGameUrl(raw: String): Boolean {
    val uri = runCatching { android.net.Uri.parse(raw.trim()) }.getOrNull() ?: return false
    val host = uri.host?.lowercase(Locale.ROOT) ?: return false
    return uri.scheme == "https" && host.isNotBlank() &&
        !host.endsWith(".local") && !host.endsWith(".localhost") &&
        !host.contains("youtube.com") && !host.contains("youtu.be")
}
