package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.CommunityMembership
import com.example.data.CommunitySpace
import com.example.data.SocialPost
import com.example.data.UserProfile

@Composable
fun CommunitiesScreen(
    currentUser: UserProfile,
    communities: List<CommunitySpace>,
    memberships: List<CommunityMembership>,
    posts: List<SocialPost>,
    onBack: () -> Unit,
    onCreate: (String, String, String, String, String, (Boolean, String?) -> Unit) -> Unit,
    onJoin: (CommunitySpace) -> Unit,
    onLeave: (CommunitySpace) -> Unit,
    onUpdate: (CommunitySpace, String, String, String, String) -> Unit,
    onUploadImage: (CommunitySpace, android.net.Uri, Boolean) -> Unit,
    onCreatePost: (CommunitySpace, String, List<Uri>, Uri?) -> Unit,
    onAddAdmin: (CommunitySpace, String) -> Unit = { _, _ -> },
    onRequestMonetization: (CommunitySpace) -> Unit = {}
) {
    BackHandler { onBack() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Community") }
    var type by remember { mutableStateOf("group") }
    var privacy by remember { mutableStateOf("public") }
    var postText by remember { mutableStateOf("") }
    var postImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var postVideo by remember { mutableStateOf<Uri?>(null) }
    var showAddAdmin by remember { mutableStateOf(false) }
    var adminHandle by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }
    val selected = communities.firstOrNull { it.id == selectedId }
    val membership = selected?.let { space -> memberships.firstOrNull { it.communityId == space.id } }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val space = selected
        if (uri != null && space != null && space.ownerId == currentUser.userId) onUploadImage(space, uri, true)
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val space = selected
        if (uri != null && space != null && space.ownerId == currentUser.userId) onUploadImage(space, uri, false)
    }
    val postImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        postImages = uris.take(5)
    }
    val postVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        postVideo = uri
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (selected != null) selectedId = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(if (selected == null) "Groups & Pages" else selected.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (selected == null) TextButton(onClick = { name = ""; description = ""; category = "Community"; type = "group"; privacy = "public"; createError = null; showCreate = true }) { Text("Create +") }
                else if (selected.ownerId == currentUser.userId) TextButton(onClick = {
                    name = selected.name; description = selected.description; category = selected.category; privacy = selected.privacy; showEdit = true
                }) { Text("Edit") }
            }

            if (selected == null) {
                Text("Discover communities, join groups and follow pages.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(communities, key = { it.id }) { space ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { selectedId = space.id }, shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (space.coverImageUrl.isNotBlank()) {
                                    AsyncImage(model = space.coverImageUrl, contentDescription = "Community cover", contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(112.dp))
                                }
                                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (space.avatarUrl.isNotBlank()) AsyncImage(model = space.avatarUrl, contentDescription = "Community photo", contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(CircleShape))
                                    else Icon(if (space.type == "group") Icons.Filled.Groups else Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(space.name, style = MaterialTheme.typography.titleMedium)
                                        Text(space.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(space.description.ifBlank { "No description yet." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(space.type.uppercase() + " · " + space.privacy.uppercase() + " · " +
                                    (if (space.type == "page") space.followerCount.toString() + " followers" else space.memberCount.toString() + " members"),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    if (communities.isEmpty()) item { Text("No communities yet. Create the first Group or Page.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            } else {
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (selected.coverImageUrl.isNotBlank()) {
                                    AsyncImage(model = selected.coverImageUrl, contentDescription = "Group or Page cover", contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(170.dp))
                                } else {
                                    androidx.compose.foundation.layout.Box(
                                        Modifier.fillMaxWidth().height(150.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(if (selected.type == "page") Icons.Filled.Storefront else Icons.Filled.Groups,
                                            contentDescription = null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (selected.avatarUrl.isNotBlank()) AsyncImage(model = selected.avatarUrl, contentDescription = "Community profile photo", contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(CircleShape))
                                    else Icon(if (selected.type == "page") Icons.Filled.Storefront else Icons.Filled.Groups,
                                        contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(58.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(selected.name, style = MaterialTheme.typography.titleLarge)
                                        Text(selected.category + " · " + selected.type.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (selected.ownerId == currentUser.userId) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Change cover") }
                                            TextButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Change photo") }
                                        }
                                    }
                                    Text("About", style = MaterialTheme.typography.titleSmall)
                                    Text(selected.description.ifBlank { "Add a description to tell people about this " + selected.type + "." })
                                Text(selected.type.uppercase() + " · " + selected.privacy.uppercase() + " · " +
                                    (if (selected.type == "page") selected.followerCount.toString() + " followers" else selected.memberCount.toString() + " members"))
                                Text("Custom URL: @${selected.slug.ifBlank { selected.id.take(8) }}", color = MaterialTheme.colorScheme.secondary)
                                if (selected.ownerId == currentUser.userId) {
                                    Text("You are the owner. You can edit this community.", color = MaterialTheme.colorScheme.primary)
                                    TextButton(onClick = { adminHandle = ""; showAddAdmin = true }) { Text("Add Group / Page admin") }
                                    TextButton(onClick = { onRequestMonetization(selected) }, enabled = !selected.monetizationEnabled && selected.monetizationStatus != "pending_review") {
                                        Text(when (selected.monetizationStatus) {
                                            "pending_review" -> "Monetization pending review"
                                            "approved" -> "Monetization enabled"
                                            "rejected" -> "Request monetization again"
                                            else -> "Request monetization"
                                        })
                                    }
                                    if (selected.monetizationEnabled) Text("Community monetization is enabled.", color = MaterialTheme.colorScheme.primary)
                                }
                                when {
                                    membership?.status == "pending" -> Text("Join request pending approval.", color = MaterialTheme.colorScheme.secondary)
                                    membership?.status == "active" && membership.role == "owner" -> Text("Owner access enabled.", color = MaterialTheme.colorScheme.primary)
                                    membership?.status == "active" -> Text(if (selected.type == "page") "You follow this Page." else "You are a member of this Group.")
                                    else -> Button(onClick = { onJoin(selected) }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (selected.type == "page") "Follow Page" else if (selected.privacy == "private") "Request to Join" else "Join Group")
                                    }
                                }
                                if (membership?.status == "active" && membership.role != "owner") TextButton(onClick = { onLeave(selected) }) {
                                    Text(if (selected.type == "page") "Unfollow Page" else "Leave Group")
                                }
                                    }
                            }
                        }
                    }
                    if (membership?.status == "active") {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(postText, { postText = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (selected.type == "page") "Write as " + selected.name else "Write to " + selected.name) })
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { postImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                            Text(if (postImages.isEmpty()) "Add photos" else "${postImages.size} photo(s)")
                                        }
                                        TextButton(onClick = { postVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                                            Text(if (postVideo == null) "Add video" else "Video selected")
                                        }
                                    }
                                    Button(onClick = { if (postText.isNotBlank() || postImages.isNotEmpty() || postVideo != null) { onCreatePost(selected, postText.trim(), postImages, postVideo); postText = ""; postImages = emptyList(); postVideo = null } },
                                        enabled = postText.isNotBlank() || postImages.isNotEmpty() || postVideo != null, modifier = Modifier.align(Alignment.End)) { Text("Publish") }
                                }
                            }
                        }
                        val spacePosts = posts.filter { it.communityId == selected.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        items(spacePosts, key = { it.id }) { post ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                                    if (post.text.isNotBlank()) Text(post.text)
                                    post.photoUris.forEach { imageUrl ->
                                        AsyncImage(model = imageUrl, contentDescription = "Community post image", contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)))
                                    }
                                    if (post.videoUri.isNotBlank()) {
                                        AndroidView(
                                            factory = { context ->
                                                VideoView(context).apply {
                                                    setVideoURI(Uri.parse(post.videoUri))
                                                    setMediaController(MediaController(context).also { controller -> controller.setAnchorView(this) })
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                }
                            }
                        }
                        if (spacePosts.isEmpty()) item { Text("No posts in this community yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else if (selected.privacy == "private") {
                        item { Text("Private group content is visible to approved members only.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }

    if (showAddAdmin && selected != null) {
        AlertDialog(
            onDismissRequest = { showAddAdmin = false },
            title = { Text("Add community admin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the DEER username of the person you want to add as an admin.")
                    OutlinedTextField(value = adminHandle, onValueChange = { adminHandle = it.removePrefix("@").take(30) }, label = { Text("Username") }, prefix = { Text("@") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { onAddAdmin(selected, adminHandle); showAddAdmin = false }) { Text("Add admin") }
            },
            dismissButton = { TextButton(onClick = { showAddAdmin = false }) { Text("Cancel") } }
        )
    }

    if (showCreate || showEdit) {
        val editing = showEdit
        AlertDialog(
            onDismissRequest = { showCreate = false; showEdit = false },
            title = { Text(if (editing) "Edit community" else "Create a Group or Page") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "group", onClick = { type = "group" }, label = { Text("Group") })
                        FilterChip(selected = type == "page", onClick = { type = "page"; privacy = "public" }, label = { Text("Page") })
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2)
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Community", "Technology", "Business", "Education", "Entertainment", "Gaming", "Health", "Travel", "Music", "Sports", "Lifestyle", "News", "Shopping", "Other")) { item ->
                            FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
                        }
                    }
                    if (!createError.isNullOrBlank()) Text(createError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (type == "group") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = privacy == "public", onClick = { privacy = "public" }, label = { Text("Public") })
                        FilterChip(selected = privacy == "private", onClick = { privacy = "private" }, label = { Text("Private") })
                    } else Text("Pages are public and can be followed by anyone.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editing && selected != null) {
                        onUpdate(selected, name, description, category, privacy)
                        showEdit = false
                    } else {
                        creating = true
                        createError = null
                        onCreate(name, description, type, privacy, category) { success, error ->
                            creating = false
                            if (success) showCreate = false else createError = error ?: "Could not create community. Please try again."
                        }
                    }
                }, enabled = name.trim().length >= 3 && !creating) {
                    if (creating) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (editing) "Save changes" else "Create")
                }
            },
            dismissButton = { TextButton(onClick = { if (!creating) { showCreate = false; showEdit = false } }) { Text("Cancel") } }
        )
    }
}
