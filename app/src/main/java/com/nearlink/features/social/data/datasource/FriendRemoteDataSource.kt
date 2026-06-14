package com.nearlink.features.social.data.datasource

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.nearlink.features.social.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    private val currentUserId get() = auth.currentUser?.uid ?: throw IllegalStateException("User not authenticated")

    companion object {
        const val COLLECTION_FRIEND_REQUESTS = "friend_requests"
        const val COLLECTION_FRIENDSHIPS = "friendships"
        const val COLLECTION_BLOCKED_USERS = "blocked_users"
        const val COLLECTION_REPORTS = "reports"
        const val COLLECTION_SOCIAL_ACTIVITY = "social_activity"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_USER_PRESENCE = "user_presence"
        const val COLLECTION_RATE_LIMITS = "rate_limits"
        const val MAX_REQUESTS_PER_HOUR = 20
        const val REQUEST_WINDOW_MILLIS = 3600_000L
    }

    // ─── Friend Requests ───────────────────────────────────────────────────────

    suspend fun sendFriendRequest(receiverId: String, message: String): FriendRequestDto {
        val uid = currentUserId
        val existingQuery = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", uid)
            .whereEqualTo("receiverId", receiverId)
            .whereEqualTo("status", "PENDING")
            .get()
            .await()

        if (!existingQuery.isEmpty) throw Exception("Friend request already pending.")

        val senderDoc = firestore.collection(COLLECTION_USERS).document(uid).get().await()
        val senderProfile = senderDoc.toObject(UserProfileDto::class.java) ?: throw Exception("Sender profile not found")

        val mutualCount = calculateMutualFriendsCount(uid, receiverId)

        val requestId = UUID.randomUUID().toString()
        val dto = FriendRequestDto(
            requestId = requestId,
            senderId = uid,
            receiverId = receiverId,
            status = "PENDING",
            message = message,
            senderUsername = senderProfile.username,
            senderDisplayName = senderProfile.displayName,
            senderProfileImageUrl = senderProfile.profileImageUrl,
            mutualFriendsCount = mutualCount,
            senderInterests = senderProfile.interests,
            senderIsOnline = senderProfile.isOnline,
            senderLastActiveAt = senderProfile.lastActiveAt
        )

        val batch = firestore.batch()
        val requestRef = firestore.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
        batch.set(requestRef, dto)

        val activityId = UUID.randomUUID().toString()
        val activityRef = firestore.collection(COLLECTION_SOCIAL_ACTIVITY).document(activityId)
        batch.set(activityRef, SocialActivityDto(
            activityId = activityId,
            userId = receiverId,
            activityType = "FRIEND_REQUEST_RECEIVED",
            targetUserId = uid,
            targetUsername = senderProfile.username,
            targetDisplayName = senderProfile.displayName,
            targetProfileImageUrl = senderProfile.profileImageUrl,
            description = "\${senderProfile.displayName} sent you a friend request",
            isRead = false
        ))

        batch.commit().await()
        return dto
    }

    suspend fun cancelFriendRequest(requestId: String) {
        val uid = currentUserId
        val requestRef = firestore.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
        val doc = requestRef.get().await()
        val dto = doc.toObject(FriendRequestDto::class.java) ?: throw Exception("Request not found")
        if (dto.senderId != uid) throw Exception("Not authorized to cancel this request")
        requestRef.update(mapOf("status" to "CANCELLED", "updatedAt" to Timestamp.now())).await()
    }

    suspend fun acceptFriendRequest(requestId: String): FriendshipDto {
        val uid = currentUserId
        val requestRef = firestore.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
        val requestDoc = requestRef.get().await()
        val request = requestDoc.toObject(FriendRequestDto::class.java) ?: throw Exception("Request not found")
        if (request.receiverId != uid) throw Exception("Not authorized to accept this request")
        if (request.status != "PENDING") throw Exception("Request is no longer pending")

        val senderProfileDoc = firestore.collection(COLLECTION_USERS).document(request.senderId).get().await()
        val senderProfile = senderProfileDoc.toObject(UserProfileDto::class.java) ?: throw Exception("Sender profile not found")
        val receiverProfileDoc = firestore.collection(COLLECTION_USERS).document(uid).get().await()
        val receiverProfile = receiverProfileDoc.toObject(UserProfileDto::class.java) ?: throw Exception("Receiver profile not found")

        val mutualCount = calculateMutualFriendsCount(request.senderId, uid)
        val friendshipId = listOf(request.senderId, uid).sorted().joinToString("_")

        val friendship = FriendshipDto(
            friendshipId = friendshipId,
            user1Id = request.senderId,
            user2Id = uid,
            user1Username = senderProfile.username,
            user2Username = receiverProfile.username,
            user1DisplayName = senderProfile.displayName,
            user2DisplayName = receiverProfile.displayName,
            user1ProfileImageUrl = senderProfile.profileImageUrl,
            user2ProfileImageUrl = receiverProfile.profileImageUrl,
            isFavorite = false,
            mutualFriendsCount = mutualCount,
            user1IsOnline = senderProfile.isOnline,
            user2IsOnline = receiverProfile.isOnline,
            user1LastActiveAt = senderProfile.lastActiveAt,
            user2LastActiveAt = receiverProfile.lastActiveAt
        )

        val batch = firestore.batch()
        val friendshipRef = firestore.collection(COLLECTION_FRIENDSHIPS).document(friendshipId)
        batch.set(friendshipRef, friendship)
        batch.update(requestRef, mapOf("status" to "ACCEPTED", "updatedAt" to Timestamp.now()))

        val senderUserRef = firestore.collection(COLLECTION_USERS).document(request.senderId)
        batch.update(senderUserRef, "friendsCount", FieldValue.increment(1))
        val receiverUserRef = firestore.collection(COLLECTION_USERS).document(uid)
        batch.update(receiverUserRef, "friendsCount", FieldValue.increment(1))

        val senderActivityId = UUID.randomUUID().toString()
        val senderActivityRef = firestore.collection(COLLECTION_SOCIAL_ACTIVITY).document(senderActivityId)
        batch.set(senderActivityRef, SocialActivityDto(
            activityId = senderActivityId,
            userId = request.senderId,
            activityType = "FRIEND_REQUEST_ACCEPTED",
            targetUserId = uid,
            targetUsername = receiverProfile.username,
            targetDisplayName = receiverProfile.displayName,
            targetProfileImageUrl = receiverProfile.profileImageUrl,
            description = "\${receiverProfile.displayName} accepted your friend request",
            isRead = false
        ))

        val receiverActivityId = UUID.randomUUID().toString()
        val receiverActivityRef = firestore.collection(COLLECTION_SOCIAL_ACTIVITY).document(receiverActivityId)
        batch.set(receiverActivityRef, SocialActivityDto(
            activityId = receiverActivityId,
            userId = uid,
            activityType = "FRIEND_ADDED",
            targetUserId = request.senderId,
            targetUsername = senderProfile.username,
            targetDisplayName = senderProfile.displayName,
            targetProfileImageUrl = senderProfile.profileImageUrl,
            description = "You are now friends with \${senderProfile.displayName}",
            isRead = false
        ))

        batch.commit().await()
        return friendship
    }

    suspend fun rejectFriendRequest(requestId: String) {
        val uid = currentUserId
        val requestRef = firestore.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
        val doc = requestRef.get().await()
        val dto = doc.toObject(FriendRequestDto::class.java) ?: throw Exception("Request not found")
        if (dto.receiverId != uid) throw Exception("Not authorized to reject this request")
        requestRef.update(mapOf("status" to "REJECTED", "updatedAt" to Timestamp.now())).await()
    }

    // ─── Friendship Management ─────────────────────────────────────────────────

    suspend fun removeFriend(friendUserId: String) {
        val uid = currentUserId
        val friendshipId = listOf(uid, friendUserId).sorted().joinToString("_")

        val batch = firestore.batch()
        val friendshipRef = firestore.collection(COLLECTION_FRIENDSHIPS).document(friendshipId)
        batch.delete(friendshipRef)

        val currentUserRef = firestore.collection(COLLECTION_USERS).document(uid)
        batch.update(currentUserRef, "friendsCount", FieldValue.increment(-1))
        val friendUserRef = firestore.collection(COLLECTION_USERS).document(friendUserId)
        batch.update(friendUserRef, "friendsCount", FieldValue.increment(-1))

        batch.commit().await()
    }

    suspend fun getFriends(userId: String, lastDoc: DocumentSnapshot? = null, pageSize: Int = 20): Pair<List<FriendshipDto>, DocumentSnapshot?> {
        var query = firestore.collection(COLLECTION_FRIENDSHIPS)
            .where(Filter.or(
                Filter.equalTo("user1Id", userId),
                Filter.equalTo("user2Id", userId)
            ))
            .orderBy("lastInteractionAt", Query.Direction.DESCENDING)
            .limit(pageSize.toLong())

        if (lastDoc != null) query = query.startAfter(lastDoc)

        val snapshot = query.get().await()
        val friendships = snapshot.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }
        val nextDoc = if (snapshot.documents.size == pageSize) snapshot.documents.last() else null
        return Pair(friendships, nextDoc)
    }

    suspend fun getMutualFriends(userId: String, otherUserId: String): List<String> {
        val userFriendsQuery1 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user1Id", userId).get().await()
        val userFriendsQuery2 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user2Id", userId).get().await()

        val userFriendIds = mutableSetOf<String>()
        userFriendsQuery1.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }
            .forEach { userFriendIds.add(it.user2Id) }
        userFriendsQuery2.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }
            .forEach { userFriendIds.add(it.user1Id) }

        val otherFriendsQuery1 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user1Id", otherUserId).get().await()
        val otherFriendsQuery2 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user2Id", otherUserId).get().await()

        val otherFriendIds = mutableSetOf<String>()
        otherFriendsQuery1.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }
            .forEach { otherFriendIds.add(it.user2Id) }
        otherFriendsQuery2.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }
            .forEach { otherFriendIds.add(it.user1Id) }

        return userFriendIds.intersect(otherFriendIds).toList()
    }

    private suspend fun calculateMutualFriendsCount(userId1: String, userId2: String): Int {
        return try { getMutualFriends(userId1, userId2).size } catch (e: Exception) { 0 }
    }

    suspend fun getFriendSuggestions(userId: String): List<UserProfileDto> {
        val uid = currentUserId
        val userFriendIds = getAllFriendIds(uid)
        val blockedIds = getBlockedUserIds(uid)
        val blockedByIds = getBlockedByUserIds(uid)
        val excludeIds = (userFriendIds + blockedIds + blockedByIds + setOf(uid)).toSet()

        val suggestions = mutableMapOf<String, Pair<UserProfileDto, Float>>()

        val mutualCandidates = mutableMapOf<String, Int>()
        for (friendId in userFriendIds.take(10)) {
            val friendsOfFriend = getAllFriendIds(friendId)
            for (candidateId in friendsOfFriend) {
                if (candidateId !in excludeIds) {
                    mutualCandidates[candidateId] = (mutualCandidates[candidateId] ?: 0) + 1
                }
            }
        }

        for ((candidateId, count) in mutualCandidates.entries.sortedByDescending { it.value }.take(15)) {
            val profileDoc = firestore.collection(COLLECTION_USERS).document(candidateId).get().await()
            val profile = profileDoc.toObject(UserProfileDto::class.java) ?: continue
            val score = minOf(count.toFloat() * 0.3f, 1.5f)
            suggestions[candidateId] = Pair(profile, (suggestions[candidateId]?.second ?: 0f) + score)
        }

        val nearbyQuery = firestore.collection(COLLECTION_USERS)
            .whereEqualTo("isOnline", true)
            .limit(20)
            .get()
            .await()

        for (doc in nearbyQuery.documents) {
            val profile = doc.toObject(UserProfileDto::class.java) ?: continue
            if (profile.userId in excludeIds) continue
            val score = 0.4f
            suggestions[profile.userId] = Pair(profile, (suggestions[profile.userId]?.second ?: 0f) + score)
        }

        val currentUserDoc = firestore.collection(COLLECTION_USERS).document(uid).get().await()
        val currentUser = currentUserDoc.toObject(UserProfileDto::class.java)
        val myInterests = currentUser?.interests ?: emptyList()
        if (myInterests.isNotEmpty()) {
            val interestQuery = firestore.collection(COLLECTION_USERS)
                .whereArrayContainsAny("interests", myInterests.take(10))
                .limit(20)
                .get()
                .await()

            for (doc in interestQuery.documents) {
                val profile = doc.toObject(UserProfileDto::class.java) ?: continue
                if (profile.userId in excludeIds) continue
                val sharedInterests = profile.interests.intersect(myInterests.toSet()).size
                val score = sharedInterests.toFloat() * 0.2f
                suggestions[profile.userId] = Pair(profile, (suggestions[profile.userId]?.second ?: 0f) + score)
            }
        }

        return suggestions.values.sortedByDescending { it.second }.take(20).map { it.first }
    }

    suspend fun getAllFriendIds(userId: String): List<String> {
        val q1 = firestore.collection(COLLECTION_FRIENDSHIPS).whereEqualTo("user1Id", userId).get().await()
        val q2 = firestore.collection(COLLECTION_FRIENDSHIPS).whereEqualTo("user2Id", userId).get().await()
        val ids = mutableListOf<String>()
        q1.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }.forEach { ids.add(it.user2Id) }
        q2.documents.mapNotNull { it.toObject(FriendshipDto::class.java) }.forEach { ids.add(it.user1Id) }
        return ids
    }

    // ─── Blocking ──────────────────────────────────────────────────────────────

    suspend fun blockUser(blockedUserId: String, reason: String): BlockedUserDto {
        val uid = currentUserId
        val blockedProfileDoc = firestore.collection(COLLECTION_USERS).document(blockedUserId).get().await()
        val blockedProfile = blockedProfileDoc.toObject(UserProfileDto::class.java)

        val blockId = "\${uid}_\${blockedUserId}"
        val dto = BlockedUserDto(
            blockId = blockId,
            blockerId = uid,
            blockedUserId = blockedUserId,
            blockedUsername = blockedProfile?.username ?: "",
            blockedDisplayName = blockedProfile?.displayName ?: "",
            blockedProfileImageUrl = blockedProfile?.profileImageUrl ?: "",
            reason = reason
        )

        val batch = firestore.batch()
        val blockRef = firestore.collection(COLLECTION_BLOCKED_USERS).document(blockId)
        batch.set(blockRef, dto)

        val friendshipId = listOf(uid, blockedUserId).sorted().joinToString("_")
        val friendshipRef = firestore.collection(COLLECTION_FRIENDSHIPS).document(friendshipId)
        val friendshipDoc = friendshipRef.get().await()
        if (friendshipDoc.exists()) {
            batch.delete(friendshipRef)
            batch.update(firestore.collection(COLLECTION_USERS).document(uid), "friendsCount", FieldValue.increment(-1))
            batch.update(firestore.collection(COLLECTION_USERS).document(blockedUserId), "friendsCount", FieldValue.increment(-1))
        }

        val pendingRequestsQuery = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .where(Filter.or(
                Filter.and(Filter.equalTo("senderId", uid), Filter.equalTo("receiverId", blockedUserId)),
                Filter.and(Filter.equalTo("senderId", blockedUserId), Filter.equalTo("receiverId", uid))
            ))
            .whereEqualTo("status", "PENDING")
            .get()
            .await()

        for (doc in pendingRequestsQuery.documents) {
            batch.update(doc.reference, mapOf("status" to "CANCELLED", "updatedAt" to Timestamp.now()))
        }

        batch.commit().await()
        return dto
    }

    suspend fun unblockUser(blockedUserId: String) {
        val uid = currentUserId
        val blockId = "\${uid}_\${blockedUserId}"
        firestore.collection(COLLECTION_BLOCKED_USERS).document(blockId).delete().await()
    }

    suspend fun getBlockedUsers(): List<BlockedUserDto> {
        val uid = currentUserId
        val snapshot = firestore.collection(COLLECTION_BLOCKED_USERS)
            .whereEqualTo("blockerId", uid)
            .orderBy("blockedAt", Query.Direction.DESCENDING)
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(BlockedUserDto::class.java) }
    }

    suspend fun isUserBlocked(userId: String): Boolean {
        val uid = currentUserId
        val blockId = "\${uid}_\${userId}"
        return firestore.collection(COLLECTION_BLOCKED_USERS).document(blockId).get().await().exists()
    }

    suspend fun getBlockedUserIds(userId: String): Set<String> {
        val snapshot = firestore.collection(COLLECTION_BLOCKED_USERS)
            .whereEqualTo("blockerId", userId).get().await()
        return snapshot.documents.mapNotNull { it.getString("blockedUserId") }.toSet()
    }

    suspend fun getBlockedByUserIds(userId: String): Set<String> {
        val snapshot = firestore.collection(COLLECTION_BLOCKED_USERS)
            .whereEqualTo("blockedUserId", userId).get().await()
        return snapshot.documents.mapNotNull { it.getString("blockerId") }.toSet()
    }

    // ─── Reporting ─────────────────────────────────────────────────────────────

    suspend fun reportUser(reportedUserId: String, category: String, description: String): ReportDto {
        val uid = currentUserId
        val reportedProfileDoc = firestore.collection(COLLECTION_USERS).document(reportedUserId).get().await()
        val reportedProfile = reportedProfileDoc.toObject(UserProfileDto::class.java)

        val reportId = UUID.randomUUID().toString()
        val dto = ReportDto(
            reportId = reportId,
            reporterId = uid,
            reportedUserId = reportedUserId,
            reportedUsername = reportedProfile?.username ?: "",
            category = category,
            description = description,
            status = "PENDING"
        )
        firestore.collection(COLLECTION_REPORTS).document(reportId).set(dto).await()
        return dto
    }

    // ─── Relationship Status ───────────────────────────────────────────────────

    suspend fun getRelationshipStatus(otherUserId: String): String {
        val uid = currentUserId
        val friendshipId = listOf(uid, otherUserId).sorted().joinToString("_")
        if (firestore.collection(COLLECTION_FRIENDSHIPS).document(friendshipId).get().await().exists()) {
            return "FRIENDS"
        }
        val blockId = "\${uid}_\${otherUserId}"
        if (firestore.collection(COLLECTION_BLOCKED_USERS).document(blockId).get().await().exists()) {
            return "BLOCKED"
        }
        val blockedByBlockId = "\${otherUserId}_\${uid}"
        if (firestore.collection(COLLECTION_BLOCKED_USERS).document(blockedByBlockId).get().await().exists()) {
            return "BLOCKED_BY_OTHER"
        }
        val sentRequestQuery = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", uid)
            .whereEqualTo("receiverId", otherUserId)
            .whereEqualTo("status", "PENDING")
            .get().await()
        if (!sentRequestQuery.isEmpty) return "REQUEST_SENT"

        val receivedRequestQuery = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", otherUserId)
            .whereEqualTo("receiverId", uid)
            .whereEqualTo("status", "PENDING")
            .get().await()
        if (!receivedRequestQuery.isEmpty) return "REQUEST_RECEIVED"

        return "NONE"
    }

    // ─── Search ────────────────────────────────────────────────────────────────

    suspend fun searchUsers(query: String, lastDoc: DocumentSnapshot? = null, pageSize: Int = 20): Pair<List<UserProfileDto>, DocumentSnapshot?> {
        val uid = currentUserId
        val queryLower = query.lowercase()
        val blockedIds = getBlockedUserIds(uid)
        val blockedByIds = getBlockedByUserIds(uid)
        val excludeIds = (blockedIds + blockedByIds + setOf(uid))

        var firestoreQuery = firestore.collection(COLLECTION_USERS)
            .whereGreaterThanOrEqualTo("username", queryLower)
            .whereLessThanOrEqualTo("username", queryLower + "\uf8ff")
            .limit(pageSize.toLong())

        if (lastDoc != null) firestoreQuery = firestoreQuery.startAfter(lastDoc)

        val snapshot = firestoreQuery.get().await()
        val profiles = snapshot.documents
            .mapNotNull { it.toObject(UserProfileDto::class.java) }
            .filter { it.userId !in excludeIds }

        val nextDoc = if (snapshot.documents.size == pageSize) snapshot.documents.last() else null
        return Pair(profiles, nextDoc)
    }

    // ─── Social Activity ───────────────────────────────────────────────────────

    suspend fun getSocialActivity(lastDoc: DocumentSnapshot? = null, pageSize: Int = 20): Pair<List<SocialActivityDto>, DocumentSnapshot?> {
        val uid = currentUserId
        var query = firestore.collection(COLLECTION_SOCIAL_ACTIVITY)
            .whereEqualTo("userId", uid)
            .orderBy("occurredAt", Query.Direction.DESCENDING)
            .limit(pageSize.toLong())

        if (lastDoc != null) query = query.startAfter(lastDoc)

        val snapshot = query.get().await()
        val activities = snapshot.documents.mapNotNull { it.toObject(SocialActivityDto::class.java) }
        val nextDoc = if (snapshot.documents.size == pageSize) snapshot.documents.last() else null
        return Pair(activities, nextDoc)
    }

    // ─── Presence ──────────────────────────────────────────────────────────────

    suspend fun updateOnlinePresence(isOnline: Boolean) {
        val uid = currentUserId
        val batch = firestore.batch()
        val presenceRef = firestore.collection(COLLECTION_USER_PRESENCE).document(uid)
        batch.set(presenceRef, mapOf(
            "userId" to uid,
            "isOnline" to isOnline,
            "lastActiveAt" to Timestamp.now()
        ), SetOptions.merge())
        val userRef = firestore.collection(COLLECTION_USERS).document(uid)
        batch.update(userRef, mapOf(
            "isOnline" to isOnline,
            "lastActiveAt" to Timestamp.now()
        ))
        batch.commit().await()
    }

    suspend fun markActivityAsRead(activityId: String) {
        firestore.collection(COLLECTION_SOCIAL_ACTIVITY).document(activityId)
            .update("isRead", true).await()
    }

    suspend fun markAllActivitiesAsRead() {
        val uid = currentUserId
        val unread = firestore.collection(COLLECTION_SOCIAL_ACTIVITY)
            .whereEqualTo("userId", uid)
            .whereEqualTo("isRead", false)
            .get().await()
        val batch = firestore.batch()
        for (doc in unread.documents) batch.update(doc.reference, "isRead", true)
        batch.commit().await()
    }

    // ─── Rate Limiting ─────────────────────────────────────────────────────────

    suspend fun checkRequestRateLimit(senderId: String): Boolean {
        val uid = currentUserId
        val rateLimitRef = firestore.collection(COLLECTION_RATE_LIMITS).document(uid)
        val doc = rateLimitRef.get().await()

        val now = System.currentTimeMillis()
        if (!doc.exists()) {
            rateLimitRef.set(mapOf(
                "userId" to uid,
                "requestCount" to 1,
                "windowStart" to Timestamp.now(),
                "lastRequestAt" to Timestamp.now()
            )).await()
            return true
        }

        val windowStart = doc.getTimestamp("windowStart")?.toDate()?.time ?: 0L
        val requestCount = doc.getLong("requestCount")?.toInt() ?: 0

        return if (now - windowStart > REQUEST_WINDOW_MILLIS) {
            rateLimitRef.update(mapOf(
                "requestCount" to 1,
                "windowStart" to Timestamp.now(),
                "lastRequestAt" to Timestamp.now()
            )).await()
            true
        } else if (requestCount < MAX_REQUESTS_PER_HOUR) {
            rateLimitRef.update(mapOf(
                "requestCount" to FieldValue.increment(1),
                "lastRequestAt" to Timestamp.now()
            )).await()
            true
        } else {
            false
        }
    }

    suspend fun getFriendRequestCount(userId: String): Int {
        val snapshot = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("receiverId", userId)
            .whereEqualTo("status", "PENDING")
            .get().await()
        return snapshot.size()
    }

    // ─── Real-time Flows ───────────────────────────────────────────────────────

    fun observeIncomingFriendRequests(): Flow<List<FriendRequestDto>> = callbackFlow {
        val uid = currentUserId
        val listener = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("receiverId", uid)
            .whereEqualTo("status", "PENDING")
            .orderBy("sentAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val requests = snapshot?.documents?.mapNotNull { it.toObject(FriendRequestDto::class.java) } ?: emptyList()
                trySend(requests)
            }
        awaitClose { listener.remove() }
    }

    fun observeOutgoingFriendRequests(): Flow<List<FriendRequestDto>> = callbackFlow {
        val uid = currentUserId
        val listener = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", uid)
            .whereEqualTo("status", "PENDING")
            .orderBy("sentAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val requests = snapshot?.documents?.mapNotNull { it.toObject(FriendRequestDto::class.java) } ?: emptyList()
                trySend(requests)
            }
        awaitClose { listener.remove() }
    }

    fun observeFriends(userId: String): Flow<List<FriendshipDto>> = callbackFlow {
        val listeners = mutableListOf<ListenerRegistration>()
        val combine = mutableMapOf<String, FriendshipDto>()

        val l1 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user1Id", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                snapshot?.documents?.mapNotNull { it.toObject(FriendshipDto::class.java) }?.forEach {
                    combine[it.friendshipId] = it
                }
                trySend(combine.values.toList())
            }

        val l2 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user2Id", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                snapshot?.documents?.mapNotNull { it.toObject(FriendshipDto::class.java) }?.forEach {
                    combine[it.friendshipId] = it
                }
                trySend(combine.values.toList())
            }

        listeners.addAll(listOf(l1, l2))
        awaitClose { listeners.forEach { it.remove() } }
    }

    fun observeRelationshipStatus(otherUserId: String): Flow<String> = callbackFlow {
        val uid = currentUserId
        val listeners = mutableListOf<ListenerRegistration>()

        suspend fun emitStatus() {
            trySend(getRelationshipStatus(otherUserId))
        }

        val friendshipId = listOf(uid, otherUserId).sorted().joinToString("_")
        val l1 = firestore.collection(COLLECTION_FRIENDSHIPS).document(friendshipId)
            .addSnapshotListener { _, _ -> kotlinx.coroutines.runBlocking { emitStatus() } }

        val l2 = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", uid).whereEqualTo("receiverId", otherUserId)
            .addSnapshotListener { _, _ -> kotlinx.coroutines.runBlocking { emitStatus() } }

        val l3 = firestore.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderId", otherUserId).whereEqualTo("receiverId", uid)
            .addSnapshotListener { _, _ -> kotlinx.coroutines.runBlocking { emitStatus() } }

        listeners.addAll(listOf(l1, l2, l3))
        awaitClose { listeners.forEach { it.remove() } }
    }

    fun observeUnreadActivityCount(): Flow<Int> = callbackFlow {
        val uid = currentUserId
        val listener = firestore.collection(COLLECTION_SOCIAL_ACTIVITY)
            .whereEqualTo("userId", uid)
            .whereEqualTo("isRead", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.size() ?: 0)
            }
        awaitClose { listener.remove() }
    }

    fun observeOnlineFriends(userId: String): Flow<List<FriendshipDto>> = callbackFlow {
        val l1 = firestore.collection(COLLECTION_FRIENDSHIPS)
            .whereEqualTo("user1Id", userId)
            .whereEqualTo("user2IsOnline", true)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(FriendshipDto::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { l1.remove() }
    }

    fun observeFriendRequest(requestId: String): Flow<FriendRequestDto?> = callbackFlow {
        val listener = firestore.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(FriendRequestDto::class.java))
            }
        awaitClose { listener.remove() }
    }
}
