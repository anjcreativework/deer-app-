package com.example.data

import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun isCurrentUserAdminEmail(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && u.isEmailVerified
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("user_profiles").document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "user_profiles/$userId", userId)
                throw error
            }

    fun observeActiveProfiles(): Flow<List<UserProfile>> =
        db.collection("user_profiles")
            .whereEqualTo("accountStatus", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.followersCount }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "user_profiles", auth.currentUser?.uid)
                throw error
            }

    fun observePrivateSecurity(userId: String): Flow<UserPrivate?> =
        db.collection("users").document(userId).collection("private").document("security")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "users/$userId/private/security", userId)
                throw error
            }

    fun observeFeedVideos(): Flow<List<VideoPost>> =
        db.collection("videos")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "videos", auth.currentUser?.uid)
                throw error
            }

    fun observeCreatorVideos(creatorId: String): Flow<List<VideoPost>> =
        db.collection("videos")
            .whereEqualTo("creatorId", creatorId)
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "videos", auth.currentUser?.uid)
                throw error
            }

    fun observeVideoComments(videoId: String): Flow<List<VideoComment>> =
        db.collection("videos").document(videoId).collection("comments")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "videos/$videoId/comments", auth.currentUser?.uid)
                throw error
            }

    fun observeFollowing(followerId: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("followerId", followerId)
            .snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "follows", followerId)
                throw error
            }

    fun observeFollowers(targetId: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("targetId", targetId)
            .snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "follows", targetId)
                throw error
            }

    suspend fun checkAdminStatus(uid: String): Boolean {
        if (isCurrentUserAdminEmail()) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(
        handle: String,
        displayName: String,
        bio: String,
        accentPreset: String
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "user_profiles") {
        val uid = requireUserId()
        val cleanHandle = sanitizeHandle(handle)
        val cleanName = displayName.trim().ifBlank { "Deer Creator" }.take(50)
        val cleanBio = bio.trim().take(200)
        val profileRef = db.collection("user_profiles").document(uid)
        val existing = profileRef.get().await()
        if (!existing.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "handle" to cleanHandle,
                "displayName" to cleanName,
                "bio" to cleanBio,
                "accentPreset" to accentPreset,
                "verified" to false,
                "accountStatus" to "active",
                "followersCount" to 0L,
                "followingCount" to 0L,
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.set(payload).await()
        } else {
            profileRef.update(
                mapOf(
                    "handle" to cleanHandle,
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "accentPreset" to accentPreset,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val privateRef = db.collection("users").document(uid).collection("private").document("security")
        if (!privateRef.get().await().exists()) {
            val secPayload = mapOf(
                "userId" to uid,
                "email" to (auth.currentUser?.email ?: ""),
                "lockEnabled" to false,
                "lockedChatIds" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            privateRef.set(secPayload).await()
        }
    }

    suspend fun uploadProfileAvatar(imageUri: Uri): Result<String> = runFirestoreWriteWithValue(OperationType.WRITE, "user_profiles/avatarUrl") {
        val uid = requireUserId()
        val resolver = auth.app.applicationContext.contentResolver
        val imageBytes = resolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(imageBytes.isNotEmpty() && imageBytes.size <= 8 * 1024 * 1024) { "Choose an image smaller than 8 MB." }
        val boundary = "----DeerUpload${UUID.randomUUID()}"
        val responseText = withContext(Dispatchers.IO) {
            val connection = (URL("https://api.cloudinary.com/v1_1/j6aglvv2/image/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }
            try {
                connection.outputStream.use { out ->
                    fun field(name: String, value: String) {
                        out.write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                    }
                    field("upload_preset", "deer_profile_upload")
                    out.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"profile.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                    out.write(imageBytes)
                    out.write("\r\n--$boundary--\r\n".toByteArray())
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                    throw IllegalStateException("Cloudinary upload failed ($code): ${detail.ifBlank { body.take(250) }}")
                }
                body
            } finally { connection.disconnect() }
        }
        val secureUrl = JSONObject(responseText).optString("secure_url")
        require(secureUrl.startsWith("https://")) { "Cloudinary did not return a secure image URL." }
        db.collection("user_profiles").document(uid).update(
            mapOf("avatarUrl" to secureUrl, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        secureUrl
    }

    suspend fun uploadProfileCover(imageUri: Uri): Result<String> = runFirestoreWriteWithValue(OperationType.WRITE, "user_profiles/coverImageUrl") {
        val uid = requireUserId()
        val resolver = auth.app.applicationContext.contentResolver
        val imageBytes = resolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(imageBytes.isNotEmpty() && imageBytes.size <= 8 * 1024 * 1024) { "Choose an image smaller than 8 MB." }
        val boundary = "----DeerUpload${UUID.randomUUID()}"
        val responseText = withContext(Dispatchers.IO) {
            val connection = (URL("https://api.cloudinary.com/v1_1/j6aglvv2/image/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }
            try {
                connection.outputStream.use { out ->
                    fun field(name: String, value: String) {
                        out.write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                    }
                    field("upload_preset", "deer_profile_upload")
                    out.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"profile.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                    out.write(imageBytes)
                    out.write("\r\n--$boundary--\r\n".toByteArray())
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                    throw IllegalStateException("Cloudinary upload failed ($code): ${detail.ifBlank { body.take(250) }}")
                }
                body
            } finally { connection.disconnect() }
        }
        val secureUrl = JSONObject(responseText).optString("secure_url")
        require(secureUrl.startsWith("https://")) { "Cloudinary did not return a secure image URL." }
        db.collection("user_profiles").document(uid).update(
            mapOf("coverImageUrl" to secureUrl, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        secureUrl
    }

    suspend fun saveChatLockSettings(
        lockEnabled: Boolean,
        pinHash: String?,
        pinSalt: String?,
        lockedChatIds: List<String>
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "users/private/security") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("private").document("security")
        val existing = ref.get().await()
        val safeIds = lockedChatIds.distinct().take(50)
        if (!existing.exists()) {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("email", auth.currentUser?.email ?: "")
                put("lockEnabled", lockEnabled)
                if (!pinHash.isNullOrBlank()) put("pinHash", pinHash)
                if (!pinSalt.isNullOrBlank()) put("pinSalt", pinSalt)
                put("lockedChatIds", safeIds)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
        } else {
            val updates = buildMap<String, Any> {
                put("lockEnabled", lockEnabled)
                if (!pinHash.isNullOrBlank()) put("pinHash", pinHash)
                if (!pinSalt.isNullOrBlank()) put("pinSalt", pinSalt)
                put("lockedChatIds", safeIds)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
        }
    }

    suspend fun createVideoPost(
        profile: UserProfile,
        caption: String,
        soundTitle: String,
        category: String,
        hashtagsRaw: String,
        posterPreset: String,
        mediaUri: String?,
        status: String,
        allowComments: Boolean
    ): Result<String> = runFirestoreWriteWithValue(OperationType.CREATE, "videos") {
        val uid = requireUserId()
        val cleanCaption = caption.trim().take(300)
        require(cleanCaption.isNotEmpty()) { "Caption is required" }
        val tags = hashtagsRaw.split(",", " ")
            .map { it.trim().removePrefix("#").lowercase().take(24) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        val docRef = db.collection("videos").document()
        val payload = buildMap<String, Any> {
            put("creatorId", uid)
            put("creatorHandle", profile.handle.ifBlank { "deer.creator" })
            put("creatorName", profile.displayName.ifBlank { "Deer Creator" })
            put("creatorVerified", profile.verified)
            put("caption", cleanCaption)
            put("soundTitle", soundTitle.trim().ifBlank { "Original Sound - Deer" }.take(80))
            put("category", category.trim().ifBlank { "Tech" }.take(30))
            put("hashtags", tags)
            if (!mediaUri.isNullOrBlank()) put("mediaUri", mediaUri.take(500))
            put("posterPreset", posterPreset)
            put("status", if (status == "draft") "draft" else "active")
            put("allowComments", allowComments)
            put("viewsCount", 0L)
            put("likesCount", 0L)
            put("commentsCount", 0L)
            put("sharesCount", 0L)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
        docRef.id
    }

    suspend fun updateVideoStatus(videoId: String, status: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteVideo(videoId: String): Result<Unit> =
        runFirestoreWrite(OperationType.DELETE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
        }

    suspend fun isVideoLiked(videoId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("videos").document(videoId).collection("likes").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun toggleLike(video: VideoPost, actorProfile: UserProfile): Result<Boolean> =
        runFirestoreWriteWithValue(OperationType.UPDATE, "videos/${video.id}/likes") {
            val uid = requireUserId()
            val likeRef = db.collection("videos").document(video.id).collection("likes").document(uid)
            val videoRef = db.collection("videos").document(video.id)
            val alreadyLiked = likeRef.get().await().exists()
            val batch = db.batch()
            if (alreadyLiked) {
                batch.delete(likeRef)
                val nextCount = (video.likesCount - 1L).coerceAtLeast(0L)
                batch.update(
                    videoRef,
                    mapOf("likesCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.commit().await()
                false
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    videoRef,
                    mapOf("likesCount" to (video.likesCount + 1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                if (video.creatorId != uid) {
                    val notifRef = db.collection("users").document(video.creatorId)
                        .collection("notifications").document()
                    batch.set(
                        notifRef,
                        mapOf(
                            "recipientId" to video.creatorId,
                            "actorId" to uid,
                            "actorHandle" to actorProfile.handle.ifBlank { "deer.user" },
                            "kind" to "like",
                            "title" to "New like on your reel",
                            "body" to "@${actorProfile.handle} liked \"${video.caption.take(48)}\"",
                            "targetId" to video.id,
                            "seen" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                true
            }
        }

    suspend fun addComment(video: VideoPost, actorProfile: UserProfile, text: String): Result<Unit> =
        runFirestoreWrite(OperationType.CREATE, "videos/${video.id}/comments") {
            val uid = requireUserId()
            val clean = text.trim().take(400)
            require(clean.isNotEmpty()) { "Comment cannot be empty" }
            val commentRef = db.collection("videos").document(video.id).collection("comments").document()
            val videoRef = db.collection("videos").document(video.id)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "videoId" to video.id,
                    "videoCreatorId" to video.creatorId,
                    "authorId" to uid,
                    "authorHandle" to actorProfile.handle.ifBlank { "deer.user" },
                    "authorName" to actorProfile.displayName.ifBlank { "Deer User" },
                    "text" to clean,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                videoRef,
                mapOf("commentsCount" to (video.commentsCount + 1L), "updatedAt" to FieldValue.serverTimestamp())
            )
            if (video.creatorId != uid) {
                val notifRef = db.collection("users").document(video.creatorId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to video.creatorId,
                        "actorId" to uid,
                        "actorHandle" to actorProfile.handle.ifBlank { "deer.user" },
                        "kind" to "comment",
                        "title" to "New comment",
                        "body" to "@${actorProfile.handle}: ${clean.take(80)}",
                        "targetId" to video.id,
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun incrementShare(video: VideoPost): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "videos/${video.id}") {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "sharesCount" to (video.sharesCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleFollow(
        targetId: String,
        targetHandle: String,
        targetName: String,
        actorProfile: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Boolean> = runFirestoreWriteWithValue(OperationType.WRITE, "follows") {
        val uid = requireUserId()
        require(uid != targetId) { "Cannot follow yourself" }
        val edgeId = "${uid}_${targetId}"
        val edgeRef = db.collection("follows").document(edgeId)
        val targetRef = db.collection("user_profiles").document(targetId)
        val selfRef = db.collection("user_profiles").document(uid)

        val targetSnap = targetRef.get().await()
        val selfSnap = selfRef.get().await()
        val targetFollowers = targetSnap.getLong("followersCount") ?: 0L
        val selfFollowing = selfSnap.getLong("followingCount") ?: 0L

        val batch = db.batch()
        if (currentlyFollowing) {
            batch.delete(edgeRef)
            if (targetSnap.exists()) {
                batch.update(targetRef, mapOf("followersCount" to (targetFollowers - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp()))
            }
            if (selfSnap.exists()) {
                batch.update(selfRef, mapOf("followingCount" to (selfFollowing - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            false
        } else {
            batch.set(
                edgeRef,
                mapOf(
                    "followerId" to uid,
                    "targetId" to targetId,
                    "targetHandle" to targetHandle.ifBlank { "deer.creator" },
                    "targetName" to targetName.ifBlank { "Deer Creator" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (targetSnap.exists()) {
                batch.update(targetRef, mapOf("followersCount" to (targetFollowers + 1L), "updatedAt" to FieldValue.serverTimestamp()))
            }
            if (selfSnap.exists()) {
                batch.update(selfRef, mapOf("followingCount" to (selfFollowing + 1L), "updatedAt" to FieldValue.serverTimestamp()))
            }
            val notifRef = db.collection("users").document(targetId).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientId" to targetId,
                    "actorId" to uid,
                    "actorHandle" to actorProfile.handle.ifBlank { "deer.user" },
                    "kind" to "follow",
                    "title" to "New follower",
                    "body" to "@${actorProfile.handle} started following you",
                    "targetId" to uid,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            true
        }
    }

    suspend fun seedStarterShowcase(profile: UserProfile): Result<Unit> =
        runFirestoreWrite(OperationType.CREATE, "videos") {
            val uid = requireUserId()
            val samples = listOf(
                Triple(
                    "Neon rain reflections in Neo-Tokyo — shot at 120fps with DeerLUT #cyberpunk #nightlife",
                    "Pulse Drift - SynthLab",
                    "cyber_city"
                ),
                Triple(
                    "Electric hypercar tunnel run under cyan laser arches #automotive #future",
                    "Midnight Turbine - Deer Audio",
                    "drift_tunnel"
                ),
                Triple(
                    "Holographic stag sculpture rendered in real-time volumetric refraction #3dart #deer",
                    "Glass Antlers - Ambient Mix",
                    "holo_deer"
                )
            )
            val batch = db.batch()
            samples.forEachIndexed { idx, (caption, sound, preset) ->
                val ref = db.collection("videos").document()
                batch.set(
                    ref,
                    mapOf(
                        "creatorId" to uid,
                        "creatorHandle" to profile.handle.ifBlank { "deer.creator" },
                        "creatorName" to profile.displayName.ifBlank { "Deer Creator" },
                        "creatorVerified" to profile.verified,
                        "caption" to caption,
                        "soundTitle" to sound,
                        "category" to listOf("Cyber", "Auto", "3D Art")[idx],
                        "hashtags" to listOf("deer", preset, "futuristic"),
                        "posterPreset" to preset,
                        "status" to "active",
                        "allowComments" to true,
                        "viewsCount" to 0L,
                        "likesCount" to 0L,
                        "commentsCount" to 0L,
                        "sharesCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    internal suspend fun runFirestoreWrite(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = runFirestoreWriteWithValue(op, path, block)

    internal suspend fun <T> runFirestoreWriteWithValue(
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

    internal fun logIfFirestoreError(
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
