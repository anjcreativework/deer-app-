from pathlib import Path

root = Path(".")
vm = root / "app/src/main/java/com/example/ui/DeerViewModel.kt"
screen = root / "app/src/main/java/com/example/ui/screens/AuthAndOnboardingScreens.kt"
app = root / "app/src/main/java/com/example/ui/DeerApp.kt"

def replace_once(path, old, new):
    text = path.read_text()
    if new in text:
        print(f"Already patched: {path}")
        return
    if old not in text:
        raise SystemExit(f"Expected source section not found in {path}")
    path.write_text(text.replace(old, new, 1))

replace_once(vm,
"""    private val _profileLoaded = MutableStateFlow(false)
""",
"""    private val _profileLoaded = MutableStateFlow(false)
    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()
    private val _profileSaveError = MutableStateFlow<String?>(null)
    val profileSaveError: StateFlow<String?> = _profileSaveError.asStateFlow()
""")

replace_once(vm,
"""    fun saveProfile(handle: String, displayName: String, bio: String, accentPreset: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = socialRepo.ensureUserProfile(handle, displayName, bio, accentPreset)
            res.onSuccess {
                emitToast("Profile saved")
                onDone()
            }.onFailure {
                emitToast(friendlyError(it, "Could not save profile"))
            }
        }
    }
""",
"""    fun saveProfile(handle: String, displayName: String, bio: String, accentPreset: String, onDone: () -> Unit = {}) {
        if (_isSavingProfile.value) return
        val cleanHandle = handle.trim().lowercase()
        val cleanName = displayName.trim()
        if (cleanHandle.length !in 2..28 || !cleanHandle.matches(Regex("^[a-z0-9_.]+$"))) {
            _profileSaveError.value = "Please enter a valid Deer ID (2–28 letters, numbers, _ or .)."
            return
        }
        if (cleanName.isBlank()) {
            _profileSaveError.value = "Please enter your display name."
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileSaveError.value = null
            try {
                val res = socialRepo.ensureUserProfile(cleanHandle, cleanName, bio, accentPreset)
                res.onSuccess {
                    emitToast("Profile saved")
                    onDone()
                }.onFailure { error ->
                    val message = friendlyError(error, "Could not save your profile. Please try again.")
                    _profileSaveError.value = when {
                        message.contains("PERMISSION_DENIED", true) || message.contains("permission", true) ->
                            "Firebase permission denied. Check Firestore Rules for user_profiles and users/{uid}/private/security."
                        message.contains("UNAVAILABLE", true) || message.contains("network", true) ->
                            "Network connection problem. Check your internet and try again."
                        else -> message
                    }
                    emitToast(_profileSaveError.value ?: "Could not save profile")
                }
            } catch (error: Exception) {
                _profileSaveError.value = friendlyError(error, "Could not save your profile. Please try again.")
            } finally {
                _isSavingProfile.value = false
            }
        }
    }
""")

replace_once(screen,
"""    suggestedHandle: String,
    onSave: (handle: String, displayName: String, bio: String, accentPreset: String) -> Unit
) {""",
"""    suggestedHandle: String,
    isSaving: Boolean = false,
    saveError: String? = null,
    onSave: (handle: String, displayName: String, bio: String, accentPreset: String) -> Unit
) {""")

replace_once(screen,
"""            Spacer(Modifier.height(8.dp))
            PrimaryNeonButton(
                text = "Launch Deer",
                onClick = { onSave(sanitizeHandle(handle), displayName, bio, accent) },
                enabled = displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().testTag("complete_onboarding_button")
            )""",
"""            Spacer(Modifier.height(8.dp))
            if (!saveError.isNullOrBlank()) {
                Text(
                    text = saveError,
                    color = DeerError,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_save_error")
                )
            }
            if (isSaving) {
                CircularProgressIndicator(color = DeerCyan)
                Text("Creating your Deer profile…", color = DeerTextSecondary)
            }
            PrimaryNeonButton(
                text = if (isSaving) "Creating Profile…" else "Launch Deer",
                onClick = { if (!isSaving) onSave(sanitizeHandle(handle), displayName, bio, accent) },
                enabled = !isSaving && displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().testTag("complete_onboarding_button")
            )""")

replace_once(app,
"""    val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
    val myProfile by vm.myProfile.collectAsStateWithLifecycle()""",
"""    val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
    val isSavingProfile by vm.isSavingProfile.collectAsStateWithLifecycle()
    val profileSaveError by vm.profileSaveError.collectAsStateWithLifecycle()
    val myProfile by vm.myProfile.collectAsStateWithLifecycle()""")

replace_once(app,
"""            suggestedHandle = (user.email?.substringBefore("@") ?: user.displayName ?: "deer.creator"),
            onSave = { handle, displayName, bio, accent ->""",
"""            suggestedHandle = (user.email?.substringBefore("@") ?: user.displayName ?: "deer.creator"),
            isSaving = isSavingProfile,
            saveError = profileSaveError,
            onSave = { handle, displayName, bio, accent ->""")

print("DEER onboarding save-state and error-display patch applied.")
