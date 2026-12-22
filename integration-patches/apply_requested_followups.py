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
        val imageRef = FirebaseStorage.getInstance().reference.child("kyc_documents/$uid/id_front_${System.currentTimeMillis()}.jpg")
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


def patch_many(path, pairs):
    for old, new, label in pairs:
        patch(path, old, new, label)

# Profile external links and people lists.
patch_many("app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt", [
("import android.net.Uri\n", "import android.net.Uri\nimport android.content.Intent\n", "external profile links"),
("""    onUploadProfileCover: (Uri) -> Unit = {}
) {""",
 """    onUploadProfileCover: (Uri) -> Unit = {},
    followers: List<UserProfile> = emptyList(),
    followingProfiles: List<UserProfile> = emptyList(),
    onOpenListedProfile: (String) -> Unit = {}
) {""", "profile list parameters"),
("""    var showEditDialog by remember { mutableStateOf(false) }
    val avatarPicker""",
 """    var showEditDialog by remember { mutableStateOf(false) }
    var showPeopleList by remember { mutableStateOf<String?>(null) }
    fun openProfileLink(raw: String, kind: String) {
        val value = raw.trim()
        if (value.isBlank()) return
        val destination = when (kind) {
            "facebook" -> if (value.startsWith("http", true)) value else "https://www.facebook.com/" + value.removePrefix("@")
            "instagram" -> if (value.startsWith("http", true)) value else "https://www.instagram.com/" + value.removePrefix("@")
            "website" -> if (value.startsWith("http", true)) value else "https://" + value
            else -> "https://wa.me/" + value.filter { it.isDigit() }
        }
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destination))) }
    }
    val avatarPicker""", "external profile link handler"),
("""                val links = listOfNotNull(
                    profile.socialFacebook.takeIf { it.isNotBlank() }?.let { "FB: $it" },
                    profile.socialInstagram.takeIf { it.isNotBlank() }?.let { "IG: $it" },
                    profile.socialWebsite.takeIf { it.isNotBlank() }?.let { "Web: $it" },
                    profile.socialWhatsapp.takeIf { it.isNotBlank() }?.let { "WA: $it" }
                )
                if (links.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(links) { l ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                                Text(l, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("Followers", formatCompactCount(profile.followersCount), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricPill("Following", formatCompactCount(profile.followingCount), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    MetricPill("Reels", videos.size.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                }""",
 """                val links = listOfNotNull(
                    profile.socialFacebook.takeIf { it.isNotBlank() }?.let { Triple("FB: " + it, "facebook", it) },
                    profile.socialInstagram.takeIf { it.isNotBlank() }?.let { Triple("IG: " + it, "instagram", it) },
                    profile.socialWebsite.takeIf { it.isNotBlank() }?.let { Triple("Web: " + it, "website", it) },
                    profile.socialWhatsapp.takeIf { it.isNotBlank() }?.let { Triple("WA: " + it, "whatsapp", it) }
                )
                if (links.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(links) { (label, kind, value) ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { openProfileLink(value, kind) }) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).clickable { showPeopleList = "followers" }) {
                        MetricPill("Followers", formatCompactCount(profile.followersCount), MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth())
                    }
                    Box(Modifier.weight(1f).clickable { showPeopleList = "following" }) {
                        MetricPill("Following", formatCompactCount(profile.followingCount), MaterialTheme.colorScheme.secondary, Modifier.fillMaxWidth())
                    }
                    MetricPill("Reels", videos.size.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                }""", "clickable links and follower counts"),
("""    if (showEditDialog) {
        EditProfileDialog(""",
 """    if (showPeopleList != null) {
        val isFollowers = showPeopleList == "followers"
        val people = if (isFollowers) followers else followingProfiles
        Dialog(onDismissRequest = { showPeopleList = null }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isFollowers) "Followers" else "Following", style = MaterialTheme.typography.titleLarge)
                    if (people.isEmpty()) {
                        Text(if (isFollowers) "No followers available yet." else "No following accounts available yet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(people, key = { it.userId }) { person ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                    showPeopleList = null
                                    onOpenListedProfile(person.userId)
                                }.padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (person.avatarUrl.isNotBlank()) {
                                        AsyncImage(model = person.avatarUrl, contentDescription = "Profile photo",
                                            contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(50)))
                                    } else NeonAvatar(person.displayName.ifBlank { person.handle }, "cyan", size = 42.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(person.displayName.ifBlank { person.handle })
                                        Text("@" + person.handle, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (person.verified) VerifiedBadge(14.dp)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showPeopleList = null }, modifier = Modifier.align(Alignment.End)) { Text("Close") }
                }
            }
        }
    }
    if (showEditDialog) {
        EditProfileDialog(""", "followers and following list dialog")
])

# Social post author avatar resolves from the active profile.
patch_many("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt", [
("""    currentUser: UserProfile,
    posts: List<SocialPost>,""",
 """    currentUser: UserProfile,
    posts: List<SocialPost>,
    profiles: List<UserProfile>,""", "social feed profile source"),
("""                        SocialPostCard(
                            post = post,""",
 """                        SocialPostCard(
                            post = post,
                            creatorAvatarUrl = profiles.firstOrNull { it.userId == post.authorId }?.avatarUrl.orEmpty(),""", "social post avatar lookup"),
("""private fun SocialPostCard(
    post: SocialPost,
    isOwn: Boolean,""",
 """private fun SocialPostCard(
    post: SocialPost,
    creatorAvatarUrl: String,
    isOwn: Boolean,""", "social post avatar parameter"),
("""                NeonAvatar(
                    post.authorName,
                    if (post.authorCreatorBadge) "violet" else "cyan",
                    size = 40.dp,
                    modifier = Modifier.clickable { onOpenProfile() }
                )""",
 """                if (creatorAvatarUrl.isNotBlank()) {
                    AsyncImage(model = creatorAvatarUrl, contentDescription = "Creator profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { onOpenProfile() })
                } else {
                    NeonAvatar(post.authorName, if (post.authorCreatorBadge) "violet" else "cyan",
                        size = 40.dp, modifier = Modifier.clickable { onOpenProfile() })
                }""", "render social post profile image")
])

# Read follower and following edges for each opened profile.
patch_many("app/src/main/java/com/example/data/SocialRepository.kt", [
("""    fun observeFollowing(followerId: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("followerId", followerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "follows", followerId)
                throw error
            }
""",
 """    fun observeFollowing(followerId: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("followerId", followerId)
            .snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "follows", followerId)
                throw error
            }

    fun observeFollowers(targetId: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("targetId", targetId)
            .snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "follows", targetId)
                throw error
            }
""", "followers query")
])
patch_many("app/src/main/java/com/example/ui/DeerViewModel.kt", [
("""    val followingIds: StateFlow<Set<String>> = following
        .map { edges -> edges.map { it.targetId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())
""",
 """    val followingIds: StateFlow<Set<String>> = following
        .map { edges -> edges.map { it.targetId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    fun observeFollowingFor(userId: String) = socialRepo.observeFollowing(userId).catch { emit(emptyList()) }
    fun observeFollowersFor(userId: String) = socialRepo.observeFollowers(userId).catch { emit(emptyList()) }
""", "viewmodel profile relationship flows")
])

# Wire profile data and add Posts / Marketplace as persistent bottom-bar destinations.
patch_many("app/src/main/java/com/example/ui/DeerApp.kt", [
("""    val safeProfile = myProfile!!
    var currentTab""",
 """    val safeProfile = myProfile!!
    val profileFollowerEdges by remember(safeProfile.userId) { vm.observeFollowersFor(safeProfile.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val profileFollowingEdges by remember(safeProfile.userId) { vm.observeFollowingFor(safeProfile.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var currentTab""", "collect self follower and following edges"),
("""                        SubRoute.SocialFeed -> SocialFeedScreen(
                            currentUser = safeProfile,
                            posts = posts,""",
 """                        SubRoute.SocialFeed -> SocialFeedScreen(
                            currentUser = safeProfile,
                            posts = posts,
                            profiles = activeProfiles,""", "pass active profiles into social feed"),
("""                            val targetVideos = feedVideos.filter { it.creatorId == sub.userId }
                            ProfileScreen(""",
 """                            val targetVideos = feedVideos.filter { it.creatorId == sub.userId }
                            val targetFollowerEdges by remember(target.userId) { vm.observeFollowersFor(target.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val targetFollowingEdges by remember(target.userId) { vm.observeFollowingFor(target.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
                            ProfileScreen(""", "load target profile relationships"),
("""                                profile = target,
                                isSelf = sub.userId == user.uid,""",
 """                                profile = target,
                                followers = activeProfiles.filter { candidate -> targetFollowerEdges.any { it.followerId == candidate.userId } },
                                followingProfiles = activeProfiles.filter { candidate -> targetFollowingEdges.any { it.targetId == candidate.userId } },
                                onOpenListedProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                isSelf = sub.userId == user.uid,""", "pass target profile lists"),
("""                            DeerTab.PROFILE -> ProfileScreen(
                                profile = safeProfile,
                                isSelf = true,""",
 """                            DeerTab.PROFILE -> ProfileScreen(
                                profile = safeProfile,
                                followers = activeProfiles.filter { candidate -> profileFollowerEdges.any { it.followerId == candidate.userId } },
                                followingProfiles = activeProfiles.filter { candidate -> profileFollowingEdges.any { it.targetId == candidate.userId } },
                                onOpenListedProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                isSelf = true,""", "pass self profile lists"),
("""                if (!useRail && subRoute == SubRoute.None) {""",
 """                if (!useRail && (subRoute == SubRoute.None || subRoute == SubRoute.SocialFeed || subRoute == SubRoute.Marketplace)) {""", "keep bottom bar visible on posts and marketplace"),
("""                            modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }""",
 """                            modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        NavigationBarItem(
                            selected = subRoute == SubRoute.SocialFeed,
                            onClick = { currentTab = DeerTab.FEED; subRoute = SubRoute.SocialFeed },
                            icon = { Icon(Icons.Filled.DynamicFeed, contentDescription = "Posts") },
                            label = { Text("Posts", style = MaterialTheme.typography.labelSmall) }
                        )
                        NavigationBarItem(
                            selected = subRoute == SubRoute.Marketplace,
                            onClick = { currentTab = DeerTab.FEED; subRoute = SubRoute.Marketplace },
                            icon = { Icon(Icons.Filled.Storefront, contentDescription = "Marketplace") },
                            label = { Text("Market", style = MaterialTheme.typography.labelSmall) }
                        )
                    }""", "add posts and marketplace bottom items"),
("""                            onBack = { subRoute = SubRoute.None },
                            onCreatePost =""",
 """                            onBack = { currentTab = DeerTab.FEED; subRoute = SubRoute.None },
                            onCreatePost =""", "posts back action"),
("""                        SubRoute.Marketplace -> MarketplaceScreen(
                            items = marketplaceItems,
                            myOrders = myOrders,
                            currentUserId = user.uid,
                            marketplaceEnabled = platformConfig.marketplaceEnabled,
                            onBack = { subRoute = SubRoute.None },""",
 """                        SubRoute.Marketplace -> MarketplaceScreen(
                            items = marketplaceItems,
                            myOrders = myOrders,
                            currentUserId = user.uid,
                            marketplaceEnabled = platformConfig.marketplaceEnabled,
                            onBack = { currentTab = DeerTab.FEED; subRoute = SubRoute.None },""", "marketplace back action")
])

