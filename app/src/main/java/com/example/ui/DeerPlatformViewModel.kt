package com.example.ui

import android.util.Log
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdConfig
import com.example.data.CloudflareMediaUploader
import com.example.data.CommunitySpace
import com.example.data.MonetizationRepository.AdRewardSession
import com.example.data.AuditLog
import com.example.data.CoinTransaction
import com.example.data.DatingMatch
import com.example.data.DatingProfile
import com.example.data.FanSubscription
import com.example.data.GiftOption
import com.example.data.GiftTransaction
import com.example.data.KycVerification
import com.example.data.LiveComment
import com.example.data.LiveSession
import com.example.data.MonetizationConfig
import com.example.data.MonetizationRepository
import com.example.data.PayoutRequest
import com.example.data.PostComment
import com.example.data.ReferralRecord
import com.example.data.SocialPost
import com.example.data.SocialPostsRepository
import com.example.data.StickerItem
import com.example.data.DEFAULT_STICKERS
import com.example.data.SurveyTask
import com.example.data.SurveyClaim
import com.example.data.UserBlock
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.friendlyError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

// Monetization lifecycle: server-timestamp countdown and expired survey-history cleanup.
class DeerPlatformViewModel(
    private val postsRepo: SocialPostsRepository,
    private val monetizationRepo: MonetizationRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _savedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val savedPostIds: StateFlow<Set<String>> = _savedPostIds.asStateFlow()

    private val _postReactions = MutableStateFlow<Map<String, String>>(emptyMap())
    val postReactions: StateFlow<Map<String, String>> = _postReactions.asStateFlow()

    private val _activePostComments = MutableStateFlow<List<PostComment>>(emptyList())
    val activePostComments: StateFlow<List<PostComment>> = _activePostComments.asStateFlow()
    private var postCommentsJob: Job? = null

    private val _activeLiveComments = MutableStateFlow<List<LiveComment>>(emptyList())
    val activeLiveComments: StateFlow<List<LiveComment>> = _activeLiveComments.asStateFlow()
    private var liveCommentsJob: Job? = null

    private val _lastGiftBurst = MutableStateFlow<GiftOption?>(null)
    val lastGiftBurst: StateFlow<GiftOption?> = _lastGiftBurst.asStateFlow()

    // Admin streams (attached only when verified admin)
    private val _allPayouts = MutableStateFlow<List<PayoutRequest>>(emptyList())
    val allPayouts: StateFlow<List<PayoutRequest>> = _allPayouts.asStateFlow()
    private val _allKyc = MutableStateFlow<List<KycVerification>>(emptyList())
    val allKyc: StateFlow<List<KycVerification>> = _allKyc.asStateFlow()
    private val _allAuditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val allAuditLogs: StateFlow<List<AuditLog>> = _allAuditLogs.asStateFlow()
    private val _allWallets = MutableStateFlow<List<Wallet>>(emptyList())
    val allWallets: StateFlow<List<Wallet>> = _allWallets.asStateFlow()
    private val _allSurveyClaims = MutableStateFlow<List<SurveyClaim>>(emptyList())
    val allSurveyClaims: StateFlow<List<SurveyClaim>> = _allSurveyClaims.asStateFlow()
    private var adminStarted = false

    init {
        viewModelScope.launch {
            while (true) {
                runCatching { monetizationRepo.purgeExpiredSurveyClaims(currentUserId) }
                delay(60L * 60L * 1000L)
            }
        }
    }

    val posts: StateFlow<List<SocialPost>> = postsRepo.observePublicPosts()
        .catch { e -> handleStreamError("posts", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blocks: StateFlow<List<UserBlock>> = postsRepo.observeBlocks(currentUserId)
        .catch { e -> handleStreamError("blocks", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedIds: StateFlow<Set<String>> = blocks
        .map { list -> list.map { it.blockedId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val wallet: StateFlow<Wallet> = monetizationRepo.observeWallet(currentUserId)
        .catch { e -> handleStreamError("wallet", e); emit(Wallet(userId = currentUserId)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), Wallet(userId = currentUserId))

    val transactions: StateFlow<List<CoinTransaction>> = monetizationRepo.observeTransactions(currentUserId)
        .catch { e -> handleStreamError("transactions", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val referrals: StateFlow<List<ReferralRecord>> = monetizationRepo.observeReferrals(currentUserId)
        .catch { e -> handleStreamError("referrals", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val surveys: StateFlow<List<SurveyTask>> = monetizationRepo.observeSurveys()
        .catch { e -> handleStreamError("surveys", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySurveyClaims: StateFlow<List<SurveyClaim>> = monetizationRepo.observeMySurveyClaims(currentUserId)
        .catch { e -> handleStreamError("mySurveyClaims", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySubscriptions: StateFlow<List<FanSubscription>> = monetizationRepo.observeMySubscriptions(currentUserId)
        .catch { e -> handleStreamError("subscriptions", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val gifts: StateFlow<List<GiftTransaction>> = monetizationRepo.observeGiftsSentOrReceived(currentUserId)
        .catch { e -> handleStreamError("gifts", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPayouts: StateFlow<List<PayoutRequest>> = monetizationRepo.observeMyPayouts(currentUserId)
        .catch { e -> handleStreamError("myPayouts", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyBonusLastClaimAt: StateFlow<Long?> = monetizationRepo.observeDailyClaim(currentUserId)
        .catch { e -> handleStreamError("dailyBonusClaim", e); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myKyc: StateFlow<KycVerification?> = monetizationRepo.observeMyKyc(currentUserId)
        .catch { e -> handleStreamError("myKyc", e); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val monetizationConfig: StateFlow<MonetizationConfig> = monetizationRepo.observeMonetizationConfig()
        .catch { e -> handleStreamError("monetizationConfig", e); emit(MonetizationConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MonetizationConfig())

    val adConfig: StateFlow<AdConfig> = monetizationRepo.observeAdConfig()
        .catch { e -> handleStreamError("adConfig", e); emit(AdConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdConfig())

    val datingProfiles: StateFlow<List<DatingProfile>> = monetizationRepo.observeDatingProfiles()
        .catch { e -> handleStreamError("datingProfiles", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val matches: StateFlow<List<DatingMatch>> = monetizationRepo.observeMatches(currentUserId)
        .catch { e -> handleStreamError("matches", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveSessions: StateFlow<List<LiveSession>> = monetizationRepo.observeLiveSessions()
        .catch { e -> handleStreamError("liveSessions", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stickers: StateFlow<List<StickerItem>> = monetizationRepo.observeStickers()
        .catch { e -> handleStreamError("stickers", e); emit(DEFAULT_STICKERS) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_STICKERS)

    fun startAdminStreams() {
        if (adminStarted) return
        adminStarted = true
        viewModelScope.launch {
            monetizationRepo.observeAllPayoutsAdmin()
                .catch { e -> handleStreamError("allPayouts", e) }
                .collect { _allPayouts.value = it }
        }
        viewModelScope.launch {
            monetizationRepo.observeAllKycAdmin()
                .catch { e -> handleStreamError("allKyc", e) }
                .collect { _allKyc.value = it }
        }
        viewModelScope.launch {
            monetizationRepo.observeAllAuditLogsAdmin()
                .catch { e -> handleStreamError("allAuditLogs", e) }
                .collect { _allAuditLogs.value = it }
        }
        viewModelScope.launch {
            monetizationRepo.observeAllWalletsAdmin()
                .catch { e -> handleStreamError("allWallets", e) }
                .collect { _allWallets.value = it }
        }
        viewModelScope.launch {
            monetizationRepo.observeAllSurveyClaimsAdmin()
                .catch { e -> handleStreamError("allSurveyClaims", e) }
                .collect { _allSurveyClaims.value = it }
        }
    }

    private fun handleStreamError(tag: String, error: Throwable) {
        val ffe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (ffe == null && error is CancellationException) throw error
        Log.w("DeerPlatformVM", "Stream error [$tag]: ${(ffe ?: error).message}")
    }

    private fun emitToast(msg: String) {
        _toast.tryEmit(msg)
    }

    fun clearGiftBurst() {
        _lastGiftBurst.value = null
    }

    // --- SOCIAL POSTS ---
    fun createPost(
        author: UserProfile,
        text: String,
        photoUris: List<String>,
        posterPreset: String,
        hashtagsRaw: String,
        taggedRaw: String,
        visibility: String,
        onDone: () -> Unit = {},
        communityId: String = "",
        communityName: String = "",
        affiliateUrl: String = "",
        whatsappNumber: String = ""
    ) {
        viewModelScope.launch {
            postsRepo.createPost(author, text, photoUris, posterPreset, hashtagsRaw, taggedRaw, visibility, communityId, communityName, affiliateUrl, whatsappNumber)
                .onSuccess {
                    emitToast("Post published!")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not publish post")) }
        }
    }

    fun createCommunityPost(author: UserProfile, space: CommunitySpace, text: String, imageUris: List<Uri>, videoUri: Uri? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val uploaded = imageUris.take(5).map { uri -> CloudflareMediaUploader.upload(uri, "community-post") }
                val uploadedVideo = videoUri?.let { CloudflareMediaUploader.uploadVideo(it) }.orEmpty()
                postsRepo.createPost(
                    author = author,
                    text = text,
                    photoUris = uploaded,
                    posterPreset = "",
                    hashtagsRaw = "",
                    taggedRaw = "",
                    visibility = "public",
                    communityId = space.id,
                    communityName = space.name,
                    videoUri = uploadedVideo
                ).getOrThrow()
            }.onSuccess {
                emitToast(if (space.type == "page") "Published as ${space.name}" else "Group post published")
                onDone()
            }.onFailure { emitToast(friendlyError(it, "Could not publish community post")) }
        }
    }

    fun updatePost(postId: String, text: String, visibility: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            postsRepo.updatePost(postId, text, visibility)
                .onSuccess {
                    emitToast("Post updated")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not update post")) }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            postsRepo.deletePost(postId)
                .onSuccess { emitToast("Post deleted") }
                .onFailure { emitToast(friendlyError(it, "Could not delete post")) }
        }
    }

    fun reactToPost(post: SocialPost, actor: UserProfile, reaction: String) {
        viewModelScope.launch {
            postsRepo.reactToPost(post, actor, reaction)
                .onSuccess { active ->
                    val map = _postReactions.value.toMutableMap()
                    if (active == null) map.remove(post.id) else map[post.id] = active
                    _postReactions.value = map
                }
                .onFailure { emitToast(friendlyError(it, "Could not react")) }
        }
    }

    fun observePostCommentsFor(postId: String?) {
        postCommentsJob?.cancel()
        if (postId.isNullOrBlank()) {
            _activePostComments.value = emptyList()
            return
        }
        postCommentsJob = viewModelScope.launch {
            postsRepo.observePostComments(postId)
                .catch { e -> handleStreamError("postComments", e) }
                .collect { _activePostComments.value = it }
        }
    }

    fun addPostComment(
        post: SocialPost,
        author: UserProfile,
        text: String,
        parentCommentId: String = "",
        attachmentType: String = "none",
        attachmentValue: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            postsRepo.addPostComment(post, author, text, parentCommentId, attachmentType, attachmentValue)
                .onSuccess { onDone() }
                .onFailure { emitToast(friendlyError(it, "Could not post comment")) }
        }
    }

    fun sharePost(post: SocialPost) {
        viewModelScope.launch {
            postsRepo.sharePost(post)
                .onSuccess { emitToast("Post shared!") }
                .onFailure { emitToast(friendlyError(it, "Could not share post")) }
        }
    }

    fun toggleSavePost(post: SocialPost) {
        val saved = post.id in _savedPostIds.value
        val next = !saved
        _savedPostIds.value = if (next) _savedPostIds.value + post.id else _savedPostIds.value - post.id
        viewModelScope.launch {
            postsRepo.toggleSavePost(post, next)
                .onSuccess { emitToast(if (next) "Saved post" else "Removed from saved") }
                .onFailure { emitToast(friendlyError(it, "Could not save post")) }
        }
    }

    fun toggleBlockUser(targetId: String, targetHandle: String) {
        val alreadyBlocked = targetId in blockedIds.value
        viewModelScope.launch {
            val res = if (alreadyBlocked) postsRepo.unblockUser(targetId) else postsRepo.blockUser(targetId, targetHandle)
            res.onSuccess {
                emitToast(if (alreadyBlocked) "Unblocked @$targetHandle" else "Blocked @$targetHandle")
            }.onFailure { emitToast(friendlyError(it, "Could not update block")) }
        }
    }

    fun updateExtendedProfile(
        handle: String,
        displayName: String,
        bio: String,
        accentPreset: String,
        coverPreset: String,
        socialFacebook: String,
        socialInstagram: String,
        socialTikTok: String,
        socialPinterest: String,
        socialWebsite: String,
        socialWhatsapp: String,
        socialSpotify: String,
        socialLinkedIn: String,
        socialX: String,
        shopUrl: String,
        businessProfile: Boolean,
        datingEnabled: Boolean,
        profilePrivacy: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            postsRepo.updateExtendedProfile(
                handle, displayName, bio, accentPreset, coverPreset,
                socialFacebook, socialInstagram, socialTikTok, socialPinterest, socialWebsite, socialWhatsapp, socialSpotify, socialLinkedIn, socialX, shopUrl,
                businessProfile, datingEnabled, profilePrivacy
            ).onSuccess {
                emitToast("Profile updated!")
                onDone()
            }.onFailure { emitToast(friendlyError(it, "Could not update profile")) }
        }
    }

    // --- MONETIZATION & WALLET ---
    fun ensureReferralCode(profile: UserProfile, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val code = monetizationRepo.ensureReferralCode(profile)
            onReady(code)
        }
    }

    fun claimDailyBonus() {
        val bonus = monetizationConfig.value.dailyBonusCoins
        viewModelScope.launch {
            monetizationRepo.claimDailyBonus(bonus)
                .onSuccess { emitToast("+${bonus} coins Daily Bonus claimed!") }
                .onFailure { emitToast(friendlyError(it, "Could not claim daily bonus")) }
        }
    }

    fun redeemReferralCode(self: UserProfile, code: String, allProfiles: List<UserProfile>) {
        val bonus = monetizationConfig.value.referralBonusCoins
        viewModelScope.launch {
            monetizationRepo.redeemReferralCode(self, code, allProfiles, bonus)
                .onSuccess { emitToast("Referral submitted for verification (+${bonus} coins for inviter)") }
                .onFailure { emitToast(friendlyError(it, "Invalid referral code")) }
        }
    }

    fun completeSurvey(task: SurveyTask, answer: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            monetizationRepo.completeSurvey(task, answer)
                .onSuccess {
                    emitToast("Survey submitted. Reward is pending verification.")
                    onResult(true, null)
                }
                .onFailure {
                    val detail = it.message ?: "Could not submit survey."
                    emitToast(friendlyError(it, "Could not submit survey"))
                    onResult(false, detail)
                }
        }
    }

    fun prepareRewardedAd(onResult: (AdRewardSession?, String?) -> Unit) {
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
    }

    fun sendGift(sender: UserProfile, recipientId: String, recipientHandle: String, gift: GiftOption, contextType: String, targetId: String) {
        viewModelScope.launch {
            monetizationRepo.sendVirtualGift(sender, recipientId, recipientHandle, gift, contextType, targetId)
                .onSuccess {
                    _lastGiftBurst.value = gift
                    emitToast("Sent ${gift.emoji} ${gift.name} to @$recipientHandle!")
                }
                .onFailure { emitToast(friendlyError(it, "Could not send gift")) }
        }
    }

    fun subscribeToCreator(subscriber: UserProfile, creator: UserProfile, planName: String, monthlyCoins: Double) {
        viewModelScope.launch {
            monetizationRepo.subscribeToCreator(subscriber, creator, planName, monthlyCoins)
                .onSuccess { emitToast("Subscribed to @${creator.handle} ($planName)") }
                .onFailure { emitToast(friendlyError(it, "Could not subscribe")) }
        }
    }

    fun loadSecureWalletBalance(onResult: (Double?, String?) -> Unit) {
        viewModelScope.launch {
            monetizationRepo.getSecureWalletBalance()
                .onSuccess { onResult(it.balanceCoins, null) }
                .onFailure { val message = friendlyError(it, "Could not load secure wallet balance"); onResult(null, message); emitToast(message) }
        }
    }

    fun requestBankPayout(holder: String, bank: String, branch: String, accountNumber: String, coins: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            monetizationRepo.requestBankPayout(holder, bank, branch, accountNumber, coins)
                .onSuccess {
                    emitToast("Bank withdrawal submitted for finance review")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not submit bank withdrawal")) }
        }
    }

    fun requestPayout(profile: UserProfile, method: String, accountLabel: String, coinsRequested: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            monetizationRepo.requestPayout(profile, method, accountLabel, coinsRequested, myKyc.value)
                .onSuccess {
                    emitToast("Payout request submitted for admin review")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not request payout")) }
        }
    }

    fun submitKyc(
        profile: UserProfile,
        fullName: String,
        phone: String,
        docType: String,
        idLastFour: String,
        country: String,
        selfieConfirmed: Boolean,
        idFrontImage: Uri?,
        idBackImage: Uri?,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.submitKyc(profile, fullName, phone, docType, idLastFour, country, selfieConfirmed, idFrontImage, idBackImage)
                .onSuccess {
                    emitToast("Identity document uploaded. Verification is pending review.")
                    onResult(true)
                }
                .onFailure {
                    emitToast(friendlyError(it, "Could not submit verification"))
                    onResult(false)
                }
        }
    }

    // --- DATING (18+) ---
    fun saveDatingProfile(
        profile: UserProfile,
        age: Long,
        adultConfirmed: Boolean,
        bio: String,
        interestsRaw: String,
        city: String,
        maxDistanceKm: Long,
        locationConsent: Boolean,
        posterPreset: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.saveDatingProfile(profile, age, adultConfirmed, bio, interestsRaw, city, maxDistanceKm, locationConsent, posterPreset)
                .onSuccess {
                    emitToast("18+ Dating profile saved")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not save dating profile")) }
        }
    }

    fun swipeDating(self: UserProfile, target: DatingProfile, like: Boolean, onMatch: (DatingProfile) -> Unit) {
        viewModelScope.launch {
            monetizationRepo.swipeDatingProfile(self, target, like)
                .onSuccess { matched ->
                    if (matched) onMatch(target)
                    else emitToast(if (like) "Liked ${target.displayName}" else "Skipped")
                }
                .onFailure { emitToast(friendlyError(it, "Could not submit swipe")) }
        }
    }

    // --- LIVE ---
    fun startLiveSession(host: UserProfile, title: String, category: String, posterPreset: String, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            monetizationRepo.startLiveSession(host, title, category, posterPreset)
                .onSuccess { id ->
                    emitToast("You're LIVE on Deer!")
                    onStarted(id)
                }
                .onFailure { emitToast(friendlyError(it, "Could not start LIVE")) }
        }
    }

    fun endLiveSession(sessionId: String) {
        viewModelScope.launch {
            monetizationRepo.endLiveSession(sessionId)
                .onSuccess { emitToast("LIVE stream ended") }
                .onFailure { emitToast(friendlyError(it, "Could not end LIVE")) }
        }
    }

    fun observeLiveCommentsFor(sessionId: String?) {
        liveCommentsJob?.cancel()
        if (sessionId.isNullOrBlank()) {
            _activeLiveComments.value = emptyList()
            return
        }
        liveCommentsJob = viewModelScope.launch {
            monetizationRepo.observeLiveComments(sessionId)
                .catch { e -> handleStreamError("liveComments", e) }
                .collect { _activeLiveComments.value = it }
        }
    }

    fun sendLiveComment(sessionId: String, author: UserProfile, text: String, kind: String = "chat") {
        viewModelScope.launch {
            monetizationRepo.sendLiveComment(sessionId, author, text, kind)
                .onFailure { emitToast(friendlyError(it, "Could not send LIVE comment")) }
        }
    }

    // --- ADMIN ACTIONS ---
    fun saveMonetizationConfig(admin: UserProfile, cfg: MonetizationConfig) {
        viewModelScope.launch {
            monetizationRepo.saveMonetizationConfig(admin, cfg)
                .onSuccess { emitToast("Monetization settings saved") }
                .onFailure { emitToast(friendlyError(it, "Admin save failed")) }
        }
    }

    fun saveAdConfig(admin: UserProfile, cfg: AdConfig) {
        viewModelScope.launch {
            monetizationRepo.saveAdConfig(admin, cfg)
                .onSuccess { emitToast("AdMob config saved") }
                .onFailure { emitToast(friendlyError(it, "AdMob save failed")) }
        }
    }

    fun adminCreateSurvey(
        admin: UserProfile, title: String, desc: String, question: String, optionsCsv: String, reward: Double,
        taskType: String = "poll", promotionUrl: String = "", promotionPlatform: String = ""
    ) {
        viewModelScope.launch {
            monetizationRepo.adminCreateSurvey(admin, title, desc, question, optionsCsv, reward, taskType, promotionUrl, promotionPlatform)
                .onSuccess { emitToast(if (taskType == "promotion") "Promotion task published" else "Poll published") }
                .onFailure { emitToast(friendlyError(it, "Could not create survey task")) }
        }
    }

    fun adminReviewSurveyClaim(admin: UserProfile, claim: SurveyClaim, decision: String) {
        viewModelScope.launch {
            monetizationRepo.adminReviewSurveyClaim(admin, claim, decision)
                .onSuccess { emitToast(if (decision == "approved") "Survey approved and coins credited" else "Survey rejected") }
                .onFailure { emitToast(friendlyError(it, "Could not review survey submission")) }
        }
    }

    fun adminAddSticker(admin: UserProfile, label: String, category: String, symbol: String, kind: String) {
        viewModelScope.launch {
            monetizationRepo.adminAddSticker(admin, label, category, symbol, kind)
                .onSuccess { emitToast("Sticker added to pack") }
                .onFailure { emitToast(friendlyError(it, "Could not add sticker")) }
        }
    }

    fun adminReviewPayout(admin: UserProfile, req: PayoutRequest, status: String, note: String) {
        viewModelScope.launch {
            monetizationRepo.adminReviewPayout(admin, req, status, note)
                .onSuccess { emitToast("Payout marked $status") }
                .onFailure { emitToast(friendlyError(it, "Could not update payout")) }
        }
    }

    fun adminReviewKyc(admin: UserProfile, kyc: KycVerification, status: String, note: String) {
        viewModelScope.launch {
            monetizationRepo.adminReviewKyc(admin, kyc, status, note)
                .onSuccess { emitToast("KYC marked $status") }
                .onFailure { emitToast(friendlyError(it, "Could not update KYC")) }
        }
    }

    fun adminToggleMonetizationSuspended(admin: UserProfile, profile: UserProfile) {
        viewModelScope.launch {
            monetizationRepo.adminToggleMonetizationSuspended(admin, profile)
                .onSuccess { emitToast("Monetization status updated") }
                .onFailure { emitToast(friendlyError(it, "Update failed")) }
        }
    }

    fun adminSetPostStatus(postId: String, status: String) {
        viewModelScope.launch {
            postsRepo.adminSetPostStatus(postId, status)
                .onSuccess { emitToast("Post set to $status") }
                .onFailure { emitToast(friendlyError(it, "Could not update post")) }
        }
    }
}
