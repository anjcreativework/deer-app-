package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommerceAdminRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun observeChats(uid: String): Flow<List<ChatThread>> =
        db.collection("chats")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "chats", uid)
                throw error
            }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "chats/$chatId/messages", uid)
                throw error
            }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "users/$uid/notifications", uid)
                throw error
            }

    fun observeMarketplace(): Flow<List<MarketplaceItem>> =
        db.collection("marketplace_items")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(MarketplaceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "marketplace_items", auth.currentUser?.uid)
                throw error
            }

    fun observeBuyerOrders(uid: String): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .whereEqualTo("buyerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "orders", uid)
                throw error
            }

    fun observeSellerOrders(uid: String): Flow<List<MarketplaceOrder>> =
        db.collection("orders").whereEqualTo("sellerId", uid).snapshots()
            .map { snap ->
                snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "seller_orders", uid)
                throw error
            }

    suspend fun fulfillOrder(order: MarketplaceOrder): Result<Unit> = runWrite(OperationType.UPDATE, "orders/${order.id}") {
        val uid = requireUserId()
        val orderRef = db.collection("orders").document(order.id)
        val itemRef = db.collection("marketplace_items").document(order.itemId)
        db.runTransaction { transaction ->
            val orderSnap = transaction.get(orderRef)
            val itemSnap = transaction.get(itemRef)
            require(orderSnap.exists() && orderSnap.getString("sellerId") == uid) { "Only the seller can complete this order." }
            require(orderSnap.getString("status") == "requested") { "This order has already been processed." }
            require(itemSnap.exists()) { "The product listing no longer exists." }
            val reserved = itemSnap.getLong("reservedCount") ?: 0L
            val sold = itemSnap.getLong("soldCount") ?: 0L
            val quantity = itemSnap.getLong("stockQuantity") ?: 1L
            require(reserved > 0L && sold < quantity) { "No reserved stock is available for this order." }
            transaction.update(orderRef, mapOf("status" to "fulfilled", "updatedAt" to FieldValue.serverTimestamp()))
            transaction.update(itemRef, mapOf(
                "reservedCount" to reserved - 1L,
                "soldCount" to sold + 1L,
                "lastFulfilledOrderId" to order.id,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        }.await()
    }

    fun observeMyReports(uid: String): Flow<List<ModerationReport>> =
        db.collection("reports")
            .whereEqualTo("reporterId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "reports", uid)
                throw error
            }

    fun observeAllReportsForAdmin(): Flow<List<ModerationReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "reports", auth.currentUser?.uid)
                throw error
            }

    fun observeAllProfilesForAdmin(): Flow<List<UserProfile>> =
        db.collection("user_profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "user_profiles", auth.currentUser?.uid)
                throw error
            }

    fun observeAllVideosForAdmin(): Flow<List<VideoPost>> =
        db.collection("videos")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logError(error, OperationType.LIST, "videos", auth.currentUser?.uid)
                throw error
            }

    fun observePlatformConfig(): Flow<PlatformConfig> =
        db.collection("platform_config").document("main")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) PlatformConfig()
                else snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: PlatformConfig()
            }
            .catch { error ->
                logError(error, OperationType.GET, "platform_config/main", auth.currentUser?.uid)
                throw error
            }

    suspend fun openOrCreateChat(
        selfProfile: UserProfile,
        otherProfile: UserProfile
    ): Result<String> = runWrite(OperationType.CREATE, "chats") {
        val uid = requireUserId()
        require(uid != otherProfile.userId) { "Cannot message yourself" }
        val sorted = listOf(uid, otherProfile.userId).sorted()
        val chatId = "c_${sorted[0].take(20)}_${sorted[1].take(20)}"
        val ref = db.collection("chats").document(chatId)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val payload = mapOf(
                "memberUids" to sorted,
                "participantNames" to mapOf(
                    uid to selfProfile.displayName.ifBlank { "Deer User" },
                    otherProfile.userId to otherProfile.displayName.ifBlank { "Deer User" }
                ),
                "participantHandles" to mapOf(
                    uid to selfProfile.handle.ifBlank { "deer.user" },
                    otherProfile.userId to otherProfile.handle.ifBlank { "deer.user" }
                ),
                "lastMessageText" to "Conversation started",
                "lastSenderId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        }
        chatId
    }

    suspend fun sendMessage(
        chat: ChatThread,
        senderProfile: UserProfile,
        text: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "chats/${chat.id}/messages") {
        val uid = requireUserId()
        val clean = text.trim().take(1000)
        require(clean.isNotEmpty()) { "Message cannot be empty" }
        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val chatRef = db.collection("chats").document(chat.id)
        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "chatId" to chat.id,
                "memberUids" to chat.memberUids,
                "senderId" to uid,
                "text" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            chatRef,
            mapOf(
                "lastMessageText" to clean.take(300),
                "lastSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val recipientId = chat.memberUids.firstOrNull { it != uid }
        if (recipientId != null) {
            val notifRef = db.collection("users").document(recipientId)
                .collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to uid,
                    "actorHandle" to senderProfile.handle.ifBlank { "deer.user" },
                    "kind" to "message",
                    "title" to "New direct message",
                    "body" to "@${senderProfile.handle}: ${clean.take(80)}",
                    "targetId" to chat.id,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/notifications") {
            val uid = requireUserId()
            val unread = notifications.filter { !it.seen }.take(40)
            if (unread.isEmpty()) return@runWrite
            val batch = db.batch()
            unread.forEach { n ->
                val ref = db.collection("users").document(uid).collection("notifications").document(n.id)
                batch.update(ref, mapOf("seen" to true))
            }
            batch.commit().await()
        }

    suspend fun createMarketplaceItem(
        seller: UserProfile,
        title: String,
        description: String,
        category: String,
        priceAmount: Double,
        currencyCode: String,
        posterPreset: String,
        imageUris: List<Uri>,
        location: String,
        contactNumber: String,
        stockQuantity: Long = 1L
    ): Result<String> = runWrite(OperationType.CREATE, "marketplace_items") {
        val uid = requireUserId()
        val cleanTitle = title.trim().take(80)
        val cleanDesc = description.trim().take(500)
        require(cleanTitle.length >= 2) { "Title must be at least 2 characters" }
        require(cleanDesc.length >= 4) { "Description must be at least 4 characters" }
        require(stockQuantity in 1L..1_000_000L) { "Quantity must be between 1 and 1,000,000." }
        val cleanCurrency = runCatching { java.util.Currency.getInstance(currencyCode.uppercase()).currencyCode }.getOrElse { "LKR" }
        val fractionDigits = java.util.Currency.getInstance(cleanCurrency).defaultFractionDigits.coerceIn(0, 3)
        val minorUnits = (priceAmount * Math.pow(10.0, fractionDigits.toDouble())).toLong().coerceIn(0L, 10_000_000_000L)
        require(imageUris.size <= 5) { "Upload up to 5 product photos." }
        val imageUrls = imageUris.take(5).map { uri -> CloudflareMediaUploader.upload(uri, "marketplace") }
        val imageUrl = imageUrls.firstOrNull().orEmpty()
        val cleanLocation = location.trim().take(100)
        val cleanContact = contactNumber.filter { it.isDigit() || it == '+' }.take(20)
        val ref = db.collection("marketplace_items").document()
        ref.set(
            mapOf(
                "sellerId" to uid,
                "sellerHandle" to seller.handle.ifBlank { "deer.creator" },
                "sellerName" to seller.displayName.ifBlank { "Deer Creator" },
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.trim().ifBlank { "LUTs" }.take(30),
                "priceCents" to minorUnits,
                "currencyCode" to cleanCurrency,
                "posterPreset" to posterPreset,
                "imageUrl" to imageUrl,
                "imageUrls" to imageUrls,
                "location" to cleanLocation,
                "contactNumber" to cleanContact,
                "status" to "active",
                "ordersCount" to 0L,
                "stockQuantity" to stockQuantity,
                "soldCount" to 0L,
                "reservedCount" to 0L,
                "lastFulfilledOrderId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun placeOrder(item: MarketplaceItem, buyer: UserProfile): Result<Unit> =
        runWrite(OperationType.CREATE, "orders") {
            val uid = requireUserId()
            val orderRef = db.collection("orders").document()
            val itemRef = db.collection("marketplace_items").document(item.id)
            val batch = db.batch()
            batch.set(
                orderRef,
                mapOf(
                    "itemId" to item.id,
                    "itemTitle" to item.title.take(80),
                    "buyerId" to uid,
                    "buyerHandle" to buyer.handle.ifBlank { "deer.user" },
                    "sellerId" to item.sellerId,
                    "sellerHandle" to item.sellerHandle.ifBlank { "deer.creator" },
                    "priceCents" to item.priceCents,
                    "currencyCode" to item.currencyCode,
                    "status" to "requested",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                itemRef,
                mapOf(
                    "ordersCount" to (item.ordersCount + 1L),
                    "reservedCount" to (item.reservedCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (item.sellerId != uid) {
                val notifRef = db.collection("users").document(item.sellerId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to item.sellerId,
                        "actorId" to uid,
                        "actorHandle" to buyer.handle.ifBlank { "deer.user" },
                        "kind" to "order",
                        "title" to "New marketplace order",
                        "body" to "@${buyer.handle} requested ${item.title}",
                        "targetId" to item.id,
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun submitReport(
        reporter: UserProfile,
        targetType: String,
        targetId: String,
        parentId: String?,
        targetLabel: String,
        reason: String,
        details: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        val ref = db.collection("reports").document()
        val payload = buildMap<String, Any> {
            put("reporterId", uid)
            put("reporterHandle", reporter.handle.ifBlank { "deer.user" })
            put("targetType", targetType)
            put("targetId", targetId.take(128))
            if (!parentId.isNullOrBlank()) put("parentId", parentId.take(128))
            put("targetLabel", targetLabel.ifBlank { "Reported content" }.take(120))
            put("reason", reason.ifBlank { "Other" }.take(60))
            val cleanDetails = details.trim().take(400)
            if (cleanDetails.isNotEmpty()) put("details", cleanDetails)
            put("status", "pending")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        ref.set(payload).await()
    }

    suspend fun moderateReport(
        report: ModerationReport,
        decision: String,
        note: String,
        removeContent: Boolean
    ): Result<Unit> = runWrite(OperationType.UPDATE, "reports/${report.id}") {
        requireUserId()
        val batch = db.batch()
        val reportRef = db.collection("reports").document(report.id)
        batch.update(
            reportRef,
            mapOf(
                "status" to decision,
                "moderatorNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (removeContent) {
            when (report.targetType) {
                "video" -> {
                    val vRef = db.collection("videos").document(report.targetId)
                    batch.update(vRef, mapOf("status" to "removed", "updatedAt" to FieldValue.serverTimestamp()))
                }
                "listing" -> {
                    val lRef = db.collection("marketplace_items").document(report.targetId)
                    batch.update(lRef, mapOf("status" to "removed", "updatedAt" to FieldValue.serverTimestamp()))
                }
                "user" -> {
                    val uRef = db.collection("user_profiles").document(report.targetId)
                    batch.update(uRef, mapOf("accountStatus" to "suspended", "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
        }
        batch.commit().await()
    }

    suspend fun adminSetUserStatus(targetUid: String, status: String, verified: Boolean): Result<Unit> =
        runWrite(OperationType.UPDATE, "user_profiles/$targetUid") {
            requireUserId()
            db.collection("user_profiles").document(targetUid).update(
                mapOf(
                    "accountStatus" to status,
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminSetVideoStatus(videoId: String, status: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun savePlatformConfig(
        announcement: String,
        uploadsEnabled: Boolean,
        marketplaceEnabled: Boolean,
        maintenanceMode: Boolean
    ): Result<Unit> = runWrite(OperationType.WRITE, "platform_config/main") {
        requireUserId()
        db.collection("platform_config").document("main").set(
            mapOf(
                "announcement" to announcement.trim().take(240),
                "uploadsEnabled" to uploadsEnabled,
                "marketplaceEnabled" to marketplaceEnabled,
                "maintenanceMode" to maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun <T> runWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun logError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String?
    ) {
        val ffe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (ffe == null && error is CancellationException) return
        val ex = ffe ?: (error as? Exception)
        if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(ex, op, path)
        }
    }
}
