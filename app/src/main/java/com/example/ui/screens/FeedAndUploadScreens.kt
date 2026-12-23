package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.formatCompactCount
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonAvatar
import com.example.ui.components.PrimaryNeonButton
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.posterDrawableForPreset
import com.example.ui.theme.DeerBorder
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerObsidian
import com.example.ui.theme.DeerOnAccent
import com.example.ui.theme.DeerRose
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerSurfaceElevated
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.example.ui.theme.DeerViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import com.example.BuildConfig
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

@Composable
fun FeedScreen(
    videos: List<VideoPost>,
    currentUserId: String,
    profiles: List<UserProfile>,
    liveCreatorIds: Set<String>,
    followingIds: Set<String>,
    likedIds: Set<String>,
    bookmarkedIds: Set<String>,
    announcement: String,
    onCheckLiked: (String) -> Unit,
    onToggleLike: (VideoPost) -> Unit,
    onToggleFollow: (VideoPost) -> Unit,
    onOpenComments: (VideoPost) -> Unit,
    onShareVideo: (VideoPost) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onReportVideo: (VideoPost) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onSeedShowcase: () -> Unit,
    onOpenUpload: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("for_you") }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var interstitialAd by remember { mutableStateOf<InterstitialAd?>(null) }
    var videosSinceAd by remember { mutableStateOf(1) }
    // Feed interstitial cadence: four completed feed entries before attempting the next ad.

    fun loadFeedInterstitial() {
        if (BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.isBlank()) return
        InterstitialAd.load(
            context,
            BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    LaunchedEffect(Unit) { loadFeedInterstitial() }
    val creatorAvatarById = remember(profiles) {
        buildMap {
            profiles.forEach { profile ->
                if (profile.userId.isNotBlank()) put(profile.userId, profile.avatarUrl)
                if (profile.id.isNotBlank()) put(profile.id, profile.avatarUrl)
            }
        }
    }
    val filteredVideos = remember(videos, selectedTab, followingIds) {
        if (selectedTab == "following") videos.filter { it.creatorId in followingIds }
        else videos
    }

    Box(modifier = Modifier.fillMaxSize().background(DeerObsidian)) {
        if (filteredVideos.isEmpty()) {
            EmptyFeedState(
                isFollowingTab = selectedTab == "following",
                onSeedShowcase = onSeedShowcase,
                onOpenUpload = onOpenUpload
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { filteredVideos.size })
            LaunchedEffect(pagerState, selectedTab) {
                snapshotFlow { pagerState.currentPage }.drop(1).collect {
                    videosSinceAd += 1
                    if (videosSinceAd >= 5) {
                        videosSinceAd = 0
                        val ad = interstitialAd
                        val hostActivity = activity
                        if (ad != null && hostActivity != null) {
                            interstitialAd = null
                            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                                override fun onAdDismissedFullScreenContent() {
                                    loadFeedInterstitial()
                                }
                                override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                                    loadFeedInterstitial()
                                }
                            }
                            ad.show(hostActivity)
                        } else {
                            loadFeedInterstitial()
                        }
                    }
                }
            }
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().testTag("video_vertical_pager")
            ) { page ->
                val video = filteredVideos[page]
                LaunchedEffect(video.id) { onCheckLiked(video.id) }
                VideoReelPage(
                    video = video,
                    creatorAvatarUrl = creatorAvatarById[video.creatorId].orEmpty(),
                    isLive = video.creatorId in liveCreatorIds,
                    isSelf = video.creatorId == currentUserId,
                    isFollowing = video.creatorId in followingIds,
                    isLiked = video.id in likedIds,
                    isBookmarked = video.id in bookmarkedIds,
                    onToggleLike = { onToggleLike(video) },
                    onToggleFollow = { onToggleFollow(video) },
                    onOpenComments = { onOpenComments(video) },
                    onShare = { onShareVideo(video) },
                    onToggleBookmark = { onToggleBookmark(video.id) },
                    onReport = { onReportVideo(video) },
                    onOpenCreator = { onOpenCreatorProfile(video.creatorId) }
                )
            }
        }

        // Top overlay switcher (For You / Following)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                FeedTopTab("Following", selectedTab == "following") { selectedTab = "following" }
                FeedTopTab("For You", selectedTab == "for_you") { selectedTab = "for_you" }
            }
            if (announcement.isNotBlank() && filteredVideos.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = DeerSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DeerCyan.copy(alpha = 0.3f))
                ) {
                    Text(
                        announcement,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeerCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedTopTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable { onClick() }.padding(vertical = 6.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) DeerTextPrimary else DeerTextSecondary
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 28.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(DeerCyan)
        )
    }
}