# National ID needs both sides; passport and driving licence need only the front.
patch_many("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt", [
("""                        items(listOf("passport", "national_id", "drivers_license")) { d ->
                            FilterChip(selected = docType == d, onClick = { docType = d }, label = { Text(d.replace("_", " ").uppercase()) })
                        }""",
 """                        items(listOf("passport", "national_id", "drivers_license")) { d ->
                            FilterChip(selected = docType == d, onClick = {
                                docType = d
                                if (d != "national_id") idBackImageUri = null
                            }, label = { Text(d.replace("_", " ").uppercase()) })
                        }""", "reset back side for other documents"),
("""                    OutlinedButton(onClick = { idBackImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (idBackImageUri == null) "Upload ID photo — BACK side" else "Back side selected ✓")
                    }
                    Text("Both sides are required. Accepted: clear JPG, PNG or WebP images, up to 8 MB each. Do not upload someone else’s ID.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)""",
 """                    if (docType == "national_id") {
                        OutlinedButton(onClick = { idBackImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (idBackImageUri == null) "Upload National ID — BACK side" else "Back side selected ✓")
                        }
                    }
                    Text(
                        if (docType == "national_id") "Both sides of the National ID are required. Accepted: clear JPG, PNG or WebP images, up to 8 MB each."
                        else "Upload the FRONT side only. Accepted: clear JPG, PNG or WebP image, up to 8 MB.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )""", "conditional KYC back upload control"),
("""enabled = !submitting && fullName.trim().length >= 3 && phone.trim().length >= 7 && last4.length == 4 && country.isNotBlank() && selfieOk && idFrontImageUri != null && idBackImageUri != null""",
 """enabled = !submitting && fullName.trim().length >= 3 && phone.trim().length >= 7 && last4.length == 4 && country.isNotBlank() && selfieOk && idFrontImageUri != null && (docType != "national_id" || idBackImageUri != null)""", "conditional KYC button validation")
])
patch_many("app/src/main/java/com/example/data/MonetizationRepository.kt", [
("""        require(idFrontImage != null) { "Please upload the FRONT side of your government-issued ID." }
        require(idBackImage != null) { "Please upload the BACK side of your government-issued ID." }""",
 """        require(idFrontImage != null) { "Please upload the FRONT side of your government-issued ID." }
        val requiresBackSide = docType == "national_id"
        require(!requiresBackSide || idBackImage != null) { "Please upload the BACK side of your National ID." }""", "repository conditional KYC validation"),
("""        val idDocumentUrl = uploadIdSide(idFrontImage, "front")
        val idBackDocumentUrl = uploadIdSide(idBackImage, "back")""",
 """        val idDocumentUrl = uploadIdSide(idFrontImage, "front")
        val idBackDocumentUrl: String? = if (requiresBackSide) uploadIdSide(requireNotNull(idBackImage), "back") else null""", "upload back only for national ID")
])
print("DEER profile, social feed, KYC and bottom navigation updates applied.")


patch_many("app/src/main/java/com/example/ui/DeerApp.kt", [
("""import androidx.compose.material.icons.filled.Search
""",
 """import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Storefront
""", "posts and marketplace icons")
])


patch_many("app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt", [
("""import androidx.compose.foundation.layout.height
""",
 """import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
""", "profile people list height import")
])


# Full-width, uncropped post photos and clear rewarded-ad availability.
patch_many("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt", [
("""            if (post.photoUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(post.photoUris) { uriStr ->
                        AsyncImage(
                            model = uriStr,
                            contentDescription = "Post attachment photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 240.dp, height = 180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            } else if (post.posterPreset.isNotBlank()) {""",
 """            if (post.photoUris.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    post.photoUris.forEach { uriStr ->
                        AsyncImage(
                            model = uriStr,
                            contentDescription = "Full post attachment photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 380.dp)
                                .clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            } else if (post.posterPreset.isNotBlank()) {""", "show complete post photos without cropping"),
("""                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp))""",
 """                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 380.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)""", "fit poster art within post frame")
])
patch_many("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt", [
("""                                        Text("Voluntary watch = +1.50 coins. Never forced inside chats or LIVE.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = onClaimRewardedAd, modifier = Modifier.testTag("claim_rewarded_ad_button")) {
                                        Text("+1.50")
                                    }""",
 """                                        Text("Rewarded ads are being prepared. Coins will be added only after a verified ad watch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.testTag("claim_rewarded_ad_button")) {
                                        Text("Coming soon")
                                    }""", "disable unverified rewarded ad claim")
])


# Keep Profile as the final item in the bottom navigation.
patch_many("app/src/main/java/com/example/ui/DeerApp.kt", [
("""                        DeerTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(""",
 """                        DeerTab.entries.filter { it != DeerTab.PROFILE }.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(""", "render profile after posts and marketplace"),
("""                        NavigationBarItem(
                            selected = subRoute == SubRoute.Marketplace,
                            onClick = { currentTab = DeerTab.FEED; subRoute = SubRoute.Marketplace },
                            icon = { Icon(Icons.Filled.Storefront, contentDescription = "Marketplace") },
                            label = { Text("Market", style = MaterialTheme.typography.labelSmall) }
                        )
                    }""",
 """                        NavigationBarItem(
                            selected = subRoute == SubRoute.Marketplace,
                            onClick = { currentTab = DeerTab.FEED; subRoute = SubRoute.Marketplace },
                            icon = { Icon(Icons.Filled.Storefront, contentDescription = "Marketplace") },
                            label = { Text("Market", style = MaterialTheme.typography.labelSmall) }
                        )
                        NavigationBarItem(
                            selected = currentTab == DeerTab.PROFILE && subRoute == SubRoute.None,
                            onClick = { currentTab = DeerTab.PROFILE; subRoute = SubRoute.None },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text("Profile", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("nav_profile")
                        )
                    }""", "place profile last in bottom navigation")
])


