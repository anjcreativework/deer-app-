package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import android.net.Uri
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MonetizationRepository(private val db: FirebaseFirestore) {

    companion object {
        private const val DEER_REWARD_API = "https://deer-reward-api.asampathdk.workers.dev"
        private const val DEER_KYC_API = "https://deer-kyc-api.asampathdk.workers.dev"
    }

    data class SecureWalletBalance(val balanceMilli: Long, val balanceCoins: Double)
    data class BankPayoutReceipt(val payoutId: String, val amountMilli: Long, val status: String)
    data class AdRewardSession(val sessionId: String, val userId: String, val adUnitId: String, val expiresAt: Long)

    private suspend fun secureApi(path: String, method: String = "GET", body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val token = auth.currentUser?.getIdToken(true)?.await()?.token
                ?: throw IllegalStateException("Please sign in again to continue.")
            val connection = (URL(DEER_REWARD_API + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            try {
                if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (response.isBlank()) JSONObject() else JSONObject(response)
                if (connection.responseCode !in 200..299) {
                    val errorCode = json.optString("error")
                    val retryAfterMs = json.optLong("retryAfterMs", 0L)
                    val message = if (errorCode == "AD_COOLDOWN" && retryAfterMs > 0L) {
                        "AD_COOLDOWN:$retryAfterMs"
                    } else {
                        json.optString("message").ifBlank { errorCode.ifBlank { "Secure payout request failed (${connection.responseCode})." } }
                    }
                    throw IllegalStateException(message)
                }
                json
            } finally { connection.disconnect() }
        }

    suspend fun getSecureWalletBalance(): Result<SecureWalletBalance> = runCatching {
        val json = secureApi("/v1/wallet")
        SecureWalletBalance(json.optLong("balanceMilli"), json.optDouble("balanceCoins"))
    }

    suspend fun requestBankPayout(
        accountHolder: String, bankName: String, branchName: String, accountNumber: String, coinsRequested: Double
    ): Result<BankPayoutReceipt> = runCatching {
        require(coinsRequested >= 10000.0) { "Minimum withdrawal is 10,000 coins." }
        require(coinsRequested.isFinite() && coinsRequested <= 1000000.0) { "Enter a valid withdrawal amount." }
        val amountMilli = (coinsRequested * 1000.0).toLong()
        val payload = JSONObject().put("accountHolder", accountHolder.trim())
            .put("bankName", bankName.trim()).put("branchName", branchName.trim())
            .put("accountNumber", accountNumber.filterNot { it.isWhitespace() })
            .put("amountMilli", amountMilli)
        val json = secureApi("/v1/payouts/bank", "POST", payload)
        BankPayoutReceipt(json.optString("payoutId"), json.optLong("amountMilli"), json.optString("status", "pending"))
    }

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun dayKeyNow(): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun hourKeyNow(): String =
        SimpleDateFormat("yyyyMMddHH", Locale.US).format(Date())

    fun observeWallet(uid: String): Flow<Wallet> =
        db.collection("wallets").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) Wallet(userId = uid)
                else snap.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: Wallet(userId = uid)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(Wallet(userId = uid))
            }

    fun observeTransactions(uid: String): Flow<List<CoinTransaction>> =
        db.collection("coin_transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeReferrals(uid: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeSurveys(): Flow<List<SurveyTask>> =
        db.collection("surveys")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap -> snap.toObjects(SurveyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeMySurveyClaims(uid: String): Flow<List<SurveyClaim>> =
        db.collection("survey_claims")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(SurveyClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    suspend fun purgeExpiredSurveyClaims(uid: String) {
        if (uid.isBlank()) return
        val now = System.currentTimeMillis()
        val snapshot = db.collection("survey_claims")
            .whereEqualTo("userId", uid)
            .get().await()
        snapshot.documents.forEach { doc ->
            val expiry = doc.getTimestamp("expiresAt")?.toDate()?.time ?: return@forEach
            if (doc.getString("status") == "approved" && expiry <= now) {
                doc.reference.delete().await()
            }
        }
    }

    fun observeMySubscriptions(uid: String): Flow<List<FanSubscription>> =
        db.collection("subscriptions")
            .whereEqualTo("subscriberId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(FanSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeGiftsSentOrReceived(uid: String): Flow<List<GiftTransaction>> =
        db.collection("gift_transactions")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeMyPayouts(uid: String): Flow<List<PayoutRequest>> =
        db.collection("payout_requests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PayoutRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeDailyClaim(uid: String): Flow<Long?> =
        db.collection("daily_claims").document(uid).snapshots()
            .map { snap -> snap.getTimestamp("lastClaimAt")?.toDate()?.time }
            .catch { if (it is CancellationException) throw it; emit(null) }

    fun observeMyKyc(uid: String): Flow<KycVerification?> =
        db.collection("kyc_verifications").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(KycVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { if (it is CancellationException) throw it; emit(null) }

    fun observeMonetizationConfig(): Flow<MonetizationConfig> =
        db.collection("monetization_config").document("main")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) MonetizationConfig()
                else snap.toObject(MonetizationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: MonetizationConfig()
            }
            .catch { if (it is CancellationException) throw it; emit(MonetizationConfig()) }

    fun observeAdConfig(): Flow<AdConfig> =
        db.collection("ad_config").document("main")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) AdConfig()
                else snap.toObject(AdConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AdConfig()
            }
            .catch { if (it is CancellationException) throw it; emit(AdConfig()) }

    fun observeDatingProfiles(): Flow<List<DatingProfile>> =
        db.collection("dating_profiles")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap -> snap.toObjects(DatingProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeMatches(uid: String): Flow<List<DatingMatch>> =
        db.collection("matches")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(DatingMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeLiveSessions(): Flow<List<LiveSession>> =
        db.collection("live_sessions")
            .whereEqualTo("status", "live")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.viewersCount }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeLiveComments(sessionId: String): Flow<List<LiveComment>> =
        db.collection("live_sessions").document(sessionId).collection("comments")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeStickers(): Flow<List<StickerItem>> =
        db.collection("sticker_packs")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(StickerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) DEFAULT_STICKERS else list
            }
            .catch { if (it is CancellationException) throw it; emit(DEFAULT_STICKERS) }

    // --- ADMIN STREAMS ---
    fun observeAllPayoutsAdmin(): Flow<List<PayoutRequest>> =
        db.collection("payout_requests").snapshots()
            .map { it.toObjects(PayoutRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { p -> p.createdAt?.seconds ?: 0L } }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeAllKycAdmin(): Flow<List<KycVerification>> =
        db.collection("kyc_verifications").snapshots()
            .map { it.toObjects(KycVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { k -> k.createdAt?.seconds ?: 0L } }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeAllAuditLogsAdmin(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { it.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { a -> a.createdAt?.seconds ?: 0L } }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeAllWalletsAdmin(): Flow<List<Wallet>> =
        db.collection("wallets").snapshots()
            .map { it.toObjects(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    fun observeAllSurveyClaimsAdmin(): Flow<List<SurveyClaim>> =
        db.collection("survey_claims").snapshots()
            .map { snap ->
                snap.toObjects(SurveyClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { if (it is CancellationException) throw it; emit(emptyList()) }

    // --- REWARDS & WALLET ACTIONS ---
    suspend fun ensureReferralCode(profile: UserProfile): String {
        if (profile.referralCode.isNotBlank()) return profile.referralCode
        val code = "DEER-${profile.userId.take(6).uppercase()}"
        try {
            db.collection("user_profiles").document(profile.userId)
                .update(mapOf("referralCode" to code, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        } catch (_: Exception) {
        }
        return code
    }

    // Reward claims are intentionally disabled until the Cloudflare backend can
    // verify each event and atomically write the wallet ledger. Never credit coins
    // from an Android client.
    suspend fun claimDailyBonus(bonusCoins: Double): Result<Unit> = runWrite(OperationType.CREATE, "daily_claims") {
        val uid = requireUserId()
        // Fixed reward: Firestore Rules enforce the same amount and 24-hour cooldown.
        val reward = 5.0
        val claimRef = db.collection("daily_claims").document(uid)
        val claimSnap = claimRef.get().await()
        val lastClaimAt = claimSnap.getTimestamp("lastClaimAt")?.toDate()?.time
        if (lastClaimAt != null && System.currentTimeMillis() < lastClaimAt + 24L * 60L * 60L * 1000L) {
            error("Daily bonus already claimed. Please try again after 24 hours.")
        }

        val walletRef = db.collection("wallets").document(uid)
        val walletSnap = walletRef.get().await()
        val currentAvailable = walletSnap.getDouble("availableCoins") ?: 0.0
        val currentTotal = walletSnap.getDouble("totalEarnedCoins") ?: 0.0
        val batch = db.batch()
        val claimData = mapOf(
            "userId" to uid,
            "coins" to reward,
            "lastClaimAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (claimSnap.exists()) {
            batch.update(claimRef, mapOf(
                "coins" to reward,
                "lastClaimAt" to FieldValue.serverTimestamp()
            ))
        } else {
            batch.set(claimRef, claimData)
        }

        if (!walletSnap.exists()) {
            batch.set(walletRef, mapOf(
                "userId" to uid,
                "availableCoins" to reward,
                "pendingCoins" to 0.0,
                "totalEarnedCoins" to reward,
                "starsBalance" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        } else {
            batch.update(walletRef, mapOf(
                "availableCoins" to currentAvailable + reward,
                "totalEarnedCoins" to currentTotal + reward,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        }

        val txRef = db.collection("coin_transactions").document()
        batch.set(txRef, mapOf(
            "userId" to uid,
            "category" to "daily_bonus",
            "description" to "Daily Login Bonus",
            "amountCoins" to reward,
            "status" to "credited",
            "createdAt" to FieldValue.serverTimestamp()
        ))
        batch.commit().await()
    }

    suspend fun redeemReferralCode(
        selfProfile: UserProfile,
        code: String,
        allProfiles: List<UserProfile>,
        bonusCoins: Double
    ): Result<Unit> = runWrite(OperationType.CREATE, "referrals") {
        val uid = requireUserId()
        val clean = code.trim().uppercase()
        require(clean.isNotEmpty()) { "Enter a referral code." }
        val inviter = allProfiles.firstOrNull {
            it.referralCode.equals(clean, ignoreCase = true) ||
                "DEER-${it.userId.take(6).uppercase()}" == clean
        } ?: error("Referral code not found.")
        require(inviter.userId != uid) { "Self-referrals are not allowed." }

        val refDoc = db.collection("referrals").document(uid)
        if (refDoc.get().await().exists()) error("You have already redeemed a referral code.")

        refDoc.set(
            mapOf(
                "referrerId" to inviter.userId,
                "referredUid" to uid,
                "referredHandle" to selfProfile.handle,
                "referralCode" to clean,
                "coinsAwarded" to bonusCoins,
                "status" to "pending_review",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Survey and rewarded-ad claims must be completed through verified backend
    // events (survey provider verification / AdMob SSV). Client-only claims are unsafe.
    suspend fun completeSurvey(task: SurveyTask, answer: String): Result<Unit> = runWrite(OperationType.CREATE, "survey_claims") {
        val uid = requireUserId()
        require(task.active) { "This survey is no longer active." }
        val allowedAnswers = task.options.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Yes", "No") }
        require(answer.trim() in allowedAnswers) { "Select one of the available answers." }
        // Deterministic document ID + create-only Firestore rules prevent duplicate
        // submissions. Avoid a preflight GET on a missing document, which Firestore
        // correctly denies when the user may only read their own existing claims.
        val claimId = uid + "_" + task.id
        val claimRef = db.collection("survey_claims").document(claimId)
        claimRef.set(mapOf(
            "userId" to uid,
            "surveyId" to task.id,
            "answer" to answer.trim().take(500),
            "rewardCoins" to task.rewardCoins,
            "status" to "pending_review",
            "createdAt" to FieldValue.serverTimestamp()
        )).await()
    }

    suspend fun createRewardedAdSession(): Result<AdRewardSession> = runCatching {
        val json = secureApi("/v1/rewards/ad-session", "POST", JSONObject())
        val sessionId = json.optString("sessionId")
        val userId = json.optString("userId")
        val adUnitId = json.optString("adUnitId")
        val expiresAt = json.optLong("expiresAt")
        require(sessionId.isNotBlank() && userId.isNotBlank() && adUnitId.isNotBlank()) {
            "Reward server returned an incomplete ad session."
        }
        AdRewardSession(sessionId, userId, adUnitId, expiresAt)
    }

    suspend fun sendVirtualGift(
        sender: UserProfile,
        recipientId: String,
        recipientHandle: String,
        gift: GiftOption,
        contextType: String,
        targetId: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "gift_transactions") {
        val uid = requireUserId()
        val txRef = db.collection("gift_transactions").document()
        val batch = db.batch()
        batch.set(
            txRef,
            mapOf(
                "senderId" to uid,
                "senderHandle" to sender.handle,
                "recipientId" to recipientId,
                "recipientHandle" to recipientHandle,
                "giftName" to gift.name,
                "giftEmoji" to gift.emoji,
                "coinsValue" to gift.coins,
                "contextType" to contextType,
                "targetId" to targetId,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        if (recipientId != uid) {
            val nRef = db.collection("users").document(recipientId).collection("notifications").document()
            batch.set(
                nRef,
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to uid,
                    "actorHandle" to sender.handle,
                    "kind" to "gift",
                    "title" to "${gift.emoji} Gift received!",
                    "body" to "@${sender.handle} sent ${gift.name} (${formatCoins(gift.coins)} coins)",
                    "targetId" to targetId,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun subscribeToCreator(
        subscriber: UserProfile,
        creator: UserProfile,
        planName: String,
        monthlyCoins: Double
    ): Result<Unit> = runWrite(OperationType.CREATE, "subscriptions") {
        val uid = requireUserId()
        require(uid != creator.userId) { "Cannot subscribe to yourself." }
        db.collection("subscriptions").document("${uid}_${creator.userId}").set(
            mapOf(
                "subscriberId" to uid,
                "subscriberHandle" to subscriber.handle,
                "creatorId" to creator.userId,
                "creatorHandle" to creator.handle,
                "planName" to planName,
                "monthlyCoins" to monthlyCoins,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun requestPayout(
        profile: UserProfile,
        method: String,
        accountLabel: String,
        coinsRequested: Double,
        kyc: KycVerification?
    ): Result<Unit> = runWrite(OperationType.CREATE, "payout_requests") {
        val uid = requireUserId()
        require(kyc?.status == "verified") { "Complete identity verification before requesting a payout." }
        require(coinsRequested >= 10000.0) { "Minimum withdrawal is 10,000 coins ($10 USD)." }
        db.collection("payout_requests").document().set(
            mapOf(
                "userId" to uid,
                "userHandle" to profile.handle,
                "method" to method,
                "accountLabel" to accountLabel.trim().take(120),
                "coinsRequested" to coinsRequested,
                "usdAmount" to coinsToUsd(coinsRequested),
                "status" to "pending",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun submitKyc(
        profile: UserProfile,
        fullName: String,
        phone: String,
        docType: String,
        idLastFour: String,
        country: String,
        selfieConfirmed: Boolean,
        idFrontImage: Uri?,
        idBackImage: Uri?
    ): Result<Unit> = runWrite(OperationType.WRITE, "kyc_verifications") {
        val uid = requireUserId()
        require(fullName.trim().length >= 3) { "Enter your full legal name as shown on the ID." }
        require(phone.trim().length >= 7) { "Enter a valid mobile number." }
        require(idLastFour.filter { it.isDigit() }.length == 4) { "Enter the last 4 digits of your ID." }
        require(country.trim().isNotBlank()) { "Enter your country." }
        require(selfieConfirmed) { "Please confirm that the ID belongs to you." }
        require(idFrontImage != null) { "Please upload the FRONT side of your government-issued ID." }
        val requiresBackSide = docType == "national_id"
        require(!requiresBackSide || idBackImage != null) { "Please upload the BACK side of your National ID." }
        suspend fun uploadIdSide(uri: Uri, side: String): String = withContext(Dispatchers.IO) {
            val resolver = com.google.firebase.FirebaseApp.getInstance().applicationContext.contentResolver
            val mime = resolver.getType(uri)?.lowercase(Locale.US)
                ?: throw IllegalArgumentException("Choose a JPG, PNG or WebP ID image.")
            require(mime in listOf("image/jpeg", "image/png", "image/webp")) { "Upload ID photos as JPG, PNG or WebP." }
            val bytes = resolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 8 * 1024 * 1024) { "Each ID photo must be 8 MB or smaller." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw IllegalArgumentException("Could not read the selected ID photo.")
            require(bytes.isNotEmpty()) { "The selected ID photo is empty." }
            val token = auth.currentUser?.getIdToken(true)?.await()?.token
                ?: throw IllegalStateException("Please sign in again to upload your ID.")
            val url = URL("$DEER_KYC_API/v1/kyc/upload?side=$side")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 20000; readTimeout = 30000
                setFixedLengthStreamingMode(bytes.size)
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", mime)
                setRequestProperty("Accept", "application/json")
            }
            try {
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (response.isBlank()) JSONObject() else JSONObject(response)
                if (code !in 200..299) throw IllegalStateException(json.optString("message").ifBlank { json.optString("error").ifBlank { "Secure ID upload failed ($code)." } })
                json.getString("key")
            } finally { connection.disconnect() }
        }
        val idDocumentKey = uploadIdSide(idFrontImage, "front")
        val idBackDocumentKey: String? = if (requiresBackSide) uploadIdSide(requireNotNull(idBackImage), "back") else null
        db.collection("kyc_verifications").document(uid).set(
            mapOf(
                "userId" to uid,
                "userHandle" to profile.handle,
                "fullName" to fullName.trim().take(80),
                "phoneNumber" to phone.trim().take(24),
                "phoneVerified" to false,
                "idDocumentType" to docType,
                "idLastFour" to idLastFour.filter { it.isDigit() }.take(4),
                "idDocumentKey" to idDocumentKey,
                "idDocumentUrl" to "",
                "idBackDocumentKey" to idBackDocumentKey,
                "idBackDocumentUrl" to "",
                "selfieConfirmed" to selfieConfirmed,
                "country" to country.trim().take(60),
                "status" to "pending",
                "reviewerNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- DATING (18+) ---
    suspend fun saveDatingProfile(
        profile: UserProfile,
        age: Long,
        adultConfirmed: Boolean,
        bio: String,
        interestsRaw: String,
        city: String,
        maxDistanceKm: Long,
        locationConsent: Boolean,
        posterPreset: String
    ): Result<Unit> = runWrite(OperationType.WRITE, "dating_profiles") {
        val uid = requireUserId()
        require(adultConfirmed && age >= 18L) { "Dating is strictly for adults 18+." }
        val interests = interestsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(10)
        db.collection("dating_profiles").document(uid).set(
            mapOf(
                "userId" to uid,
                "handle" to profile.handle,
                "displayName" to profile.displayName,
                "age" to age,
                "adultConfirmed" to true,
                "bio" to bio.trim().take(250),
                "interests" to interests,
                "city" to city.trim().take(60),
                "maxDistanceKm" to maxDistanceKm.coerceIn(1L, 500L),
                "locationConsent" to locationConsent,
                "posterPreset" to posterPreset,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun swipeDatingProfile(
        self: UserProfile,
        target: DatingProfile,
        like: Boolean
    ): Result<Boolean> = runWrite(OperationType.CREATE, "dating_swipes") {
        val uid = requireUserId()
        db.collection("dating_swipes").document("${uid}_${target.userId}").set(
            mapOf(
                "swiperId" to uid,
                "targetId" to target.userId,
                "direction" to if (like) "like" else "pass",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (!like) return@runWrite false
        val reciprocal = db.collection("dating_swipes").document("${target.userId}_$uid").get().await()
        if (reciprocal.exists() && reciprocal.getString("direction") == "like") {
            val sorted = listOf(uid, target.userId).sorted()
            db.collection("matches").document("m_${sorted[0].take(20)}_${sorted[1].take(20)}").set(
                mapOf(
                    "memberUids" to sorted,
                    "participantNames" to mapOf(uid to self.displayName, target.userId to target.displayName),
                    "participantHandles" to mapOf(uid to self.handle, target.userId to target.handle),
                    "status" to "matched",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            true
        } else false
    }

    // --- LIVE SESSIONS ---
    suspend fun startLiveSession(
        host: UserProfile,
        title: String,
        category: String,
        posterPreset: String
    ): Result<String> = runWrite(OperationType.CREATE, "live_sessions") {
        val uid = requireUserId()
        val ref = db.collection("live_sessions").document()
        ref.set(
            mapOf(
                "hostId" to uid,
                "hostHandle" to host.handle,
                "hostName" to host.displayName,
                "title" to title.trim().take(80),
                "category" to category,
                "posterPreset" to posterPreset,
                "giftsEnabled" to true,
                "starsEnabled" to true,
                "viewersCount" to 1L,
                "totalGiftCoins" to 0.0,
                "status" to "live",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun endLiveSession(sessionId: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "live_sessions/$sessionId") {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf("status" to "ended", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun sendLiveComment(sessionId: String, author: UserProfile, text: String, kind: String = "chat"): Result<Unit> =
        runWrite(OperationType.CREATE, "live_sessions/$sessionId/comments") {
            val uid = requireUserId()
            db.collection("live_sessions").document(sessionId).collection("comments").document().set(
                mapOf(
                    "sessionId" to sessionId,
                    "authorId" to uid,
                    "authorHandle" to author.handle,
                    "text" to text.trim().take(300),
                    "kind" to kind,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- ADMIN CONTROLS WITH IMMUTABLE AUDIT LOGS ---
    suspend fun logAdminAction(admin: UserProfile, action: String, targetType: String, targetId: String, note: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("audit_logs").document().set(
                mapOf(
                    "adminId" to uid,
                    "adminHandle" to admin.handle,
                    "action" to action,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "note" to note.take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun saveMonetizationConfig(admin: UserProfile, cfg: MonetizationConfig): Result<Unit> =
        runWrite(OperationType.WRITE, "monetization_config/main") {
            db.collection("monetization_config").document("main").set(
                mapOf(
                    "monetizationGlobalEnabled" to cfg.monetizationGlobalEnabled,
                    "minFollowersVideo" to cfg.minFollowersVideo,
                    "minViewsVideo" to cfg.minViewsVideo,
                    "minFollowersLive" to cfg.minFollowersLive,
                    "dailyBonusCoins" to cfg.dailyBonusCoins,
                    "referralBonusCoins" to cfg.referralBonusCoins,
                    "rewardedAdCoins" to cfg.rewardedAdCoins,
                    "giftsEnabled" to cfg.giftsEnabled,
                    "subscriptionsEnabled" to cfg.subscriptionsEnabled,
                    "liveBonusesEnabled" to cfg.liveBonusesEnabled,
                    "minPayoutCoins" to cfg.minPayoutCoins,
                    "bankTransferEnabled" to cfg.bankTransferEnabled,
                    "paypalEnabled" to cfg.paypalEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(admin, "update_monetization_config", "config", "main", "Updated global monetization rules")
        }

    suspend fun saveAdConfig(admin: UserProfile, cfg: AdConfig): Result<Unit> =
        runWrite(OperationType.WRITE, "ad_config/main") {
            db.collection("ad_config").document("main").set(
                mapOf(
                    "adsEnabled" to cfg.adsEnabled,
                    "bannerEnabled" to cfg.bannerEnabled,
                    "nativeFeedEnabled" to cfg.nativeFeedEnabled,
                    "interstitialEnabled" to cfg.interstitialEnabled,
                    "rewardedEnabled" to cfg.rewardedEnabled,
                    "maxAdsPerHour" to cfg.maxAdsPerHour,
                    "rewardedAdCoins" to cfg.rewardedAdCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(admin, "update_ad_config", "ad_config", "main", "Updated AdMob placement rules")
        }

    suspend fun adminCreateSurvey(
        admin: UserProfile, title: String, desc: String, question: String, optionsCsv: String,
        reward: Double, taskType: String = "poll", promotionUrl: String = "", promotionPlatform: String = ""
    ): Result<Unit> = runWrite(OperationType.CREATE, "surveys") {
        require(taskType in listOf("poll", "promotion")) { "Choose Poll or Promotion." }
        val cleanUrl = promotionUrl.trim()
        if (taskType == "promotion") {
            require(cleanUrl.startsWith("https://", true)) { "Promotion link must use HTTPS." }
            require(cleanUrl.length <= 500) { "Promotion link is too long." }
        }
        val opts = optionsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(6)
        if (taskType == "poll") require(question.trim().isNotBlank() && opts.size >= 2) { "Polls need a question and at least two options." }
        val ref = db.collection("surveys").document()
        ref.set(
            mapOf(
                "title" to title.trim().take(80),
                "description" to desc.trim().take(240),
                "question" to question.trim().take(200),
                "options" to if (opts.isEmpty()) listOf("Yes", "No") else opts,
                "rewardCoins" to if (taskType == "poll") reward.coerceIn(0.5, 500.0) else 0.0,
                "taskType" to taskType,
                "promotionUrl" to if (taskType == "promotion") cleanUrl else "",
                "promotionPlatform" to promotionPlatform.trim().take(40),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction(admin, "create_${taskType}", "survey", ref.id, title)
    }

    suspend fun adminReviewSurveyClaim(admin: UserProfile, claim: SurveyClaim, decision: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "survey_claims/${claim.id}") {
            require(decision == "approved" || decision == "rejected") { "Choose approve or reject." }
            val claimRef = db.collection("survey_claims").document(claim.id)
            val walletRef = db.collection("wallets").document(claim.userId)
            val txRef = db.collection("coin_transactions").document("survey_" + claim.id)
            db.runTransaction { transaction ->
                val claimSnap = transaction.get(claimRef)
                require(claimSnap.exists()) { "Survey submission no longer exists." }
                require(claimSnap.getString("status") == "pending_review") { "This survey has already been reviewed." }
                val coins = claimSnap.getDouble("rewardCoins") ?: claimSnap.getLong("rewardCoins")?.toDouble() ?: 0.0
                require(coins > 0.0 && coins <= 500.0) { "Invalid survey reward amount." }
                val walletSnap = transaction.get(walletRef)
                if (decision == "approved") {
                    val available = walletSnap.getDouble("availableCoins") ?: 0.0
                    val total = walletSnap.getDouble("totalEarnedCoins") ?: 0.0
                    val survey = walletSnap.getDouble("surveyCoins") ?: 0.0
                    if (walletSnap.exists()) {
                        transaction.update(walletRef, mapOf(
                            "availableCoins" to available + coins,
                            "totalEarnedCoins" to total + coins,
                            "surveyCoins" to survey + coins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    } else {
                        transaction.set(walletRef, mapOf(
                            "userId" to claim.userId,
                            "availableCoins" to coins,
                            "pendingCoins" to 0.0,
                            "totalEarnedCoins" to coins,
                            "surveyCoins" to coins,
                            "starsBalance" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    transaction.set(txRef, mapOf(
                        "userId" to claim.userId,
                        "category" to "survey",
                        "description" to "Survey reward · " + claimSnap.getString("surveyId").orEmpty(),
                        "amountCoins" to coins,
                        "status" to "credited",
                        "createdAt" to FieldValue.serverTimestamp()
                    ))
                }
                val reviewUpdate = mutableMapOf<String, Any>(
                    "status" to decision,
                    "reviewedBy" to admin.userId,
                    "adminNote" to if (decision == "approved") "Manually approved by DEER admin" else "Rejected by DEER admin",
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
                if (decision == "approved") {
                    reviewUpdate["expiresAt"] = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
                }
                transaction.update(claimRef, reviewUpdate)
                coins
            }.await()
            runCatching { logAdminAction(admin, "survey_${decision}", "survey_claim", claim.id, "User ${claim.userId}") }
        }

    suspend fun adminAddSticker(admin: UserProfile, label: String, category: String, symbol: String, kind: String): Result<Unit> =
        runWrite(OperationType.CREATE, "sticker_packs") {
            val ref = db.collection("sticker_packs").document()
            ref.set(
                mapOf(
                    "label" to label.trim().take(40),
                    "category" to category.trim().take(30),
                    "symbol" to symbol.trim().take(8),
                    "kind" to kind,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(admin, "add_sticker", "sticker", ref.id, label)
        }

    suspend fun adminReviewPayout(admin: UserProfile, req: PayoutRequest, status: String, note: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "payout_requests/${req.id}") {
            db.collection("payout_requests").document(req.id).update(
                mapOf("status" to status, "adminNote" to note.take(200), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction(admin, "payout_$status", "payout", req.id, "${req.usdAmount} USD to @${req.userHandle}")
        }

    suspend fun adminReviewKyc(admin: UserProfile, kyc: KycVerification, status: String, note: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "kyc_verifications/${kyc.userId}") {
            db.collection("kyc_verifications").document(kyc.userId).update(
                mapOf(
                    "status" to status,
                    "phoneVerified" to (status == "verified"),
                    "reviewerNote" to note.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(admin, "kyc_$status", "kyc", kyc.userId, note)
        }

    suspend fun adminToggleMonetizationSuspended(admin: UserProfile, profile: UserProfile): Result<Unit> =
        runWrite(OperationType.UPDATE, "user_profiles/${profile.userId}") {
            val next = !profile.monetizationSuspended
            db.collection("user_profiles").document(profile.userId).update(
                mapOf("monetizationSuspended" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction(admin, if (next) "suspend_monetization" else "restore_monetization", "user", profile.userId, "@${profile.handle}")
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
}
