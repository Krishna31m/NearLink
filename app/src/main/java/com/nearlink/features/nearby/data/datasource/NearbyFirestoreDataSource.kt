package com.nearlink.features.nearby.data.datasource

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nearlink.features.nearby.data.model.*
import com.nearlink.features.nearby.domain.model.DiscoveryPreferences
import com.nearlink.features.nearby.domain.model.FriendStatus
import com.nearlink.features.nearby.domain.model.VisibilityState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NearbyFirestoreDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    companion object {
        private const val PROFILES = "users"
        private const val LOCATIONS = "user_locations"
        private const val PREFERENCES = "discovery_preferences"
        private const val FRIEND_REQUESTS = "friend_requests"
        private const val FRIENDS = "friends"
        private const val BLOCKED_USERS = "blocked_users"
    }

    suspend fun getUserProfile(userId: String): UserProfileDto? {
        return try {
            firestore.collection(PROFILES).document(userId)
                .get().await()
                .toObject(UserProfileDto::class.java)
        } catch (e: Exception) { null }
    }

    suspend fun getUserProfiles(userIds: List<String>): List<UserProfileDto> {
        if (userIds.isEmpty()) return emptyList()
        return try {
            userIds.chunked(10).flatMap { chunk ->
                firestore.collection(PROFILES)
                    .whereIn("userId", chunk)
                    .get().await()
                    .mapNotNull { it.toObject(UserProfileDto::class.java) }
            }
        } catch (e: Exception) { emptyList() }
    }

    suspend fun getDiscoveryPreferences(userId: String): DiscoveryPreferencesDto? {
        return try {
            val doc = firestore.collection(PREFERENCES).document(userId).get().await()
            if (doc.exists()) doc.toObject(DiscoveryPreferencesDto::class.java)
            else DiscoveryPreferencesDto(userId = userId)
        } catch (e: Exception) { null }
    }

    suspend fun getDiscoveryPreferencesBulk(userIds: List<String>): Map<String, DiscoveryPreferencesDto> {
        if (userIds.isEmpty()) return emptyMap()
        return try {
            userIds.chunked(10).flatMap { chunk ->
                firestore.collection(PREFERENCES)
                    .whereIn("userId", chunk)
                    .get().await()
                    .mapNotNull { it.toObject(DiscoveryPreferencesDto::class.java) }
            }.associateBy { it.userId }
        } catch (e: Exception) { emptyMap() }
    }

    suspend fun saveDiscoveryPreferences(dto: DiscoveryPreferencesDto): Result<Unit> {
        return try {
            firestore.collection(PREFERENCES).document(dto.userId).set(dto).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun updateVisibilityState(userId: String, state: VisibilityState): Result<Unit> {
        return try {
            firestore.collection(PREFERENCES).document(userId)
                .update("visibilityState", state.name).await()
            firestore.collection(LOCATIONS).document(userId)
                .update("visibilityState", state.name).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun updateDiscoveryRadius(userId: String, radiusKm: Double): Result<Unit> {
        return try {
            firestore.collection(PREFERENCES).document(userId)
                .update("discoveryRadius", radiusKm).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun sendFriendRequest(senderId: String, receiverId: String): Result<Unit> {
        return try {
            val requestId = "${senderId}_${receiverId}"
            val dto = FriendRequestDto(
                requestId = requestId,
                senderId = senderId,
                receiverId = receiverId,
                status = "PENDING"
            )
            firestore.collection(FRIEND_REQUESTS).document(requestId).set(dto).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun getFriendStatus(currentUserId: String, targetUserId: String): FriendStatus {
        return try {
            val sentId = "${currentUserId}_${targetUserId}"
            val receivedId = "${targetUserId}_${currentUserId}"

            val sentDoc = firestore.collection(FRIEND_REQUESTS).document(sentId).get().await()
            if (sentDoc.exists()) {
                return when (sentDoc.getString("status")) {
                    "PENDING" -> FriendStatus.REQUEST_SENT
                    "ACCEPTED" -> FriendStatus.FRIENDS
                    else -> FriendStatus.NONE
                }
            }

            val receivedDoc = firestore.collection(FRIEND_REQUESTS).document(receivedId).get().await()
            if (receivedDoc.exists()) {
                return when (receivedDoc.getString("status")) {
                    "PENDING" -> FriendStatus.REQUEST_RECEIVED
                    "ACCEPTED" -> FriendStatus.FRIENDS
                    else -> FriendStatus.NONE
                }
            }

            val friendDoc = firestore.collection(FRIENDS)
                .document(currentUserId)
                .collection("list")
                .document(targetUserId)
                .get().await()
            if (friendDoc.exists()) FriendStatus.FRIENDS else FriendStatus.NONE
        } catch (e: Exception) { FriendStatus.NONE }
    }

    suspend fun blockUser(currentUserId: String, targetUserId: String): Result<Unit> {
        return try {
            val data = mapOf(
                "blockedUserId" to targetUserId,
                "timestamp" to System.currentTimeMillis()
            )
            firestore.collection(BLOCKED_USERS).document(currentUserId)
                .collection("list").document(targetUserId).set(data).await()
            firestore.collection(PREFERENCES).document(currentUserId)
                .update("blockedUserIds", com.google.firebase.firestore.FieldValue.arrayUnion(targetUserId)).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun getBlockedUserIds(userId: String): List<String> {
        return try {
            firestore.collection(BLOCKED_USERS).document(userId)
                .collection("list").get().await()
                .documents.mapNotNull { it.id }
        } catch (e: Exception) { emptyList() }
    }

    suspend fun getMutualFriendCount(currentUserId: String, targetUserId: String): Int {
        return try {
            val myFriends = firestore.collection(FRIENDS).document(currentUserId)
                .collection("list").get().await().documents.map { it.id }.toSet()
            val theirFriends = firestore.collection(FRIENDS).document(targetUserId)
                .collection("list").get().await().documents.map { it.id }.toSet()
            myFriends.intersect(theirFriends).size
        } catch (e: Exception) { 0 }
    }

    suspend fun getFriendStatusesBulk(currentUserId: String, targetUserIds: List<String>): Map<String, FriendStatus> {
        if (targetUserIds.isEmpty()) return emptyMap()
        // This is still complex due to bidirectional nature, but we can at least fetch all relevant requests
        return try {
            val sentRequests = firestore.collection(FRIEND_REQUESTS)
                .whereEqualTo("senderId", currentUserId)
                .whereIn("receiverId", targetUserIds)
                .get().await()
                .mapNotNull { it.toObject(FriendRequestDto::class.java) }

            val receivedRequests = firestore.collection(FRIEND_REQUESTS)
                .whereEqualTo("receiverId", currentUserId)
                .whereIn("senderId", targetUserIds)
                .get().await()
                .mapNotNull { it.toObject(FriendRequestDto::class.java) }

            val statusMap = mutableMapOf<String, FriendStatus>()
            sentRequests.forEach { req ->
                statusMap[req.receiverId] = when (req.status) {
                    "PENDING" -> FriendStatus.REQUEST_SENT
                    "ACCEPTED" -> FriendStatus.FRIENDS
                    else -> FriendStatus.NONE
                }
            }
            receivedRequests.forEach { req ->
                statusMap[req.senderId] = when (req.status) {
                    "PENDING" -> FriendStatus.REQUEST_RECEIVED
                    "ACCEPTED" -> FriendStatus.FRIENDS
                    else -> FriendStatus.NONE
                }
            }
            targetUserIds.forEach { id ->
                if (!statusMap.containsKey(id)) statusMap[id] = FriendStatus.NONE
            }
            statusMap
        } catch (e: Exception) { emptyMap() }
    }

    fun observeDiscoverableUserLocations(geoHashes: List<String>): Flow<List<UserLocationDto>> =
        callbackFlow {
            val results = mutableMapOf<String, List<UserLocationDto>>()
            val registrations = geoHashes.mapIndexed { index, prefix ->
                firestore.collection(LOCATIONS)
                    .whereGreaterThanOrEqualTo("geoHash", prefix)
                    .whereLessThanOrEqualTo("geoHash", prefix + "\uf8ff")
                    .addSnapshotListener { snap, err ->
                        if (err != null || snap == null) return@addSnapshotListener
                        results[prefix] = snap.documents.mapNotNull {
                            it.toObject(UserLocationDto::class.java)
                        }
                        trySend(results.values.flatten().distinctBy { it.userId })
                    }
            }
            awaitClose { registrations.forEach { it.remove() } }
        }
}
