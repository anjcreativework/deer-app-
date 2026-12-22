package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DEFAULT_GIFT_CATALOG
import com.example.data.DatingMatch
import com.example.data.DatingProfile
import com.example.data.GiftOption
import com.example.data.LiveComment
import com.example.data.LiveSession
import com.example.data.UserProfile
import com.example.data.formatCoins
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonAvatar
import com.example.ui.components.posterDrawableForPreset

@Composable
fun DatingScreen(
    selfProfile: UserProfile,
    profiles: List<DatingProfile>,
    matches: List<DatingMatch>,
    blockedIds: Set<String>,
    onBack: () -> Unit,
    onSaveDatingProfile: (age: Long, adultConfirmed: Boolean, bio: String, interests: String, city: String, maxDistance: Long, locConsent: Boolean, preset: String) -> Unit,
    onSwipe: (DatingProfile, Boolean, onMatch: (DatingProfile) -> Unit) -> Unit,
    onReportProfile: (DatingProfile) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onMessageMatch: (String) -> Unit
) {
    BackHandler { onBack() }

    var tab by remember { mutableIntStateOf(0) } // 0=Discover, 1=Matches, 2=My Card
    val myCard = remember(profiles, selfProfile.userId) { profiles.firstOrNull { it.userId == selfProfile.userId } }
    var matchedBanner by remember { mutableStateOf<DatingProfile?>(null) }

    val candidates = remember(profiles, selfProfile.userId, blockedIds) {
        profiles.filter { it.userId != selfProfile.userId && it.userId !in blockedIds && it.adultConfirmed && it.age >= 18L }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Deer Dating (18+)", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        }
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Discover") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Matches (${matches.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("My Profile") })
        }

        when (tab) {
            0 -> {
                if (myCard == null) {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(42.dp))
                                Text("Strictly 18+ Adults Only", style = MaterialTheme.typography.titleLarge)
                                Text("Confirm your age and set up your dating profile before browsing matches.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = { tab = 2 }) { Text("Set Up 18+ Profile") }
                            }
                        }
                    }
                } else if (candidates.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("No other 18+ profiles available right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(candidates, key = { it.userId }) { card ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                                        Image(
                                            painter = painterResource(posterDrawableForPreset(card.posterPreset)),
                                            contentDescription = card.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(
                                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))
                                            )
                                        )
                                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                                            Text("${card.displayName}, ${card.age}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                            Text(card.city.ifBlank { "Nearby" } + " · @${card.handle}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                        }
                                        Row(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                                            IconButton(onClick = { onReportProfile(card) }) {
                                                Icon(Icons.Filled.Flag, contentDescription = "Report profile", tint = Color.White)
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (card.bio.isNotBlank()) Text(card.bio, style = MaterialTheme.typography.bodyMedium)
                                        if (card.interests.isNotEmpty()) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(card.interests) { tag ->
                                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                                                        Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                    }
                                                }
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            OutlinedButton(onClick = { onSwipe(card, false) {} }) {
                                                Icon(Icons.Filled.Close, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pass")
                                            }
                                            OutlinedButton(onClick = { onBlockUser(card.userId, card.handle) }) {
                                                Text("Block")
                                            }
                                            Button(onClick = { onSwipe(card, true) { matchedBanner = it } }) {
                                                Icon(Icons.Filled.Favorite, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Like")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (matches.isEmpty()) {
                        item { Text("Mutual likes turn into matches here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(matches, key = { it.id }) { m ->
                            val otherId = m.memberUids.firstOrNull { it != selfProfile.userId } ?: ""
                            val otherName = m.participantNames[otherId] ?: "Match"
                            val otherHandle = m.participantHandles[otherId] ?: "deer.user"
                            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onMessageMatch(otherId) }) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    NeonAvatar(otherName, "magenta", size = 44.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(otherName, style = MaterialTheme.typography.titleMedium)
                                        Text("@$otherHandle · Mutual match", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Open chat", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                var ageText by remember(myCard) { mutableStateOf((myCard?.age ?: 21L).toString()) }
                var confirmed by remember(myCard) { mutableStateOf(myCard?.adultConfirmed ?: false) }
                var bio by remember(myCard) { mutableStateOf(myCard?.bio ?: "") }
                var interests by remember(myCard) { mutableStateOf(myCard?.interests?.joinToString(", ") ?: "") }
                var city by remember(myCard) { mutableStateOf(myCard?.city ?: "") }
                var distance by remember(myCard) { mutableFloatStateOf((myCard?.maxDistanceKm ?: 50L).toFloat()) }
                var locConsent by remember(myCard) { mutableStateOf(myCard?.locationConsent ?: false) }
                var preset by remember(myCard) { mutableStateOf(myCard?.posterPreset ?: "cyber_city") }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Dating Profile (18+)", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(value = ageText, onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Age (must be 18+)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                                    Text("I confirm I am at least 18 years old.", style = MaterialTheme.typography.bodyMedium)
                                }
                                OutlinedTextField(value = bio, onValueChange = { bio = it.take(250) }, label = { Text("Bio (${bio.length}/250)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = interests, onValueChange = { interests = it }, label = { Text("Interests (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Region") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Max distance: ${distance.toInt()} km", style = MaterialTheme.typography.labelMedium)
                                Slider(value = distance, onValueChange = { distance = it }, valueRange = 5f..300f)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Allow approximate city matching", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = locConsent, onCheckedChange = { locConsent = it })
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("cyber_city" to "Cyber", "holo_deer" to "Holo", "drift_tunnel" to "Tunnel")) { (k, label) ->
                                        FilterChip(selected = preset == k, onClick = { preset = k }, label = { Text(label) })
                                    }
                                }
                                Button(
                                    onClick = {
                                        val age = ageText.toLongOrNull() ?: 0L
                                        onSaveDatingProfile(age, confirmed, bio, interests, city, distance.toLong(), locConsent, preset)
                                        tab = 0
                                    },
                                    enabled = confirmed && (ageText.toLongOrNull() ?: 0L) >= 18L,
                                    modifier = Modifier.fillMaxWidth().testTag("save_dating_profile_button")
                                ) { Text("Save 18+ Profile") }
                            }
                        }
                    }
                }
            }
        }
    }

    matchedBanner?.let { matched ->
        Dialog(onDismissRequest = { matchedBanner = null }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🎉 It's a Match!", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("You and ${matched.displayName} liked each other.", style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { matchedBanner = null; onMessageMatch(matched.userId) }) { Text("Start Chat") }
                    OutlinedButton(onClick = { matchedBanner = null }) { Text("Keep Browsing") }
                }
            }
        }
    }
}