# Groups and Pages foundation.
patch_many("app/src/main/java/com/example/data/DeerModels.kt", [
("""@Keep
@IgnoreExtraProperties
data class UserPrivate(""",
 """@Keep
@IgnoreExtraProperties
data class CommunitySpace(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerHandle: String = "",
    val name: String = "",
    val description: String = "",
    val type: String = "group",
    val privacy: String = "public",
    val category: String = "Community",
    val avatarUrl: String = "",
    val coverImageUrl: String = "",
    val memberCount: Long = 0L,
    val followerCount: Long = 0L,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMembership(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val userId: String = "",
    val role: String = "member",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(""", "community data models")
])
patch_many("app/src/main/java/com/example/data/PlatformModels.kt", [
("""    val authorCreatorBadge: Boolean = false,
    val text: String = """,
 """    val authorCreatorBadge: Boolean = false,
    val communityId: String = "",
    val communityName: String = "",
    val text: String = """, "community post fields")
])
patch_many("app/src/main/java/com/example/data/SocialPostsRepository.kt", [
("""        taggedRaw: String,
        visibility: String
    ): Result<String>""",
 """        taggedRaw: String,
        visibility: String,
        communityId: String = "",
        communityName: String = ""
    ): Result<String>""", "optional community post parameters"),
("""                "authorCreatorBadge" to author.creatorBadge,
                "text" to cleanText,""",
 """                "authorCreatorBadge" to author.creatorBadge,
                "communityId" to communityId,
                "communityName" to communityName,
                "text" to cleanText,""", "write community post metadata")
])
patch_many("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt", [
("""        visibility: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            postsRepo.createPost(author, text, photoUris, posterPreset, hashtagsRaw, taggedRaw, visibility)""",
 """        visibility: String,
        onDone: () -> Unit = {},
        communityId: String = "",
        communityName: String = ""
    ) {
        viewModelScope.launch {
            postsRepo.createPost(author, text, photoUris, posterPreset, hashtagsRaw, taggedRaw, visibility, communityId, communityName)""", "support community posts")
])
patch_many("app/src/main/java/com/example/ui/DeerViewModel.kt", [
("""import com.example.data.CommerceAdminRepository
""",
 """import com.example.data.CommerceAdminRepository
import com.example.data.CommunityRepository
import com.example.data.CommunitySpace
import com.example.data.CommunityMembership
""", "community viewmodel imports"),
("""    private val commerceRepo: CommerceAdminRepository,
    val currentUserId: String""",
 """    private val commerceRepo: CommerceAdminRepository,
    private val communityRepo: CommunityRepository,
    val currentUserId: String""", "inject community repository"),
("""    val following: StateFlow<List<FollowEdge>> = socialRepo.observeFollowing(currentUserId)""",
 """    val communities: StateFlow<List<CommunitySpace>> = communityRepo.observeSpaces()
        .catch { e -> handleStreamError("communities", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myCommunityMemberships: StateFlow<List<CommunityMembership>> = communityRepo.observeMemberships(currentUserId)
        .catch { e -> handleStreamError("communityMemberships", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun createCommunity(profile: UserProfile, name: String, description: String, type: String, privacy: String, category: String) {
        viewModelScope.launch {
            communityRepo.createSpace(profile, name, description, type, privacy, category)
                .onSuccess { emitToast(type + " created successfully") }
                .onFailure { emitToast(friendlyError(it, "Could not create community")) }
        }
    }
    fun joinCommunity(space: CommunitySpace) {
        viewModelScope.launch {
            communityRepo.joinSpace(space).onSuccess { state ->
                emitToast(if (state == "pending") "Join request sent to group admins" else if (space.type == "page") "Page followed" else "Joined group")
            }.onFailure { emitToast(friendlyError(it, "Could not join community")) }
        }
    }
    fun leaveCommunity(space: CommunitySpace) {
        viewModelScope.launch {
            communityRepo.leaveSpace(space).onSuccess {
                emitToast(if (space.type == "page") "Page unfollowed" else "You left the group")
            }.onFailure { emitToast(friendlyError(it, "Could not leave community")) }
        }
    }
    fun updateCommunity(space: CommunitySpace, name: String, description: String, category: String, privacy: String) {
        viewModelScope.launch {
            communityRepo.updateSpace(space, name, description, category, privacy)
                .onSuccess { emitToast("Community updated") }
                .onFailure { emitToast(friendlyError(it, "Could not update community")) }
        }
    }

    val following: StateFlow<List<FollowEdge>> = socialRepo.observeFollowing(currentUserId)""", "community state and actions")
])
patch_many("app/src/main/java/com/example/ui/DeerApp.kt", [
("""import com.example.data.CommerceAdminRepository
""",
 """import com.example.data.CommerceAdminRepository
import com.example.data.CommunityRepository
""", "community repository import"),
("""import com.example.ui.screens.CreatorToolsScreen
""",
 """import com.example.ui.screens.CreatorToolsScreen
import com.example.ui.screens.CommunitiesScreen
""", "community screen import"),
("""    data object SocialFeed : SubRoute
    data object Monetization""",
 """    data object SocialFeed : SubRoute
    data object Communities : SubRoute
    data object Monetization""", "community route"),
("""DeerViewModel(SocialRepository(db), CommerceAdminRepository(db), user.uid)""",
 """DeerViewModel(SocialRepository(db), CommerceAdminRepository(db), CommunityRepository(db), user.uid)""", "inject community repository"),
("""    val activeProfiles by vm.activeProfiles.collectAsStateWithLifecycle()
""",
 """    val activeProfiles by vm.activeProfiles.collectAsStateWithLifecycle()
    val communities by vm.communities.collectAsStateWithLifecycle()
    val myCommunityMemberships by vm.myCommunityMemberships.collectAsStateWithLifecycle()
""", "collect community state"),
("""                        SubRoute.SocialFeed -> SocialFeedScreen(
                            currentUser = safeProfile,""",
 """                        SubRoute.Communities -> CommunitiesScreen(
                            currentUser = safeProfile,
                            communities = communities,
                            memberships = myCommunityMemberships,
                            posts = posts,
                            onBack = { subRoute = SubRoute.SocialFeed },
                            onCreate = { name, desc, type, privacy, category ->
                                vm.createCommunity(safeProfile, name, desc, type, privacy, category)
                            },
                            onJoin = { vm.joinCommunity(it) },
                            onLeave = { vm.leaveCommunity(it) },
                            onUpdate = { space, name, desc, category, privacy ->
                                vm.updateCommunity(space, name, desc, category, privacy)
                            },
                            onCreatePost = { space, text ->
                                platformVm.createPost(safeProfile, text, emptyList(), "", "", "", "public",
                                    communityId = space.id, communityName = space.name)
                            }
                        )
                        SubRoute.SocialFeed -> SocialFeedScreen(
                            currentUser = safeProfile,""", "community route screen"),
("""                            onOpenProfile = { subRoute = SubRoute.CreatorProfile(it) },
                            onOpenRewardedAd = { subRoute = SubRoute.Monetization }""",
 """                            onOpenProfile = { subRoute = SubRoute.CreatorProfile(it) },
                            onOpenCommunities = { subRoute = SubRoute.Communities },
                            onOpenRewardedAd = { subRoute = SubRoute.Monetization }""", "open communities from posts")
])
patch_many("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt", [
("""    onOpenProfile: (String) -> Unit,
    onOpenRewardedAd: () -> Unit""",
 """    onOpenProfile: (String) -> Unit,
    onOpenCommunities: () -> Unit = {},
    onOpenRewardedAd: () -> Unit""", "community navigation callback"),
("""                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(end = 8.dp)) {
                    FilterChip(""",
 """                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenCommunities) { Text("Groups") }
                    FilterChip(""", "groups entry point in social feed")
])

