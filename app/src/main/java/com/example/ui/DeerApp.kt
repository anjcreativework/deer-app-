package com.example.ui
import android.content.Intent
import android.net.Uri

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CommerceAdminRepository
import com.example.data.CommunityRepository
import com.example.data.MonetizationRepository
import com.example.data.SocialPostsRepository
import com.example.data.SocialRepository
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.performSignOut
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.DeerLogoMark
import com.example.ui.components.ReportDialog
import com.example.ui.screens.AdminControlCenterScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatorToolsScreen
import com.example.ui.screens.DatingScreen
import com.example.ui.screens.EntertainmentScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LiveHubScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.MonetizationWalletScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchDiscoverScreen
import com.example.ui.screens.SocialFeedScreen
import com.example.ui.screens.SurveyNetworkScreen
import com.example.ui.screens.UploadVideoScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class DeerTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FEED("Feed", Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
    DISCOVER("Discover", Icons.Filled.Search, Icons.Outlined.Search, "nav_discover"),
    UPLOAD("Create", Icons.Filled.AddBox, Icons.Outlined.AddBox, "nav_upload"),
    MESSAGES("Inbox", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_messages"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface SubRoute {
    data object None : SubRoute
    data object Notifications : SubRoute
    data object CreatorTools : SubRoute
    data object Marketplace : SubRoute
    data object SocialFeed : SubRoute
    data object Monetization : SubRoute
    data object SurveyNetwork : SubRoute
    data object Dating : SubRoute
    data object Live : SubRoute
    data object Entertainment : SubRoute
    data object Admin : SubRoute
    data class CreatorProfile(val userId: String) : SubRoute
}

private data class PendingReport(
    val targetType: String,
    val targetId: String,
    val parentId: String? = null,
    val targetLabel: String
)

@Composable
fun DeerApp() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            DeerAuthenticatedShell(user = user)
        }
    }
}

