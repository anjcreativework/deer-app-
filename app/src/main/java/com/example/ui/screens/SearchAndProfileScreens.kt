package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.content.Intent
import coil.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.MarketplaceItem
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.formatCompactCount
import com.example.data.formatPrice
import com.example.data.sanitizeHandle
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricPill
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

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SearchDiscoverScreen(
    videos: List<VideoPost>,
    profiles: List<UserProfile>,
    marketplaceItems: List<MarketplaceItem>,
    onOpenCreatorProfile: (String) -> Unit,
    onOpenFeed: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenEntertainment: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Cyber", "Auto", "3D Art", "Music", "Tech")

    val q = query.trim().lowercase()
    val filteredVideos = remember(videos, q, selectedCategory) {
        videos.filter { v ->
            val catOk = selectedCategory == "All" || v.category.equals(selectedCategory, ignoreCase = true)
            val qOk = q.isBlank() || v.caption.lowercase().contains(q) ||
                v.creatorHandle.lowercase().contains(q) ||
                v.hashtags.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }
    val filteredCreators = remember(profiles, q) {
        if (q.isBlank()) profiles.take(10)
        else profiles.filter {
            it.handle.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }
    val filteredMarket = remember(marketplaceItems, q) {
        if (q.isBlank()) marketplaceItems.take(4)
        else marketplaceItems.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Discover", style = MaterialTheme.typography.headlineLarge, color = DeerTextPrimary)
            Spacer(Modifier.height(10.dp))
            GlassCard(onClick = onOpenEntertainment, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, tint = DeerCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DEER Explore", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                        Text("Daily Horoscope · Free Live TV · FM Radio", style = MaterialTheme.typography.bodySmall, color = DeerTextSecondary)
                    }
                    Text("Open  ›", color = DeerCyan)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search reels, @handles, #tags, drops...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeerCyan) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().testTag("search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeerCyan,
                    unfocusedBorderColor = DeerBorder,
                    focusedContainerColor = DeerSurface,
                    unfocusedContainerColor = DeerSurface
                )
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeerCyan.copy(alpha = 0.2f),
                            selectedLabelColor = DeerCyan
                        )
                    )
                }
            }
        }

        if (filteredCreators.isNotEmpty()) {
            item {
                Text("Trending Creators", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredCreators, key = { it.userId }) { creator ->
                        GlassCard(
                            onClick = { onOpenCreatorProfile(creator.userId) },
                            modifier = Modifier.width(128.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NeonAvatar(creator.displayName, creator.accentPreset, size = 48.dp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        "@${creator.handle}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeerTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (creator.verified) VerifiedBadge(12.dp)
                                }
                                Text(
                                    "${formatCompactCount(creator.followersCount)} followers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeerTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Reels", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
        }

        if (filteredVideos.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No reels match your filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeerTextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredVideos.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { video ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.7f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenFeed() }
                        ) {
                            Image(
                                painter = painterResource(posterDrawableForPreset(video.posterPreset)),
                                contentDescription = video.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(listOf(Color.Transparent, DeerObsidian.copy(alpha = 0.88f)))
                                    )
                            )
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    video.caption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DeerTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = DeerRose, modifier = Modifier.size(12.dp))
                                    Text(formatCompactCount(video.likesCount), style = MaterialTheme.typography.labelSmall, color = DeerTextSecondary)
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (filteredMarket.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Marketplace Drops", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                    TextButton(onClick = onOpenMarketplace) { Text("View all", color = DeerCyan) }
                }
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredMarket.forEach { item ->
                        GlassCard(onClick = onOpenMarketplace, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(posterDrawableForPreset(item.posterPreset)),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary, maxLines = 1)
                                    Text("@${item.sellerHandle} · ${item.category}", style = MaterialTheme.typography.labelSmall, color = DeerTextSecondary)
                                }
                                Text(formatPrice(item.priceCents), style = MaterialTheme.typography.labelLarge, color = DeerCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isSelf: Boolean,
    isAdmin: Boolean,
    isFollowing: Boolean,
    isBlocked: Boolean = false,
    videos: List<VideoPost>,
    onBack: (() -> Unit)? = null,
    onEditProfile: (handle: String, displayName: String, bio: String, accentPreset: String) -> Unit,
    onEditExtendedProfile: (
        handle: String,
        displayName: String,
        bio: String,
        accentPreset: String,
        coverPreset: String,
        fb: String,
        ig: String,
        tiktok: String,
        pinterest: String,
        web: String,
        wa: String,
        spotify: String,
        linkedin: String,
        x: String,
        shopUrl: String,
        business: Boolean,
        dating: Boolean,
        privacy: String
    ) -> Unit = { h, n, b, a, cover, fb, ig, tiktok, pinterest, web, wa, spotify, linkedin, x, shop, business, dating, privacy -> onEditProfile(h, n, b, a) },
    onToggleFollow: () -> Unit,
    onToggleBlock: () -> Unit = {},
    onMessageUser: () -> Unit,
    onReportUser: () -> Unit,
    onOpenCreatorTools: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenSocialFeed: () -> Unit = {},
    onOpenMonetization: () -> Unit = {},
    onOpenDating: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onUploadProfileImage: (Uri) -> Unit = {},
    onUploadProfileCover: (Uri) -> Unit = {},
    followers: List<UserProfile> = emptyList(),
    followingProfiles: List<UserProfile> = emptyList(),
    onOpenListedProfile: (String) -> Unit = {},
    onDeleteVideo: (VideoPost) -> Unit = {}
) {
    if (onBack != null) BackHandler { onBack() }

    val context = LocalContext.current
    var videoPendingDelete by remember { mutableStateOf<VideoPost?>(null) }
    val themeMode by ThemePreferences.themeMode.collectAsStateWithLifecycle()
    var showEditDialog by remember { mutableStateOf(false) }
    var showPeopleList by remember { mutableStateOf<String?>(null) }
    var showProfileGameShare by remember { mutableStateOf(false) }
    var profileGameTitle by remember { mutableStateOf("") }
    var profileGameUrl by remember { mutableStateOf("") }
    fun openProfileLink(raw: String, kind: String) {
        val value = raw.trim()
        if (value.isBlank()) return
        val destination = when (kind) {
            "facebook" -> if (value.startsWith("http", true)) value else "https://www.facebook.com/" + value.removePrefix("@")
            "instagram" -> if (value.startsWith("http", true)) value else "https://www.instagram.com/" + value.removePrefix("@")
            "tiktok" -> if (value.startsWith("http", true)) value else "https://www.tiktok.com/@" + value.removePrefix("@")
            "pinterest" -> if (value.startsWith("http", true)) value else "https://www.pinterest.com/" + value.removePrefix("@")
            "spotify" -> if (value.startsWith("http", true)) value else "https://open.spotify.com/" + value.removePrefix("@").removePrefix("/")
            "linkedin" -> if (value.startsWith("http", true)) value else "https://www.linkedin.com/in/" + value.removePrefix("@")
            "x" -> if (value.startsWith("http", true)) value else "https://x.com/" + value.removePrefix("@")
            "website", "shop" -> if (value.startsWith("http", true)) value else "https://" + value
            else -> "https://wa.me/" + value.filter { it.isDigit() }
        }
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destination))) }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileImage(uri)
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadProfileCover(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    Text("@${profile.handle}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    if (profile.verified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge()
                    }
                }
                if (isSelf) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showProfileGameShare = true }, modifier = Modifier.testTag("profile_share_game_button")) { Text("Share game") }
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("open_notifications_button")) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Row {
                        IconButton(onClick = onToggleBlock) {
                            Icon(Icons.Filled.Block, contentDescription = if (isBlocked) "Unblock user" else "Block user", tint = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onReportUser) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report user", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(20.dp))) {
                    if (profile.coverImageUrl.isNotBlank()) {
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
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (profile.creatorBadge) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text("CREATOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    if (profile.businessProfile) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text("BUSINESS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    if (profile.datingEnabled) {
                        Surface(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                            Text("DATING 18+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Text(profile.profilePrivacy.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (profile.bio.isNotBlank()) {
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val links = listOfNotNull(
                    profile.socialFacebook.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_facebook, "facebook", it) },
                    profile.socialInstagram.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_instagram, "instagram", it) },
                    profile.socialTikTok.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_tiktok, "tiktok", it) },
                    profile.socialLinkedIn.takeIf { it.isNotBlank() }?.let { Triple(-2, "linkedin", it) },
                    profile.socialX.takeIf { it.isNotBlank() }?.let { Triple(-3, "x", it) },
                    profile.socialPinterest.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_pinterest, "pinterest", it) },
                    profile.socialWebsite.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_website, "website", it) },
                    profile.socialWhatsapp.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_whatsapp, "whatsapp", it) },
                    profile.socialSpotify.takeIf { it.isNotBlank() }?.let { Triple(com.example.R.drawable.ic_social_spotify, "spotify", it) },
                    profile.shopUrl.takeIf { it.isNotBlank() }?.let { Triple(-1, "shop", it) }
                )
                if (links.isNotEmpty()) {
                    // Keep the social links in their existing profile position.
                    // One shared monochrome style is used for every supported platform,
                    // including links added to this list in future updates.
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        links.forEach { (iconRes, kind, value) ->
                            Surface(
                                color = Color(0xFF1C1C1E),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color(0xFF303036)),
                                modifier = Modifier.size(28.dp).clickable { openProfileLink(value, kind) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        iconRes > 0 -> Image(
                                            painter = painterResource(iconRes),
                                            contentDescription = kind,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        kind == "shop" -> Icon(Icons.Filled.Storefront, contentDescription = "Creator shop", tint = Color.White, modifier = Modifier.size(14.dp))
                                        kind == "linkedin" -> Text("in", color = Color.White, fontWeight = FontWeight.Bold)
                                        kind == "x" -> Text("𝕏", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        else -> Text("↗", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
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
                }

                if (isSelf) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f).testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        Button(
                            onClick = onOpenCreatorTools,
                            modifier = Modifier.weight(1f).testTag("open_creator_tools_button")
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Studio")
                        }
                    }

                    // Theme switcher (Dark / Light / System)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Theme:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { ThemePreferences.setThemeMode(context, mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(onClick = onOpenSocialFeed, modifier = Modifier.weight(1f).testTag("open_social_feed_button")) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.DynamicFeed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Posts", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        GlassCard(onClick = onOpenMonetization, modifier = Modifier.weight(1f).testTag("open_monetization_button")) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Wallet", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(onClick = onOpenDating, modifier = Modifier.weight(1f).testTag("open_dating_button")) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text("Dating 18+", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        GlassCard(onClick = onOpenLive, modifier = Modifier.weight(1f).testTag("open_live_button")) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("LIVE", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(onClick = onOpenMarketplace, modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Marketplace", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (isAdmin) {
                            GlassCard(
                                onClick = onOpenAdmin,
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f).testTag("open_admin_dashboard_button")
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Admin", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryNeonButton(
                            text = if (isFollowing) "Following" else "Follow",
                            onClick = onToggleFollow,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onMessageUser,
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Message")
                        }
                    }
                }
            }
        }

        item {
            Text("Published Reels", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
        }

        if (videos.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No reels posted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeerTextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(videos.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { video ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                painter = painterResource(posterDrawableForPreset(video.posterPreset)),
                                contentDescription = video.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeerObsidian.copy(alpha = 0.85f))))
                            )
                            if (isSelf) {
                                IconButton(
                                    onClick = { videoPendingDelete = video },
                                    modifier = Modifier.align(Alignment.TopStart).padding(2.dp).size(40.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Reel", tint = DeerRose)
                                }
                            }
                            Surface(
                                color = if (video.status == "active") DeerCyan.copy(alpha = 0.2f) else DeerSurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            ) {
                                Text(
                                    video.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (video.status == "active") DeerCyan else DeerTextSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                video.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeerTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    if (showPeopleList != null) {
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
    videoPendingDelete?.let { video ->
        AlertDialog(
            onDismissRequest = { videoPendingDelete = null },
            title = { Text("Delete Reel?") },
            text = { Text("This Reel will be removed from your profile and the DEER feed. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVideo(video)
                    videoPendingDelete = null
                }) { Text("Delete", color = DeerRose) }
            },
            dismissButton = {
                TextButton(onClick = { videoPendingDelete = null }) { Text("Cancel") }
            },
            containerColor = DeerSurface,
            titleContentColor = DeerTextPrimary,
            textContentColor = DeerTextSecondary
        )
    }

    if (showProfileGameShare) {
        AlertDialog(
            onDismissRequest = { showProfileGameShare = false },
            title = { Text("Share a DEER game") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = profileGameTitle, onValueChange = { profileGameTitle = it.take(70) }, label = { Text("Game name") }, singleLine = true)
                    OutlinedTextField(value = profileGameUrl, onValueChange = { profileGameUrl = it.trim().take(1000) }, label = { Text("Approved game HTTPS URL") }, singleLine = true)
                    Text("Use the approved HTTPS play link from DEER Games.", color = DeerTextSecondary)
                }
            },
            confirmButton = {
                TextButton(enabled = profileGameTitle.isNotBlank() && profileGameUrl.startsWith("https://"), onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, profileGameTitle.trim() + "\nPlay on DEER: " + profileGameUrl.trim())
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share DEER game"))
                    profileGameTitle = ""
                    profileGameUrl = ""
                    showProfileGameShare = false
                }) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { showProfileGameShare = false }) { Text("Cancel") } }
        )
    }
    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv ->
                onEditExtendedProfile(h, n, b, a, cover, fb, ig, tt, pin, web, wa, spotify, linkedin, x, shop, biz, dat, priv)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, String, String, String, String, String, String, Boolean, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var accent by remember { mutableStateOf(profile.accentPreset) }
    var cover by remember { mutableStateOf(profile.coverPreset) }
    var fb by remember { mutableStateOf(profile.socialFacebook) }
    var ig by remember { mutableStateOf(profile.socialInstagram) }
    var tiktok by remember { mutableStateOf(profile.socialTikTok) }
    var pinterest by remember { mutableStateOf(profile.socialPinterest) }
    var web by remember { mutableStateOf(profile.socialWebsite) }
    var wa by remember { mutableStateOf(profile.socialWhatsapp) }
    var spotify by remember { mutableStateOf(profile.socialSpotify) }
    var linkedin by remember { mutableStateOf(profile.socialLinkedIn) }
    var x by remember { mutableStateOf(profile.socialX) }
    var shop by remember { mutableStateOf(profile.shopUrl) }
    var business by remember { mutableStateOf(profile.businessProfile) }
    var dating by remember { mutableStateOf(profile.datingEnabled) }
    var privacy by remember { mutableStateOf(profile.profilePrivacy) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it.take(50) }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = handle, onValueChange = { handle = sanitizeHandle(it) }, label = { Text("Handle") }, prefix = { Text("@") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(250) },
                    label = { Text("Bio (${bio.length}/250)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = fb, onValueChange = { fb = it.take(150) }, label = { Text("Facebook URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ig, onValueChange = { ig = it.take(150) }, label = { Text("Instagram URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tiktok, onValueChange = { tiktok = it.take(150) }, label = { Text("TikTok URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedin, onValueChange = { linkedin = it.take(200) }, label = { Text("LinkedIn Profile URL / Handle") }, placeholder = { Text("https://www.linkedin.com/in/your-profile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = x, onValueChange = { x = it.take(200) }, label = { Text("X Profile URL / Handle") }, placeholder = { Text("https://x.com/yourusername") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pinterest, onValueChange = { pinterest = it.take(150) }, label = { Text("Pinterest URL / Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = web, onValueChange = { web = it.take(150) }, label = { Text("Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = wa, onValueChange = { wa = it.take(40) }, label = { Text("WhatsApp Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = spotify, onValueChange = { spotify = it.take(200) }, label = { Text("Spotify URL / Profile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shop, onValueChange = { shop = it.take(300) }, label = { Text("Own Shop URL") }, placeholder = { Text("https://your-shop.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Cover Theme", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("auth_hero" to "Hero", "cyber_city" to "City", "holo_deer" to "Holo", "drift_tunnel" to "Tunnel")) { (k, label) ->
                        FilterChip(selected = cover == k, onClick = { cover = k }, label = { Text(label) })
                    }
                }
                Text("Accent", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cyan", "violet", "magenta", "emerald").forEach { p ->
                        FilterChip(selected = accent == p, onClick = { accent = p }, label = { Text(p.take(3).uppercase()) }, modifier = Modifier.weight(1f))
                    }
                }
                Text("Privacy", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public", "followers", "private").forEach { p ->
                        FilterChip(selected = privacy == p, onClick = { privacy = p }, label = { Text(p.replaceFirstChar { it.uppercase() }) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Business profile badge", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = business, onCheckedChange = { business = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dating profile enabled (18+)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = dating, onCheckedChange = { dating = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onSave(handle, name, bio, accent, cover, fb, ig, tiktok, pinterest, web, wa, spotify, linkedin, x, shop, business, dating, privacy) }) {
                        Text("Save")
                    }
                }
            }
        }
    }

}
