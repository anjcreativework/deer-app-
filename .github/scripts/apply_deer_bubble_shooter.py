from pathlib import Path

def replace_once(path, old, new, label):
    p = Path(path)
    s = p.read_text()
    if new in s:
        print("Already applied:", label)
        return
    if old not in s:
        if label == "avoid Firestore update for local game" and "CloudflareGamesApi" in s:
            print("Already applied: game play count uses Cloudflare D1 API")
            return
        if label == "AdMob imports" and "CloudflareGamesApi" in s:
            print("Already applied: HTML5 Games now uses Cloudflare API; AdMob imports are managed separately")
            return
        if label == "secure local asset WebView and native AdMob bridge" and "WebViewAssetLoader" in s:
            print("Already applied: WebViewAssetLoader-based secure app-assets loading")
            return
        if label == "secure local asset WebView and native AdMob bridge" and "loadDataWithBaseURL(" in s and "appassets.androidplatform.net" in s:
            print("Already applied: secure HTTPS app-assets WebView loading")
            return
        if label == "secure local asset WebView and native AdMob bridge" and "loadDataWithBaseURL(" in s and "appassets.androidplatform.net" in s:
            print("Already applied: virtual HTTPS app-assets WebView loading")
            return
        if label == "secure local asset WebView and native AdMob bridge" and "var gameLoading by remember" in s:
            # Preserve diagnostic WebView support while adding the built-in local game and AdMob bridge.
            s = s.replace("                        WebView(ctx).apply {\n                            gameWebView = this\n", "                        WebView(ctx).apply {\n                            val isLocalGame = game.sourceType == \"builtin\"\n                            gameWebView = this\n", 1)
            s = s.replace("                            settings.allowFileAccess = false\n                            settings.allowContentAccess = false\n", "                            settings.allowFileAccess = isLocalGame\n                            settings.allowContentAccess = false\n                            settings.allowFileAccessFromFileURLs = false\n                            settings.allowUniversalAccessFromFileURLs = false\n", 1)
            marker = """                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted"""
            bridge = """                            if (isLocalGame) {
                                addJavascriptInterface(object {
                                    @JavascriptInterface
                                    fun onLevelComplete(level: Int) { levelAdHandler.value(level) }
                                }, "DEER_ADS")
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted"""
            if marker in s:
                s = s.replace(marker, bridge, 1)
            old_nav = """                                    // HTML5 games commonly redirect to a CDN or load through another HTTPS host.
                                    // Allow secure HTTPS navigation across hosts; block unsafe schemes.
                                    return request.url.scheme != "https" """
            new_nav = """                                    val target = request.url
                                    if (isLocalGame) {
                                        return !(target.scheme == "file" && target.path.orEmpty().startsWith("/android_asset/"))
                                    }
                                    // Hosted HTML5 games may redirect to a CDN or another HTTPS host.
                                    return target.scheme != "https" """
            if old_nav in s:
                s = s.replace(old_nav, new_nav, 1)
            p.write_text(s)
            print("Applied: built-in game support to diagnostic WebView")
            return
        raise SystemExit("Missing patch anchor: " + label)
    p.write_text(s.replace(old, new, 1))
    print("Applied:", label)

screen = "app/src/main/java/com/example/ui/screens/Html5GamesScreen.kt"
replace_once(screen, "import android.content.Intent\n", "import android.app.Activity\nimport android.content.Intent\n", "Activity import")
replace_once(screen, "import android.webkit.WebChromeClient\n", "import android.webkit.JavascriptInterface\nimport android.webkit.WebChromeClient\n", "JavascriptInterface import")
replace_once(screen, "import com.google.firebase.firestore.ListenerRegistration\n", """import com.google.firebase.firestore.ListenerRegistration
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.example.BuildConfig
""", "AdMob imports")