Path('app/src/main/java/com/example/data/CommunityRepository.kt').write_text("package com.example.data\n\nimport com.google.firebase.Firebase\nimport com.google.firebase.auth.auth\nimport com.google.firebase.firestore.FieldValue\nimport com.google.firebase.firestore.FirebaseFirestore\nimport com.google.firebase.firestore.DocumentSnapshot\nimport com.google.firebase.firestore.snapshots\nimport kotlinx.coroutines.flow.Flow\nimport kotlinx.coroutines.flow.catch\nimport kotlinx.coroutines.flow.map\nimport kotlinx.coroutines.tasks.await\n\nclass CommunityRepository(private val db: FirebaseFirestore) {\n    private val auth get() = Firebase.auth\n    private fun uid(): String = auth.currentUser?.uid ?: throw IllegalStateException(\"Please sign in to continue.\")\n\n    fun observeSpaces(): Flow<List<CommunitySpace>> =\n        db.collection(\"communities\").whereEqualTo(\"status\", \"active\").snapshots()\n            .map { it.toObjects(CommunitySpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { c -> c.updatedAt?.seconds ?: c.createdAt?.seconds ?: 0L } }\n            .catch { throw it }\n\n    fun observeMemberships(userId: String): Flow<List<CommunityMembership>> =\n        db.collection(\"community_memberships\").whereEqualTo(\"userId\", userId).snapshots()\n            .map { it.toObjects(CommunityMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }\n            .catch { throw it }\n\n    suspend fun createSpace(profile: UserProfile, name: String, description: String, type: String, privacy: String, category: String): Result<String> = try {\n        val userId = uid()\n        val cleanName = name.trim().take(60)\n        require(cleanName.length >= 3) { \"Enter a name with at least 3 characters.\" }\n        require(type == \"group\" || type == \"page\") { \"Choose Group or Page.\" }\n        val actualPrivacy = if (type == \"page\") \"public\" else privacy\n        val ref = db.collection(\"communities\").document()\n        val memberRef = db.collection(\"community_memberships\").document(ref.id + \"_\" + userId)\n        val now = FieldValue.serverTimestamp()\n        val batch = db.batch()\n        batch.set(ref, mapOf(\n            \"ownerId\" to userId, \"ownerHandle\" to profile.handle, \"name\" to cleanName,\n            \"description\" to description.trim().take(1000), \"type\" to type, \"privacy\" to actualPrivacy,\n            \"category\" to category.trim().take(40), \"avatarUrl\" to \"\", \"coverImageUrl\" to \"\",\n            \"memberCount\" to if (type == \"group\") 1L else 0L,\n            \"followerCount\" to if (type == \"page\") 1L else 0L,\n            \"status\" to \"active\", \"createdAt\" to now, \"updatedAt\" to now\n        ))\n        batch.set(memberRef, mapOf(\n            \"communityId\" to ref.id, \"userId\" to userId, \"role\" to \"owner\",\n            \"status\" to \"active\", \"createdAt\" to now\n        ))\n        batch.commit().await()\n        Result.success(ref.id)\n    } catch (e: Exception) { Result.failure(e) }\n\n    suspend fun joinSpace(space: CommunitySpace): Result<String> = try {\n        val userId = uid()\n        val ref = db.collection(\"community_memberships\").document(space.id + \"_\" + userId)\n        val existing = ref.get().await()\n        if (existing.exists() && (existing.getString(\"status\") == \"active\" || existing.getString(\"status\") == \"pending\")) {\n            Result.success(existing.getString(\"status\") ?: \"active\")\n        } else {\n            val pending = space.type == \"group\" && space.privacy == \"private\"\n            val role = if (space.type == \"page\") \"follower\" else \"member\"\n            val batch = db.batch()\n            batch.set(ref, mapOf(\"communityId\" to space.id, \"userId\" to userId, \"role\" to role,\n                \"status\" to if (pending) \"pending\" else \"active\", \"createdAt\" to FieldValue.serverTimestamp()))\n            if (!pending) {\n                val field = if (space.type == \"page\") \"followerCount\" else \"memberCount\"\n                batch.update(db.collection(\"communities\").document(space.id), field, FieldValue.increment(1))\n            }\n            batch.commit().await()\n            Result.success(if (pending) \"pending\" else \"active\")\n        }\n    } catch (e: Exception) { Result.failure(e) }\n\n    suspend fun leaveSpace(space: CommunitySpace): Result<Unit> = try {\n        val userId = uid()\n        val ref = db.collection(\"community_memberships\").document(space.id + \"_\" + userId)\n        val snap = ref.get().await()\n        if (snap.exists() && snap.getString(\"role\") != \"owner\" && snap.getString(\"status\") == \"active\") {\n            val field = if (space.type == \"page\") \"followerCount\" else \"memberCount\"\n            val batch = db.batch()\n            batch.delete(ref)\n            batch.update(db.collection(\"communities\").document(space.id), field, FieldValue.increment(-1))\n            batch.commit().await()\n        }\n        Result.success(Unit)\n    } catch (e: Exception) { Result.failure(e) }\n\n    suspend fun updateSpace(space: CommunitySpace, name: String, description: String, category: String, privacy: String): Result<Unit> = try {\n        require(uid() == space.ownerId) { \"Only the owner can edit this community.\" }\n        require(name.trim().length >= 3) { \"Community name is too short.\" }\n        db.collection(\"communities\").document(space.id).update(\n            mapOf(\"name\" to name.trim().take(60), \"description\" to description.trim().take(1000),\n                \"category\" to category.trim().take(40), \"privacy\" to if (space.type == \"page\") \"public\" else privacy,\n                \"updatedAt\" to FieldValue.serverTimestamp())\n        ).await()\n        Result.success(Unit)\n    } catch (e: Exception) { Result.failure(e) }\n}\n", encoding='utf-8')
Path('app/src/main/java/com/example/ui/screens/CommunitiesScreen.kt').write_text("package com.example.ui.screens\n\nimport androidx.activity.compose.BackHandler\nimport androidx.compose.foundation.clickable\nimport androidx.compose.foundation.layout.Arrangement\nimport androidx.compose.foundation.layout.Column\nimport androidx.compose.foundation.layout.Row\nimport androidx.compose.foundation.layout.fillMaxSize\nimport androidx.compose.foundation.layout.fillMaxWidth\nimport androidx.compose.foundation.layout.padding\nimport androidx.compose.foundation.lazy.LazyColumn\nimport androidx.compose.foundation.lazy.items\nimport androidx.compose.foundation.shape.RoundedCornerShape\nimport androidx.compose.material.icons.Icons\nimport androidx.compose.material.icons.automirrored.filled.ArrowBack\nimport androidx.compose.material.icons.filled.Groups\nimport androidx.compose.material.icons.filled.Storefront\nimport androidx.compose.material3.AlertDialog\nimport androidx.compose.material3.Button\nimport androidx.compose.material3.Card\nimport androidx.compose.material3.CardDefaults\nimport androidx.compose.material3.FilterChip\nimport androidx.compose.material3.Icon\nimport androidx.compose.material3.IconButton\nimport androidx.compose.material3.MaterialTheme\nimport androidx.compose.material3.OutlinedTextField\nimport androidx.compose.material3.Scaffold\nimport androidx.compose.material3.Text\nimport androidx.compose.material3.TextButton\nimport androidx.compose.runtime.Composable\nimport androidx.compose.runtime.getValue\nimport androidx.compose.runtime.mutableStateOf\nimport androidx.compose.runtime.remember\nimport androidx.compose.runtime.setValue\nimport androidx.compose.ui.Alignment\nimport androidx.compose.ui.Modifier\nimport androidx.compose.ui.unit.dp\nimport com.example.data.CommunityMembership\nimport com.example.data.CommunitySpace\nimport com.example.data.SocialPost\nimport com.example.data.UserProfile\n\n@Composable\nfun CommunitiesScreen(\n    currentUser: UserProfile,\n    communities: List<CommunitySpace>,\n    memberships: List<CommunityMembership>,\n    posts: List<SocialPost>,\n    onBack: () -> Unit,\n    onCreate: (String, String, String, String, String) -> Unit,\n    onJoin: (CommunitySpace) -> Unit,\n    onLeave: (CommunitySpace) -> Unit,\n    onUpdate: (CommunitySpace, String, String, String, String) -> Unit,\n    onCreatePost: (CommunitySpace, String) -> Unit\n) {\n    BackHandler { onBack() }\n    var selectedId by remember { mutableStateOf<String?>(null) }\n    var showCreate by remember { mutableStateOf(false) }\n    var showEdit by remember { mutableStateOf(false) }\n    var name by remember { mutableStateOf(\"\") }\n    var description by remember { mutableStateOf(\"\") }\n    var category by remember { mutableStateOf(\"Community\") }\n    var type by remember { mutableStateOf(\"group\") }\n    var privacy by remember { mutableStateOf(\"public\") }\n    var postText by remember { mutableStateOf(\"\") }\n    val selected = communities.firstOrNull { it.id == selectedId }\n    val membership = selected?.let { space -> memberships.firstOrNull { it.communityId == space.id } }\n\n    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->\n        Column(Modifier.fillMaxSize().padding(padding)) {\n            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {\n                IconButton(onClick = { if (selected != null) selectedId = null else onBack() }) {\n                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = \"Back\")\n                }\n                Text(if (selected == null) \"Groups & Pages\" else selected.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))\n                if (selected == null) TextButton(onClick = { name = \"\"; description = \"\"; category = \"Community\"; type = \"group\"; privacy = \"public\"; showCreate = true }) { Text(\"Create +\") }\n                else if (selected.ownerId == currentUser.userId) TextButton(onClick = {\n                    name = selected.name; description = selected.description; category = selected.category; privacy = selected.privacy; showEdit = true\n                }) { Text(\"Edit\") }\n            }\n\n            if (selected == null) {\n                Text(\"Discover communities, join groups and follow pages.\", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))\n                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {\n                    items(communities, key = { it.id }) { space ->\n                        Card(modifier = Modifier.fillMaxWidth().clickable { selectedId = space.id }, shape = RoundedCornerShape(18.dp),\n                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {\n                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {\n                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {\n                                    Icon(if (space.type == \"group\") Icons.Filled.Groups else Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)\n                                    Text(space.name, style = MaterialTheme.typography.titleMedium)\n                                }\n                                Text(space.description.ifBlank { \"No description yet.\" }, color = MaterialTheme.colorScheme.onSurfaceVariant)\n                                Text(space.type.uppercase() + \" · \" + space.privacy.uppercase() + \" · \" +\n                                    (if (space.type == \"page\") space.followerCount.toString() + \" followers\" else space.memberCount.toString() + \" members\"),\n                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)\n                            }\n                        }\n                    }\n                    if (communities.isEmpty()) item { Text(\"No communities yet. Create the first Group or Page.\", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }\n                }\n            } else {\n                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {\n                    item {\n                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {\n                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {\n                                Text(selected.description.ifBlank { \"Add a description to tell people about this \" + selected.type + \".\" })\n                                Text(selected.type.uppercase() + \" · \" + selected.privacy.uppercase() + \" · \" +\n                                    (if (selected.type == \"page\") selected.followerCount.toString() + \" followers\" else selected.memberCount.toString() + \" members\"))\n                                if (selected.ownerId == currentUser.userId) Text(\"You are the owner. You can edit this community.\", color = MaterialTheme.colorScheme.primary)\n                                when {\n                                    membership?.status == \"pending\" -> Text(\"Join request pending approval.\", color = MaterialTheme.colorScheme.secondary)\n                                    membership?.status == \"active\" && membership.role == \"owner\" -> Text(\"Owner access enabled.\", color = MaterialTheme.colorScheme.primary)\n                                    membership?.status == \"active\" -> Text(if (selected.type == \"page\") \"You follow this Page.\" else \"You are a member of this Group.\")\n                                    else -> Button(onClick = { onJoin(selected) }, modifier = Modifier.fillMaxWidth()) {\n                                        Text(if (selected.type == \"page\") \"Follow Page\" else if (selected.privacy == \"private\") \"Request to Join\" else \"Join Group\")\n                                    }\n                                }\n                                if (membership?.status == \"active\" && membership.role != \"owner\") TextButton(onClick = { onLeave(selected) }) {\n                                    Text(if (selected.type == \"page\") \"Unfollow Page\" else \"Leave Group\")\n                                }\n                            }\n                        }\n                    }\n                    if (selected.privacy == \"public\" && membership?.status == \"active\") {\n                        item {\n                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {\n                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {\n                                    OutlinedTextField(postText, { postText = it }, modifier = Modifier.fillMaxWidth(), label = { Text(\"Write a post to \" + selected.name) })\n                                    Button(onClick = { if (postText.isNotBlank()) { onCreatePost(selected, postText.trim()); postText = \"\" } },\n                                        enabled = postText.isNotBlank(), modifier = Modifier.align(Alignment.End)) { Text(\"Publish\") }\n                                }\n                            }\n                        }\n                        val spacePosts = posts.filter { it.communityId == selected.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }\n                        items(spacePosts, key = { it.id }) { post ->\n                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {\n                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {\n                                    Text(post.authorName, style = MaterialTheme.typography.titleSmall)\n                                    if (post.text.isNotBlank()) Text(post.text)\n                                    if (post.photoUris.isNotEmpty()) Text(post.photoUris.size.toString() + \" photo attachment(s)\", color = MaterialTheme.colorScheme.secondary)\n                                }\n                            }\n                        }\n                        if (spacePosts.isEmpty()) item { Text(\"No posts in this community yet.\", color = MaterialTheme.colorScheme.onSurfaceVariant) }\n                    } else if (selected.privacy == \"private\") {\n                        item { Text(\"Private group content is visible to approved members only.\", color = MaterialTheme.colorScheme.onSurfaceVariant) }\n                    }\n                }\n            }\n        }\n    }\n\n    if (showCreate || showEdit) {\n        val editing = showEdit\n        AlertDialog(\n            onDismissRequest = { showCreate = false; showEdit = false },\n            title = { Text(if (editing) \"Edit community\" else \"Create a Group or Page\") },\n            text = {\n                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {\n                    if (!editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {\n                        FilterChip(selected = type == \"group\", onClick = { type = \"group\" }, label = { Text(\"Group\") })\n                        FilterChip(selected = type == \"page\", onClick = { type = \"page\"; privacy = \"public\" }, label = { Text(\"Page\") })\n                    }\n                    OutlinedTextField(name, { name = it }, label = { Text(\"Name\") }, singleLine = true)\n                    OutlinedTextField(description, { description = it }, label = { Text(\"Description\") }, minLines = 2)\n                    OutlinedTextField(category, { category = it }, label = { Text(\"Category\") }, singleLine = true)\n                    if (type == \"group\") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {\n                        FilterChip(selected = privacy == \"public\", onClick = { privacy = \"public\" }, label = { Text(\"Public\") })\n                        FilterChip(selected = privacy == \"private\", onClick = { privacy = \"private\" }, label = { Text(\"Private\") })\n                    } else Text(\"Pages are public and can be followed by anyone.\", color = MaterialTheme.colorScheme.onSurfaceVariant)\n                }\n            },\n            confirmButton = {\n                Button(onClick = {\n                    if (editing && selected != null) onUpdate(selected, name, description, category, privacy)\n                    else onCreate(name, description, type, privacy, category)\n                    showCreate = false; showEdit = false\n                }, enabled = name.trim().length >= 3) { Text(if (editing) \"Save changes\" else \"Create\") }\n            },\n            dismissButton = { TextButton(onClick = { showCreate = false; showEdit = false }) { Text(\"Cancel\") } }\n        )\n    }\n}\n", encoding='utf-8')
print("Groups and Pages features added.")


