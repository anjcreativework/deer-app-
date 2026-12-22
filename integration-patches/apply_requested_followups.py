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