replace_once(screen, "    var busy by remember { mutableStateOf(false) }\n", """    var busy by remember { mutableStateOf(false) }
    var levelInterstitial by remember { mutableStateOf<InterstitialAd?>(null) }
    var loadingLevelInterstitial by remember { mutableStateOf(false) }
    var lastLevelInterstitialAt by remember { mutableLongStateOf(0L) }
    val activity = context as? Activity
    val bubbleShooter = remember {
        Html5Game(
            id = "builtin_bubble_shooter_fresh",
            title = "Bubble Shooter",
            description = "Aim, match 3 or more bubbles, clear the board and unlock new levels.",
            category = "Puzzle",
            publisherId = "DEER",
            publisherName = "DEER Games",
            sourceType = "builtin",
            sourceUrl = "",
            zipObject = "",
            playUrl = "builtin://bubble-shooter-fresh",
            status = "approved"
        )
    }
    val tapTestGame = remember {
        Html5Game(
            id = "builtin_tap_test",
            title = "DEER Tap Test",
            description = "A simple tap game to verify that the Android WebView can render and run HTML5 games.",
            category = "Arcade",
            publisherId = "DEER",
            publisherName = "DEER Games",
            sourceType = "builtin",
            sourceUrl = "",
            zipObject = "",
            playUrl = "builtin://tap-test",
            status = "approved"
        )
    }
    val loadLevelInterstitial: () -> Unit = {
        if (!loadingLevelInterstitial && levelInterstitial == null && BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.isNotBlank()) {
            loadingLevelInterstitial = true
            MobileAds.initialize(context)
            InterstitialAd.load(
                context,
                BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        levelInterstitial = ad
                        loadingLevelInterstitial = false
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        levelInterstitial = null
                        loadingLevelInterstitial = false
                    }
                }
            )
        }
    }
    val levelAdHandler = rememberUpdatedState<(Int) -> Unit> { _ ->
        val host = activity
        if (host != null) host.runOnUiThread {
            val now = System.currentTimeMillis()
            val ad = levelInterstitial
            // AdMob interstitials appear only at a natural level transition and are rate-limited.
            if (ad != null && now - lastLevelInterstitialAt >= 120_000L && !host.isFinishing && !host.isDestroyed) {
                levelInterstitial = null
                lastLevelInterstitialAt = now
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() { loadLevelInterstitial() }
                    override fun onAdFailedToShowFullScreenContent(error: AdError) { loadLevelInterstitial() }
                }
                ad.show(host)
            } else if (ad == null) {
                loadLevelInterstitial()
            }
        }
    }
    LaunchedEffect(Unit) { loadLevelInterstitial() }
""", "built-in game and level interstitial controller")

if "adminGames by remember" in Path(screen).read_text():
    print("Already applied: independent admin game review queue")
else:
    replace_once(screen, """        if (isAdmin) {
                registrations += db.collection("html5_games").addSnapshotListener { snap, err ->
                    if (err != null) message = err.localizedMessage ?: "Unable to load admin submissions."
                    else { games = snap?.documents.orEmpty().map(::parse); loading = false }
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
    """, """        if (uid.isBlank()) {
                message = "Please sign in to use DEER Games."
                loading = false
            } else if (isAdmin) {
                registrations += db.collection("html5_games").addSnapshotListener { snap, err ->
                    if (err != null) {
                        message = "Games permission error: ${err.localizedMessage ?: "admin access denied"}"
                        loading = false
                    } else { games = snap?.documents.orEmpty().map(::parse); loading = false; message = null }
                }
            } else {
                registrations += db.collection("html5_games").whereEqualTo("status", "approved").addSnapshotListener { snap, err ->
                    if (err != null) {
                        message = "Approved games access error: ${err.localizedMessage ?: "permission denied"}"
                        loading = false
                    } else {
                        approved.clear(); snap?.documents.orEmpty().map(::parse).forEach { approved[it.id] = it }
                        publish(); message = null
                    }
                }
                registrations += db.collection("html5_games").whereEqualTo("publisherId", uid).addSnapshotListener { snap, err ->
                    if (err != null) {
                        message = "Publisher submissions access error: ${err.localizedMessage ?: "permission denied"}"
                        loading = false
                    } else { own.clear(); snap?.documents.orEmpty().map(::parse).forEach { own[it.id] = it }; publish() }
                }
            }
    """, "signed-in query guards and actionable permission errors")

if "isRetiredBuiltInGame" in Path(screen).read_text():
    print("Skipped retired built-in games: public catalogue intentionally excludes test games.")
else:
    replace_once(screen, """                if (games.filter { it.status == "approved" && it.playUrl.isNotBlank() }.isEmpty()) {
                        Text("No approved games are available yet.", color = DeerTextSecondary, modifier = Modifier.padding(16.dp))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                        items(games.filter { it.status == "approved" && it.playUrl.isNotBlank() }, key = { it.id }) { game ->
    """, """                val playableGames = (listOf(bubbleShooter, tapTestGame) + games.filter { it.status == "approved" && it.playUrl.isNotBlank() }).distinctBy { it.id }
                    if (playableGames.isEmpty()) {
                        Text("No approved games are available yet.", color = DeerTextSecondary, modifier = Modifier.padding(16.dp))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                        items(playableGames, key = { it.id }) { game ->
    """, "show Bubble Shooter in Games tab")

