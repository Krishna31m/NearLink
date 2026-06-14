package com.nearlink.features.social.domain.repository

import com.nearlink.features.social.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SocialRepository {

    // Friend Requests
    suspend fun sendFriendRequest(receiverId: String, message: String = ""): Result<FriendRequest>
    suspend fun cancelFriendRequest(requestId: String): Result<Unit>
    suspend fun acceptFriendRequest(requestId: String): Result<Friendship>
    suspend fun rejectFriendRequest(requestId: String): Result<Unit>

    // Friendship Management
    suspend fun removeFriend(friendUserId: String): Result<Unit>
    suspend fun getFriends(userId: String, pageToken: String? = null, pageSize: Int = 20): Result<PaginatedResult<Friendship>>
    suspend fun getMutualFriends(userId: String, otherUserId: String): Result<List<UserProfile>>
    suspend fun getFriendSuggestions(userId: String): Result<List<FriendSuggestion>>

    // Blocking
    suspend fun blockUser(userId: String, reason: String = ""): Result<BlockedUser>
    suspend fun unblockUser(blockedUserId: String): Result<Unit>
    suspend fun getBlockedUsers(): Result<List<BlockedUser>>
    suspend fun isUserBlocked(userId: String): Result<Boolean>

    // Reporting
    suspend fun reportUser(reportedUserId: String, category: ReportCategory, description: String): Result<Report>

    // Relationship Status
    suspend fun getRelationshipStatus(otherUserId: String): Result<RelationshipStatus>

    // Search
    suspend fun searchUsers(query: String, pageToken: String? = null, pageSize: Int = 20): Result<PaginatedResult<UserProfile>>

    // Social Activity
    suspend fun getSocialActivity(pageToken: String? = null): Result<PaginatedResult<SocialActivity>>
    suspend fun markActivityAsRead(activityId: String): Result<Unit>
    suspend fun markAllActivitiesAsRead(): Result<Unit>

    // Real-time Flows
    fun observeIncomingFriendRequests(): Flow<List<FriendRequest>>
    fun observeOutgoingFriendRequests(): Flow<List<FriendRequest>>
    fun observeFriends(userId: String): Flow<List<Friendship>>
    fun observeRelationshipStatus(otherUserId: String): Flow<RelationshipStatus>
    fun observeUnreadActivityCount(): Flow<Int>
    fun observeOnlineFriends(): Flow<List<UserProfile>>
    fun observeFriendRequest(requestId: String): Flow<FriendRequest?>

    // Presence
    suspend fun updateOnlinePresence(isOnline: Boolean): Result<Unit>
    suspend fun getFriendsOnlineStatus(friendIds: List<String>): Result<Map<String, Boolean>>

    // Rate limiting
    suspend fun checkRequestRateLimit(senderId: String): Result<Boolean>
    suspend fun getFriendRequestCount(userId: String): Result<Int>
}
