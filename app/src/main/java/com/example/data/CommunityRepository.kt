package com.example.data

import android.net.Uri

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth
    private fun uid(): String = auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to continue.")

    fun observeSpaces(): Flow<List<CommunitySpace>> =
        db.collection("communities").whereEqualTo("status", "active").snapshots()
            .map { it.toObjects(CommunitySpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { c -> c.updatedAt?.seconds ?: c.createdAt?.seconds ?: 0L } }
            .catch { throw it }

    fun observeMemberships(userId: String): Flow<List<CommunityMembership>> =
        db.collection("community_memberships").whereEqualTo("userId", userId).snapshots()
            .map { it.toObjects(CommunityMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { throw it }

    suspend fun uploadCommunityImage(space: CommunitySpace, uri: Uri, isCover: Boolean): Result<Unit> = try {
        val userId = uid()
        val membership = db.collection("community_memberships").document(space.id + "_" + userId).get().await()
        require(space.ownerId == userId || (membership.exists() && membership.getString("role") == "admin" && membership.getString("status") == "active")) {
            "Only the Page or Group owner and admins can update community images."
        }
        val downloadUrl = CloudflareMediaUploader.upload(
            uri,
            if (isCover) "community-cover" else "community-avatar"
        )
        db.collection("communities").document(space.id).update(
            mapOf(
                (if (isCover) "coverImageUrl" else "avatarUrl") to downloadUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun requestMonetization(space: CommunitySpace): Result<Unit> = try {
        require(uid() == space.ownerId) { "Only the Page or Group owner can request monetization." }
        require(space.monetizationStatus != "pending_review" && !space.monetizationEnabled) { "Monetization is already enabled or awaiting review." }
        db.collection("communities").document(space.id).update(
            mapOf("monetizationStatus" to "pending_review", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun adminSetMonetization(space: CommunitySpace, enabled: Boolean): Result<Unit> = try {
        require(uid().isNotBlank()) { "Please sign in." }
        db.collection("communities").document(space.id).update(
            mapOf(
                "monetizationEnabled" to enabled,
                "monetizationStatus" to if (enabled) "approved" else "rejected",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun addCommunityAdmin(space: CommunitySpace, handle: String): Result<Unit> = try {
        val ownerUid = uid()
        require(space.ownerId == ownerUid) { "Only the Page or Group owner can add admins." }
        val cleanHandle = handle.trim().removePrefix("@").lowercase().take(30)
        require(cleanHandle.length >= 2) { "Enter a valid DEER username." }
        val matches = db.collection("user_profiles").whereEqualTo("accountStatus", "active").whereEqualTo("handle", cleanHandle).limit(2).get().await()
        require(matches.documents.size == 1) { "No unique user was found for @$cleanHandle." }
        val targetUid = matches.documents.first().getString("userId").orEmpty()
        require(targetUid.isNotBlank() && targetUid != ownerUid) { "Choose another DEER user." }
        val memberRef = db.collection("community_memberships").document(space.id + "_" + targetUid)
        val existing = memberRef.get().await()
        require(!existing.exists() || existing.getString("role") != "owner") { "The owner cannot be replaced." }
        memberRef.set(mapOf(
            "communityId" to space.id,
            "userId" to targetUid,
            "role" to "admin",
            "status" to "active",
            "createdAt" to FieldValue.serverTimestamp()
        )).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun joinSpace(space: CommunitySpace): Result<String> = try {
        val userId = uid()
        val ref = db.collection("community_memberships").document(space.id + "_" + userId)
        val existing = ref.get().await()
        if (existing.exists() && (existing.getString("status") == "active" || existing.getString("status") == "pending")) {
            Result.success(existing.getString("status") ?: "active")
        } else {
            val pending = space.type == "group" && space.privacy == "private"
            val role = if (space.type == "page") "follower" else "member"
            val batch = db.batch()
            batch.set(ref, mapOf("communityId" to space.id, "userId" to userId, "role" to role,
                "status" to if (pending) "pending" else "active", "createdAt" to FieldValue.serverTimestamp()))
            if (!pending) {
                val field = if (space.type == "page") "followerCount" else "memberCount"
                batch.update(db.collection("communities").document(space.id), field, FieldValue.increment(1))
            }
            batch.commit().await()
            Result.success(if (pending) "pending" else "active")
        }
    } catch (e: Exception) { Result.failure(e) }

    suspend fun leaveSpace(space: CommunitySpace): Result<Unit> = try {
        val userId = uid()
        val ref = db.collection("community_memberships").document(space.id + "_" + userId)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("role") != "owner" && snap.getString("status") == "active") {
            val field = if (space.type == "page") "followerCount" else "memberCount"
            val batch = db.batch()
            batch.delete(ref)
            batch.update(db.collection("communities").document(space.id), field, FieldValue.increment(-1))
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun updateSpace(space: CommunitySpace, name: String, description: String, category: String, privacy: String): Result<Unit> = try {
        require(uid() == space.ownerId) { "Only the owner can edit this community." }
        require(name.trim().length >= 3) { "Community name is too short." }
        db.collection("communities").document(space.id).update(
            mapOf("name" to name.trim().take(60), "description" to description.trim().take(1000),
                "category" to category.trim().take(40), "privacy" to if (space.type == "page") "public" else privacy,
                "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }
}
