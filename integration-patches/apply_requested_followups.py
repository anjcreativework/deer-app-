from pathlib import Path
def patch(path, old, new, label):
    p=Path(path); s=p.read_text(encoding="utf-8")
    if new in s: print("Already applied:",label); return
    if old not in s: raise SystemExit("Missing patch anchor: "+label)
    p.write_text(s.replace(old,new,1),encoding="utf-8")
    print("Applied:",label)

patch("app/src/main/java/com/example/ui/screens/AuthAndOnboardingScreens.kt","shape = RoundedCornerShape(6.dp),","shape = RoundedCornerShape(24.dp),","rounded Google button")
patch("app/src/main/java/com/example/ui/screens/SurveyNetworkScreen.kt","fun SurveyNetworkScreen(isOwner: Boolean, onBack: () -> Unit) {","fun SurveyNetworkScreen(isOwner: Boolean, onBack: () -> Unit, onOpenAdminSurveyTools: () -> Unit = {}) {","survey admin callback")
patch("app/src/main/java/com/example/ui/screens/SurveyNetworkScreen.kt",'''        if (isOwner) {
            Card(Modifier.fillMaxWidth()) {''','''        if (isOwner) {
            OutlinedButton(onClick = onOpenAdminSurveyTools, modifier = Modifier.fillMaxWidth()) { Text("Open Survey Management") }
            Card(Modifier.fillMaxWidth()) {''',"survey management shortcut")

patch("app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",'''    currentUserId: String,
    profiles: List<UserProfile>,
    followingIds: Set<String>,''','''    currentUserId: String,
    profiles: List<UserProfile>,
    liveCreatorIds: Set<String>,
    followingIds: Set<String>,''',"feed active live IDs")
patch("app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",'''                    creatorAvatarUrl = creatorAvatarById[video.creatorId].orEmpty(),
                    isSelf = video.creatorId == currentUserId,''','''                    creatorAvatarUrl = creatorAvatarById[video.creatorId].orEmpty(),
                    isLive = video.creatorId in liveCreatorIds,
                    isSelf = video.creatorId == currentUserId,''',"pass live state")
patch("app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",'''    creatorAvatarUrl: String,
    isSelf: Boolean,''','''    creatorAvatarUrl: String,
    isLive: Boolean,
    isSelf: Boolean,''',"reel live state")
patch("app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",'''            Box(contentAlignment = Alignment.BottomCenter) {
                if (creatorAvatarUrl.isNotBlank()) {''','''            Box(contentAlignment = Alignment.BottomCenter) {
                if (isLive) {
                    Surface(color = Color(0xFFE53935), shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopCenter)) {
                        Text("LIVE", color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                if (creatorAvatarUrl.isNotBlank()) {''',"active LIVE marker")
patch("app/src/main/java/com/example/ui/DeerApp.kt",'''                                profiles = activeProfiles,
                                followingIds = followingIds,''','''                                profiles = activeProfiles,
                                liveCreatorIds = liveSessions.map { it.hostId }.toSet(),
                                followingIds = followingIds,''',"connect live sessions")

patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",'''fun MonetizationWalletScreen(
    profile: UserProfile,''','''fun MonetizationWalletScreen(
    profile: UserProfile,
    isAdmin: Boolean = false,''',"admin monetization state")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",'''    val videoEligible = profile.followersCount >= config.minFollowersVideo &&
        profile.qualifyingViews >= config.minViewsVideo &&
        !profile.monetizationSuspended
    val liveEligible = profile.followersCount >= config.minFollowersLive''','''    val videoEligible = isAdmin || (
        config.monetizationGlobalEnabled &&
            profile.followersCount >= config.minFollowersVideo &&
            profile.qualifyingViews >= config.minViewsVideo &&
            !profile.monetizationSuspended
        )
    val liveEligible = isAdmin || (
        config.monetizationGlobalEnabled &&
            profile.followersCount >= config.minFollowersLive &&
            !profile.monetizationSuspended
        )''',"admin override and user auto eligibility")
patch("app/src/main/java/com/example/ui/DeerApp.kt",'''                        SubRoute.Monetization -> MonetizationWalletScreen(
                            profile = safeProfile,''','''                        SubRoute.Monetization -> MonetizationWalletScreen(
                            profile = safeProfile,
                            isAdmin = isAdmin,''',"pass admin state")

patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt","onSubmitKyc: (fullName: String, phone: String, docType: String, last4: String, country: String, selfieOk: Boolean, idImage: Uri?, onResult: (Boolean) -> Unit) -> Unit,","onSubmitKyc: (fullName: String, phone: String, docType: String, last4: String, country: String, selfieOk: Boolean, frontImage: Uri?, backImage: Uri?, onResult: (Boolean) -> Unit) -> Unit,","KYC callback")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",'''        var selfieOk by remember { mutableStateOf(kyc?.selfieConfirmed ?: false) }
        var idImageUri by remember { mutableStateOf<Uri?>(null) }
        var submitting by remember { mutableStateOf(false) }
        val idImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> idImageUri = uri }''','''        var selfieOk by remember { mutableStateOf(kyc?.selfieConfirmed ?: false) }
        var idFrontImageUri by remember { mutableStateOf<Uri?>(null) }
        var idBackImageUri by remember { mutableStateOf<Uri?>(null) }
        var submitting by remember { mutableStateOf(false) }
        val idFrontImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> idFrontImageUri = uri }
        val idBackImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> idBackImageUri = uri }''',"KYC dual pickers")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt","Upload the front of your own valid government ID.","Upload clear photos of both sides of your own valid government ID.","KYC instructions")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",'''                    OutlinedButton(onClick = { idImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text(if (idImageUri == null) "Upload ID photo (front side)" else "ID photo selected ✓") }
                    Text("Accepted: clear JPG or PNG photo. Do not upload someone else’s ID.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)''','''                    OutlinedButton(onClick = { idFrontImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (idFrontImageUri == null) "Upload ID photo — FRONT side" else "Front side selected ✓")
                    }
                    OutlinedButton(onClick = { idBackImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (idBackImageUri == null) "Upload ID photo — BACK side" else "Back side selected ✓")
                    }
                    Text("Both sides are required. Accepted: clear JPG, PNG or WebP images, up to 8 MB each. Do not upload someone else’s ID.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)''',"KYC front/back controls")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt","onSubmitKyc(fullName, phone, docType, last4, country, selfieOk, idImageUri) { success ->","onSubmitKyc(fullName, phone, docType, last4, country, selfieOk, idFrontImageUri, idBackImageUri) { success ->","submit two ID sides")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt","&& selfieOk && idImageUri != null","&& selfieOk && idFrontImageUri != null && idBackImageUri != null","require both ID sides")
patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",'''        selfieConfirmed: Boolean,
        idImage: Uri?,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.submitKyc(profile, fullName, phone, docType, idLastFour, country, selfieConfirmed, idImage)''','''        selfieConfirmed: Boolean,
        idFrontImage: Uri?,
        idBackImage: Uri?,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.submitKyc(profile, fullName, phone, docType, idLastFour, country, selfieConfirmed, idFrontImage, idBackImage)''',"KYC ViewModel dual upload")
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",'''        selfieConfirmed: Boolean,
        idImage: Uri?
    ): Result<Unit> = runWrite(OperationType.WRITE, "kyc_verifications") {''','''        selfieConfirmed: Boolean,
        idFrontImage: Uri?,
        idBackImage: Uri?
    ): Result<Unit> = runWrite(OperationType.WRITE, "kyc_verifications") {''',"KYC repository dual signature")
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",'''        require(idImage != null) { "Please upload a clear photo of your government-issued ID." }
        val imageRef = FirebaseStorage.getInstance().reference.child("kyc_documents/$uid/id_front_\${System.currentTimeMillis()}.jpg")
        val upload = imageRef.putFile(idImage).await()
        val uploadedSize = upload.metadata?.sizeBytes ?: 0L
        require(uploadedSize in 1L..(8L * 1024L * 1024L)) { "ID photo must be larger than 0 bytes and no more than 8 MB." }
        val contentType = upload.metadata?.contentType.orEmpty()
        require(contentType in listOf("image/jpeg", "image/png", "image/webp")) { "Upload the ID as a JPG, PNG or WebP image." }
        val idDocumentUrl = imageRef.downloadUrl.await().toString()''','''        require(idFrontImage != null) { "Please upload the FRONT side of your government-issued ID." }
        require(idBackImage != null) { "Please upload the BACK side of your government-issued ID." }
        suspend fun uploadIdSide(uri: Uri, side: String): String {
            val objectPath = "kyc_documents/" + uid + "/id_" + side + "_" + System.currentTimeMillis() + ".jpg"
            val imageRef = FirebaseStorage.getInstance().reference.child(objectPath)
            val upload = imageRef.putFile(uri).await()
            val uploadedSize = upload.metadata?.sizeBytes ?: 0L
            require(uploadedSize in 1L..(8L * 1024L * 1024L)) { "Each ID photo must be larger than 0 bytes and no more than 8 MB." }
            val contentType = upload.metadata?.contentType.orEmpty()
            require(contentType in listOf("image/jpeg", "image/png", "image/webp")) { "Upload both ID sides as JPG, PNG or WebP images." }
            return imageRef.downloadUrl.await().toString()
        }
        val idDocumentUrl = uploadIdSide(idFrontImage, "front")
        val idBackDocumentUrl = uploadIdSide(idBackImage, "back")''',"upload both KYC sides")
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",'''                "idDocumentUrl" to idDocumentUrl,
                "selfieConfirmed" to selfieConfirmed,''','''                "idDocumentUrl" to idDocumentUrl,
                "idBackDocumentUrl" to idBackDocumentUrl,
                "selfieConfirmed" to selfieConfirmed,''',"store KYC back URL")
patch("app/src/main/java/com/example/ui/DeerApp.kt",'''                            onSubmitKyc = { fn, ph, dt, l4, co, ok, image, result -> platformVm.submitKyc(safeProfile, fn, ph, dt, l4, co, ok, image, result) },''','''                            onSubmitKyc = { fn, ph, dt, l4, co, ok, front, back, result ->
                                platformVm.submitKyc(safeProfile, fn, ph, dt, l4, co, ok, front, back, result)
                            },''',"wire KYC images")
patch("app/src/main/java/com/example/ui/DeerApp.kt",'''                        SubRoute.SurveyNetwork -> SurveyNetworkScreen(
                            isOwner = isAdmin || user.uid == "hJVbmbL6kaRGMu4QGcu9DqwBoIv1",
                            onBack = { subRoute = SubRoute.None }
                        )''','''                        SubRoute.SurveyNetwork -> SurveyNetworkScreen(
                            isOwner = isAdmin || user.uid == "hJVbmbL6kaRGMu4QGcu9DqwBoIv1",
                            onBack = { subRoute = SubRoute.None },
                            onOpenAdminSurveyTools = { if (isAdmin) subRoute = SubRoute.Admin }
                        )''',"open existing admin survey tools")
print("Follow-up DEER changes applied.")
