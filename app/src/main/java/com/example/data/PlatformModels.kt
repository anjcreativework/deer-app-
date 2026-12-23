package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val authorCreatorBadge: Boolean = false,
    val authorType: String = "profile",
    val authorAvatarUrl: String = "",
    val communityId: String = "",
    val communityName: String = "",
    val text: String = "",
    val photoUris: List<String> = emptyList(),
    val videoUri: String = "",
    val posterPreset: String = "",
    val affiliateUrl: String = "",
    val whatsappNumber: String = "",
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val taggedUsers: List<String> = emptyList(),
    val visibility: String = "public",
    val status: String = "active",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val savedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postAuthorId: String = "",
    val parentCommentId: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val text: String = "",
    val attachmentType: String = "none",
    val attachmentValue: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedId: String = "",
    val blockedHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableCoins: Double = 0.0,
    val pendingCoins: Double = 0.0,
    val totalEarnedCoins: Double = 0.0,
    val referralCoins: Double = 0.0,
    val giftCoins: Double = 0.0,
    val surveyCoins: Double = 0.0,
    val videoCoins: Double = 0.0,
    val liveCoins: Double = 0.0,
    val rewardAdCoins: Double = 0.0,
    val starsBalance: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "bonus",
    val description: String = "",
    val amountCoins: Double = 0.0,
    val status: String = "credited",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerId: String = "",
    val referredUid: String = "",
    val referredHandle: String = "",
    val referralCode: String = "",
    val coinsAwarded: Double = 0.0,
    val status: String = "verified",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SurveyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val rewardCoins: Double = 5.0,
    val active: Boolean = true,
    val taskType: String = "poll",
    val promotionUrl: String = "",
    val promotionPlatform: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SurveyClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surveyId: String = "",
    val answer: String = "",
    val rewardCoins: Double = 0.0,
    val status: String = "pending_review",
    val reviewedBy: String = "",
    val adminNote: String = "",
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FanSubscription(
    @DocumentId val id: String = "",
    val subscriberId: String = "",
    val subscriberHandle: String = "",
    val creatorId: String = "",
    val creatorHandle: String = "",
    val planName: String = "Inner Circle",
    val monthlyCoins: Double = 500.0,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderHandle: String = "",
    val recipientId: String = "",
    val recipientHandle: String = "",
    val giftName: String = "",
    val giftEmoji: String = "",
    val coinsValue: Double = 0.0,
    val contextType: String = "video",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userHandle: String = "",
    val method: String = "paypal",
    val accountLabel: String = "",
    val coinsRequested: Double = 10000.0,
    val usdAmount: Double = 10.0,
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KycVerification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userHandle: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val idDocumentType: String = "passport",
    val idLastFour: String = "",
    val idDocumentUrl: String = "",
    val idDocumentKey: String = "",
    val idBackDocumentUrl: String = "",
    val idBackDocumentKey: String = "",
    val selfieConfirmed: Boolean = false,
    val country: String = "",
    val status: String = "pending",
    val reviewerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DatingProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val adultConfirmed: Boolean = false,
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val city: String = "",
    val maxDistanceKm: Long = 50L,
    val locationConsent: Boolean = false,
    val posterPreset: String = "cyber_city",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DatingMatch(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantHandles: Map<String, String> = emptyMap(),
    val status: String = "matched",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostHandle: String = "",
    val hostName: String = "",
    val title: String = "",
    val category: String = "Chat",
    val posterPreset: String = "holo_deer",
    val giftsEnabled: Boolean = true,
    val starsEnabled: Boolean = true,
    val viewersCount: Long = 1L,
    val totalGiftCoins: Double = 0.0,
    val status: String = "live",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val kind: String = "chat",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StickerItem(
    @DocumentId val id: String = "",
    val label: String = "",
    val category: String = "Cyber",
    val symbol: String = "✦",
    val kind: String = "sticker",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonetizationConfig(
    @DocumentId val id: String = "",
    val monetizationGlobalEnabled: Boolean = true,
    val minFollowersVideo: Long = 1000L,
    val minViewsVideo: Long = 10000L,
    val minFollowersLive: Long = 20L,
    val dailyBonusCoins: Double = 5.0,
    val referralBonusCoins: Double = 8.0,
    val rewardedAdCoins: Double = 1.5,
    val giftsEnabled: Boolean = true,
    val subscriptionsEnabled: Boolean = true,
    val liveBonusesEnabled: Boolean = true,
    val minPayoutCoins: Double = 10000.0,
    val bankTransferEnabled: Boolean = true,
    val paypalEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdConfig(
    @DocumentId val id: String = "",
    val adsEnabled: Boolean = true,
    val bannerEnabled: Boolean = true,
    val nativeFeedEnabled: Boolean = true,
    val interstitialEnabled: Boolean = false,
    val rewardedEnabled: Boolean = true,
    val maxAdsPerHour: Long = 6L,
    val rewardedAdCoins: Double = 1.5,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminHandle: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GiftOption(val id: String, val name: String, val emoji: String, val coins: Double)

val DEFAULT_GIFT_CATALOG = listOf(
    GiftOption("star", "Deer Star", "⭐", 10.0),
    GiftOption("neon", "Neon Antler", "🦌", 50.0),
    GiftOption("bolt", "Cyber Bolt", "⚡", 100.0),
    GiftOption("crown", "Holo Crown", "👑", 250.0),
    GiftOption("rocket", "Orbit Boost", "🚀", 500.0)
)

val DEFAULT_STICKERS = listOf(
    StickerItem(id = "s1", label = "Neon Fire", category = "Reactions", symbol = "🔥", kind = "sticker"),
    StickerItem(id = "s2", label = "Cyber Heart", category = "Reactions", symbol = "💜", kind = "sticker"),
    StickerItem(id = "s3", label = "Deer Pulse", category = "Deer", symbol = "🦌", kind = "sticker"),
    StickerItem(id = "s4", label = "Star Drop", category = "Gifts", symbol = "✨", kind = "gif"),
    StickerItem(id = "s5", label = "Wave Hello", category = "Chat", symbol = "👋", kind = "sticker"),
    StickerItem(id = "s6", label = "Mind Blown", category = "Reactions", symbol = "🤯", kind = "gif"),
    StickerItem(id = "s7", label = "Music Vibe", category = "Music", symbol = "🎧", kind = "gif"),
    StickerItem(id = "s8", label = "Verified Flex", category = "Deer", symbol = "💎", kind = "sticker")
)

fun formatCoins(coins: Double): String {
    return if (coins % 1.0 == 0.0) String.format("%,.0f", coins)
    else String.format("%,.2f", coins)
}

fun coinsToUsd(coins: Double): Double = coins / 1000.0
