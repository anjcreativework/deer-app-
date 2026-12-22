from pathlib import Path
root = Path(".")

def dedupe_imports(source):
    seen = set()
    output = []
    for line in source.splitlines():
        if line.startswith("import "):
            if line in seen:
                continue
            seen.add(line)
        output.append(line)
    return "\n".join(output) + "\n"
repo = root / "app/src/main/java/com/example/data/SocialRepository.kt"
s = repo.read_text()
s = s.replace(
    "import com.google.firebase.Firebase\n",
    "import android.net.Uri\nimport org.json.JSONObject\nimport java.net.HttpURLConnection\nimport java.net.URL\nimport java.util.UUID\nimport kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.withContext\nimport com.google.firebase.Firebase\n",
    1
)
needle = """    suspend fun saveChatLockSettings(
"""
method = """    suspend fun uploadProfileAvatar(imageUri: Uri): Result<String> = runFirestoreWriteWithValue(OperationType.WRITE, "user_profiles/avatarUrl") {
        val uid = requireUserId()
        val resolver = auth.app.applicationContext.contentResolver
        val imageBytes = resolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(imageBytes.isNotEmpty() && imageBytes.size <= 8 * 1024 * 1024) { "Choose an image smaller than 8 MB." }
        val boundary = "----DeerUpload${UUID.randomUUID()}"
        val responseText = withContext(Dispatchers.IO) {
            val connection = (URL("https://api.cloudinary.com/v1_1/j6aglvv2/image/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }
            try {
                connection.outputStream.use { out ->
                    fun field(name: String, value: String) {
                        out.write("--$boundary\\r\\nContent-Disposition: form-data; name=\\"$name\\"\\r\\n\\r\\n$value\\r\\n".toByteArray())
                    }
                    field("upload_preset", "deer_profile_upload")
                    out.write("--$boundary\\r\\nContent-Disposition: form-data; name=\\"file\\"; filename=\\"profile.jpg\\"\\r\\nContent-Type: image/jpeg\\r\\n\\r\\n".toByteArray())
                    out.write(imageBytes)
                    out.write("\\r\\n--$boundary--\\r\\n".toByteArray())
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                    throw IllegalStateException("Cloudinary upload failed ($code): ${detail.ifBlank { body.take(250) }}")
                }
                body
            } finally { connection.disconnect() }
        }
        val secureUrl = JSONObject(responseText).optString("secure_url")
        require(secureUrl.startsWith("https://")) { "Cloudinary did not return a secure image URL." }
        db.collection("user_profiles").document(uid).update(
            mapOf("avatarUrl" to secureUrl, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        secureUrl
    }

"""
if "suspend fun uploadProfileAvatar" not in s:
    if needle not in s: raise SystemExit("Repository insertion point missing")
    s = s.replace(needle, method + needle, 1)
repo.write_text(dedupe_imports(s))

vm = root / "app/src/main/java/com/example/ui/DeerViewModel.kt"
s = vm.read_text()
s = s.replace("import android.util.Log\n", "import android.util.Log\nimport android.net.Uri\n", 1)
needle = """    fun saveProfile(handle: String, displayName: String, bio: String, accentPreset: String, onDone: () -> Unit = {}) {"""
method = """    fun uploadProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            socialRepo.uploadProfileAvatar(uri)
                .onSuccess { emitToast("Profile photo uploaded and saved") }
                .onFailure { emitToast(friendlyError(it, "Could not upload profile photo")) }
        }
    }

"""
if "fun uploadProfileAvatar(uri: Uri)" not in s:
    if needle not in s: raise SystemExit("ViewModel insertion point missing")
    s = s.replace(needle, method + needle, 1)
vm.write_text(dedupe_imports(s))

screen = root / "app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt"
s = screen.read_text()
s = s.replace(
    "import androidx.activity.compose.BackHandler\n",
    "import androidx.activity.compose.BackHandler\nimport androidx.activity.compose.rememberLauncherForActivityResult\nimport androidx.activity.result.contract.ActivityResultContracts\nimport android.net.Uri\nimport coil.compose.AsyncImage\n",
    1
)
s = s.replace(
    "    onSignOut: () -> Unit\n) {",
    "    onSignOut: () -> Unit,\n    onUploadProfileImage: (Uri) -> Unit = {}\n) {",
    1
)
if "val avatarPicker =" not in s:
    s = s.replace(
        "    var showEditDialog by remember { mutableStateOf(false) }\n",
        """    var showEditDialog by remember { mutableStateOf(false) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileImage(uri)
    }
""",
        1
    )

old = """                NeonAvatar(profile.displayName, profile.accentPreset, size = 82.dp)
                Text(profile.displayName,"""
new = """                Box(contentAlignment = Alignment.BottomEnd) {
                    if (profile.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(50))
                        )
                    } else {
                        NeonAvatar(profile.displayName, profile.accentPreset, size = 92.dp)
                    }
                    if (isSelf) {
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { avatarPicker.launch("image/*") },
                            color = DeerCyan,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("＋", color = Color.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (isSelf) {
                    Surface(
                        modifier = Modifier.clickable { avatarPicker.launch("image/*") },
                        color = DeerCyan,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("📷 Change profile photo", color = Color.Black, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                    }
                }
                Text(profile.displayName,"""
if "val avatarPicker =" not in s:
    if old not in s: raise SystemExit("Avatar UI insertion point missing")
    s = s.replace(old, new, 1)
screen.write_text(dedupe_imports(s))

app = root / "app/src/main/java/com/example/ui/DeerApp.kt"
s = app.read_text()
old = """                                onSignOut = { performSignOut(credentialManager, scope) }
                            )"""
new = """                                onSignOut = { performSignOut(credentialManager, scope) },
                                onUploadProfileImage = { vm.uploadProfileAvatar(it) }
                            )"""
