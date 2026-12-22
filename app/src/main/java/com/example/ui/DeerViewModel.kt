package com.example.ui

import android.util.Log
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.ChatLockCrypto
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.CommerceAdminRepository
import com.example.data.CommunityRepository
import com.example.data.CommunitySpace
import com.example.data.CommunityMembership
import com.example.data.FollowEdge
import com.example.data.MarketplaceItem
import com.example.data.MarketplaceOrder
import com.example.data.ModerationReport
import com.example.data.PlatformConfig
import com.example.data.SocialRepository
import com.example.data.UserPrivate
import com.example.data.UserProfile
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.data.friendlyError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeerViewModel(
    private val socialRepo: SocialRepository,
    private val commerceRepo: CommerceAdminRepository,
    private val communityRepo: CommunityRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _isAdmin = MutableStateFlow(socialRepo.isCurrentUserAdminEmail())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _profileLoaded = MutableStateFlow(false)
    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()
    private val _profileSaveError = MutableStateFlow<String?>(null)
    val profileSaveError: StateFlow<String?> = _profileSaveError.asStateFlow()
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    private val _myProfile = MutableStateFlow<UserProfile?>(null)
    val myProfile: StateFlow<UserProfile?> = _myProfile.asStateFlow()

    private val _privateSecurity = MutableStateFlow<UserPrivate?>(null)
    val privateSecurity: StateFlow<UserPrivate?> = _privateSecurity.asStateFlow()

    private val _unlockedChatSession = MutableStateFlow(false)
    val unlockedChatSession: StateFlow<Boolean> = _unlockedChatSession.asStateFlow()

    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    private val _bookmarkedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val bookmarkedVideoIds: StateFlow<Set<String>> = _bookmarkedVideoIds.asStateFlow()

    private val _activeComments = MutableStateFlow<List<VideoComment>>(emptyList())
    val activeComments: StateFlow<List<VideoComment>> = _activeComments.asStateFlow()
    private var commentsJob: Job? = null

    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()
    private var messagesJob: Job? = null

    // Admin streams (attached only when verified admin)
    private val _adminReports = MutableStateFlow<List<ModerationReport>>(emptyList())
    val adminReports: StateFlow<List<ModerationReport>> = _adminReports.asStateFlow()
    private val _adminProfiles = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminProfiles: StateFlow<List<UserProfile>> = _adminProfiles.asStateFlow()
    private val _adminVideos = MutableStateFlow<List<VideoPost>>(emptyList())
    val adminVideos: StateFlow<List<VideoPost>> = _adminVideos.asStateFlow()
    private var adminJobsStarted = false

    val feedVideos: StateFlow<List<VideoPost>> = socialRepo.observeFeedVideos()
        .catch { e -> handleStreamError("feedVideos", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myVideos: StateFlow<List<VideoPost>> = socialRepo.observeCreatorVideos(currentUserId)
        .catch { e -> handleStreamError("myVideos", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeProfiles: StateFlow<List<UserProfile>> = socialRepo.observeActiveProfiles()
        .catch { e -> handleStreamError("activeProfiles", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communities: StateFlow<List<CommunitySpace>> = communityRepo.observeSpaces()
        .catch { e -> handleStreamError("communities", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myCommunityMemberships: StateFlow<List<CommunityMembership>> = communityRepo.observeMemberships(currentUserId)
        .catch { e -> handleStreamError("communityMemberships", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun createCommunity(
        profile: UserProfile, name: String, description: String, type: String, privacy: String, category: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            communityRepo.createSpace(profile, name, description, type, privacy, category)
                .onSuccess {
                    emitToast(type + " created successfully")
                    onResult(true, null)
                }
                .onFailure {
                    val message = friendlyError(it, "Could not create community")
                    emitToast(message)
                    onResult(false, message)
                }
        }
    }
    fun joinCommunity(space: CommunitySpace) {
        viewModelScope.launch {
            communityRepo.joinSpace(space).onSuccess { state ->
                emitToast(if (state == "pending") "Join request sent to group admins" else if (space.type == "page") "Page followed" else "Joined group")
            }.onFailure { emitToast(friendlyError(it, "Could not join community")) }
        }
    }
    fun requestCommunityMonetization(space: CommunitySpace) {
        viewModelScope.launch {
            communityRepo.requestMonetization(space)
                .onSuccess { emitToast("Monetization request sent for review") }
                .onFailure { emitToast(friendlyError(it, "Could not request monetization")) }
        }
    }
    fun adminSetCommunityMonetization(space: CommunitySpace, enabled: Boolean) {
        viewModelScope.launch {
            communityRepo.adminSetMonetization(space, enabled)
                .onSuccess { emitToast(if (enabled) "Community monetization approved" else "Community monetization rejected") }
                .onFailure { emitToast(friendlyError(it, "Could not update community monetization")) }
        }
    }
    fun addCommunityAdmin(space: CommunitySpace, handle: String) {
        viewModelScope.launch {
            communityRepo.addCommunityAdmin(space, handle)
                .onSuccess { emitToast("Community admin added") }
                .onFailure { emitToast(friendlyError(it, "Could not add community admin")) }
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

    fun uploadCommunityImage(space: CommunitySpace, uri: Uri, isCover: Boolean) {
        viewModelScope.launch {
            communityRepo.uploadCommunityImage(space, uri, isCover)
                .onSuccess { emitToast(if (isCover) "Community cover updated" else "Community photo updated") }
                .onFailure { emitToast(friendlyError(it, "Could not upload community image")) }
        }
    }

    val following: StateFlow<List<FollowEdge>> = socialRepo.observeFollowing(currentUserId)
        .catch { e -> handleStreamError("following", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIds: StateFlow<Set<String>> = following
        .map { edges -> edges.map { it.targetId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    fun observeFollowingFor(userId: String) = socialRepo.observeFollowing(userId).catch { emit(emptyList()) }
    fun observeFollowersFor(userId: String) = socialRepo.observeFollowers(userId).catch { emit(emptyList()) }

    val chats: StateFlow<List<ChatThread>> = commerceRepo.observeChats(currentUserId)
        .catch { e -> handleStreamError("chats", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = commerceRepo.observeNotifications(currentUserId)
        .catch { e -> handleStreamError("notifications", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val marketplaceItems: StateFlow<List<MarketplaceItem>> = commerceRepo.observeMarketplace()
        .catch { e -> handleStreamError("marketplaceItems", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myOrders: StateFlow<List<MarketplaceOrder>> = commerceRepo.observeBuyerOrders(currentUserId)
        .catch { e -> handleStreamError("myOrders", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sellerOrders: StateFlow<List<MarketplaceOrder>> = commerceRepo.observeSellerOrders(currentUserId)
        .catch { e -> handleStreamError("sellerOrders", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReports: StateFlow<List<ModerationReport>> = commerceRepo.observeMyReports(currentUserId)
        .catch { e -> handleStreamError("myReports", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformConfig: StateFlow<PlatformConfig> = commerceRepo.observePlatformConfig()
        .catch { e -> handleStreamError("platformConfig", e); emit(PlatformConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    init {
        viewModelScope.launch {
            socialRepo.observeProfile(currentUserId)
                .catch { e -> handleStreamError("myProfile", e); _profileLoaded.value = true }
                .collect { profile ->
                    _myProfile.value = profile
                    _profileLoaded.value = true
                }
        }
        viewModelScope.launch {
            socialRepo.observePrivateSecurity(currentUserId)
                .catch { e -> handleStreamError("privateSecurity", e) }
                .collect { sec -> _privateSecurity.value = sec }
        }
        viewModelScope.launch {
            val admin = socialRepo.checkAdminStatus(currentUserId)
            _isAdmin.value = admin
            if (admin) startAdminStreams()
        }
    }

    private fun startAdminStreams() {
        if (adminJobsStarted) return
        adminJobsStarted = true
        viewModelScope.launch {
            commerceRepo.observeAllReportsForAdmin()
                .catch { e -> handleStreamError("adminReports", e) }
                .collect { _adminReports.value = it }
        }
        viewModelScope.launch {
            commerceRepo.observeAllProfilesForAdmin()
                .catch { e -> handleStreamError("adminProfiles", e) }
                .collect { _adminProfiles.value = it }
        }
        viewModelScope.launch {
            commerceRepo.observeAllVideosForAdmin()
                .catch { e -> handleStreamError("adminVideos", e) }
                .collect { _adminVideos.value = it }
        }
    }

    private fun handleStreamError(tag: String, error: Throwable) {
        val ffe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (ffe == null && error is CancellationException) throw error
        Log.w("DeerVM", "Stream error [$tag]: ${(ffe ?: error).message}")
    }

    private fun emitToast(msg: String) {
        _toast.tryEmit(msg)
    }

    fun checkIfVideoLiked(videoId: String) {
        viewModelScope.launch {
            if (socialRepo.isVideoLiked(videoId)) {
                _likedVideoIds.value = _likedVideoIds.value + videoId
            }
        }
    }

    fun toggleBookmark(videoId: String) {
        val current = _bookmarkedVideoIds.value
        _bookmarkedVideoIds.value = if (videoId in current) current - videoId else current + videoId
        emitToast(if (videoId in current) "Removed from saved" else "Saved to bookmarks")
    }

    fun uploadProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            socialRepo.uploadProfileAvatar(uri)
                .onSuccess { emitToast("Profile photo uploaded and saved") }
                .onFailure { emitToast(friendlyError(it, "Could not upload profile photo")) }
        }
    }

    fun uploadProfileCover(uri: Uri) {
        viewModelScope.launch {
            socialRepo.uploadProfileCover(uri)
                .onSuccess { emitToast("Profile banner uploaded and saved") }
                .onFailure { emitToast(friendlyError(it, "Could not upload profile banner")) }
        }
    }

    fun saveProfile(handle: String, displayName: String, bio: String, accentPreset: String, onDone: () -> Unit = {}) {
        if (_isSavingProfile.value) return
        val cleanHandle = handle.trim().lowercase()
        val cleanName = displayName.trim()
        if (cleanHandle.length !in 2..28 || !cleanHandle.matches(Regex("^[a-z0-9_.]+$"))) {
            _profileSaveError.value = "Please enter a valid Deer ID (2–28 letters, numbers, _ or .)."
            return
        }
        if (cleanName.isBlank()) {
            _profileSaveError.value = "Please enter your display name."
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileSaveError.value = null
            try {
                val res = socialRepo.ensureUserProfile(cleanHandle, cleanName, bio, accentPreset)
                res.onSuccess {
                    emitToast("Profile saved")
                    onDone()
                }.onFailure { error ->
                    val message = friendlyError(error, "Could not save your profile. Please try again.")
                    _profileSaveError.value = when {
                        message.contains("PERMISSION_DENIED", true) || message.contains("permission", true) ->
                            "Firebase permission denied. Check Firestore Rules for user_profiles and users/{uid}/private/security."
                        message.contains("UNAVAILABLE", true) || message.contains("network", true) ->
                            "Network connection problem. Check your internet and try again."
                        else -> message
                    }
                    emitToast(_profileSaveError.value ?: "Could not save profile")
                }
            } catch (error: Exception) {
                _profileSaveError.value = friendlyError(error, "Could not save your profile. Please try again.")
            } finally {
                _isSavingProfile.value = false
            }
        }
    }

    fun publishVideo(
        caption: String,
        soundTitle: String,
        category: String,
        hashtagsRaw: String,
        posterPreset: String,
        mediaUri: String?,
        status: String,
        allowComments: Boolean,
        onSuccess: () -> Unit
    ) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            val res = socialRepo.createVideoPost(
                profile, caption, soundTitle, category, hashtagsRaw, posterPreset, mediaUri, status, allowComments
            )
            res.onSuccess {
                emitToast(if (status == "draft") "Saved as draft" else "Reel published to Deer!")
                onSuccess()
            }.onFailure {
                emitToast(friendlyError(it, "Could not publish reel"))
            }
        }
    }

    fun toggleVideoStatus(video: VideoPost) {
        val next = if (video.status == "active") "draft" else "active"
        viewModelScope.launch {
            socialRepo.updateVideoStatus(video.id, next)
                .onSuccess { emitToast("Reel set to $next") }
                .onFailure { emitToast(friendlyError(it, "Failed to update reel")) }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            socialRepo.deleteVideo(videoId)
                .onSuccess { emitToast("Reel deleted") }
                .onFailure { emitToast(friendlyError(it, "Failed to delete reel")) }
        }
    }

    fun toggleLike(video: VideoPost) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            socialRepo.toggleLike(video, profile)
                .onSuccess { liked ->
                    _likedVideoIds.value = if (liked) _likedVideoIds.value + video.id else _likedVideoIds.value - video.id
                }
                .onFailure { emitToast(friendlyError(it, "Could not update like")) }
        }
    }

    fun shareVideo(video: VideoPost) {
        viewModelScope.launch {
            socialRepo.incrementShare(video)
                .onSuccess { emitToast("Share link ready") }
                .onFailure { emitToast(friendlyError(it, "Could not share reel")) }
        }
    }

    fun observeCommentsFor(videoId: String?) {
        commentsJob?.cancel()
        if (videoId.isNullOrBlank()) {
            _activeComments.value = emptyList()
            return
        }
        commentsJob = viewModelScope.launch {
            socialRepo.observeVideoComments(videoId)
                .catch { e -> handleStreamError("comments", e) }
                .collect { _activeComments.value = it }
        }
    }

    fun addComment(video: VideoPost, text: String, onDone: () -> Unit) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            socialRepo.addComment(video, profile, text)
                .onSuccess { onDone() }
                .onFailure { emitToast(friendlyError(it, "Could not post comment")) }
        }
    }

    fun toggleFollow(targetId: String, targetHandle: String, targetName: String) {
        val profile = _myProfile.value ?: return
        val currently = targetId in followingIds.value
        viewModelScope.launch {
            socialRepo.toggleFollow(targetId, targetHandle, targetName, profile, currently)
                .onSuccess { nowFollowing ->
                    emitToast(if (nowFollowing) "Following @$targetHandle" else "Unfollowed @$targetHandle")
                }
                .onFailure { emitToast(friendlyError(it, "Could not update follow")) }
        }
    }

    fun seedStarterShowcase() {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            socialRepo.seedStarterShowcase(profile)
                .onSuccess { emitToast("Showcase reels published!") }
                .onFailure { emitToast(friendlyError(it, "Could not load showcase")) }
        }
    }

    // --- MESSAGING & CHAT LOCK ---
    fun openDirectChat(otherProfile: UserProfile, onOpened: (String) -> Unit) {
        val self = _myProfile.value ?: return
        viewModelScope.launch {
            commerceRepo.openOrCreateChat(self, otherProfile)
                .onSuccess { chatId -> onOpened(chatId) }
                .onFailure { emitToast(friendlyError(it, "Could not open chat")) }
        }
    }

    fun observeMessagesFor(chatId: String?) {
        messagesJob?.cancel()
        if (chatId.isNullOrBlank()) {
            _activeMessages.value = emptyList()
            return
        }
        messagesJob = viewModelScope.launch {
            commerceRepo.observeMessages(chatId, currentUserId)
                .catch { e -> handleStreamError("messages", e) }
                .collect { _activeMessages.value = it }
        }
    }

    fun sendMessage(chat: ChatThread, text: String, onSent: () -> Unit) {
        val self = _myProfile.value ?: return
        viewModelScope.launch {
            commerceRepo.sendMessage(chat, self, text)
                .onSuccess { onSent() }
                .onFailure { emitToast(friendlyError(it, "Message failed to send")) }
        }
    }

    fun setupOrUpdatePin(pin: String, enableLock: Boolean, onDone: () -> Unit) {
        val clean = pin.filter { it.isDigit() }
        if (clean.length != 4) {
            emitToast("Enter a 4-digit PIN")
            return
        }
        val current = _privateSecurity.value
        val salt = ChatLockCrypto.generateSalt()
        val hash = ChatLockCrypto.hashPin(clean, salt)
        viewModelScope.launch {
            socialRepo.saveChatLockSettings(
                lockEnabled = enableLock,
                pinHash = hash,
                pinSalt = salt,
                lockedChatIds = current?.lockedChatIds ?: emptyList()
            ).onSuccess {
                _unlockedChatSession.value = true
                emitToast(if (enableLock) "Chat Lock PIN enabled" else "PIN updated")
                onDone()
            }.onFailure {
                emitToast(friendlyError(it, "Could not update PIN"))
            }
        }
    }

    fun disableChatLock() {
        val current = _privateSecurity.value ?: return
        viewModelScope.launch {
            socialRepo.saveChatLockSettings(
                lockEnabled = false,
                pinHash = current.pinHash.ifBlank { null },
                pinSalt = current.pinSalt.ifBlank { null },
                lockedChatIds = current.lockedChatIds
            ).onSuccess {
                _unlockedChatSession.value = true
                emitToast("Chat Lock disabled")
            }.onFailure { emitToast(friendlyError(it, "Could not update Chat Lock")) }
        }
    }

    fun toggleChatLocked(chatId: String) {
        val current = _privateSecurity.value
        if (current?.pinHash.isNullOrBlank()) {
            emitToast("Set a 4-digit Chat Lock PIN first")
            return
        }
        val ids = current?.lockedChatIds ?: emptyList()
        val updated = if (chatId in ids) ids - chatId else ids + chatId
        viewModelScope.launch {
            socialRepo.saveChatLockSettings(
                lockEnabled = true,
                pinHash = current?.pinHash,
                pinSalt = current?.pinSalt,
                lockedChatIds = updated
            ).onSuccess {
                emitToast(if (chatId in updated) "Chat locked" else "Chat unlocked")
            }.onFailure { emitToast(friendlyError(it, "Could not toggle chat lock")) }
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val sec = _privateSecurity.value ?: return false
        val ok = ChatLockCrypto.verifyPin(pin, sec.pinSalt, sec.pinHash)
        if (ok) _unlockedChatSession.value = true
        return ok
    }

    fun lockChatSession() {
        _unlockedChatSession.value = false
        emitToast("Locked chats secured")
    }

    fun markAllNotificationsRead() {
        val list = notifications.value
        viewModelScope.launch {
            commerceRepo.markAllNotificationsRead(list)
                .onSuccess { emitToast("All caught up") }
                .onFailure { emitToast(friendlyError(it, "Could not update notifications")) }
        }
    }

    // --- MARKETPLACE ---
    fun fulfillMarketplaceOrder(order: MarketplaceOrder) {
        viewModelScope.launch {
            commerceRepo.fulfillOrder(order)
                .onSuccess { emitToast("Order marked sold and inventory updated") }
                .onFailure { emitToast(friendlyError(it, "Could not complete order")) }
        }
    }

    fun createListing(
        title: String,
        description: String,
        category: String,
        priceAmount: Double,
        currencyCode: String,
        posterPreset: String,
        imageUris: List<Uri>,
        location: String,
        contactNumber: String,
        stockQuantity: Long = 1L,
        onDone: () -> Unit
    ) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            commerceRepo.createMarketplaceItem(profile, title, description, category, priceAmount, currencyCode, posterPreset, imageUris, location, contactNumber, stockQuantity)
                .onSuccess {
                    emitToast("Listing published!")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not publish listing")) }
        }
    }

    fun placeOrder(item: MarketplaceItem) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            commerceRepo.placeOrder(item, profile)
                .onSuccess { emitToast("Order requested for ${item.title}") }
                .onFailure { emitToast(friendlyError(it, "Could not place order")) }
        }
    }

    // --- REPORTING & ADMIN ---
    fun submitReport(
        targetType: String,
        targetId: String,
        parentId: String?,
        targetLabel: String,
        reason: String,
        details: String,
        onDone: () -> Unit
    ) {
        val profile = _myProfile.value ?: return
        viewModelScope.launch {
            commerceRepo.submitReport(profile, targetType, targetId, parentId, targetLabel, reason, details)
                .onSuccess {
                    emitToast("Report submitted for moderation")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not submit report")) }
        }
    }

    fun moderateReport(report: ModerationReport, decision: String, note: String, removeContent: Boolean) {
        viewModelScope.launch {
            commerceRepo.moderateReport(report, decision, note, removeContent)
                .onSuccess { emitToast("Report marked $decision") }
                .onFailure { emitToast(friendlyError(it, "Moderation action failed")) }
        }
    }

    fun adminToggleUserSuspend(profile: UserProfile) {
        val nextStatus = if (profile.accountStatus == "active") "suspended" else "active"
        viewModelScope.launch {
            commerceRepo.adminSetUserStatus(profile.userId, nextStatus, profile.verified)
                .onSuccess { emitToast("@${profile.handle} set to $nextStatus") }
                .onFailure { emitToast(friendlyError(it, "Could not update user")) }
        }
    }

    fun adminToggleUserVerified(profile: UserProfile) {
        val nextVerified = !profile.verified
        viewModelScope.launch {
            commerceRepo.adminSetUserStatus(profile.userId, profile.accountStatus, nextVerified)
                .onSuccess { emitToast(if (nextVerified) "Verified @${profile.handle}" else "Removed badge") }
                .onFailure { emitToast(friendlyError(it, "Could not update verification")) }
        }
    }

    fun adminSetVideoStatus(video: VideoPost, status: String) {
        viewModelScope.launch {
            commerceRepo.adminSetVideoStatus(video.id, status)
                .onSuccess { emitToast("Video status set to $status") }
                .onFailure { emitToast(friendlyError(it, "Could not update video")) }
        }
    }

    fun savePlatformConfig(
        announcement: String,
        uploadsEnabled: Boolean,
        marketplaceEnabled: Boolean,
        maintenanceMode: Boolean
    ) {
        viewModelScope.launch {
            commerceRepo.savePlatformConfig(announcement, uploadsEnabled, marketplaceEnabled, maintenanceMode)
                .onSuccess { emitToast("Platform settings saved") }
                .onFailure { emitToast(friendlyError(it, "Could not save settings")) }
        }
    }
}