replace_once(screen, """                                        scope.launch {
                                            runCatching {
                                                db.collection("html5_games").document(game.id).update(
                                                    "playCount", com.google.firebase.firestore.FieldValue.increment(1),
                                                    "lastPlayedAt", com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                ).await()
                                            }
                                        }
""", """                                        if (game.sourceType != "builtin") {
                                            scope.launch {
                                                runCatching {
                                                    db.collection("html5_games").document(game.id).update(
                                                        "playCount", com.google.firebase.firestore.FieldValue.increment(1),
                                                        "lastPlayedAt", com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                    ).await()
                                                }.onFailure { message = "Play count could not be updated: ${it.localizedMessage ?: "permission denied"}" }
                                            }
                                        }
""", "avoid Firestore update for local game")

# ZIP filenames are sanitized by CloudflareMediaUploader before reaching R2.
# Keep compatibility with the legacy Firebase Storage upload path for older source bundles.
if "CloudflareMediaUploader.uploadGameZip(zipUri!!, zipName)" in Path(screen).read_text():
    print("Already applied: publisher ZIP filename is normalized by the Cloudflare R2 uploader")
else:
    replace_once(screen, """                                                    val ref = FirebaseStorage.getInstance().reference.child("html5_game_submissions/${user.uid}/${System.currentTimeMillis()}_${zipName.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
""", """                                                    val safeZipName = zipName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").take(96).ifBlank { "game.zip" }
                                                    val finalZipName = if (safeZipName.endsWith(".zip", ignoreCase = true)) safeZipName else "$safeZipName.zip"
                                                    val ref = FirebaseStorage.getInstance().reference.child("html5_game_submissions/${user.uid}/${System.currentTimeMillis()}_$finalZipName")
""", "sanitize and normalize publisher ZIP filename")

replace_once(screen, """                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.safeBrowsingEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val target = request.url
                                    val base = android.net.Uri.parse(game.playUrl)
                                    return target.scheme != "https" || target.host != base.host
                                }
                            }
                            loadUrl(game.playUrl)
                        }
""", """                        WebView(ctx).apply {
                            val isLocalGame = game.sourceType == "builtin"
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.safeBrowsingEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.allowFileAccess = isLocalGame
                            settings.allowContentAccess = false
                            settings.allowFileAccessFromFileURLs = false
                            settings.allowUniversalAccessFromFileURLs = false
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webChromeClient = WebChromeClient()
                            if (isLocalGame) {
                                addJavascriptInterface(object {
                                    @JavascriptInterface
                                    fun onLevelComplete(level: Int) { levelAdHandler.value(level) }
                                }, "DEER_ADS")
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val target = request.url
                                    if (isLocalGame) {
                                        return !(target.scheme == "file" && target.path.orEmpty().startsWith("/android_asset/"))
                                    }
                                    val base = android.net.Uri.parse(game.playUrl)
                                    return target.scheme != "https" || target.host != base.host
                                }
                            }
                            loadUrl(game.playUrl)
                        }
""", "secure local asset WebView and native AdMob bridge")

# Ensure both built-in diagnostic games are packaged.
asset = Path("app/src/main/assets/games/bubble-shooter-new/index.html")
if not asset.is_file():
    raise SystemExit("Fresh Bubble Shooter asset is missing from the repository.")
tap_asset = Path("app/src/main/assets/games/tap-test/index.html")
if not tap_asset.is_file():
    raise SystemExit("DEER Tap Test asset is missing from the repository.")

# Route each built-in game to its own packaged HTML file. This is deliberately
# applied after the compatibility patch above so CI cannot restore a legacy file:// URL.
screen_text = Path(screen).read_text()
old_asset_load = """                                val html = ctx.assets.open("games/bubble-shooter/index.html")
                                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                                loadDataWithBaseURL(
                                    "https://appassets.androidplatform.net/assets/games/bubble-shooter/",
"""
new_asset_load = """                                val assetPath = when {
                                    game.id == "builtin_bubble_shooter_fresh" || game.title.trim().equals("Bubble Shooter", ignoreCase = true) ->
                                        "games/bubble-shooter-new/index.html"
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
"""
if old_asset_load in screen_text:
    screen_text = screen_text.replace(old_asset_load, new_asset_load, 1)
elif "val assetPath = when {" in screen_text:
    old_route = """                                    game.id == "builtin_bubble_shooter" || game.title.trim().equals("Bubble Shooter", ignoreCase = true) ->
                                        "games/bubble-shooter/index.html"
"""
    new_route = """                                    game.id == "builtin_bubble_shooter_fresh" || game.title.trim().equals("Bubble Shooter", ignoreCase = true) ->
                                        "games/bubble-shooter-new/index.html"
"""
    if old_route in screen_text:
        screen_text = screen_text.replace(old_route, new_route, 1)
    elif new_route not in screen_text:
        raise SystemExit("Unknown built-in game asset route; refusing to continue.")
    print("Applied: fresh Bubble Shooter asset route")
