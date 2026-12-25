package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_BOOTSTRAP_EMAIL = "asampathdk@gmail.com"
val ADMIN_BOOTSTRAP_EMAILS = setOf(ADMIN_BOOTSTRAP_EMAIL, "dkasankasampath@gmail.com")

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val coverImageUrl: String = "",
    val coverPreset: String = "auth_hero",
    val accentPreset: String = "cyan",
    val socialFacebook: String = "",
    val socialInstagram: String = "",
    val socialTikTok: String = "",
    val socialPinterest: String = "",
    val socialWebsite: String = "",
    val socialWhatsapp: String = "",
    val socialSpotify: String = "",
    val socialLinkedIn: String = "",
    val socialX: String = "",
    val shopUrl: String = "",
    val creatorBadge: Boolean = false,
    val businessProfile: Boolean = false,
    val datingEnabled: Boolean = false,
    val profilePrivacy: String = "public",
    val referralCode: String = "",
    val referredBy: String = "",
    val qualifyingViews: Long = 0L,
    val monetizationSuspended: Boolean = false,
    val verified: Boolean = false,
    val accountStatus: String = "active",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunitySpace(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerHandle: String = "",
    val name: String = "",
    val description: String = "",
    val type: String = "group",
    val privacy: String = "public",
    val category: String = "Community",
    val slug: String = "",
    val monetizationEnabled: Boolean = false,
    val monetizationStatus: String = "not_eligible",
    val avatarUrl: String = "",
    val coverImageUrl: String = "",
    val memberCount: Long = 0L,
    val followerCount: Long = 0L,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMembership(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val userId: String = "",
    val role: String = "member",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val lockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val lockedChatIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorHandle: String = "",
    val creatorName: String = "",
    val creatorVerified: Boolean = false,
    val caption: String = "",
    val soundTitle: String = "",
    val category: String = "For You",
    val hashtags: List<String> = emptyList(),
    val mediaUri: String = "",
    val posterPreset: String = "holo_deer",
    val status: String = "active",
    val allowComments: Boolean = true,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoCreatorId: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val text: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    val targetHandle: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantHandles: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorHandle: String = "",
    val kind: String = "like",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceItem(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerHandle: String = "",
    val sellerName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "LUTs",
    val priceCents: Long = 0L,
    val currencyCode: String = "USD",
    val posterPreset: String = "cyber_city",
    val imageUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val location: String = "",
    val contactNumber: String = "",
    val status: String = "active",
    val ordersCount: Long = 0L,
    val stockQuantity: Long = 1L,
    val soldCount: Long = 0L,
    val reservedCount: Long = 0L,
    val lastFulfilledOrderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceOrder(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val buyerId: String = "",
    val buyerHandle: String = "",
    val sellerId: String = "",
    val sellerHandle: String = "",
    val priceCents: Long = 0L,
    val currencyCode: String = "USD",
    val status: String = "requested",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterHandle: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val parentId: String = "",
    val targetLabel: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    val moderatorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val announcement: String = "Welcome to Deer — next-gen vertical video & creator commerce.",
    val uploadsEnabled: Boolean = true,
    val marketplaceEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

fun formatPrice(minorUnits: Long, currencyCode: String = "USD"): String {
    if (minorUnits <= 0L) return "FREE"
    val currency = runCatching { java.util.Currency.getInstance(currencyCode) }.getOrNull()
    val digits = (currency?.defaultFractionDigits ?: 2).coerceIn(0, 3)
    val divisor = Math.pow(10.0, digits.toDouble())
    val amount = minorUnits / divisor
    return "${currency?.currencyCode ?: currencyCode} ${String.format(java.util.Locale.US, "%.${digits}f", amount)}"
}

fun sanitizeHandle(raw: String): String {
    val cleaned = raw.lowercase()
        .replace(Regex("[^a-z0-9_\\.]"), "")
        .take(28)
    return if (cleaned.length >= 2) cleaned else "deer.creator"
}