# Community creation/join and task submission: safe Firebase-backed flow.
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",
'''    suspend fun completeSurvey(task: SurveyTask, answer: String): Result<Unit> =
        Result.failure(IllegalStateException("Survey rewards are temporarily unavailable until server verification is enabled."))''',
'''    suspend fun completeSurvey(task: SurveyTask, answer: String): Result<Unit> = runWrite(OperationType.CREATE, "survey_claims") {
        val uid = requireUserId()
        require(task.active) { "This survey is no longer active." }
        require(answer in task.options) { "Select one of the available answers." }
        val claimId = uid + "_" + task.id
        val claimRef = db.collection("survey_claims").document(claimId)
        require(!claimRef.get().await().exists()) { "You have already submitted this survey." }
        claimRef.set(mapOf(
            "userId" to uid,
            "surveyId" to task.id,
            "answer" to answer.take(500),
            "rewardCoins" to task.rewardCoins,
            "status" to "pending_review",
            "createdAt" to FieldValue.serverTimestamp()
        )).await()
    }''', "save survey response pending review")

patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''                .onSuccess { emitToast("+${task.rewardCoins} coins earned from survey!") }''',
'''                .onSuccess { emitToast("Survey submitted successfully. Reward is pending verification.") }''',
"survey pending review success message")

rules = Path("firestore.rules")
rs = rules.read_text(encoding="utf-8")
if "match /communities/{communityId}" not in rs:
    block = """
    match /communities/{communityId} {
      allow read: if request.auth != null && resource.data.status == 'active';
      allow create: if request.auth != null &&
        request.resource.data.ownerId == request.auth.uid &&
        request.resource.data.status == 'active' &&
        request.resource.data.name is string &&
        request.resource.data.name.size() >= 3 &&
        request.resource.data.name.size() <= 60 &&
        request.resource.data.type in ['group', 'page'] &&
        request.resource.data.privacy in ['public', 'private'];
      allow update: if request.auth != null && (
        resource.data.ownerId == request.auth.uid ||
        (
          request.resource.data.diff(resource.data).affectedKeys().hasOnly(['memberCount','followerCount','updatedAt']) &&
          request.resource.data.memberCount is int &&
          request.resource.data.followerCount is int &&
          request.resource.data.memberCount >= 0 &&
          request.resource.data.followerCount >= 0 &&
          existsAfter(/databases/$(database)/documents/community_memberships/$(communityId + '_' + request.auth.uid))
        )
      );
      allow delete: if request.auth != null && resource.data.ownerId == request.auth.uid;
    }

    match /community_memberships/{membershipId} {
      allow read: if request.auth != null && resource.data.userId == request.auth.uid;
      allow create: if request.auth != null &&
        request.resource.data.userId == request.auth.uid &&
        request.resource.data.communityId is string &&
        request.resource.data.role in ['owner','member','follower'] &&
        request.resource.data.status in ['active','pending'] &&
        (
          (request.resource.data.role == 'owner' &&
            getAfter(/databases/$(database)/documents/communities/$(request.resource.data.communityId)).data.ownerId == request.auth.uid) ||
          (request.resource.data.role in ['member','follower'] &&
            get(/databases/$(database)/documents/communities/$(request.resource.data.communityId)).data.status == 'active' &&
            (
              get(/databases/$(database)/documents/communities/$(request.resource.data.communityId)).data.privacy == 'public' ||
              request.resource.data.status == 'pending'
            ))
        );
      allow update: if request.auth != null &&
        resource.data.userId == request.auth.uid &&
        request.resource.data.userId == resource.data.userId &&
        request.resource.data.communityId == resource.data.communityId;
      allow delete: if request.auth != null && resource.data.userId == request.auth.uid;
    }

    match /survey_claims/{claimId} {
      allow read: if request.auth != null &&
        (resource.data.userId == request.auth.uid ||
         exists(/databases/$(database)/documents/admins/$(request.auth.uid)) ||
         request.auth.token.email == 'asampathdk@gmail.com');
      allow create: if request.auth != null &&
        request.resource.data.userId == request.auth.uid &&
        request.resource.data.surveyId is string &&
        request.resource.data.answer is string &&
        request.resource.data.status == 'pending_review' &&
        request.resource.data.rewardCoins is number &&
        request.resource.data.rewardCoins >= 0;
      allow update, delete: if request.auth != null &&
        (exists(/databases/$(database)/documents/admins/$(request.auth.uid)) ||
         request.auth.token.email == 'asampathdk@gmail.com');
    }
"""
    pos = rs.rfind("\n  }")
    if pos < 0:
        raise SystemExit("Could not locate firestore.rules root closing brace")
    rules.write_text(rs[:pos] + "\n" + block + rs[pos:], encoding="utf-8")
    print("Added community and survey submission Firestore rules")


# Profile social destinations and consistent brand-colored icon buttons.
patch("app/src/main/java/com/example/data/DeerModels.kt",
'''    val socialInstagram: String = "",
    val socialWebsite: String = "",''',
'''    val socialInstagram: String = "",
    val socialTikTok: String = "",
    val socialPinterest: String = "",
    val socialWebsite: String = "",''', "profile TikTok/Pinterest fields")

patch("app/src/main/java/com/example/data/SocialPostsRepository.kt",
'''        socialFacebook: String,
        socialInstagram: String,
        socialWebsite: String,''',
'''        socialFacebook: String,
        socialInstagram: String,
        socialTikTok: String,
        socialPinterest: String,
        socialWebsite: String,''', "profile repository TikTok/Pinterest args")
patch("app/src/main/java/com/example/data/SocialPostsRepository.kt",
'''                "socialFacebook" to socialFacebook.trim().take(200),
                "socialInstagram" to socialInstagram.trim().take(200),
                "socialWebsite" to socialWebsite.trim().take(200),''',
'''                "socialFacebook" to socialFacebook.trim().take(200),
                "socialInstagram" to socialInstagram.trim().take(200),
                "socialTikTok" to socialTikTok.trim().take(200),
                "socialPinterest" to socialPinterest.trim().take(200),
                "socialWebsite" to socialWebsite.trim().take(200),''', "save new social destinations")

patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''        socialFacebook: String,
        socialInstagram: String,
        socialWebsite: String,''',
'''        socialFacebook: String,
        socialInstagram: String,
        socialTikTok: String,
        socialPinterest: String,
        socialWebsite: String,''', "profile viewmodel social args")
patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''                socialFacebook, socialInstagram, socialWebsite, socialWhatsapp,
                businessProfile, datingEnabled, profilePrivacy''',
'''                socialFacebook, socialInstagram, socialTikTok, socialPinterest, socialWebsite, socialWhatsapp,
                businessProfile, datingEnabled, profilePrivacy''', "forward social fields")

patch_many("app/src/main/java/com/example/ui/screens/SearchAndProfileScreens.kt", [
('''        fb: String,
        ig: String,
        web: String,''',
 '''        fb: String,
        ig: String,
        tiktok: String,
        pinterest: String,
        web: String,''', "profile extended callback"),
('''    ) -> Unit = { h, n, b, a, _, _, _, _, _, _, _, _ -> onEditProfile(h, n, b, a) },''',
 '''    ) -> Unit = { h, n, b, a, _, _, _, _, _, _, _, _, _, _ -> onEditProfile(h, n, b, a) },''', "profile callback defaults"),
('''            "instagram" -> if (value.startsWith("http", true)) value else "https://www.instagram.com/" + value.removePrefix("@")
            "website"''',
 '''            "instagram" -> if (value.startsWith("http", true)) value else "https://www.instagram.com/" + value.removePrefix("@")
            "tiktok" -> if (value.startsWith("http", true)) value else "https://www.tiktok.com/@" + value.removePrefix("@")
            "pinterest" -> if (value.startsWith("http", true)) value else "https://www.pinterest.com/" + value.removePrefix("@")
            "website"''', "profile TikTok/Pinterest URL resolution"),
('''                    profile.socialInstagram.takeIf { it.isNotBlank() }?.let { Triple("IG: " + it, "instagram", it) },
                    profile.socialWebsite.takeIf { it.isNotBlank() }?.let { Triple("Web: " + it, "website", it) },''',
 '''                    profile.socialInstagram.takeIf { it.isNotBlank() }?.let { Triple("◎", "instagram", it) },
                    profile.socialTikTok.takeIf { it.isNotBlank() }?.let { Triple("♪", "tiktok", it) },
                    profile.socialPinterest.takeIf { it.isNotBlank() }?.let { Triple("P", "pinterest", it) },
                    profile.socialWebsite.takeIf { it.isNotBlank() }?.let { Triple("↗", "website", it) },''', "profile new social icon entries"),
('''profile.socialFacebook.takeIf { it.isNotBlank() }?.let { Triple("FB: " + it, "facebook", it) },''',
 '''profile.socialFacebook.takeIf { it.isNotBlank() }?.let { Triple("f", "facebook", it) },''', "Facebook icon glyph"),
('''profile.socialWhatsapp.takeIf { it.isNotBlank() }?.let { Triple("WA: " + it, "whatsapp", it) }''',
 '''profile.socialWhatsapp.takeIf { it.isNotBlank() }?.let { Triple("◉", "whatsapp", it) }''', "WhatsApp icon glyph"),
('''                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(links) { (label, kind, value) ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { openProfileLink(value, kind) }) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }''',
 '''                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        links.forEach { (label, kind, value) ->
                            val brandColor = when (kind) {
                                "facebook" -> Color(0xFF1877F2)
                                "instagram" -> Color(0xFFE1306C)
                                "tiktok" -> Color(0xFF25F4EE)
                                "pinterest" -> Color(0xFFE60023)
                                "whatsapp" -> Color(0xFF25D366)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(color = brandColor.copy(alpha = 0.14f), shape = androidx.compose.foundation.shape.CircleShape,
                                modifier = Modifier.size(40.dp).clickable { openProfileLink(value, kind) }) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, color = brandColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }''', "uniform clickable social icon buttons"),
('''                OutlinedTextField(value = ig, onValueChange = { ig = it.take(150) }, label = { Text("Instagram Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = web,''',
 '''                OutlinedTextField(value = ig, onValueChange = { ig = it.take(150) }, label = { Text("Instagram URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tiktok, onValueChange = { tiktok = it.take(150) }, label = { Text("TikTok URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pinterest, onValueChange = { pinterest = it.take(150) }, label = { Text("Pinterest URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = web,''', "profile TikTok/Pinterest fields UI"),
('''    var ig by remember { mutableStateOf(profile.socialInstagram) }
    var web by remember { mutableStateOf(profile.socialWebsite) }''',
 '''    var ig by remember { mutableStateOf(profile.socialInstagram) }
    var tiktok by remember { mutableStateOf(profile.socialTikTok) }
    var pinterest by remember { mutableStateOf(profile.socialPinterest) }
    var web by remember { mutableStateOf(profile.socialWebsite) }''', "profile TikTok/Pinterest state"),
('''onSave(handle, name, bio, accent, cover, fb, ig, web, wa, business, dating, privacy)''',
 '''onSave(handle, name, bio, accent, cover, fb, ig, tiktok, pinterest, web, wa, business, dating, privacy)''', "profile save new social fields"),
('''onSave: (String, String, String, String, String, String, String, String, String, Boolean, Boolean, String) -> Unit''',
 '''onSave: (String, String, String, String, String, String, String, String, String, String, String, Boolean, Boolean, String) -> Unit''', "profile dialog callback signature"),
('''onSave = { h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv ->
                onEditExtendedProfile(h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv)''',
 '''onSave = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv ->
                onEditExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv)''', "profile dialog forward new fields")
])

patch_many("app/src/main/java/com/example/ui/DeerApp.kt", [
('''onEditExtendedProfile = { h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv)''',
 '''onEditExtendedProfile = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv)''', "profile creator route wiring")
])


patch("app/src/main/java/com/example/ui/DeerApp.kt",
'''onEditExtendedProfile = { h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv)''',
'''onEditExtendedProfile = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv)''',
"profile self route TikTok/Pinterest wiring")


# Add optional affiliate/external URL and direct WhatsApp contact to each social post.
patch("app/src/main/java/com/example/data/PlatformModels.kt",
'''    val posterPreset: String = "",
    val hashtags: List<String> = emptyList(),''',
'''    val posterPreset: String = "",
    val affiliateUrl: String = "",
    val whatsappNumber: String = "",
    val hashtags: List<String> = emptyList(),''', "SocialPost link fields")

patch("app/src/main/java/com/example/data/SocialPostsRepository.kt",
'''        communityId: String = "",
        communityName: String = ""
    ): Result<String>''',
'''        communityId: String = "",
        communityName: String = "",
        affiliateUrl: String = "",
        whatsappNumber: String = ""
    ): Result<String>''', "post repository optional contact params")
patch("app/src/main/java/com/example/data/SocialPostsRepository.kt",
'''                "posterPreset" to posterPreset,
                "hashtags" to tags,''',
'''                "posterPreset" to posterPreset,
                "affiliateUrl" to affiliateUrl.trim().take(500),
                "whatsappNumber" to whatsappNumber.filter { it.isDigit() || it == '+' }.take(20),
                "hashtags" to tags,''', "save post contact fields")

patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''        onDone: () -> Unit = {},
        communityId: String = "",
        communityName: String = ""
    ) {''',
'''        onDone: () -> Unit = {},
        communityId: String = "",
        communityName: String = "",
        affiliateUrl: String = "",
        whatsappNumber: String = ""
    ) {''', "post viewmodel optional contact params")
patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''            postsRepo.createPost(author, text, photoUris, posterPreset, hashtagsRaw, taggedRaw, visibility, communityId, communityName)''',
'''            postsRepo.createPost(author, text, photoUris, posterPreset, hashtagsRaw, taggedRaw, visibility, communityId, communityName, affiliateUrl, whatsappNumber)''',
"forward affiliate and WhatsApp fields")

patch_many("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt", [
('''    onCreatePost: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String) -> Unit,''',
'''    onCreatePost: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String, affiliateUrl: String, whatsappNumber: String) -> Unit,''',
"SocialFeed create post callback"),
('''            onPublish = { text, uris, preset, tags, tagged, vis ->
                onCreatePost(text, uris, preset, tags, tagged, vis)''',
'''            onPublish = { text, uris, preset, tags, tagged, vis, affiliate, whatsapp ->
                onCreatePost(text, uris, preset, tags, tagged, vis, affiliate, whatsapp)''',
"composer forward link fields"),
('''    onPublish: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String) -> Unit
) {''',
'''    onPublish: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String, affiliateUrl: String, whatsappNumber: String) -> Unit
) {''',
"post composer callback signature"),
('''    var visibility by remember { mutableStateOf("public") }
    var preset by remember { mutableStateOf("") }''',
'''    var visibility by remember { mutableStateOf("public") }
    var affiliateUrl by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf("") }''',
"composer link state"),
('''                OutlinedButton(
                    onClick = {
                        multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))''',
'''                OutlinedTextField(
                    value = affiliateUrl,
                    onValueChange = { affiliateUrl = it.take(500) },
                    label = { Text("Affiliate / external link (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { whatsappNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(20) },
                    label = { Text("WhatsApp contact number (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))''',
"composer link input controls"),
('''onClick = { onPublish(text, pickedUris.map { it.toString() }, preset, hashtags, tagged, visibility) },''',
'''onClick = { onPublish(text, pickedUris.map { it.toString() }, preset, hashtags, tagged, visibility, affiliateUrl, whatsappNumber) },''',
"publish post link values"),
('''            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }''',
'''            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            val postUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            if (post.affiliateUrl.isNotBlank()) {
                TextButton(onClick = {
                    val raw = post.affiliateUrl.trim()
                    val target = if (raw.startsWith("https://", true) || raw.startsWith("http://", true)) raw else "https://" + raw
                    runCatching { postUriHandler.openUri(target) }
                }) { Text("Open link", color = MaterialTheme.colorScheme.primary) }
            }
            if (post.whatsappNumber.isNotBlank()) {
                TextButton(onClick = {
                    val digits = post.whatsappNumber.filter { it.isDigit() }
                    if (digits.length >= 7) runCatching { postUriHandler.openUri("https://wa.me/" + digits) }
                }) { Text("Chat on WhatsApp", color = Color(0xFF25D366)) }
            }''',
"post clickable affiliate and WhatsApp links")
])

patch("app/src/main/java/com/example/ui/DeerApp.kt",
'''                            onCreatePost = { text, uris, preset, tags, tagged, vis ->
                                platformVm.createPost(safeProfile, text, uris, preset, tags, tagged, vis)
                            },''',
'''                            onCreatePost = { text, uris, preset, tags, tagged, vis, affiliate, whatsapp ->
                                platformVm.createPost(safeProfile, text, uris, preset, tags, tagged, vis,
                                    affiliateUrl = affiliate, whatsappNumber = whatsapp)
                            },''', "wire social post contact options")

patch("app/src/main/res/values/strings.xml",
'<string name="app_name">Deer</string>',
'<string name="app_name">DEER</string>', "uppercase DEER launcher label")

patch("app/src/main/java/com/example/ui/DeerApp.kt",
'''label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },''',
'''label = { Text(tab.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip) },''',
"fit Discover bottom navigation label")


