package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialPostsRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun observePublicPosts(): Flow<List<SocialPost>> =
        db.collection("posts")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.visibility != "private" || it.authorId == auth.currentUser?.uid }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "posts")
                throw error
            }

    fun observePostComments(postId: String): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "posts/$postId/comments")
                throw error
            }

    fun observeBlocks(uid: String): Flow<List<UserBlock>> =
        db.collection("blocks")
            .whereEqualTo("blockerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "blocks")
                throw error
            }

    suspend fun createPost(
        author: UserProfile,
        text: String,
        photoUris: List<String>,
        posterPreset: String,
        hashtagsRaw: String,
        taggedRaw: String,
        visibility: String,
        communityId: String = "",
        communityName: String = "",
        affiliateUrl: String = "",
        whatsappNumber: String = "",
        videoUri: String = ""
    ): Result<String> = runWrite(OperationType.CREATE, "posts") {
        val uid = requireUserId()
        var postAuthorName = author.displayName.ifBlank { "Deer Creator" }
        var postAuthorHandle = author.handle.ifBlank { "deer.creator" }
        var postAuthorType = "profile"
        var postAuthorAvatarUrl = ""
        if (communityId.isNotBlank()) {
            val community = db.collection("communities").document(communityId).get().await()
            require(community.exists() && community.getString("status") == "active") { "This Group or Page is unavailable." }
            val ownerId = community.getString("ownerId").orEmpty()
            val communityType = community.getString("type").orEmpty()
            val membership = db.collection("community_memberships").document(communityId + "_" + uid).get().await()
            require(membership.exists() && membership.getString("status") == "active") { "Join this Group or follow this Page before publishing." }
            val role = membership.getString("role").orEmpty()
            if (communityType == "page") {
                require(role == "owner" || role == "admin") { "Only Page owners and admins can publish as the Page." }
                postAuthorName = community.getString("name").orEmpty().ifBlank { postAuthorName }.take(50)
                postAuthorHandle = community.getString("slug").orEmpty().ifBlank { postAuthorHandle }
                postAuthorAvatarUrl = community.getString("avatarUrl").orEmpty()
                postAuthorType = "page"
            } else {
                require(role in listOf("owner", "admin", "member")) { "Only active Group members can publish." }
                postAuthorType = "group"
            }
            require(ownerId.isNotBlank()) { "Community owner is missing." }
        }
        val cleanText = text.trim().take(2000)
        require(cleanText.isNotEmpty() || photoUris.isNotEmpty() || videoUri.isNotBlank() || posterPreset.isNotBlank()) {
            "Write something or attach a photo."
        }
        val tags = (hashtagsRaw.split(",", " ") + Regex("#([a-zA-Z0-9_]+)").findAll(cleanText).map { it.groupValues[1] })
            .map { it.trim().removePrefix("#").lowercase().take(24) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(15)
        val mentions = Regex("@([a-zA-Z0-9_.]+)").findAll(cleanText)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .take(15)
            .toList()
        val tagged = taggedRaw.split(",", " ")
            .map { it.trim().removePrefix("@").take(30) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(15)

        val ref = db.collection("posts").document()
        ref.set(
            mapOf(
                "authorId" to uid,
                "authorHandle" to postAuthorHandle,
                "authorName" to postAuthorName,
                "authorType" to postAuthorType,
                "authorAvatarUrl" to postAuthorAvatarUrl,
                "authorVerified" to author.verified,
                "authorCreatorBadge" to author.creatorBadge,
                "communityId" to communityId,
                "communityName" to communityName,
                "text" to cleanText,
                "photoUris" to photoUris.take(10),
                "videoUri" to videoUri.take(1000),
                "posterPreset" to posterPreset,
                "affiliateUrl" to affiliateUrl.trim().take(500),
                "whatsappNumber" to whatsappNumber.filter { it.isDigit() || it == '+' }.take(20),
                "hashtags" to tags,
                "mentions" to mentions,
                "taggedUsers" to tagged,
                "visibility" to visibility,
                "status" to "active",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "savedCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun updatePost(
        postId: String,
        text: String,
        visibility: String
    ): Result<Unit> = runWrite(OperationType.UPDATE, "posts/$postId") {
        requireUserId()
        val cleanText = text.trim().take(2000)
        val tags = Regex("#([a-zA-Z0-9_]+)").findAll(cleanText).map { it.groupValues[1].lowercase() }.distinct().take(15).toList()
        val mentions = Regex("@([a-zA-Z0-9_.]+)").findAll(cleanText).map { it.groupValues[1].lowercase() }.distinct().take(15).toList()
        db.collection("posts").document(postId).update(
            mapOf(
                "text" to cleanText,
                "hashtags" to tags,
                "mentions" to mentions,
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deletePost(postId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
        }

    suspend fun reactToPost(post: SocialPost, actor: UserProfile, reaction: String): Result<String?> =
        runWrite(OperationType.WRITE, "posts/${post.id}/reactions") {
            val uid = requireUserId()
            val reactRef = db.collection("posts").document(post.id).collection("reactions").document(uid)
            val postRef = db.collection("posts").document(post.id)
            val existing = reactRef.get().await()
            val prev = if (existing.exists()) existing.getString("reaction") else null

            val batch = db.batch()
            if (prev == reaction) {
                batch.delete(reactRef)
                batch.update(
                    postRef,
                    mapOf("likesCount" to (post.likesCount - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.commit().await()
                null
            } else {
                batch.set(reactRef, mapOf("userId" to uid, "reaction" to reaction))
                if (prev == null) {
                    batch.update(
                        postRef,
                        mapOf("likesCount" to (post.likesCount + 1L), "updatedAt" to FieldValue.serverTimestamp())
                    )
                    if (post.authorId != uid) {
                        val notifRef = db.collection("users").document(post.authorId).collection("notifications").document()
                        batch.set(
                            notifRef,
                            mapOf(
                                "recipientId" to post.authorId,
                                "actorId" to uid,
                                "actorHandle" to actor.handle.ifBlank { "deer.user" },
                                "kind" to "post",
                                "title" to "New reaction ($reaction)",
                                "body" to "@${actor.handle} reacted to your post",
                                "targetId" to post.id,
                                "seen" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
                reaction
            }
        }

    suspend fun addPostComment(
        post: SocialPost,
        author: UserProfile,
        text: String,
        parentCommentId: String = "",
        attachmentType: String = "none",
        attachmentValue: String = ""
    ): Result<Unit> = runWrite(OperationType.CREATE, "posts/${post.id}/comments") {
        val uid = requireUserId()
        val clean = text.trim().take(600)
        require(clean.isNotEmpty()) { "Comment cannot be empty" }
        val cRef = db.collection("posts").document(post.id).collection("comments").document()
        val pRef = db.collection("posts").document(post.id)
        val batch = db.batch()
        batch.set(
            cRef,
            mapOf(
                "postId" to post.id,
                "postAuthorId" to post.authorId,
                "parentCommentId" to parentCommentId,
                "authorId" to uid,
                "authorHandle" to author.handle.ifBlank { "deer.user" },
                "authorName" to author.displayName.ifBlank { "Deer User" },
                "text" to clean,
                "attachmentType" to attachmentType,
                "attachmentValue" to attachmentValue,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(pRef, mapOf("commentsCount" to (post.commentsCount + 1L), "updatedAt" to FieldValue.serverTimestamp()))
        if (post.authorId != uid) {
            val nRef = db.collection("users").document(post.authorId).collection("notifications").document()
            batch.set(
                nRef,
                mapOf(
                    "recipientId" to post.authorId,
                    "actorId" to uid,
                    "actorHandle" to author.handle.ifBlank { "deer.user" },
                    "kind" to "comment",
                    "title" to if (parentCommentId.isBlank()) "New comment on post" else "New reply on post",
                    "body" to "@${author.handle}: ${clean.take(80)}",
                    "targetId" to post.id,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun sharePost(post: SocialPost): Result<Unit> =
        runWrite(OperationType.UPDATE, "posts/${post.id}") {
            requireUserId()
            db.collection("posts").document(post.id).update(
                mapOf("sharesCount" to (post.sharesCount + 1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun toggleSavePost(post: SocialPost, nowSaved: Boolean): Result<Unit> =
        runWrite(OperationType.UPDATE, "posts/${post.id}") {
            requireUserId()
            val delta = if (nowSaved) 1L else -1L
            db.collection("posts").document(post.id).update(
                mapOf(
                    "savedCount" to (post.savedCount + delta).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun blockUser(targetId: String, targetHandle: String): Result<Unit> =
        runWrite(OperationType.CREATE, "blocks") {
            val uid = requireUserId()
            require(uid != targetId) { "Cannot block yourself" }
            db.collection("blocks").document("${uid}_${targetId}").set(
                mapOf(
                    "blockerId" to uid,
                    "blockedId" to targetId,
                    "blockedHandle" to targetHandle.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun unblockUser(targetId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "blocks") {
            val uid = requireUserId()
            db.collection("blocks").document("${uid}_${targetId}").delete().await()
        }

    suspend fun updateExtendedProfile(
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
        profilePrivacy: String
    ): Result<Unit> = runWrite(OperationType.UPDATE, "user_profiles") {
        val uid = requireUserId()
        db.collection("user_profiles").document(uid).update(
            mapOf(
                "handle" to sanitizeHandle(handle),
                "displayName" to displayName.trim().ifBlank { "Deer Creator" }.take(50),
                "bio" to bio.trim().take(250),
                "accentPreset" to accentPreset,
                "coverPreset" to coverPreset,
                "socialFacebook" to socialFacebook.trim().take(200),
                "socialInstagram" to socialInstagram.trim().take(200),
                "socialTikTok" to socialTikTok.trim().take(200),
                "socialPinterest" to socialPinterest.trim().take(200),
                "socialWebsite" to socialWebsite.trim().take(200),
                "socialWhatsapp" to socialWhatsapp.trim().take(60),
                "socialSpotify" to socialSpotify.trim().take(200),
                "socialLinkedIn" to socialLinkedIn.trim().take(200),
                "socialX" to socialX.trim().take(200),
                "shopUrl" to shopUrl.trim().take(300),
                "businessProfile" to businessProfile,
                "datingEnabled" to datingEnabled,
                "profilePrivacy" to profilePrivacy,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSetPostStatus(postId: String, status: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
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
}