@Composable
fun LiveHubScreen(
    selfProfile: UserProfile,
    minFollowersLive: Long,
    sessions: List<LiveSession>,
    activeComments: List<LiveComment>,
    onBack: () -> Unit,
    onSelectSession: (String?) -> Unit,
    onStartLive: (title: String, category: String, preset: String, onStarted: (String) -> Unit) -> Unit,
    onEndLive: (String) -> Unit,
    onSendComment: (sessionId: String, text: String) -> Unit,
    onSendGift: (LiveSession, GiftOption) -> Unit
) {
    BackHandler { onBack() }

    val unlocked = selfProfile.followersCount >= minFollowersLive
    var selectedSessionId by remember { mutableStateOf<String?>(null) }
    var showStartDialog by remember { mutableStateOf(false) }
    val activeSession = remember(sessions, selectedSessionId) { sessions.firstOrNull { it.id == selectedSessionId } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (activeSession != null) {
                        selectedSessionId = null
                        onSelectSession(null)
                    } else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text("Deer LIVE", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            }
            if (activeSession == null) {
                Button(onClick = { showStartDialog = true }, enabled = unlocked, modifier = Modifier.padding(end = 8.dp).testTag("go_live_button")) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Go LIVE")
                }
            }
        }

        if (activeSession != null) {
            var draft by remember { mutableStateOf("") }
            var showGifts by remember { mutableStateOf(false) }

            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                    Image(
                        painter = painterResource(posterDrawableForPreset(activeSession.posterPreset)),
                        contentDescription = activeSession.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.35f), Color.Black.copy(0.8f)))))
                    Row(modifier = Modifier.align(Alignment.TopStart).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = MaterialTheme.colorScheme.error, shape = RoundedCornerShape(8.dp)) {
                            Text("LIVE", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Surface(color = Color.Black.copy(0.6f), shape = RoundedCornerShape(8.dp)) {
                            Text("${activeSession.viewersCount} watching", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text(activeSession.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("@${activeSession.hostHandle} · ${activeSession.category}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.85f))
                    }
                    if (activeSession.hostId == selfProfile.userId) {
                        OutlinedButton(
                            onClick = { onEndLive(activeSession.id); selectedSessionId = null; onSelectSession(null) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                        ) { Text("End", color = Color.White) }
                    }
                }
                Text(
                    "Note: Real-time video broadcast requires an external WebRTC/RTMP server; live room chat & gifts sync via Firestore.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeComments, key = { it.id }) { c ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("@${c.authorHandle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(c.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
                if (showGifts) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DEFAULT_GIFT_CATALOG, key = { it.id }) { g ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                                    onSendGift(activeSession, g)
                                    onSendComment(activeSession.id, "Sent ${g.emoji} ${g.name}!")
                                    showGifts = false
                                }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(g.emoji, fontSize = 22.sp)
                                    Text("${formatCoins(g.coins)}c", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { showGifts = !showGifts }) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = "Send LIVE gift", tint = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedTextField(value = draft, onValueChange = { draft = it.take(300) }, placeholder = { Text("Say something LIVE...") }, singleLine = true, shape = RoundedCornerShape(22.dp), modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (draft.isNotBlank()) { onSendComment(activeSession.id, draft.trim()); draft = "" } }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (unlocked) Icons.Filled.LiveTv else Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(if (unlocked) "LIVE Hosting Unlocked!" else "Unlock LIVE at $minFollowersLive Followers", style = MaterialTheme.typography.titleMedium)
                            }
                            LinearProgressIndicator(
                                progress = { (selfProfile.followersCount.toFloat() / minFollowersLive.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                            )
                            Text("${selfProfile.followersCount} / $minFollowersLive followers · Gifts, stars & activity bonuses enabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Text("Active LIVE Rooms", style = MaterialTheme.typography.titleLarge) }
                if (sessions.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No LIVE streams right now. Creators with $minFollowersLive+ followers can host a room anytime.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
                        }
                    }
                } else {
                    items(sessions, key = { it.id }) { s ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { selectedSessionId = s.id; onSelectSession(s.id) }) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeonAvatar(s.hostName, "magenta", size = 46.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("@${s.hostHandle} · ${s.category} · ${s.viewersCount} watching", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(color = MaterialTheme.colorScheme.error, shape = RoundedCornerShape(8.dp)) {
                                    Text("LIVE", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Chat") }
        var preset by remember { mutableStateOf("holo_deer") }
        Dialog(onDismissRequest = { showStartDialog = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Start LIVE Stream", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Stream Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Chat", "Music", "Gaming", "Q&A")) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { showStartDialog = false }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                showStartDialog = false
                                onStartLive(title, category, preset) { id ->
                                    selectedSessionId = id
                                    onSelectSession(id)
                                }
                            }
                        }, enabled = title.isNotBlank()) { Text("Go LIVE") }
                    }
                }
            }
        }
    }
}