patch("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt",
"import androidx.compose.ui.Alignment\n",
"import androidx.compose.ui.Alignment\nimport androidx.compose.ui.graphics.Color\n",
"WhatsApp link button color import")
patch("app/src/main/java/com/example/ui/DeerApp.kt",
"import androidx.compose.ui.platform.testTag\n",
"import androidx.compose.ui.platform.testTag\nimport androidx.compose.ui.text.style.TextOverflow\n",
"navigation label overflow import")
patch("app/src/main/java/com/example/ui/DeerApp.kt",
"import androidx.compose.ui.unit.dp\n",
"import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.unit.sp\n",
"navigation label size import")


p = Path("app/src/main/java/com/example/ui/DeerApp.kt")
s = p.read_text(encoding="utf-8")
old = "onEditExtendedProfile = { h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv ->"
new = "onEditExtendedProfile = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv ->"
s = s.replace(old, new)
s = s.replace("platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, web, wa, biz, dat, priv)",
              "platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, biz, dat, priv)")
p.write_text(s, encoding="utf-8")
print("Ensured all DEER profile routes pass TikTok and Pinterest fields.")


def ensure_import(path, anchor, imported):
    p = Path(path)
    s = p.read_text(encoding="utf-8")
    if imported not in s:
        if anchor not in s:
            raise SystemExit("Missing import anchor: " + anchor)
        s = s.replace(anchor, anchor + chr(10) + imported, 1)
        p.write_text(s, encoding="utf-8")
        print("Added import:", imported)

ensure_import("app/src/main/java/com/example/ui/screens/SocialFeedScreen.kt",
              "import androidx.compose.ui.Alignment",
              "import androidx.compose.ui.graphics.Color")
ensure_import("app/src/main/java/com/example/ui/DeerApp.kt",
              "import androidx.compose.ui.platform.testTag",
              "import androidx.compose.ui.text.style.TextOverflow")
ensure_import("app/src/main/java/com/example/ui/DeerApp.kt",
              "import androidx.compose.ui.unit.dp",
              "import androidx.compose.ui.unit.sp")


# Admin account bypasses creator eligibility/suspension gates; admin can access ad controls.
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
'''                                if (profile.monetizationSuspended) {''',
'''                                if (profile.monetizationSuspended && !isAdmin) {''',
"admin monetization suspension bypass")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
'''                    if (adConfig.adsEnabled && adConfig.rewardedEnabled) {''',
'''                    if (isAdmin || (adConfig.adsEnabled && adConfig.rewardedEnabled)) {''',
"admin sees rewarded ad feature controls")


# Load and display the configured Google Mobile Ads rewarded placement.
def ensure_import(path, anchor, imported):
    p = Path(path)
    s = p.read_text(encoding="utf-8")
    if imported not in s:
        if anchor not in s:
            raise SystemExit("Missing import anchor: " + anchor)
        s = s.replace(anchor, anchor + chr(10) + imported, 1)
        p.write_text(s, encoding="utf-8")
        print("Added import:", imported)

wallet_file = "app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt"
for anchor, imported in [
    ("import android.net.Uri", "import android.app.Activity"),
    ("import android.app.Activity", "import android.content.Context"),
    ("import android.content.Context", "import android.content.ContextWrapper"),
    ("import androidx.compose.ui.platform.LocalClipboardManager", "import androidx.compose.ui.platform.LocalContext"),
    ("import com.example.data.AdConfig", "import com.example.BuildConfig"),
    ("import kotlinx.coroutines.delay", "import com.google.android.gms.ads.AdRequest"),
    ("import com.google.android.gms.ads.AdRequest", "import com.google.android.gms.ads.LoadAdError"),
    ("import com.google.android.gms.ads.LoadAdError", "import com.google.android.gms.ads.rewarded.RewardedAd"),
    ("import com.google.android.gms.ads.rewarded.RewardedAd", "import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback")
]:
    ensure_import(wallet_file, anchor, imported)

patch(wallet_file,
'''    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableIntStateOf(0) }''',
'''    val clipboard = LocalClipboardManager.current
    val adContext = LocalContext.current
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var rewardedAdLoading by remember { mutableStateOf(false) }
    var rewardedAdError by remember { mutableStateOf<String?>(null) }
    fun loadRewardedAd() {
        if (rewardedAdLoading || rewardedAd != null) return
        rewardedAdLoading = true
        rewardedAdError = null
        RewardedAd.load(adContext, BuildConfig.ADMOB_REWARDED_UNIT_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    rewardedAdLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    rewardedAdLoading = false
                    rewardedAdError = error.message
                }
            })
    }
    var tab by remember { mutableIntStateOf(0) }''',
"rewarded ad loading state and loader")
patch(wallet_file,
'''    LaunchedEffect(Unit) {
        onEnsureReferralCode { code -> referralCode = code }''',
'''    LaunchedEffect(adConfig.adsEnabled, adConfig.rewardedEnabled, isAdmin) {
        if (isAdmin || (adConfig.adsEnabled && adConfig.rewardedEnabled)) loadRewardedAd()
    }
    LaunchedEffect(Unit) {
        onEnsureReferralCode { code -> referralCode = code }''',
"load rewarded ad when feature is enabled")
patch(wallet_file,
'''                                        Text("Rewarded ads are being prepared. Coins will be added only after a verified ad watch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.testTag("claim_rewarded_ad_button")) {
                                        Text("Coming soon")
                                    }''',
'''                                        Text("Watch a short video. Rewards are credited only after DEER server-side verification.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (rewardedAdError != null) Text("Ad unavailable: " + rewardedAdError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val activity = adContext.findActivity()
                                            val ad = rewardedAd
                                            if (activity != null && ad != null) {
                                                rewardedAd = null
                                                ad.show(activity) {
                                                    onClaimRewardedAd()
                                                    loadRewardedAd()
                                                }
                                            } else {
                                                loadRewardedAd()
                                            }
                                        },
                                        enabled = !rewardedAdLoading && rewardedAd != null,
                                        modifier = Modifier.testTag("claim_rewarded_ad_button")
                                    ) {
                                        Text(if (rewardedAdLoading) "Loading…" else "Watch video")
                                    }''',
"enable actual rewarded video placement")
patch(wallet_file,
'''    onOpenSurveyNetwork: () -> Unit
) {''',
'''    onOpenSurveyNetwork: () -> Unit
) {''',
"retain monetization screen signature")

if "private tailrec fun Context.findActivity()" not in Path(wallet_file).read_text(encoding="utf-8"):
    with Path(wallet_file).open("a", encoding="utf-8") as fp:
        fp.write("""
 
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
""")


patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''                .onFailure { emitToast(friendlyError(it, "Reward claim unavailable")) }''',
'''                .onFailure { emitToast(friendlyError(it, "Ad watched. Secure reward verification is not configured yet; no coins were credited.")) }''',
"clear rewarded ad server verification status")


patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
"onCompleteSurvey: (SurveyTask, String) -> Unit,",
"onCompleteSurvey: (SurveyTask, String, (Boolean) -> Unit) -> Unit,",
"survey submit result callback")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
'''        var selectedOption by remember { mutableStateOf(task.options.firstOrNull() ?: "Yes") }
        Dialog(onDismissRequest = { activeSurvey = null }) {''',
'''        var selectedOption by remember { mutableStateOf(task.options.firstOrNull() ?: "Yes") }
        var submittingSurvey by remember(task.id) { mutableStateOf(false) }
        Dialog(onDismissRequest = { if (!submittingSurvey) activeSurvey = null }) {''',
"survey dialog submit state")
patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
'''                        OutlinedButton(onClick = { activeSurvey = null }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { onCompleteSurvey(task, selectedOption); activeSurvey = null }) {
                            Text("Claim +${formatCoins(task.rewardCoins)}")
                        }''',
'''                        OutlinedButton(onClick = { activeSurvey = null }, enabled = !submittingSurvey) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                submittingSurvey = true
                                onCompleteSurvey(task, selectedOption) { success ->
                                    submittingSurvey = false
                                    if (success) activeSurvey = null
                                }
                            },
                            enabled = !submittingSurvey
                        ) {
                            if (submittingSurvey) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Submit for review")
                        }''',
"keep survey dialog open until save succeeds")
patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''    fun completeSurvey(task: SurveyTask, answer: String) {
        viewModelScope.launch {
            monetizationRepo.completeSurvey(task, answer)
                .onSuccess { emitToast("Survey submitted successfully. Reward is pending verification.") }
                .onFailure { emitToast(friendlyError(it, "Could not complete survey")) }
        }
    }''',
'''    fun completeSurvey(task: SurveyTask, answer: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            monetizationRepo.completeSurvey(task, answer)
                .onSuccess {
                    emitToast("Survey submitted. Reward is pending verification.")
                    onResult(true)
                }
                .onFailure {
                    emitToast(friendlyError(it, "Could not submit survey"))
                    onResult(false)
                }
        }
    }''',
"survey save result and honest pending message")
patch("app/src/main/java/com/example/ui/DeerApp.kt",
'''onCompleteSurvey = { task, ans -> platformVm.completeSurvey(task, ans) },''',
'''onCompleteSurvey = { task, ans, result -> platformVm.completeSurvey(task, ans, result) },''',
"wire survey submission result")


rules = Path("firestore.rules")
rs = rules.read_text(encoding="utf-8")
member_path = "/databases/$(database)/documents/community_memberships/$(communityId + '_' + request.auth.uid)"
old = "existsAfter(" + member_path + ")"
new = "(existsAfter(" + member_path + ") || (exists(" + member_path + ") && !existsAfter(" + member_path + ") && get(" + member_path + ").data.userId == request.auth.uid && get(" + member_path + ").data.status == 'active'))"
if old in rs and new not in rs:
    rules.write_text(rs.replace(old, new, 1), encoding="utf-8")
    print("Allowed safe community leave counter update")