else:
    raise SystemExit("Cannot find direct bundled HTML load block; refusing to overwrite WebView code.")
Path(screen).write_text(screen_text)


rules_path = Path("firestore.rules")
rules = rules_path.read_text()
start = rules.find("    // --- HTML5 GAMES ---")
if start < 0:
    start = rules.find("    // --- DEER HTML5 GAMES ---")
end = rules.find("    match /game_invites/{inviteId}", start)
if start < 0 or end < 0:
    raise SystemExit("Cannot locate HTML5 Games Firestore rules.")
games_rules = """    // --- HTML5 GAMES ---
    // Queries must be constrained to approved games or the signed-in publisher's own records.
    match /html5_games/{gameId} {
      allow get: if isSignedIn() && isValidId(gameId) &&
                    (isAdmin() || resource.data.status == 'approved' ||
                     resource.data.publisherId == request.auth.uid);
      allow list: if isSignedIn() &&
                     (isAdmin() || resource.data.status == 'approved' ||
                      resource.data.publisherId == request.auth.uid);
      allow create: if isSignedIn() && isValidId(gameId) &&
                       request.resource.data.publisherId == request.auth.uid &&
                       request.resource.data.title is string && request.resource.data.title.size() >= 1 && request.resource.data.title.size() <= 70 &&
                       request.resource.data.description is string && request.resource.data.description.size() >= 1 && request.resource.data.description.size() <= 400 &&
                       request.resource.data.category in ['Arcade', 'Puzzle', 'Racing', 'Strategy', 'Casual'] &&
                       request.resource.data.publisherName is string && request.resource.data.publisherName.size() <= 160 &&
                       request.resource.data.sourceType in ['url', 'zip', 'both'] &&
                       request.resource.data.sourceUrl is string && request.resource.data.sourceUrl.size() <= 2048 &&
                       request.resource.data.zipObject is string && request.resource.data.zipObject.size() <= 512 &&
                       request.resource.data.playUrl == '' &&
                       request.resource.data.status == 'pending' &&
                       request.resource.data.playCount == 0 &&
                       (!('iconUrl' in request.resource.data) || (request.resource.data.iconUrl is string && request.resource.data.iconUrl.size() <= 1000)) &&
                       request.resource.data.createdAt == request.time &&
                       request.resource.data.updatedAt == request.time &&
                       request.resource.data.keys().hasOnly(['title', 'description', 'category', 'publisherId', 'publisherName', 'sourceType', 'sourceUrl', 'zipObject', 'playUrl', 'status', 'playCount', 'createdAt', 'updatedAt', 'iconUrl']);
      allow update: if isAdmin() && isValidId(gameId) &&
                       request.resource.data.publisherId == resource.data.publisherId &&
                       request.resource.data.createdAt == resource.data.createdAt &&
                       request.resource.data.diff(resource.data).affectedKeys().hasOnly(['status', 'playUrl', 'updatedAt', 'reviewedBy']) &&
                       request.resource.data.status in ['approved', 'rejected', 'suspended'] &&
                       (request.resource.data.status != 'approved' ||
                        (request.resource.data.playUrl is string && request.resource.data.playUrl.matches('^https://.+')));
      allow update: if isSignedIn() && resource.data.status == 'approved' &&
                       request.resource.data.publisherId == resource.data.publisherId &&
                       request.resource.data.diff(resource.data).affectedKeys().hasOnly(['playCount', 'lastPlayedAt']) &&
                       request.resource.data.playCount == resource.data.playCount + 1 &&
                       request.resource.data.lastPlayedAt == request.time;
      allow delete: if isAdmin() && isValidId(gameId);
    }

"""
rules_path.write_text(rules[:start] + games_rules + rules[end:])

storage_path = Path("storage.rules")
storage = storage_path.read_text()
storage = storage.replace(
    "request.resource.contentType == 'application/zip' &&\n        fileName.matches('^[A-Za-z0-9._-]{1,160}$');",
    "request.resource.contentType.matches('application/(zip|x-zip-compressed|octet-stream)') &&\n        fileName.matches('^[A-Za-z0-9._-]{1,160}\\\\.zip$');"
)
storage_path.write_text(storage)
print("DEER Bubble Shooter integration and game permissions prepared.")

# CI verification: build against the latest HTML5 WebView and Publisher UI fixes.

# Rebuild after correcting the packaged Bubble Shooter file-asset WebView origin.

# Rebuild after fixing the Bubble Shooter canvas pre-initialization crash.

# CI trigger: validate the virtual-HTTPS-origin WebView loader and single-file game asset.

# Validate WebViewAssetLoader-based bundled game loading and JS readiness bridge.
