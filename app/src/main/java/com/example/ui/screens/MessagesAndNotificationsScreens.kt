package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.AppNotification
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.UserPrivate
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonAvatar
import com.example.ui.components.PinLockPadOverlay
import com.example.ui.theme.DeerBorder
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerEmerald
import com.example.ui.theme.DeerObsidian
import com.example.ui.theme.DeerOnAccent
import com.example.ui.theme.DeerRose
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerSurfaceElevated
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.example.ui.theme.DeerViolet

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.SportsEsports
import com.example.data.DEFAULT_STICKERS
import com.example.data.StickerItem

@Composable
fun MessagesScreen(
    currentUserId: String,
    chats: List<ChatThread>,
    activeProfiles: List<UserProfile>,
    activeMessages: List<ChatMessage>,
    privateSecurity: UserPrivate?,
    unlockedSession: Boolean,
    selectedChatId: String?,
    stickers: List<StickerItem> = DEFAULT_STICKERS,
    onSelectChat: (String?) -> Unit,
    onStartChatWith: (UserProfile) -> Unit,
    onSendMessage: (ChatThread, String) -> Unit,
    onSetupPin: (pin: String, enableLock: Boolean) -> Unit,
    onDisableLock: () -> Unit,
    onToggleChatLocked: (String) -> Unit,
    onUnlockWithPin: (String) -> Boolean,
    onLockSession: () -> Unit
) {
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    val hasPin = !privateSecurity?.pinHash.isNullOrBlank()
    val lockedIds = privateSecurity?.lockedChatIds ?: emptyList()
    val lockEnabled = privateSecurity?.lockEnabled == true

    LaunchedEffect(selectedChatId) {
        pinError = null
    }

    val selectedChat = remember(chats, selectedChatId) {
        chats.firstOrNull { it.id == selectedChatId }
    }
    val selectedIsLocked = selectedChat != null && lockEnabled && (selectedChat.id in lockedIds) && !unlockedSession

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()
    ) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                ChatListPane(
                    currentUserId = currentUserId,
                    chats = chats,
                    lockedIds = lockedIds,
                    lockEnabled = lockEnabled,
                    hasPin = hasPin,
                    unlockedSession = unlockedSession,
                    selectedChatId = selectedChatId,
                    onSelectChat = { onSelectChat(it) },
                    onNewChat = { showNewChatDialog = true },
                    onOpenPinSettings = { showPinSetupDialog = true },
                    onLockSession = onLockSession,
                    onToggleChatLocked = onToggleChatLocked,
                    modifier = Modifier.width(320.dp).fillMaxHeight()
                )
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(DeerBorder))
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (selectedChat == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select a conversation", color = DeerTextSecondary)
                        }
                    } else if (selectedIsLocked) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            PinLockPadOverlay(
                                title = "Locked Conversation",
                                subtitle = "Enter your 4-digit Deer Chat Lock PIN to view messages.",
                                errorText = pinError,
                                onPinComplete = { pin ->
                                    if (!onUnlockWithPin(pin)) pinError = "Incorrect PIN. Try again."
                                    else pinError = null
                                }
                            )
                        }
                    } else {
                        ChatThreadPane(
                            chat = selectedChat,
                            currentUserId = currentUserId,
                            messages = activeMessages,
                            stickers = stickers,
                            isLocked = selectedChat.id in lockedIds,
                            showBack = false,
                            onBack = {},
                            onToggleLock = { onToggleChatLocked(selectedChat.id) },
                            onSend = { text -> onSendMessage(selectedChat, text) }
                        )
                    }
                }
            }
        } else {
            if (selectedChat != null) {
                BackHandler { onSelectChat(null) }
                if (selectedIsLocked) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PinLockPadOverlay(
                            title = "Chat Locked",
                            subtitle = "Enter your 4-digit PIN to decrypt and open this conversation.",
                            errorText = pinError,
                            onPinComplete = { pin ->
                                if (!onUnlockWithPin(pin)) pinError = "Incorrect PIN. Try again."
                                else pinError = null
                            },
                            onCancel = { onSelectChat(null) }
                        )
                    }
                } else {
                    ChatThreadPane(
                        chat = selectedChat,
                        currentUserId = currentUserId,
                        messages = activeMessages,
                        stickers = stickers,
                        isLocked = selectedChat.id in lockedIds,
                        showBack = true,
                        onBack = { onSelectChat(null) },
                        onToggleLock = { onToggleChatLocked(selectedChat.id) },
                        onSend = { text -> onSendMessage(selectedChat, text) }
                    )
                }
            } else {
                ChatListPane(
                    currentUserId = currentUserId,
                    chats = chats,
                    lockedIds = lockedIds,
                    lockEnabled = lockEnabled,
                    hasPin = hasPin,
                    unlockedSession = unlockedSession,
                    selectedChatId = selectedChatId,
                    onSelectChat = { onSelectChat(it) },
                    onNewChat = { showNewChatDialog = true },
                    onOpenPinSettings = { showPinSetupDialog = true },
                    onLockSession = onLockSession,
                    onToggleChatLocked = onToggleChatLocked,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showPinSetupDialog) {
        Dialog(onDismissRequest = { showPinSetupDialog = false }) {
            Surface(
                color = DeerSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, DeerBorder)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PinLockPadOverlay(
                        title = if (hasPin) "Change Chat Lock PIN" else "Set Chat Lock PIN",
                        subtitle = "Choose a 4-digit PIN stored securely as a salted SHA-256 hash.",
                        onPinComplete = { pin ->
                            onSetupPin(pin, true)
                            showPinSetupDialog = false
                        },
                        onCancel = { showPinSetupDialog = false }
                    )
                    if (lockEnabled) {
                        TextButton(
                            onClick = {
                                onDisableLock()
                                showPinSetupDialog = false
                            },
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text("Disable Chat Lock", color = DeerRose)
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val candidates = activeProfiles.filter { it.userId != currentUserId }
        Dialog(onDismissRequest = { showNewChatDialog = false }) {
            Surface(
                color = DeerSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, DeerBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Start New Chat", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                    if (candidates.isEmpty()) {
                        Text("No other active creators yet. Invite another Google account to test real-time chat.", style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(candidates, key = { it.userId }) { creator ->
                                GlassCard(
                                    onClick = {
                                        showNewChatDialog = false
                                        onStartChatWith(creator)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NeonAvatar(creator.displayName, creator.accentPreset, size = 38.dp)
                                        Column {
                                            Text(creator.displayName, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                                            Text("@${creator.handle}", style = MaterialTheme.typography.labelSmall, color = DeerCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showNewChatDialog = false }) { Text("Close", color = DeerTextSecondary) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatListPane(
    currentUserId: String,
    chats: List<ChatThread>,
    lockedIds: List<String>,
    lockEnabled: Boolean,
    hasPin: Boolean,
    unlockedSession: Boolean,
    selectedChatId: String?,
    onSelectChat: (String) -> Unit,
    onNewChat: () -> Unit,
    onOpenPinSettings: () -> Unit,
    onLockSession: () -> Unit,
    onToggleChatLocked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Messages", style = MaterialTheme.typography.headlineLarge, color = DeerTextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onOpenPinSettings, modifier = Modifier.testTag("chat_lock_settings_button")) {
                        Icon(
                            if (lockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Chat lock PIN settings",
                            tint = if (lockEnabled) DeerCyan else DeerTextSecondary
                        )
                    }
                    Button(
                        onClick = onNewChat,
                        colors = ButtonDefaults.buttonColors(containerColor = DeerCyan, contentColor = DeerOnAccent),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("New", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            GlassCard(
                borderColor = if (lockEnabled) DeerCyan.copy(alpha = 0.4f) else DeerBorder,
                onClick = onOpenPinSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (lockEnabled) DeerCyan else DeerViolet,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (hasPin && lockEnabled) "Chat Lock Armed (${lockedIds.size} locked)" else "Protect Private Chats",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeerTextPrimary
                        )
                        Text(
                            if (hasPin && lockEnabled) "Salted SHA-256 PIN active on this account" else "Tap to configure your 4-digit PIN lock",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeerTextSecondary
                        )
                    }
                    if (lockEnabled && unlockedSession) {
                        OutlinedButton(onClick = onLockSession, border = BorderStroke(1.dp, DeerCyan)) {
                            Text("Lock", color = DeerCyan)
                        }
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = DeerCyan, modifier = Modifier.size(40.dp))
                        Text("No conversations yet", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                        Text("Tap New to start an encrypted-access thread with any Deer creator.", style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                    }
                }
            }
        } else {
            items(chats, key = { it.id }) { chat ->
                val otherId = chat.memberUids.firstOrNull { it != currentUserId } ?: ""
                val otherName = chat.participantNames[otherId] ?: "Deer User"
                val otherHandle = chat.participantHandles[otherId] ?: "deer.user"
                val isChatLocked = lockEnabled && (chat.id in lockedIds)
                val hidePreview = isChatLocked && !unlockedSession

                GlassCard(
                    onClick = { onSelectChat(chat.id) },
                    borderColor = if (selectedChatId == chat.id) DeerCyan else DeerBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeonAvatar(otherName, if (isChatLocked) "violet" else "cyan", size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(otherName, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary, maxLines = 1)
                                if (isChatLocked) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked chat", tint = DeerCyan, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text("@$otherHandle", style = MaterialTheme.typography.labelSmall, color = DeerCyan)
                            Text(
                                if (hidePreview) "Locked message — enter PIN to view" else chat.lastMessageText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeerTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleChatLocked(chat.id) }) {
                            Icon(
                                if (chat.id in lockedIds) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = "Toggle chat lock",
                                tint = if (chat.id in lockedIds) DeerCyan else DeerTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadPane(
    chat: ChatThread,
    currentUserId: String,
    messages: List<ChatMessage>,
    stickers: List<StickerItem>,
    isLocked: Boolean,
    showBack: Boolean,
    onBack: () -> Unit,
    onToggleLock: () -> Unit,
    onSend: (String) -> Unit
) {
    val otherId = chat.memberUids.firstOrNull { it != currentUserId } ?: ""
    val otherName = chat.participantNames[otherId] ?: "Deer User"
    var draft by remember { mutableStateOf("") }
    var showStickerPicker by remember { mutableStateOf(false) }
    var showCallNotice by remember { mutableStateOf<String?>(null) }
    var chatPrivacy by remember { mutableStateOf("Private") }
    var mediaMode by remember { mutableStateOf("Free") }
    var showGameShare by remember { mutableStateOf(false) }
    var gameShareUrl by remember { mutableStateOf("") }
    var gameShareTitle by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chats", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    NeonAvatar(otherName, if (isLocked) "violet" else "cyan", size = 36.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (isLocked) "PIN Protected · $chatPrivacy" else "Direct Message · $chatPrivacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showCallNotice = "Voice call" }) {
                        Icon(Icons.Filled.Call, contentDescription = "Voice call info", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { showCallNotice = "Video call" }) {
                        Icon(Icons.Filled.Videocam, contentDescription = "Video call info", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onToggleLock) {
                        Icon(
                            if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Toggle lock for this thread",
                            tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(listOf("Public", "Private", "Paid")) { mode ->
                        FilterChip(selected = chatPrivacy == mode, onClick = { chatPrivacy = mode }, label = { Text(mode) })
                    }
                    items(listOf("Free", "One-Time", "Paid Media")) { mm ->
                        FilterChip(selected = mediaMode == mm, onClick = { mediaMode = mm }, label = { Text(mm) })
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val mine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (mine) 18.dp else 4.dp,
                            bottomEnd = if (mine) 4.dp else 18.dp
                        ),
                        border = BorderStroke(1.dp, if (mine) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = { showGameShare = true }, modifier = Modifier.testTag("chat_share_game_button")) {
                Icon(Icons.Filled.SportsEsports, contentDescription = "Share a game", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { showStickerPicker = true }, modifier = Modifier.testTag("chat_sticker_picker_button")) {
                Icon(Icons.Filled.EmojiEmotions, contentDescription = "Open stickers and GIFs", tint = MaterialTheme.colorScheme.primary)
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text("Message ($mediaMode)...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f).testTag("message_input")
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        val prefix = if (mediaMode != "Free") "[$mediaMode] " else ""
                        val text = prefix + draft.trim()
                        draft = ""
                        onSend(text)
                    }
                },
                modifier = Modifier.testTag("send_message_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showGameShare) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showGameShare = false },
            title = { Text("Share a DEER game") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(value = gameShareTitle, onValueChange = { gameShareTitle = it.take(70) }, label = { Text("Game name") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = gameShareUrl, onValueChange = { gameShareUrl = it.trim().take(1000) }, label = { Text("Approved game URL") }, singleLine = true)
                    Text("Paste the game's approved HTTPS play URL. It will be sent in this conversation.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(enabled = gameShareTitle.isNotBlank() && gameShareUrl.startsWith("https://"), onClick = {
                    onSend("🎮 ${gameShareTitle.trim()}\nPlay: ${gameShareUrl.trim()}")
                    gameShareTitle = ""; gameShareUrl = ""; showGameShare = false
                }) { Text("Send game") }
            },
            dismissButton = { TextButton(onClick = { showGameShare = false }) { Text("Cancel") } }
        )
    }

    if (showStickerPicker) {
        StickerPickerSheet(
            stickers = stickers,
            onDismiss = { showStickerPicker = false },
            onSelect = { st ->
                showStickerPicker = false
                onSend("${st.symbol} [${st.kind.uppercase()}] ${st.label}")
            }
        )
    }

    showCallNotice?.let { callType ->
        Dialog(onDismissRequest = { showCallNotice = null }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$callType Setup Required", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Real-time WebRTC audio/video calling requires a signaling server and STUN/TURN infrastructure. You can continue messaging and sharing stickers with zero ads inside private chats.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(onClick = { showCallNotice = null }) { Text("Got it") }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit = {},
    onMarkAllRead: () -> Unit
) {
    BackHandler { onBack() }
    var filter by remember { mutableStateOf("all") }
    val filtered = remember(notifications, filter) {
        if (filter == "all") notifications else notifications.filter { it.kind == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(DeerObsidian).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeerTextPrimary)
                    }
                    Text("Activity", style = MaterialTheme.typography.headlineLarge, color = DeerTextPrimary)
                }
                TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_button")) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, tint = DeerCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mark read", color = DeerCyan)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to "All", "like" to "Likes", "comment" to "Comments", "follow" to "Follows").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = DeerViolet, modifier = Modifier.size(40.dp))
                        Text("You're all caught up", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                        Text("Likes, comments, follows, messages, and marketplace orders appear here live.", style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { n ->
                val (icon, tint) = when (n.kind) {
                    "like" -> Icons.Filled.Favorite to DeerRose
                    "follow" -> Icons.Filled.PersonAdd to DeerCyan
                    "order" -> Icons.Filled.ShoppingBag to DeerEmerald
                    "message" -> Icons.Filled.ChatBubbleOutline to DeerViolet
                    else -> Icons.Filled.Notifications to DeerCyan
                }
                GlassCard(
                    borderColor = if (!n.seen) tint.copy(alpha = 0.5f) else DeerBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                            Text(n.body, style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                        }
                        if (!n.seen) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(DeerCyan))
                        }
                    }
                }
            }
        }
    }
}