# Repair and verify import insertion helpers use actual line breaks, not literal backslash-n.
assert 'anchor + chr(10) + imported' in Path(__file__).read_text(encoding="utf-8")


rules = Path("firestore.rules")
rs = rules.read_text(encoding="utf-8")
old = """      allow update: if request.auth != null &&
        resource.data.userId == request.auth.uid &&
        request.resource.data.userId == resource.data.userId &&
        request.resource.data.communityId == resource.data.communityId;"""
new = """      allow update: if request.auth != null &&
        request.resource.data.userId == resource.data.userId &&
        request.resource.data.communityId == resource.data.communityId &&
        (
          resource.data.userId == request.auth.uid ||
          (
            get(/databases/$(database)/documents/communities/$(resource.data.communityId)).data.ownerId == request.auth.uid &&
            resource.data.status == 'pending' &&
            request.resource.data.status in ['active','rejected'] &&
            request.resource.data.role == resource.data.role
          )
        );"""
if old in rs:
    rules.write_text(rs.replace(old, new, 1), encoding="utf-8")
    print("Enabled owner approval/rejection of private group join requests")


rules = Path("firestore.rules")
rs = rules.read_text(encoding="utf-8")
old = """        request.resource.data.rewardCoins >= 0;"""
new = """        request.resource.data.rewardCoins >= 0 &&
        get(/databases/$(database)/documents/surveys/$(request.resource.data.surveyId)).data.active == true &&\n        request.resource.data.rewardCoins == get(/databases/$(database)/documents/surveys/$(request.resource.data.surveyId)).data.rewardCoins;"""
if old in rs:
    rules.write_text(rs.replace(old, new, 1), encoding="utf-8")
    print("Restricted survey submissions to currently active admin-published surveys")


# Cloudflare-backed AdMob SSV: create a one-time server session before showing an ad.
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",
'''    data class BankPayoutReceipt(val payoutId: String, val amountMilli: Long, val status: String)
''',
'''    data class BankPayoutReceipt(val payoutId: String, val amountMilli: Long, val status: String)
    data class AdRewardSession(val sessionId: String, val userId: String, val adUnitId: String, val expiresAt: Long)
''', "Cloudflare rewarded-ad session model")
patch("app/src/main/java/com/example/data/MonetizationRepository.kt",
'''    suspend fun claimRewardedAd(): Result<Unit> =
        Result.failure(IllegalStateException("Ad rewards are temporarily unavailable until AdMob server-side verification is enabled."))''',
'''    suspend fun createRewardedAdSession(): Result<AdRewardSession> = runCatching {
        val json = secureApi("/v1/rewards/ad-session", "POST", JSONObject())
        val sessionId = json.optString("sessionId")
        val userId = json.optString("userId")
        val adUnitId = json.optString("adUnitId")
        val expiresAt = json.optLong("expiresAt")
        require(sessionId.isNotBlank() && userId.isNotBlank() && adUnitId.isNotBlank()) {
            "Reward server returned an incomplete ad session."
        }
        AdRewardSession(sessionId, userId, adUnitId, expiresAt)
    }''', "Cloudflare rewarded-ad session API")

ensure_import("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
              "import com.example.data.AdConfig",
              "import com.example.data.MonetizationRepository.AdRewardSession")
patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt",
'''    fun claimRewardedAd() {
        viewModelScope.launch {
            monetizationRepo.claimRewardedAd()
                .onSuccess { emitToast("+1.50 coins rewarded video bonus!") }
                .onFailure { emitToast(friendlyError(it, "Ad watched. Secure reward verification is not configured yet; no coins were credited.")) }
        }
    }''',
'''    fun prepareRewardedAd(onResult: (AdRewardSession?, String?) -> Unit) {
        viewModelScope.launch {
            monetizationRepo.createRewardedAdSession()
                .onSuccess { onResult(it, null) }
                .onFailure {
                    val message = friendlyError(it, "Could not prepare a secure rewarded ad.")
                    emitToast(message)
                    onResult(null, message)
                }
        }
    }

    fun rewardedAdCompleted() {
        emitToast("Ad completed. Google is verifying your reward; coins are added after server confirmation.")
    }''', "Cloudflare rewarded-ad viewmodel flow")

wallet_path = "app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt"
ensure_import(wallet_path, "import androidx.compose.runtime.remember", "import androidx.compose.runtime.rememberCoroutineScope")
ensure_import(wallet_path, "import kotlinx.coroutines.delay", "import kotlinx.coroutines.launch")
ensure_import(wallet_path, "import com.google.android.gms.ads.rewarded.RewardedAd", "import com.google.android.gms.ads.rewarded.RewardedAdServerSideVerificationOptions")
patch(wallet_path,
'''    onClaimRewardedAd: () -> Unit,''',
'''    onPrepareRewardedAd: ((String?, String?, String?, String?) -> Unit) -> Unit,
    onRewardedAdCompleted: () -> Unit,''', "rewarded ad secure session callback")
patch(wallet_path,
'''    val adContext = LocalContext.current
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var rewardedAdLoading by remember { mutableStateOf(false) }
    var rewardedAdError by remember { mutableStateOf<String?>(null) }''',
'''    val adContext = LocalContext.current
    val adScope = rememberCoroutineScope()
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var rewardedAdLoading by remember { mutableStateOf(false) }
    var preparingRewardedAd by remember { mutableStateOf(false) }
    var awaitingRewardVerification by remember { mutableStateOf(false) }
    var rewardBalanceBefore by remember { mutableStateOf(0.0) }
    var rewardedAdError by remember { mutableStateOf<String?>(null) }''', "rewarded ad verification UI state")
patch(wallet_path,
'''                                        onClick = {
                                            val activity = adContext.findActivity()
                                            val ad = rewardedAd
                                            if (activity != null && ad != null) {
                                                rewardedAd = null
                                                ad.show(activity) {
                                                    onClaimRewardedAd()
                                                    loadRewardedAd()
                                                }
                                            } else {
                                                loadRewardedAd()
                                            }
                                        },
                                        enabled = !rewardedAdLoading && rewardedAd != null,''',
'''                                        onClick = {
                                            val activity = adContext.findActivity()
                                            val ad = rewardedAd
                                            if (activity != null && ad != null && !preparingRewardedAd) {
                                                preparingRewardedAd = true
                                                onPrepareRewardedAd { sessionId, userId, serverAdUnitId, error ->
                                                    preparingRewardedAd = false
                                                    if (sessionId.isNullOrBlank() || userId.isNullOrBlank() || serverAdUnitId.isNullOrBlank()) {
                                                        rewardedAdError = error ?: "Could not prepare secure ad verification."
                                                    } else if (serverAdUnitId != BuildConfig.ADMOB_REWARDED_UNIT_ID && BuildConfig.DEBUG) {
                                                        rewardedAd = null
                                                        ad.show(activity) {
                                                            rewardedAdError = "Test ad completed. Coin rewards are credited only in the production build after Google's server verification."
                                                            loadRewardedAd()
                                                        }
                                                    } else if (serverAdUnitId != BuildConfig.ADMOB_REWARDED_UNIT_ID) {
                                                        rewardedAdError = "Ad unit does not match the secure reward server configuration."
                                                    } else {
                                                        val ssv = RewardedAdServerSideVerificationOptions.Builder()
                                                            .setUserId(userId)
                                                            .setCustomData(sessionId)
                                                            .build()
                                                        ad.setServerSideVerificationOptions(ssv)
                                                        rewardedAd = null
                                                        rewardBalanceBefore = secureWalletCoins ?: 0.0
                                                        ad.show(activity) {
                                                            awaitingRewardVerification = true
                                                            onRewardedAdCompleted()
                                                            adScope.launch {
                                                                repeat(10) {
                                                                    delay(2000)
                                                                    onLoadSecureWallet { balance, errorText ->
                                                                        if (balance != null) {
                                                                            secureWalletCoins = balance
                                                                            secureWalletError = null
                                                                            if (balance > rewardBalanceBefore) awaitingRewardVerification = false
                                                                        } else if (!errorText.isNullOrBlank()) {
                                                                            secureWalletError = errorText
                                                                        }
                                                                    }
                                                                    if (!awaitingRewardVerification) return@launch
                                                                }
                                                                if (awaitingRewardVerification) {
                                                                    rewardedAdError = "Google verification is taking longer than expected. Refresh your wallet later."
                                                                    awaitingRewardVerification = false
                                                                }
                                                            }
                                                            loadRewardedAd()
                                                        }
                                                    }
                                                }
                                            } else if (ad == null) {
                                                loadRewardedAd()
                                            }
                                        },
                                        enabled = !rewardedAdLoading && !preparingRewardedAd && !awaitingRewardVerification && rewardedAd != null,''',
"AdMob SSV session validation and wallet refresh")
patch(wallet_path,
'''                                        Text(if (rewardedAdLoading) "Loading…" else "Watch video")''',
'''                                        Text(when { preparingRewardedAd -> "Preparing…"; awaitingRewardVerification -> "Verifying…"; rewardedAdLoading -> "Loading…"; else -> "Watch video" })''',
"rewarded ad progress labels")

patch("app/src/main/java/com/example/ui/DeerApp.kt",
'''                            onClaimRewardedAd = { platformVm.claimRewardedAd() },''',
'''                            onPrepareRewardedAd = { result ->
                                platformVm.prepareRewardedAd { session, error ->
                                    result(session?.sessionId, session?.userId, session?.adUnitId, error)
                                }
                            },
                            onRewardedAdCompleted = { platformVm.rewardedAdCompleted() },''',
"wire Cloudflare rewarded ad callbacks")
