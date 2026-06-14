package com.nearlink.features.social.domain.usecase

import com.nearlink.features.social.domain.model.*
import com.nearlink.features.social.domain.repository.SocialRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SendFriendRequestUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(receiverId: String, message: String = ""): Result<FriendRequest> {
        val rateLimitCheck = socialRepository.checkRequestRateLimit(receiverId)
        if (rateLimitCheck.isFailure) return Result.failure(rateLimitCheck.exceptionOrNull()!!)
        val allowed = rateLimitCheck.getOrDefault(false)
        if (!allowed) return Result.failure(Exception("Rate limit exceeded. Try again later."))

        val isBlocked = socialRepository.isUserBlocked(receiverId).getOrDefault(false)
        if (isBlocked) return Result.failure(Exception("Cannot send request to a blocked user."))

        val existingStatus = socialRepository.getRelationshipStatus(receiverId).getOrDefault(RelationshipStatus.NONE)
        return when (existingStatus) {
            RelationshipStatus.FRIENDS -> Result.failure(Exception("You are already friends."))
            RelationshipStatus.REQUEST_SENT -> Result.failure(Exception("Friend request already sent."))
            RelationshipStatus.REQUEST_RECEIVED -> socialRepository.acceptFriendRequest("").let {
                Result.failure(Exception("This user already sent you a request. Accept it instead."))
            }
            RelationshipStatus.BLOCKED, RelationshipStatus.BLOCKED_BY_OTHER ->
                Result.failure(Exception("Cannot interact with this user."))
            else -> socialRepository.sendFriendRequest(receiverId, message)
        }
    }
}

class AcceptFriendRequestUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(requestId: String): Result<Friendship> {
        return socialRepository.acceptFriendRequest(requestId)
    }
}

class RejectFriendRequestUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(requestId: String): Result<Unit> {
        return socialRepository.rejectFriendRequest(requestId)
    }
}

class CancelFriendRequestUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(requestId: String): Result<Unit> {
        return socialRepository.cancelFriendRequest(requestId)
    }
}

class RemoveFriendUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(friendUserId: String): Result<Unit> {
        return socialRepository.removeFriend(friendUserId)
    }
}

class BlockUserUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(userId: String, reason: String = ""): Result<BlockedUser> {
        return socialRepository.blockUser(userId, reason)
    }
}

class UnblockUserUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(blockedUserId: String): Result<Unit> {
        return socialRepository.unblockUser(blockedUserId)
    }
}

class ReportUserUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(
        reportedUserId: String,
        category: ReportCategory,
        description: String
    ): Result<Report> {
        if (description.isBlank() && category == ReportCategory.OTHER) {
            return Result.failure(Exception("Please provide a description for Other category."))
        }
        return socialRepository.reportUser(reportedUserId, category, description)
    }
}

class SearchUsersUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(
        query: String,
        pageToken: String? = null,
        pageSize: Int = 20
    ): Result<PaginatedResult<UserProfile>> {
        if (query.isBlank()) return Result.success(PaginatedResult())
        if (query.length < 2) return Result.failure(Exception("Search query must be at least 2 characters."))
        return socialRepository.searchUsers(query.trim(), pageToken, pageSize)
    }
}

class GetFriendSuggestionsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(userId: String): Result<List<FriendSuggestion>> {
        return socialRepository.getFriendSuggestions(userId)
    }
}

class GetMutualFriendsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(userId: String, otherUserId: String): Result<List<UserProfile>> {
        return socialRepository.getMutualFriends(userId, otherUserId)
    }
}

class GetFriendsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(
        userId: String,
        pageToken: String? = null,
        pageSize: Int = 20
    ): Result<PaginatedResult<Friendship>> {
        return socialRepository.getFriends(userId, pageToken, pageSize)
    }
}

class ObserveIncomingRequestsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(): Flow<List<FriendRequest>> {
        return socialRepository.observeIncomingFriendRequests()
    }
}

class ObserveOutgoingRequestsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(): Flow<List<FriendRequest>> {
        return socialRepository.observeOutgoingFriendRequests()
    }
}

class ObserveFriendsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(userId: String): Flow<List<Friendship>> {
        return socialRepository.observeFriends(userId)
    }
}

class ObserveRelationshipStatusUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(otherUserId: String): Flow<RelationshipStatus> {
        return socialRepository.observeRelationshipStatus(otherUserId)
    }
}

class ObserveOnlineFriendsUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(): Flow<List<UserProfile>> {
        return socialRepository.observeOnlineFriends()
    }
}

class GetSocialActivityUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(pageToken: String? = null): Result<PaginatedResult<SocialActivity>> {
        return socialRepository.getSocialActivity(pageToken)
    }
}

class ObserveUnreadActivityCountUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    operator fun invoke(): Flow<Int> {
        return socialRepository.observeUnreadActivityCount()
    }
}

class GetBlockedUsersUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(): Result<List<BlockedUser>> {
        return socialRepository.getBlockedUsers()
    }
}

class UpdateOnlinePresenceUseCase @Inject constructor(
    private val socialRepository: SocialRepository
) {
    suspend operator fun invoke(isOnline: Boolean): Result<Unit> {
        return socialRepository.updateOnlinePresence(isOnline)
    }
}