@Composable
private fun VideoReelPage(
    video: VideoPost,
    creatorAvatarUrl: String,
    isLive: Boolean,
    isSelf: Boolean,
    isFollowing: Boolean,
    isLiked: Boolean,
    isBookmarked: Boolean,
    onToggleLike: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    onReport: () -> Unit,
    onOpenCreator: () -> Unit
) {
    var paused by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    val burstScale by animateFloatAsState(
        targetValue = if (showHeartBurst) 1.35f else 0.4f,
        animationSpec = spring(dampingRatio = 0.45f),
        label = "heartBurst"
    )
    val burstAlpha by animateFloatAsState(
        targetValue = if (showHeartBurst) 1f else 0f,
        animationSpec = tween(220),
        label = "heartAlpha"
    )

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(520)
            showHeartBurst = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "visualizer")
    val barPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id, isLiked) {
                detectTapGestures(
                    onTap = { paused = !paused },
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onToggleLike()
                    }
                )
            }
    ) {
        if (video.mediaUri.startsWith("https://") || video.mediaUri.startsWith("http://")) {
            val context = LocalContext.current
            val player = remember(video.id, video.mediaUri) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(video.mediaUri))
                    repeatMode = Player.REPEAT_MODE_ONE
                    playWhenReady = true
                    prepare()
                }
            }
            LaunchedEffect(player, paused) {
                player.playWhenReady = !paused
            }
            DisposableEffect(player) {
                onDispose { player.release() }
            }
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        this.player = player
                        setKeepContentOnPlayerReset(true)
                    }
                },
                update = { view -> if (view.player !== player) view.player = player },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(posterDrawableForPreset(video.posterPreset)),
                contentDescription = video.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Subtle vignette gradients for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to DeerObsidian.copy(alpha = 0.5f),
                        0.35f to Color.Transparent,
                        0.68f to DeerObsidian.copy(alpha = 0.38f),
                        1f to DeerObsidian.copy(alpha = 0.9f)
                    )
                )
        )

        if (paused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(DeerObsidian.copy(alpha = 0.65f))
                    .border(1.dp, DeerCyan.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Paused, tap to play", tint = DeerCyan, modifier = Modifier.size(40.dp))
            }
        }

        if (burstAlpha > 0.01f) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = null,
                tint = DeerRose,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(110.dp)
                    .scale(burstScale)
                    .alpha(burstAlpha)
            )
        }

        // Right-hand interaction action rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                if (isLive) {
                    Surface(color = Color(0xFFE53935), shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopCenter)) {
                        Text("LIVE", color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                if (creatorAvatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = creatorAvatarUrl,
                        contentDescription = video.creatorName + " profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(CircleShape)
                            .background(DeerSurface)
                            .clickable { onOpenCreator() }
                    )
                } else {
                    NeonAvatar(
                        label = video.creatorName,
                        accentPreset = "cyan",
                        size = 48.dp,
                        modifier = Modifier.clickable { onOpenCreator() }
                    )
                }
                if (!isSelf && !isFollowing) {
                    Surface(
                        color = DeerCyan,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onToggleFollow() }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Follow creator", tint = DeerOnAccent, modifier = Modifier.padding(2.dp))
                    }
                }
            }

            ReelActionIcon(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                count = formatCompactCount(video.likesCount),
                tint = if (isLiked) DeerRose else DeerTextPrimary,
                contentDescription = "Like reel",
                onClick = onToggleLike,
                testTag = "like_reel_button"
            )
            ReelActionIcon(
                icon = Icons.AutoMirrored.Filled.Comment,
                count = formatCompactCount(video.commentsCount),
                tint = DeerTextPrimary,
                contentDescription = "Open comments",
                onClick = onOpenComments,
                testTag = "comments_reel_button"
            )
            ReelActionIcon(
                icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                count = "Save",
                tint = if (isBookmarked) DeerCyan else DeerTextPrimary,
                contentDescription = "Bookmark reel",
                onClick = onToggleBookmark
            )
            ReelActionIcon(
                icon = Icons.Filled.Share,
                count = formatCompactCount(video.sharesCount),
                tint = DeerTextPrimary,
                contentDescription = "Share reel",
                onClick = onShare
            )
            IconButton(
                onClick = onReport,
                modifier = Modifier.testTag("report_reel_button")
            ) {
                Icon(Icons.Filled.Flag, contentDescription = "Report reel", tint = DeerTextSecondary, modifier = Modifier.size(22.dp))
            }
        }

        // Bottom-left creator & caption info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { onOpenCreator() }
            ) {
                Text(
                    "@${video.creatorHandle}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DeerTextPrimary
                )
                if (video.creatorVerified) VerifiedBadge()
                if (!isSelf) {
                    Surface(
                        color = if (isFollowing) DeerSurfaceElevated.copy(alpha = 0.85f) else DeerCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isFollowing) DeerBorder else DeerCyan),
                        modifier = Modifier.clickable { onToggleFollow() }
                    ) {
                        Text(
                            if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFollowing) DeerTextSecondary else DeerCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                video.caption,
                style = MaterialTheme.typography.bodyLarge,
                color = DeerTextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (video.hashtags.isNotEmpty()) {
                Text(
                    video.hashtags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelMedium,
                    color = DeerCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Ambient synth audio bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = DeerObsidian.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DeerBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (paused) Icons.Filled.Pause else Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = DeerCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            video.soundTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = DeerTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                            listOf(0.6f, 1f, 0.45f, 0.85f).forEachIndexed { idx, base ->
                                val h = if (paused) 4.dp else (4 + 10 * base * if (idx % 2 == 0) barPulse else (1.25f - barPulse)).dp
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(h)
                                        .clip(CircleShape)
                                        .background(if (idx % 2 == 0) DeerCyan else DeerViolet)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelActionIcon(
    icon: ImageVector,
    count: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(30.dp))
        }
        Text(count, style = MaterialTheme.typography.labelSmall, color = DeerTextPrimary)
    }
}

@Composable
private fun EmptyFeedState(
    isFollowingTab: Boolean,
    onSeedShowcase: () -> Unit,
    onOpenUpload: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.VideoLibrary,
                contentDescription = null,
                tint = DeerCyan,
                modifier = Modifier.size(56.dp)
            )
            Text(
                if (isFollowingTab) "No following reels yet" else "The Deer feed is ready",
                style = MaterialTheme.typography.headlineMedium,
                color = DeerTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                if (isFollowingTab) "Follow creators in For You or Search to populate this stream."
                else "Upload your first vertical reel or publish the starter futuristic showcase to explore.",
                style = MaterialTheme.typography.bodyMedium,
                color = DeerTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            PrimaryNeonButton(
                text = if (isFollowingTab) "Upload a Reel" else "Publish Starter Showcase",
                onClick = if (isFollowingTab) onOpenUpload else onSeedShowcase,
                modifier = Modifier.fillMaxWidth().testTag("seed_showcase_button")
            )
            if (!isFollowingTab) {
                OutlinedButton(
                    onClick = onOpenUpload,
                    border = BorderStroke(1.dp, DeerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create Custom Reel", color = DeerTextPrimary)
                }
            }
        }
    }
}