@Composable
private fun DeerAuthenticatedShell(user: FirebaseUser) {
    val vm: DeerViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                DeerViewModel(SocialRepository(db), CommerceAdminRepository(db), CommunityRepository(db), user.uid)
            }
        }
    )
    val platformVm: DeerPlatformViewModel = viewModel(
        key = "platform_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                DeerPlatformViewModel(SocialPostsRepository(db), MonetizationRepository(db), user.uid)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
    val isSavingProfile by vm.isSavingProfile.collectAsStateWithLifecycle()
    val profileSaveError by vm.profileSaveError.collectAsStateWithLifecycle()
    val myProfile by vm.myProfile.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val feedVideos by vm.feedVideos.collectAsStateWithLifecycle()
    val myVideos by vm.myVideos.collectAsStateWithLifecycle()
    val activeProfiles by vm.activeProfiles.collectAsStateWithLifecycle()
    val communities by vm.communities.collectAsStateWithLifecycle()
    val myCommunityMemberships by vm.myCommunityMemberships.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val likedIds by vm.likedVideoIds.collectAsStateWithLifecycle()
    val bookmarkedIds by vm.bookmarkedVideoIds.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val privateSecurity by vm.privateSecurity.collectAsStateWithLifecycle()
    val unlockedSession by vm.unlockedChatSession.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val marketplaceItems by vm.marketplaceItems.collectAsStateWithLifecycle()
    val myOrders by vm.myOrders.collectAsStateWithLifecycle()
    val sellerOrders by vm.sellerOrders.collectAsStateWithLifecycle()
    val platformConfig by vm.platformConfig.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val adminProfiles by vm.adminProfiles.collectAsStateWithLifecycle()
    val adminVideos by vm.adminVideos.collectAsStateWithLifecycle()
    val activeComments by vm.activeComments.collectAsStateWithLifecycle()

    // Platform state
    val posts by platformVm.posts.collectAsStateWithLifecycle()
    val postComments by platformVm.activePostComments.collectAsStateWithLifecycle()
    val blockedIds by platformVm.blockedIds.collectAsStateWithLifecycle()
    val savedPostIds by platformVm.savedPostIds.collectAsStateWithLifecycle()
    val postReactions by platformVm.postReactions.collectAsStateWithLifecycle()
    val wallet by platformVm.wallet.collectAsStateWithLifecycle()
    val transactions by platformVm.transactions.collectAsStateWithLifecycle()
    val referrals by platformVm.referrals.collectAsStateWithLifecycle()
    val surveys by platformVm.surveys.collectAsStateWithLifecycle()
    val mySurveyClaims by platformVm.mySurveyClaims.collectAsStateWithLifecycle()
    val mySubscriptions by platformVm.mySubscriptions.collectAsStateWithLifecycle()
    val gifts by platformVm.gifts.collectAsStateWithLifecycle()
    val myPayouts by platformVm.myPayouts.collectAsStateWithLifecycle()
    val myKyc by platformVm.myKyc.collectAsStateWithLifecycle()
    val dailyBonusLastClaimAt by platformVm.dailyBonusLastClaimAt.collectAsStateWithLifecycle()
    val monetizationConfig by platformVm.monetizationConfig.collectAsStateWithLifecycle()
    val adConfig by platformVm.adConfig.collectAsStateWithLifecycle()
    val datingProfiles by platformVm.datingProfiles.collectAsStateWithLifecycle()
    val matches by platformVm.matches.collectAsStateWithLifecycle()
    val liveSessions by platformVm.liveSessions.collectAsStateWithLifecycle()
    val liveComments by platformVm.activeLiveComments.collectAsStateWithLifecycle()
    val stickers by platformVm.stickers.collectAsStateWithLifecycle()
    val giftBurst by platformVm.lastGiftBurst.collectAsStateWithLifecycle()
    val allPayouts by platformVm.allPayouts.collectAsStateWithLifecycle()
    val allKyc by platformVm.allKyc.collectAsStateWithLifecycle()
    val allAuditLogs by platformVm.allAuditLogs.collectAsStateWithLifecycle()
    val allWallets by platformVm.allWallets.collectAsStateWithLifecycle()
    val allSurveyClaims by platformVm.allSurveyClaims.collectAsStateWithLifecycle()

    LaunchedEffect(isAdmin) {
        if (isAdmin) platformVm.startAdminStreams()
    }
    LaunchedEffect(Unit) {
        vm.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        platformVm.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (!profileLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    if (myProfile == null) {
        OnboardingProfileScreen(
            suggestedName = user.displayName ?: "Deer Creator",
            suggestedHandle = (user.email?.substringBefore("@") ?: user.displayName ?: "deer.creator"),
            isSaving = isSavingProfile,
            saveError = profileSaveError,
            onSave = { handle, displayName, bio, accent ->
                vm.saveProfile(handle, displayName, bio, accent)
            }
        )
        return
    }

    val safeProfile = myProfile!!
    val profileFollowerEdges by remember(safeProfile.userId) { vm.observeFollowersFor(safeProfile.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val profileFollowingEdges by remember(safeProfile.userId) { vm.observeFollowingFor(safeProfile.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var currentTab by remember { mutableStateOf(DeerTab.FEED) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var selectedChatId by remember { mutableStateOf<String?>(null) }
    var commentTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var pendingReport by remember { mutableStateOf<PendingReport?>(null) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.seen } }

    LaunchedEffect(selectedChatId) {
        vm.observeMessagesFor(selectedChatId)
    }
    LaunchedEffect(commentTargetVideo?.id) {
        vm.observeCommentsFor(commentTargetVideo?.id)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && (subRoute == SubRoute.None || subRoute == SubRoute.SocialFeed || subRoute == SubRoute.Marketplace)) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        DeerTab.entries.filter { it != DeerTab.PROFILE }.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    subRoute = SubRoute.None
                                },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == DeerTab.MESSAGES && unreadCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("$unreadCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                        NavigationBarItem(
                            selected = currentTab == DeerTab.PROFILE && subRoute == SubRoute.None,
                            onClick = { currentTab = DeerTab.PROFILE; subRoute = SubRoute.None },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text("Profile", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("nav_profile")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            DeerLogoMark(size = 38.dp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    ) {
                        DeerTab.entries.forEach { tab ->
                            val selected = currentTab == tab && subRoute == SubRoute.None
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    subRoute = SubRoute.None
                                },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = subRoute == SubRoute.Notifications,
                            onClick = { subRoute = SubRoute.Notifications },
                            icon = {
                                if (unreadCount > 0) {
                                    BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("$unreadCount") } }) {
                                        Icon(Icons.Outlined.Notifications, contentDescription = "Activity")
                                    }
                                } else {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Activity")
                                }
                            },
                            label = { Text("Alerts") }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val sub = subRoute) {
                        SubRoute.Notifications -> NotificationsScreen(
                            notifications = notifications,
                            onBack = { subRoute = SubRoute.None },
                            onMarkAllRead = { vm.markAllNotificationsRead() }
                        )
                        SubRoute.CreatorTools -> CreatorToolsScreen(
                            myVideos = myVideos,
                            followersCount = safeProfile.followersCount,
                            onBack = { subRoute = SubRoute.None },
                            onOpenUpload = {
                                subRoute = SubRoute.None
                                currentTab = DeerTab.UPLOAD
                            },
                            onToggleStatus = { vm.toggleVideoStatus(it) },
                            onDeleteVideo = { vm.deleteVideo(it) }
                        )
                        SubRoute.Marketplace -> MarketplaceScreen(
                            items = marketplaceItems,
                            myOrders = myOrders,
                            sellerOrders = sellerOrders,
                            currentUserId = user.uid,
                            marketplaceEnabled = platformConfig.marketplaceEnabled,
                            nativeAdsEnabled = adConfig.adsEnabled,
                            onBack = { currentTab = DeerTab.FEED; subRoute = SubRoute.None },
                            onCreateListing = { t, d, c, p, currency, pr, images, location, contact, quantity -> vm.createListing(t, d, c, p, currency, pr, images, location, contact, quantity) {} },
                            onPlaceOrder = { vm.placeOrder(it) },
                            onReportListing = {
                                pendingReport = PendingReport("listing", it.id, null, it.title)
                            }
                        )
                        SubRoute.SocialFeed -> SocialFeedScreen(
                            currentUser = safeProfile,
                            posts = posts,
                            profiles = activeProfiles,
                            followingIds = followingIds,
                            blockedIds = blockedIds,
                            savedPostIds = savedPostIds,
                            postReactions = postReactions,
                            adConfig = adConfig,
                            stickers = stickers,
                            activeComments = postComments,
                            onBack = { currentTab = DeerTab.FEED; subRoute = SubRoute.None },
                            onCreatePost = { text, uris, preset, tags, tagged, vis, affiliate, whatsapp ->
                                platformVm.createPost(safeProfile, text, uris, preset, tags, tagged, vis,
                                    affiliateUrl = affiliate, whatsappNumber = whatsapp)
                            },
                            onUpdatePost = { id, text, vis -> platformVm.updatePost(id, text, vis) },
                            onDeletePost = { platformVm.deletePost(it) },
                            onReact = { post, reaction -> platformVm.reactToPost(post, safeProfile, reaction) },
                            onShare = { platformVm.sharePost(it) },
                            onToggleSave = { platformVm.toggleSavePost(it) },
                            onOpenComments = { platformVm.observePostCommentsFor(it?.id) },
                            onAddComment = { post, text, parentId, attType, attVal ->
                                platformVm.addPostComment(post, safeProfile, text, parentId, attType, attVal)
                            },
                            onBlockUser = { id, handle -> platformVm.toggleBlockUser(id, handle) },
                            onReportPost = {
                                pendingReport = PendingReport("post", it.id, null, it.text.take(80))
                            },
                            onOpenProfile = { subRoute = SubRoute.CreatorProfile(it) },
                            onOpenRewardedAd = { subRoute = SubRoute.Monetization }
                        )
                        SubRoute.Monetization -> MonetizationWalletScreen(
                            profile = safeProfile,
                            isAdmin = isAdmin,
                            allProfiles = activeProfiles,
                            wallet = wallet,
                            transactions = transactions,
                            referrals = referrals,
                            surveys = surveys,
                            mySurveyClaims = mySurveyClaims,
                            subscriptions = mySubscriptions,
                            giftsReceived = gifts,
                            payouts = myPayouts,
                            kyc = myKyc,
                            dailyBonusLastClaimAt = dailyBonusLastClaimAt,
                            config = monetizationConfig,
                            adConfig = adConfig,
                            giftBurst = giftBurst,
                            onClearGiftBurst = { platformVm.clearGiftBurst() },
                            onBack = { subRoute = SubRoute.None },
                            onEnsureReferralCode = { cb -> platformVm.ensureReferralCode(safeProfile, cb) },
                            onClaimDailyBonus = { platformVm.claimDailyBonus() },
                            onRedeemReferral = { code -> platformVm.redeemReferralCode(safeProfile, code, activeProfiles) },
                            onCompleteSurvey = { task, ans, result -> platformVm.completeSurvey(task, ans, result) },
                            onPrepareRewardedAd = { result ->
                                platformVm.prepareRewardedAd { session, error ->
                                    result(session?.sessionId, session?.userId, session?.adUnitId, error)
                                }
                            },
                            onRewardedAdCompleted = { platformVm.rewardedAdCompleted() },
                            onSendGift = { target, gift -> platformVm.sendGift(safeProfile, target.userId, target.handle, gift, "profile", target.userId) },
                            onSubscribeCreator = { creator, plan, price -> platformVm.subscribeToCreator(safeProfile, creator, plan, price) },
                            onRequestPayout = { m, acct, c -> platformVm.requestPayout(safeProfile, m, acct, c) },
                            onLoadSecureWallet = { cb -> platformVm.loadSecureWalletBalance(cb) },
                            onRequestBankPayout = { holder, bank, branch, number, coins, done ->
                                platformVm.requestBankPayout(holder, bank, branch, number, coins, done)
                            },
                            onSubmitKyc = { fn, ph, dt, l4, co, ok, front, back, result ->
                                platformVm.submitKyc(safeProfile, fn, ph, dt, l4, co, ok, front, back, result)
                            },
                            onOpenLive = { subRoute = SubRoute.Live },
                            onOpenSurveyNetwork = { subRoute = SubRoute.SurveyNetwork }
                        )
                        SubRoute.SurveyNetwork -> SurveyNetworkScreen(
                            isOwner = isAdmin || user.uid == "hJVbmbL6kaRGMu4QGcu9DqwBoIv1",
                            onBack = { subRoute = SubRoute.None },
                            onOpenAdminSurveyTools = { if (isAdmin) subRoute = SubRoute.Admin }
                        )
                        SubRoute.Dating -> DatingScreen(
                            selfProfile = safeProfile,
                            profiles = datingProfiles,
                            matches = matches,
                            blockedIds = blockedIds,
                            onBack = { subRoute = SubRoute.None },
                            onSaveDatingProfile = { age, ok, bio, ints, city, dist, consent, preset ->
                                platformVm.saveDatingProfile(safeProfile, age, ok, bio, ints, city, dist, consent, preset)
                            },
                            onSwipe = { target, like, onMatch -> platformVm.swipeDating(safeProfile, target, like, onMatch) },
                            onReportProfile = {
                                pendingReport = PendingReport("dating", it.userId, null, "@${it.handle}")
                            },
                            onBlockUser = { id, handle -> platformVm.toggleBlockUser(id, handle) },
                            onMessageMatch = { otherId ->
                                val other = activeProfiles.firstOrNull { it.userId == otherId }
                                    ?: UserProfile(userId = otherId, displayName = "Match", handle = "deer.match")
                                vm.openDirectChat(other) { chatId ->
                                    selectedChatId = chatId
                                    subRoute = SubRoute.None
                                    currentTab = DeerTab.MESSAGES
                                }
                            }
                        )
                        SubRoute.Entertainment -> EntertainmentScreen(
                            onBack = { subRoute = SubRoute.None },
                            isAdmin = isAdmin
                        )
                        SubRoute.Live -> LiveHubScreen(
                            selfProfile = safeProfile,
                            minFollowersLive = monetizationConfig.minFollowersLive,
                            sessions = liveSessions,
                            activeComments = liveComments,
                            onBack = { subRoute = SubRoute.None },
                            onSelectSession = { platformVm.observeLiveCommentsFor(it) },
                            onStartLive = { title, cat, preset, onStarted ->
                                platformVm.startLiveSession(safeProfile, title, cat, preset, onStarted)
                            },
                            onEndLive = { platformVm.endLiveSession(it) },
                            onSendComment = { sid, text -> platformVm.sendLiveComment(sid, safeProfile, text) },
                            onSendGift = { session, gift ->
                                platformVm.sendGift(safeProfile, session.hostId, session.hostHandle, gift, "live", session.id)
                            }
                        )
                        SubRoute.Admin -> AdminControlCenterScreen(
                            isAdmin = isAdmin,
                            adminProfile = safeProfile,
                            profiles = adminProfiles,
                            videos = adminVideos,
                            posts = posts,
                            datingProfiles = datingProfiles,
                            reports = adminReports,
                            wallets = allWallets,
                            payouts = allPayouts,
                            kycList = allKyc,
                            surveys = surveys,
                            surveyClaims = allSurveyClaims,
                            liveSessions = liveSessions,
                            stickers = stickers,
                            marketplaceItems = marketplaceItems,
                            auditLogs = allAuditLogs,
                            monetizationConfig = monetizationConfig,
                            adConfig = adConfig,
                            platformConfig = platformConfig,
                            onBack = { subRoute = SubRoute.None },
                            onToggleVerify = { vm.adminToggleUserVerified(it) },
                            onToggleSuspend = { vm.adminToggleUserSuspend(it) },
                            onToggleMonetizationSuspend = { platformVm.adminToggleMonetizationSuspended(safeProfile, it) },
                            onSetVideoStatus = { v, s -> vm.adminSetVideoStatus(v, s) },
                            onSetPostStatus = { id, s -> platformVm.adminSetPostStatus(id, s) },
                            onModerateReport = { rep, dec, note, rm -> vm.moderateReport(rep, dec, note, rm) },
                            onSaveMonetizationConfig = { platformVm.saveMonetizationConfig(safeProfile, it) },
                            onSaveAdConfig = { platformVm.saveAdConfig(safeProfile, it) },
                            onReviewPayout = { p, s, n -> platformVm.adminReviewPayout(safeProfile, p, s, n) },
                            onReviewKyc = { k, s, n -> platformVm.adminReviewKyc(safeProfile, k, s, n) },
                            onCreateSurvey = { t, d, q, o, r, kind, url, platform -> platformVm.adminCreateSurvey(safeProfile, t, d, q, o, r, kind, url, platform) },
                            onReviewSurveyClaim = { claim, decision -> platformVm.adminReviewSurveyClaim(safeProfile, claim, decision) },
                            onEndLive = { platformVm.endLiveSession(it) },
                            onAddSticker = { l, c, sym, k -> platformVm.adminAddSticker(safeProfile, l, c, sym, k) },
                            onSavePlatformConfig = { a, u, m, mm -> vm.savePlatformConfig(a, u, m, mm) }
                        )
                        is SubRoute.CreatorProfile -> {
                            val target = activeProfiles.firstOrNull { it.userId == sub.userId }
                                ?: UserProfile(userId = sub.userId, handle = "deer.creator", displayName = "Creator")
                            val targetVideos = feedVideos.filter { it.creatorId == sub.userId }
                            val targetFollowerEdges by remember(target.userId) { vm.observeFollowersFor(target.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val targetFollowingEdges by remember(target.userId) { vm.observeFollowingFor(target.userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
                            ProfileScreen(
                                profile = target,
                                followers = activeProfiles.filter { candidate -> targetFollowerEdges.any { it.followerId == candidate.userId } },
                                followingProfiles = activeProfiles.filter { candidate -> targetFollowingEdges.any { it.targetId == candidate.userId } },
                                onOpenListedProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                onDeleteVideo = { video -> if (sub.userId == user.uid) vm.deleteVideo(video.id) },
                                isSelf = sub.userId == user.uid,
                                isAdmin = isAdmin,
                                isFollowing = sub.userId in followingIds,
                                isBlocked = sub.userId in blockedIds,
                                videos = if (sub.userId == user.uid) myVideos else targetVideos,
                                onBack = { subRoute = SubRoute.None },
                                onEditProfile = { h, n, b, a -> vm.saveProfile(h, n, b, a) },
                                onEditExtendedProfile = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv)
                                },
                                onToggleFollow = { vm.toggleFollow(target.userId, target.handle, target.displayName) },
                                onToggleBlock = { platformVm.toggleBlockUser(target.userId, target.handle) },
                                onMessageUser = {
                                    vm.openDirectChat(target) { chatId ->
                                        selectedChatId = chatId
                                        subRoute = SubRoute.None
                                        currentTab = DeerTab.MESSAGES
                                    }
                                },
                                onReportUser = {
                                    pendingReport = PendingReport("user", target.userId, null, "@${target.handle}")
                                },
                                onOpenCreatorTools = { subRoute = SubRoute.CreatorTools },
                                onOpenMarketplace = { subRoute = SubRoute.Marketplace },
                                onOpenSocialFeed = { subRoute = SubRoute.SocialFeed },
                                onOpenMonetization = { subRoute = SubRoute.Monetization },
                                onOpenDating = { subRoute = SubRoute.Dating },
                                onOpenLive = { subRoute = SubRoute.Live },
                                onOpenAdmin = { subRoute = SubRoute.Admin },
                                onSignOut = { performSignOut(credentialManager, scope) },
                                onUploadProfileImage = { vm.uploadProfileAvatar(it) },
                                onUploadProfileCover = { vm.uploadProfileCover(it) }
                            )
                        }
                        SubRoute.None -> when (currentTab) {
                            DeerTab.FEED -> FeedScreen(
                                videos = feedVideos,
                                currentUserId = user.uid,
                                profiles = activeProfiles,
                                liveCreatorIds = liveSessions.map { it.hostId }.toSet(),
                                followingIds = followingIds,
                                likedIds = likedIds,
                                bookmarkedIds = bookmarkedIds,
                                announcement = platformConfig.announcement,
                                onCheckLiked = { vm.checkIfVideoLiked(it) },
                                onToggleLike = { vm.toggleLike(it) },
                                onToggleFollow = { vm.toggleFollow(it.creatorId, it.creatorHandle, it.creatorName) },
                                onOpenComments = { commentTargetVideo = it },
                                onShareVideo = { vm.shareVideo(it) },
                                onToggleBookmark = { vm.toggleBookmark(it) },
                                onReportVideo = {
                                    pendingReport = PendingReport("video", it.id, null, it.caption.take(80))
                                },
                                onOpenCreatorProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                onSeedShowcase = { vm.seedStarterShowcase() },
                                onOpenUpload = { currentTab = DeerTab.UPLOAD }
                            )
                            DeerTab.DISCOVER -> SearchDiscoverScreen(
                                videos = feedVideos,
                                profiles = activeProfiles,
                                marketplaceItems = marketplaceItems,
                                onOpenCreatorProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                onOpenFeed = { currentTab = DeerTab.FEED },
                                onOpenMarketplace = { subRoute = SubRoute.Marketplace },
                                onOpenEntertainment = { subRoute = SubRoute.Entertainment }
                            )
                            DeerTab.UPLOAD -> UploadVideoScreen(
                                uploadsEnabled = platformConfig.uploadsEnabled,
                                onBack = { currentTab = DeerTab.FEED },
                                onPublish = { cap, sound, cat, tags, preset, uri, status, comments ->
                                    vm.publishVideo(cap, sound, cat, tags, preset, uri, status, comments) {
                                        currentTab = DeerTab.FEED
                                    }
                                }
                            )
                            DeerTab.MESSAGES -> MessagesScreen(
                                currentUserId = user.uid,
                                chats = chats,
                                activeProfiles = activeProfiles,
                                activeMessages = activeMessages,
                                privateSecurity = privateSecurity,
                                unlockedSession = unlockedSession,
                                selectedChatId = selectedChatId,
                                stickers = stickers,
                                onSelectChat = { selectedChatId = it },
                                onStartChatWith = { creator ->
                                    vm.openDirectChat(creator) { id -> selectedChatId = id }
                                },
                                onSendMessage = { chat, text -> vm.sendMessage(chat, text) {} },
                                onSetupPin = { pin, en -> vm.setupOrUpdatePin(pin, en) {} },
                                onDisableLock = { vm.disableChatLock() },
                                onToggleChatLocked = { vm.toggleChatLocked(it) },
                                onUnlockWithPin = { vm.unlockWithPin(it) },
                                onLockSession = { vm.lockChatSession() }
                            )
                            DeerTab.PROFILE -> ProfileScreen(
                                profile = safeProfile,
                                followers = activeProfiles.filter { candidate -> profileFollowerEdges.any { it.followerId == candidate.userId } },
                                followingProfiles = activeProfiles.filter { candidate -> profileFollowingEdges.any { it.targetId == candidate.userId } },
                                onOpenListedProfile = { subRoute = SubRoute.CreatorProfile(it) },
                                onDeleteVideo = { video -> vm.deleteVideo(video.id) },
                                isSelf = true,
                                isAdmin = isAdmin,
                                isFollowing = false,
                                videos = myVideos,
                                onEditProfile = { h, n, b, a -> vm.saveProfile(h, n, b, a) },
                                onEditExtendedProfile = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv ->
                                    platformVm.updateExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv)
                                },
                                onToggleFollow = {},
                                onMessageUser = {},
                                onReportUser = {},
                                onOpenCreatorTools = { subRoute = SubRoute.CreatorTools },
                                onOpenMarketplace = { subRoute = SubRoute.Marketplace },
                                onOpenNotifications = { subRoute = SubRoute.Notifications },
                                onOpenSocialFeed = { subRoute = SubRoute.SocialFeed },
                                onOpenMonetization = { subRoute = SubRoute.Monetization },
                                onOpenDating = { subRoute = SubRoute.Dating },
                                onOpenLive = { subRoute = SubRoute.Live },
                                onOpenAdmin = { subRoute = SubRoute.Admin },
                                onSignOut = { performSignOut(credentialManager, scope) },
                                onUploadProfileImage = { vm.uploadProfileAvatar(it) },
                                onUploadProfileCover = { vm.uploadProfileCover(it) }
                            )
                        }
                    }
                }
            }
        }

        if (currentTab == DeerTab.PROFILE && subRoute == SubRoute.None) {
            Row(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                TextButton(onClick = { showPrivacyPolicy = true }) { Text("Privacy Policy") }
                TextButton(onClick = { showDeleteAccountConfirm = true }) { Text("Delete Account") }
            }
        }
        if (showDeleteAccountConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteAccountConfirm = false },
                title = { Text("Request account deletion?") },
                text = { Text("This opens your email app with a pre-filled deletion request to A&J CREATIVE. Your account is not deleted until the request is received, verified and processed. Signing out or uninstalling DEER does not delete your account.") },
                confirmButton = {
                    Row {
                        TextButton(onClick = {
                            val url = "https://github.com/anjcreativework/deer-app-/blob/feature/deer-privacy-policy-permissions/ACCOUNT_DELETION.md"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }) { Text("Web Request") }
                        TextButton(onClick = {
                            showDeleteAccountConfirm = false
                            val subject = Uri.encode("DEER Account and Data Deletion Request")
                            val body = Uri.encode("Please delete my DEER account and associated personal data. Registered email: " + (user.email ?: "not supplied") + ". DEER User ID: " + user.uid + ". DEER username: [enter username]. I understand that information required for legal, security or financial-record obligations may be retained where applicable.")
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:info@anjcreativework.lk?subject=$subject&body=$body"))
                            runCatching { context.startActivity(intent) }.onFailure { scope.launch { snackbarHostState.showSnackbar("No email app is available. Email info@anjcreativework.lk to request deletion.") } }
                        }) { Text("Continue to Email") }
                    }
                },
                dismissButton = { TextButton(onClick = { showDeleteAccountConfirm = false }) { Text("Cancel") } }
            )
        }
        if (showPrivacyPolicy) {
            AlertDialog(
                onDismissRequest = { showPrivacyPolicy = false },
                title = { Text("DEER Privacy Policy") },
                text = {
                    Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                        Text("""
Effective date: 26 December 2026

DEER is operated by A&J CREATIVE.

INFORMATION WE HANDLE
Account details such as email, display name, username, profile photo, biography and profile links. User content such as videos, posts, comments, messages, reactions, community activity, reports, marketplace listings and orders, and HTML5 game submissions/invitations. If you use identity verification or payouts, we may handle your legal name, phone number, country, ID type, last four ID digits, identity-document images you select, bank account holder name, bank, branch, account number, withdrawal requests and wallet/transaction records. Google Mobile Ads may process device, advertising and ad-interaction information.

PERMISSIONS
The current Android manifest declares INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE and FOREGROUND_SERVICE_MEDIA_PLAYBACK. These support network services and radio/media playback. The current manifest does not request camera, microphone, contacts, precise location, phone, SMS or broad/all-files storage access. When you choose an image, video or game ZIP, Android system picker grants access to the selected item only.

USE AND SHARING
Information is used to operate accounts, profiles, messaging, communities, videos, games, marketplace, wallet, rewards, surveys, identity checks and payouts; moderate content; prevent fraud; maintain security; troubleshoot the service; and display ads. DEER uses Google Firebase Authentication, Cloud Firestore and Cloud Storage. Google Mobile Ads (AdMob) may process device, advertising and interaction information for ad delivery, measurement and fraud prevention. Authorised DEER administrators and service providers may access information when needed to operate the service, review reports, verify identity or process payouts. We do not sell personal information.

SECURITY AND RETENTION
We use service-provider access controls and reasonable safeguards, including restricted access to identity-verification uploads. No online service can be guaranteed completely secure. Information is retained as needed to provide the service, maintain records, resolve disputes, prevent fraud and meet legal requirements.

ACCOUNT AND DATA DELETION
Open Profile, select Delete Account, then Continue to Email. Review and send the pre-filled deletion request to info@anjcreativework.lk from your registered email address. We verify requests before processing. Account information is deleted or de-identified where applicable, except records retained for legal, security, fraud-prevention, dispute-resolution or financial-record obligations. Backups may remain for a limited period. Signing out or uninstalling DEER does not delete your account. See the public account deletion instructions in the Full Policy link.

CHILDREN AND YOUR CHOICES
DEER is not intended for children below the minimum age permitted in their country. You choose optional profile details and whether to use optional features. You can control Android permissions in device settings.

CONTACT
A&J CREATIVE
info@anjcreativework.lk
https://www.anjcreativework.lk

This policy may be updated when DEER features or service providers change.
                        """.trimIndent())
                    }
                },
                confirmButton = {
                    Row {
                        TextButton(onClick = {
                            val url = "https://github.com/anjcreativework/deer-app-/blob/feature/deer-privacy-policy-permissions/PRIVACY_POLICY.md"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }) { Text("Full Policy") }
                        TextButton(onClick = { showPrivacyPolicy = false }) { Text("Close") }
                    }
                }
            )
        }
    }

    commentTargetVideo?.let { video ->
        CommentsBottomSheet(
            video = video,
            comments = activeComments,
            onDismiss = { commentTargetVideo = null },
            onPostComment = { text -> vm.addComment(video, text) {} }
        )
    }

    pendingReport?.let { rep ->
        ReportDialog(
            targetLabel = rep.targetLabel,
            onDismiss = { pendingReport = null },
            onSubmit = { reason, details ->
                vm.submitReport(rep.targetType, rep.targetId, rep.parentId, rep.targetLabel, reason, details) {
                    pendingReport = null
                }
            }
        )
    }
}