# Wire callback on both ProfileScreen instances (creator route and main Profile tab).
s = s.replace(old, new)
app.write_text(dedupe_imports(s))

# Ensure the main profile screen visibly exposes the already-wired avatar picker.
screen_path = root / "app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt"
ui = screen_path.read_text()
avatar_old = """                NeonAvatar(profile.displayName, profile.accentPreset, size = 82.dp)
                Text(profile.displayName,"""
avatar_new = """                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        if (profile.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(50))
                            )
                        } else {
                            NeonAvatar(profile.displayName, profile.accentPreset, size = 92.dp)
                        }
                        if (isSelf) {
                            Surface(
                                modifier = Modifier.clickable { avatarPicker.launch("image/*") },
                                color = DeerCyan,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("＋", color = Color.Black, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (isSelf) {
                        Surface(
                            modifier = Modifier.padding(top = 8.dp).clickable { avatarPicker.launch("image/*") },
                            color = DeerCyan,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("📷 Change profile photo", color = Color.Black, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                        }
                    }
                }
                Text(profile.displayName,"""
if "Change profile photo" not in ui:
    if avatar_old not in ui:
        raise SystemExit("Could not find main profile avatar UI block; stopped without changing banner code.")
    ui = ui.replace(avatar_old, avatar_new, 1)
    screen_path.write_text(ui)
print("Profile photo upload patch applied to both profile screens.")


# Add a separately persisted profile cover image URL.
models = root / "app/src/main/java/com/example/data/DeerModels.kt"
m = models.read_text()
if "val coverImageUrl: String" not in m:
    m = m.replace('    val avatarUrl: String = "",\n', '    val avatarUrl: String = "",\n    val coverImageUrl: String = "",\n', 1)
    models.write_text(m)

# Add cover upload alongside avatar upload, sharing the same unsigned Cloudinary preset.
repo_s = repo.read_text()
if "suspend fun uploadProfileCover" not in repo_s:
    avatar_end = '        secureUrl\n    }\n\n'
    pos = repo_s.find(avatar_end, repo_s.find("suspend fun uploadProfileAvatar"))
    if pos < 0: raise SystemExit("Avatar upload method end not found")
    pos += len(avatar_end)
    cover_method = repo_s[repo_s.find("    suspend fun uploadProfileAvatar"):pos]
    cover_method = cover_method.replace("uploadProfileAvatar", "uploadProfileCover")
    cover_method = cover_method.replace('"user_profiles/avatarUrl"', '"user_profiles/coverImageUrl"')
    cover_method = cover_method.replace('"avatarUrl" to secureUrl', '"coverImageUrl" to secureUrl')
    repo_s = repo_s[:pos] + cover_method + repo_s[pos:]
    repo.write_text(repo_s)

# Expose both upload operations in the ViewModel.
vm_s = vm.read_text()
if "fun uploadProfileCover(uri: Uri)" not in vm_s:
    vm_s = vm_s.replace(
        '    fun saveProfile(handle: String,',
        '''    fun uploadProfileCover(uri: Uri) {
        viewModelScope.launch {
            socialRepo.uploadProfileCover(uri)
                .onSuccess { emitToast("Profile banner uploaded and saved") }
                .onFailure { emitToast(friendlyError(it, "Could not upload profile banner")) }
        }
    }

    fun saveProfile(handle: String,''', 1)
    vm.write_text(vm_s)

# Add visible camera controls for both avatar and cover; render saved cover URL.
screen_s = screen.read_text()
if "onUploadProfileCover" not in screen_s:
    screen_s = screen_s.replace(
        '    onUploadProfileImage: (Uri) -> Unit = {}\n',
        '    onUploadProfileImage: (Uri) -> Unit = {},\n    onUploadProfileCover: (Uri) -> Unit = {}\n', 1)
    screen_s = screen_s.replace(
        '    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->\n        if (uri != null) onUploadProfileImage(uri)\n    }\n',
        '''    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileImage(uri)
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileCover(uri)
    }
''', 1)
    old_cover = '''                    Image(
                        painter = painterResource(posterDrawableForPreset(profile.coverPreset)),
                        contentDescription = "Profile cover photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.55f)))))
'''
    new_cover = '''                    if (profile.coverImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.coverImageUrl,
                            contentDescription = "Profile banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(posterDrawableForPreset(profile.coverPreset)),
                            contentDescription = "Profile cover photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.55f)))))
                    if (isSelf) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).clickable { coverPicker.launch("image/*") },
                            color = DeerCyan,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("📷 Change banner", color = Color.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
'''
    if old_cover not in screen_s: raise SystemExit("Profile banner UI insertion point missing")
    screen_s = screen_s.replace(old_cover, new_cover, 1)
    screen.write_text(screen_s)

# Ensure callbacks are attached to both the creator-profile route and the main Profile tab.
app_s = app.read_text()
if "onUploadProfileCover = { vm.uploadProfileCover(it) }" not in app_s:
    app_s = app_s.replace(
        'onUploadProfileImage = { vm.uploadProfileAvatar(it) }',
        'onUploadProfileImage = { vm.uploadProfileAvatar(it) },\n                                onUploadProfileCover = { vm.uploadProfileCover(it) }'
    )

main_call = '''                                onSignOut = { performSignOut(credentialManager, scope) }
                            )
'''
if main_call in app_s:
    app_s = app_s.replace(main_call, '''                                onSignOut = { performSignOut(credentialManager, scope) },
                                onUploadProfileImage = { vm.uploadProfileAvatar(it) },
                                onUploadProfileCover = { vm.uploadProfileCover(it) }
                            )
''')
app.write_text(dedupe_imports(app_s))