@Composable
fun UploadVideoScreen(
    uploadsEnabled: Boolean,
    onBack: () -> Unit,
    onPublish: (
        caption: String,
        soundTitle: String,
        category: String,
        hashtagsRaw: String,
        posterPreset: String,
        mediaUri: String?,
        status: String,
        allowComments: Boolean
    ) -> Unit
) {
    BackHandler { onBack() }

    var caption by remember { mutableStateOf("") }
    var soundTitle by remember { mutableStateOf("Original Sound - Deer") }
    var category by remember { mutableStateOf("Cyber") }
    var hashtags by remember { mutableStateOf("#deer #future") }
    var posterPreset by remember { mutableStateOf("cyber_city") }
    var allowComments by remember { mutableStateOf(true) }
    var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pickedMediaUri = uri }

    val categories = listOf("Cyber", "Auto", "3D Art", "Music", "Tech", "Fashion")
    val presets = listOf("cyber_city" to "Neon City", "drift_tunnel" to "Tunnel", "holo_deer" to "Holo Deer", "auth_hero" to "Aurora")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeerObsidian)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeerTextPrimary)
            }
            Text("Upload Reel", style = MaterialTheme.typography.headlineMedium, color = DeerTextPrimary)
        }

        if (!uploadsEnabled) {
            GlassCard(borderColor = DeerRose.copy(alpha = 0.5f)) {
                Text(
                    "Uploads are currently paused by platform admins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DeerRose,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Media Picker preview card
        GlassCard(
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            modifier = Modifier.fillMaxWidth().testTag("pick_video_media_card")
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                Image(
                    painter = painterResource(posterDrawableForPreset(posterPreset)),
                    contentDescription = "Selected reel cover preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeerObsidian.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = DeerCyan, modifier = Modifier.size(36.dp))
                        Text(
                            if (pickedMediaUri != null) "Video attached" else "Tap to choose video (Photo Picker)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeerTextPrimary
                        )
                        Text(
                            if (pickedMediaUri != null) "Your selected video will be uploaded to DEER storage" else "Choose a video from Gallery · MP4 / WebM · max 50 MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeerTextSecondary
                        )
                    }
                }
            }
        }

        Text("Cover Preset", style = MaterialTheme.typography.labelLarge, color = DeerTextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { (key, label) ->
                FilterChip(
                    selected = posterPreset == key,
                    onClick = { posterPreset = key },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeerCyan.copy(alpha = 0.2f),
                        selectedLabelColor = DeerCyan
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(300) },
            label = { Text("Caption") },
            placeholder = { Text("Describe your futuristic reel...") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("upload_caption_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DeerCyan,
                unfocusedBorderColor = DeerBorder
            )
        )
        OutlinedTextField(
            value = soundTitle,
            onValueChange = { soundTitle = it.take(80) },
            label = { Text("Soundtrack Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DeerCyan,
                unfocusedBorderColor = DeerBorder
            )
        )
        OutlinedTextField(
            value = hashtags,
            onValueChange = { hashtags = it.take(120) },
            label = { Text("Hashtags (space or comma separated)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DeerCyan,
                unfocusedBorderColor = DeerBorder
            )
        )

        Text("Category", style = MaterialTheme.typography.labelLarge, color = DeerTextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.take(3).forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.drop(3).forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Allow Comments", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
            Switch(
                checked = allowComments,
                onCheckedChange = { allowComments = it },
                colors = SwitchDefaults.colors(checkedThumbColor = DeerOnAccent, checkedTrackColor = DeerCyan)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    onPublish(caption, soundTitle, category, hashtags, posterPreset, pickedMediaUri?.toString(), "draft", allowComments)
                },
                enabled = uploadsEnabled && caption.trim().isNotEmpty() && pickedMediaUri != null,
                border = BorderStroke(1.dp, DeerBorder),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Save Draft", color = DeerTextPrimary)
            }
            PrimaryNeonButton(
                text = "Publish Reel",
                onClick = {
                    onPublish(caption, soundTitle, category, hashtags, posterPreset, pickedMediaUri?.toString(), "active", allowComments)
                },
                enabled = uploadsEnabled && caption.trim().isNotEmpty() && pickedMediaUri != null,
                modifier = Modifier.weight(1f).testTag("publish_reel_button")
            )
        }

        Text(
            "Your original video is uploaded to DEER cloud storage before the Reel is published. MP4 / WebM videos up to 50 MB are supported.",
            style = MaterialTheme.typography.labelSmall,
            color = DeerTextSecondary
        )
        Spacer(Modifier.height(16.dp))
    }
}


private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
