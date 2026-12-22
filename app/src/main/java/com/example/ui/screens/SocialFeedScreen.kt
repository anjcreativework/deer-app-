package com.example.ui.screens

import android.content.Intent
import androidx.compose.ui.platform.LocalContext

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.AdConfig
import com.example.data.PostComment
import com.example.data.SocialPost
import com.example.data.StickerItem
import com.example.data.UserProfile
import com.example.data.formatCompactCount
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.posterDrawableForPreset

private val REACTIONS = listOf(
    "like" to "👍",
    "love" to "❤️",
    "fire" to "🔥",
    "wow" to "😮",
    "laugh" to "😂"
)

@Composable
fun SocialFeedScreen(
    currentUser: UserProfile,
    posts: List<SocialPost>,
    profiles: List<UserProfile>,
    followingIds: Set<String>,
    blockedIds: Set<String>,
    savedPostIds: Set<String>,
    postReactions: Map<String, String>,
    adConfig: AdConfig,
    stickers: List<StickerItem>,
    activeComments: List<PostComment>,
    onBack: () -> Unit,
    onCreatePost: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String, affiliateUrl: String, whatsappNumber: String) -> Unit,
    onUpdatePost: (postId: String, text: String, visibility: String) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onReact: (SocialPost, String) -> Unit,
    onShare: (SocialPost) -> Unit,
    onToggleSave: (SocialPost) -> Unit,
    onOpenComments: (SocialPost?) -> Unit,
    onAddComment: (SocialPost, text: String, parentId: String, attType: String, attValue: String) -> Unit,
    onBlockUser: (targetId: String, targetHandle: String) -> Unit,
    onReportPost: (SocialPost) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenCommunities: () -> Unit = {},
    onOpenRewardedAd: () -> Unit
) {
    BackHandler { onBack() }
    val shareContext = LocalContext.current

    var feedSection by remember { mutableIntStateOf(0) } // 0=Home, 1=Following, 2=Explore
    var sortByPopular by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<SocialPost?>(null) }
    var commentPost by remember { mutableStateOf<SocialPost?>(null) }

    val filteredPosts = remember(posts, feedSection, sortByPopular, followingIds, blockedIds, currentUser.userId) {
        val visible = posts.filter { it.authorId !in blockedIds }
        val scoped = when (feedSection) {
            1 -> visible.filter { it.authorId in followingIds || it.authorId == currentUser.userId }
            2 -> visible.filter { it.visibility == "public" }
            else -> visible
        }
        if (sortByPopular) scoped.sortedByDescending { it.likesCount * 2L + it.commentsCount + it.sharesCount }
        else scoped.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_social_post_fab")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Create post")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text("Social Feed", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenCommunities) { Text("Groups") }
                    FilterChip(
                        selected = !sortByPopular,
                        onClick = { sortByPopular = false },
                        label = { Text("Latest") }
                    )
                    FilterChip(
                        selected = sortByPopular,
                        onClick = { sortByPopular = true },
                        label = { Text("Popular") }
                    )
                }
            }

            TabRow(
                selectedTabIndex = feedSection,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf("Home", "Following", "Explore").forEachIndexed { idx, label ->
                    Tab(
                        selected = feedSection == idx,
                        onClick = { feedSection = idx },
                        text = { Text(label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(
                        onClick = { showComposer = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeonAvatar(currentUser.displayName, currentUser.accentPreset, size = 40.dp)
                            Text(
                                "Share an update, photo, #hashtag or @mention...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add photo", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (filteredPosts.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No posts in this feed yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Publish text or photos, tag friends, and react with your community.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = { showComposer = true }) { Text("Write First Post") }
                            }
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        SocialPostCard(
                            post = post,
                            creatorAvatarUrl = post.authorAvatarUrl.ifBlank { profiles.firstOrNull { it.userId == post.authorId }?.avatarUrl.orEmpty() },
                            isOwn = post.authorId == currentUser.userId,
                            isSaved = post.id in savedPostIds,
                            myReaction = postReactions[post.id],
                            onOpenProfile = { onOpenProfile(post.authorId) },
                            onReact = { onReact(post, it) },
                            onOpenComments = {
                                commentPost = post
                                onOpenComments(post)
                            },
                            onShare = { onShare(post) },
                            onToggleSave = { onToggleSave(post) },
                            onEdit = { editingPost = post },
                            onDelete = { onDeletePost(post.id) },
                            onBlock = { onBlockUser(post.authorId, post.authorHandle) },
                            onReport = { onReportPost(post) }
                        )
                    }
                    if (adConfig.adsEnabled && adConfig.nativeFeedEnabled) {
                        item {
                            GlassCard(
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                onClick = onOpenRewardedAd,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "SPONSORED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Earn +1.50 Coins", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Watch an optional rewarded video ad in your Wallet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = onOpenRewardedAd) { Text("Open") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        PostComposerDialog(
            onDismiss = { showComposer = false },
            onPublish = { text, uris, preset, tags, tagged, vis, affiliate, whatsapp ->
                onCreatePost(text, uris, preset, tags, tagged, vis, affiliate, whatsapp)
                showComposer = false
            }
        )
    }

    editingPost?.let { post ->
        EditSocialPostDialog(
            post = post,
            onDismiss = { editingPost = null },
            onSave = { text, vis ->
                onUpdatePost(post.id, text, vis)
                editingPost = null
            }
        )
    }

    commentPost?.let { post ->
        PostCommentsSheet(
            post = post,
            comments = activeComments,
            stickers = stickers,
            onDismiss = {
                commentPost = null
                onOpenComments(null)
            },
            onSendComment = { text, parentId, attType, attVal ->
                onAddComment(post, text, parentId, attType, attVal)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SocialPostCard(
    post: SocialPost,
    creatorAvatarUrl: String,
    isOwn: Boolean,
    isSaved: Boolean,
    myReaction: String?,
    onOpenProfile: () -> Unit,
    onReact: (String) -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onToggleSave: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit
) {
    val shareContext = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (creatorAvatarUrl.isNotBlank()) {
                    AsyncImage(model = creatorAvatarUrl, contentDescription = "Creator profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { onOpenProfile() })
                } else {
                    NeonAvatar(post.authorName, if (post.authorCreatorBadge) "violet" else "cyan",
                        size = 40.dp, modifier = Modifier.clickable { onOpenProfile() })
                }
                Column(modifier = Modifier.weight(1f).clickable { onOpenProfile() }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(post.authorName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (post.authorVerified) VerifiedBadge(14.dp)
                        if (post.authorCreatorBadge) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                                Text("CREATOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        if (post.authorType == "page" || post.authorType == "group") {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(post.authorType.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("@${post.authorHandle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(post.visibility.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Post options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (isOwn) {
                            DropdownMenuItem(text = { Text("Edit post") }, onClick = { menuExpanded = false; onEdit() })
                            DropdownMenuItem(text = { Text("Delete post") }, onClick = { menuExpanded = false; onDelete() })
                        } else {
                            DropdownMenuItem(text = { Text("Report post") }, onClick = { menuExpanded = false; onReport() })
                            DropdownMenuItem(text = { Text("Block @${post.authorHandle}") }, onClick = { menuExpanded = false; onBlock() })
                        }
                    }
                }
            }

            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            val postUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            if (post.affiliateUrl.isNotBlank() || post.whatsappNumber.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (post.affiliateUrl.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                val raw = post.affiliateUrl.trim()
                                val target = if (raw.startsWith("https://", true) || raw.startsWith("http://", true)) raw else "https://" + raw
                                runCatching { postUriHandler.openUri(target) }
                            }) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("↗", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text("Open website / link", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    if (post.whatsappNumber.isNotBlank()) {
                        Surface(color = Color(0xFF25D366).copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                val digits = post.whatsappNumber.filter { it.isDigit() }
                                if (digits.length >= 7) runCatching { postUriHandler.openUri("https://wa.me/" + digits) }
                            }) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("WhatsApp", color = Color(0xFF25D366), fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text("Chat with creator", color = Color(0xFF25D366), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (post.taggedUsers.isNotEmpty() || post.hashtags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    post.taggedUsers.forEach { person ->
                        Text("with @$person", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    post.hashtags.forEach { tag ->
                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    }
                }
            }

            if (post.videoUri.isNotBlank()) {
                AndroidView(
                    factory = { context ->
                        VideoView(context).apply {
                            setVideoURI(Uri.parse(post.videoUri))
                            setMediaController(MediaController(context).also { controller -> controller.setAnchorView(this) })
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(14.dp))
                )
            }

            if (post.photoUris.isNotEmpty()) {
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
            } else if (post.posterPreset.isNotBlank()) {
                Image(
                    painter = painterResource(posterDrawableForPreset(post.posterPreset)),
                    contentDescription = "Post featured visual",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 380.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            // Reaction bar
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(REACTIONS) { (key, emoji) ->
                    val selected = myReaction == key
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { onReact(key) }
                    ) {
                        Text(emoji, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${formatCompactCount(post.likesCount)} reactions · ${formatCompactCount(post.commentsCount)} comments · ${formatCompactCount(post.sharesCount)} shares",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenComments) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Comment")
                    }
                    TextButton(onClick = {
                        onShare()
                        val shareText = buildString {
                            append(post.authorName.ifBlank { "@${post.authorHandle}" })
                            if (post.text.isNotBlank()) append("\n").append(post.text)
                            append("\nShared from DEER")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching { shareContext.startActivity(Intent.createChooser(intent, "Share DEER post")) }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                    TextButton(onClick = onToggleSave) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSaved) "Saved" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun PostComposerDialog(
    onDismiss: () -> Unit,
    onPublish: (text: String, photoUris: List<String>, posterPreset: String, hashtags: String, tagged: String, visibility: String, affiliateUrl: String, whatsappNumber: String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("") }
    var tagged by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }
    var affiliateUrl by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf("") }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris -> pickedUris = uris }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Create Post", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(2000) },
                    label = { Text("What's on your mind? Use @mentions #tags") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("social_post_text_input")
                )
                OutlinedTextField(
                    value = hashtags,
                    onValueChange = { hashtags = it },
                    label = { Text("Hashtags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagged,
                    onValueChange = { tagged = it },
                    label = { Text("Tag people (handles)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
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
                        multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUris.isEmpty()) "Add Photos (Photo Picker)" else "${pickedUris.size} photo(s) selected")
                }
                Text("Or attach a Deer visual cover", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("" to "None", "holo_deer" to "Holo", "cyber_city" to "City", "drift_tunnel" to "Tunnel")) { (key, label) ->
                        FilterChip(selected = preset == key, onClick = { preset = key }, label = { Text(label) })
                    }
                }
                Text("Visibility", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("public", "followers", "friends", "private")) { vis ->
                        FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis.replaceFirstChar { it.uppercase() }) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onPublish(text, pickedUris.map { it.toString() }, preset, hashtags, tagged, visibility, affiliateUrl, whatsappNumber) },
                        enabled = text.isNotBlank() || pickedUris.isNotEmpty() || preset.isNotBlank(),
                        modifier = Modifier.testTag("publish_social_post_button")
                    ) { Text("Publish") }
                }
            }
        }
    }
}

@Composable
private fun EditSocialPostDialog(
    post: SocialPost,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var text by remember { mutableStateOf(post.text) }
    var visibility by remember { mutableStateOf(post.visibility) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Edit Post", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(2000) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("public", "followers", "friends", "private")) { vis ->
                        FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis.replaceFirstChar { it.uppercase() }) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onSave(text, visibility) }) { Text("Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostCommentsSheet(
    post: SocialPost,
    comments: List<PostComment>,
    stickers: List<StickerItem>,
    onDismiss: () -> Unit,
    onSendComment: (text: String, parentId: String, attType: String, attValue: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<PostComment?>(null) }
    var showStickerPicker by remember { mutableStateOf(false) }

    val topComments = remember(comments) { comments.filter { it.parentCommentId.isBlank() } }
    val repliesByParent = remember(comments) { comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("${comments.size} Comments", style = MaterialTheme.typography.titleLarge)
            if (comments.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                    Text("Start the conversation.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(topComments, key = { it.id }) { c ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                NeonAvatar(c.authorName, "cyan", size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("@${c.authorHandle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    TextButton(onClick = { replyTo = c }, contentPadding = PaddingValues(0.dp)) {
                                        Text("Reply", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            repliesByParent[c.id].orEmpty().forEach { r ->
                                Row(modifier = Modifier.padding(start = 36.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonAvatar(r.authorName, "violet", size = 24.dp)
                                    Column {
                                        Text("@${r.authorHandle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        Text(r.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            replyTo?.let { parent ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Replying to @${parent.authorHandle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { replyTo = null }) { Text("Cancel") }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { showStickerPicker = true }) {
                    Icon(Icons.Filled.EmojiEmotions, contentDescription = "Pick sticker or GIF", tint = MaterialTheme.colorScheme.primary)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(600) },
                    placeholder = { Text(if (replyTo != null) "Write a reply..." else "Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendComment(draft.trim(), replyTo?.id ?: "", "none", "")
                            draft = ""
                            replyTo = null
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showStickerPicker) {
        StickerPickerSheet(
            stickers = stickers,
            onDismiss = { showStickerPicker = false },
            onSelect = { st ->
                showStickerPicker = false
                onSendComment("${st.symbol} ${st.label}", replyTo?.id ?: "", st.kind, st.symbol)
                replyTo = null
            }
        )
    }
}
