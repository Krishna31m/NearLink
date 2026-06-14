package com.nearlink.features.social.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.social.data.datasource.FriendRemoteDataSource
import com.nearlink.features.social.data.mapper.*
import com.nearlink.features.social.domain.model.*
import com.nearlink.features.social.domain.repository.SocialRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SocialRepositoryImpl @Inject constructor(
    private val dataSource: FriendRemoteDataSource,
    private val auth: FirebaseAuth
) : SocialRepository {

    private val currentUserId get() = auth.currentUser?.uid ?: throw IllegalStateException("Not authenticated")

    override suspend fun sendFriendRequest(receiverId: String, message: String): Result<FriendRequest> =
        runCatching { dataSource.sendFriendRequest(receiverId, message).toDomain() }

    override suspend fun cancelFriendRequest(requestId: String): Result<Unit> =
        runCatching { dataSource.cancelFriendRequest(requestId) }

    override suspend fun acceptFriendRequest(requestId: String): Result<Friendship> =
        runCatching { dataSource.acceptFriendRequest(requestId).toDomain(currentUserId) }

    override suspend fun rejectFriendRequest(requestId: String): Result<Unit> =
        runCatching { dataSource.rejectFriendRequest(requestId) }

    override suspend fun removeFriend(friendUserId: String): Result<Unit> =
        runCatching { dataSource.removeFriend(friendUserId) }

    override suspend fun getFriends(userId: String, pageToken: String?, pageSize: Int): Result<PaginatedResult<Friendship>> =
        runCatching {
            val (dtos, nextDoc) = dataSource.getFriends(userId, null, pageSize)
            PaginatedResult(
                items = dtos.map { it.toDomain(currentUserId) },
                hasMore = nextDoc != null,
                nextPageToken = nextDoc?.id,
                totalCount = dtos.size
            )
        }

    override suspend fun getMutualFriends(userId: String, otherUserId: String): Result<List<UserProfile>> =
        runCatching {
            val mutualIds = dataSource.getMutualFriends(userId, otherUserId)
            if (mutualIds.isEmpty()) return@runCatching emptyList()
            mutualIds.take(20).mapNotNull { id ->
                try {
                    val (profiles, _) = dataSource.searchUsers(id, null, 1)
                    profiles.firstOrNull()?.toDomain()
                } catch (e: Exception) { null }
            }
        }

    override suspend fun getFriendSuggestions(userId: String): Result<List<FriendSuggestion>> =
        runCatching {
            val profiles = dataSource.getFriendSuggestions(userId)
            profiles.map { profile ->
                val mutualIds = try { dataSource.getMutualFriends(userId, profile.userId) } catch (e: Exception) { emptyList() }
                val reasons = mutableListOf<SuggestionReason>()
                if (mutualIds.isNotEmpty()) {
                    reasons.add(SuggestionReason(SuggestionReasonType.MUTUAL_FRIENDS, "\${mutualIds.size} mutual friends", mutualIds.size))
                }
                if (profile.isOnline) {
                    reasons.add(SuggestionReason(SuggestionReasonType.RECENTLY_ACTIVE, "Recently active", 0))
                }
                if (profile.interests.isNotEmpty()) {
                    reasons.add(SuggestionReason(SuggestionReasonType.MUTUAL_INTERESTS, "Similar interests", profile.interests.size))
                }
                FriendSuggestion(
                    userProfile = profile.toDomain().copy(mutualFriendsCount = mutualIds.size),
                    suggestionScore = reasons.sumOf { it.count.toDouble() }.toFloat(),
                    suggestionReasons = reasons
                )
            }
        }

    override suspend fun blockUser(userId: String, reason: String): Result<BlockedUser> =
        runCatching { dataSource.blockUser(userId, reason).toDomain() }

    override suspend fun unblockUser(blockedUserId: String): Result<Unit> =
        runCatching { dataSource.unblockUser(blockedUserId) }

    override suspend fun getBlockedUsers(): Result<List<BlockedUser>> =
        runCatching { dataSource.getBlockedUsers().map { it.toDomain() } }

    override suspend fun isUserBlocked(userId: String): Result<Boolean> =
        runCatching { dataSource.isUserBlocked(userId) }

    override suspend fun reportUser(reportedUserId: String, category: ReportCategory, description: String): Result<Report> =
        runCatching { dataSource.reportUser(reportedUserId, category.name, description).toDomain() }

    override suspend fun getRelationshipStatus(otherUserId: String): Result<RelationshipStatus> =
        runCatching { RelationshipStatus.valueOf(dataSource.getRelationshipStatus(otherUserId)) }

    override suspend fun searchUsers(query: String, pageToken: String?, pageSize: Int): Result<PaginatedResult<UserProfile>> =
        runCatching {
            val (dtos, nextDoc) = dataSource.searchUsers(query, null, pageSize)
            PaginatedResult(
                items = dtos.map { it.toDomain() },
                hasMore = nextDoc != null,
                nextPageToken = nextDoc?.id,
                totalCount = dtos.size
            )
        }

    override suspend fun getSocialActivity(pageToken: String?): Result<PaginatedResult<SocialActivity>> =
        runCatching {
            val (dtos, nextDoc) = dataSource.getSocialActivity(null)
            PaginatedResult(
                items = dtos.map { it.toDomain() },
                hasMore = nextDoc != null,
                nextPageToken = nextDoc?.id,
                totalCount = dtos.size
            )
        }

    override suspend fun markActivityAsRead(activityId: String): Result<Unit> =
        runCatching { dataSource.markActivityAsRead(activityId) }

    override suspend fun markAllActivitiesAsRead(): Result<Unit> =
        runCatching { dataSource.markAllActivitiesAsRead() }

    override fun observeIncomingFriendRequests(): Flow<List<FriendRequest>> =
        dataSource.observeIncomingFriendRequests().map { list -> list.map { it.toDomain() } }

    override fun observeOutgoingFriendRequests(): Flow<List<FriendRequest>> =
        dataSource.observeOutgoingFriendRequests().map { list -> list.map { it.toDomain() } }

    override fun observeFriends(userId: String): Flow<List<Friendship>> =
        dataSource.observeFriends(userId).map { list -> list.map { it.toDomain(currentUserId) } }

    override fun observeRelationshipStatus(otherUserId: String): Flow<RelationshipStatus> =
        dataSource.observeRelationshipStatus(otherUserId).map { RelationshipStatus.valueOf(it) }

    override fun observeUnreadActivityCount(): Flow<Int> =
        dataSource.observeUnreadActivityCount()

    override fun observeOnlineFriends(): Flow<List<UserProfile>> =
        dataSource.observeOnlineFriends(currentUserId).map { list ->
            list.map { friendship ->
                val friendId = if (friendship.user1Id == currentUserId) friendship.user2Id else friendship.user1Id
                UserProfile(
                    userId = friendId,
                    username = if (friendship.user1Id == currentUserId) friendship.user2Username else friendship.user1Username,
                    displayName = if (friendship.user1Id == currentUserId) friendship.user2DisplayName else friendship.user1DisplayName,
                    profileImageUrl = if (friendship.user1Id == currentUserId) friendship.user2ProfileImageUrl else friendship.user1ProfileImageUrl,
                    isOnline = true,
                    lastActiveAt = if (friendship.user1Id == currentUserId) friendship.user2LastActiveAt?.toDate() else friendship.user1LastActiveAt?.toDate()
                )
            }
        }

    override fun observeFriendRequest(requestId: String): Flow<FriendRequest?> =
        dataSource.observeFriendRequest(requestId).map { it?.toDomain() }

    override suspend fun updateOnlinePresence(isOnline: Boolean): Result<Unit> =
        runCatching { dataSource.updateOnlinePresence(isOnline) }

    override suspend fun getFriendsOnlineStatus(friendIds: List<String>): Result<Map<String, Boolean>> =
        runCatching {
            friendIds.associateWith { false }
        }

    override suspend fun checkRequestRateLimit(senderId: String): Result<Boolean> =
        runCatching { dataSource.checkRequestRateLimit(senderId) }

    override suspend fun getFriendRequestCount(userId: String): Result<Int> =
        runCatching { dataSource.getFriendRequestCount(userId) }
}
