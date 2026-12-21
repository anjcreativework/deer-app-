from pathlib import Path
root=Path(".")
repo=root/'app/src/main/java/com/example/data/SocialRepository.kt'
s=repo.read_text()
s=s.replace('import com.google.firebase.Firebase\n','import android.net.Uri\nimport org.json.JSONObject\nimport java.net.HttpURLConnection\nimport java.net.URL\nimport java.util.UUID\nimport kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.withContext\nimport com.google.firebase.Firebase\n',1)
needle='''    suspend fun saveChatLockSettings(\n'''
method='''    suspend fun uploadProfileAvatar(imageUri: Uri): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "user_profiles/avatarUrl") {
        val uid = requireUserId()
        val resolver = Firebase.auth.app.applicationContext.contentResolver
        val imageBytes = resolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(imageBytes.isNotEmpty() && imageBytes.size <= 8 * 1024 * 1024) {
            "Choose an image smaller than 8 MB."
        }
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
                        out.write("--$boundary\\r\\nContent-Disposition: form-data; name=\\\"$name\\\"\\r\\n\\r\\n$value\\r\\n".toByteArray())
                    }
                    field("upload_preset", "deer_profile_upload")
                    field("folder", "deer/profiles")
                    field("public_id", "${uid}_avatar")
                    out.write("--$boundary\\r\\nContent-Disposition: form-data; name=\\\"file\\\"; filename=\\\"profile.jpg\\\"\\r\\nContent-Type: image/jpeg\\r\\n\\r\\n".toByteArray())
                    out.write(imageBytes)
                    out.write("\\r\\n--$boundary--\\r\\n".toByteArray())
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw IllegalStateException("Image upload failed ($code): ${runCatching { JSONObject(body).optString("error") }.getOrDefault(body)}")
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

'''
if needle not in s: raise SystemExit('SocialRepository insertion point missing')
s=s.replace(needle,method+needle,1)
repo.write_text(s)

vm=root/'app/src/main/java/com/example/ui/DeerViewModel.kt'; s=vm.read_text()
s=s.replace('import android.util.Log\n','import android.util.Log\nimport android.net.Uri\n',1)
needle='''    fun saveProfile(handle: String, displayName: String, bio: String, accentPreset: String, onDone: () -> Unit = {}) {'''
method='''    fun uploadProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            socialRepo.uploadProfileAvatar(uri)
                .onSuccess { emitToast("Profile photo updated") }
                .onFailure { emitToast(friendlyError(it, "Could not upload profile photo")) }
        }
    }

'''
if needle not in s: raise SystemExit('ViewModel insertion point missing')
s=s.replace(needle,method+needle,1); vm.write_text(s)

screen=root/'app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt'; s=screen.read_text()
s=s.replace('import androidx.activity.compose.BackHandler\n','import androidx.activity.compose.BackHandler\nimport androidx.activity.compose.rememberLauncherForActivityResult\nimport androidx.activity.result.contract.ActivityResultContracts\nimport android.net.Uri\nimport coil.compose.AsyncImage\n',1)
s=s.replace('''    onSignOut: () -> Unit
) {''','''    onSignOut: () -> Unit,
    onUploadProfileImage: (Uri) -> Unit = {}
) {''',1)
s=s.replace('''    var showEditDialog by remember { mutableStateOf(false) }
''','''    var showEditDialog by remember { mutableStateOf(false) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileImage(uri)
    }
''',1)
old='''                NeonAvatar(profile.displayName, profile.accentPreset, size = 82.dp)
                Text(profile.displayName,'''
new='''                Box(contentAlignment = Alignment.BottomEnd) {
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
                    Text("Tap photo to change profile image", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(profile.displayName,'''
if old not in s: raise SystemExit('Avatar UI insertion point missing')
s=s.replace(old,new,1); screen.write_text(s)

app=root/'app/src/main/java/com/example/ui/DeerApp.kt'; s=app.read_text()
old='''                                onSignOut = { performSignOut(credentialManager, scope) }
                            )'''
new='''                                onSignOut = { performSignOut(credentialManager, scope) },
                                onUploadProfileImage = { vm.uploadProfileAvatar(it) }
                            )'''
if old not in s: raise SystemExit('Own ProfileScreen callback location missing')
s=s.replace(old,new,1); app.write_text(s)
print('Cloudinary profile image upload patch applied')
