package com.nearlink.features.social.domain.model

import java.util.Date

enum class RelationshipStatus {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    FRIENDS,
    BLOCKED,
    REJECTED,
    BLOCKED_BY_OTHER
}

enum class ReportCategory {
    SPAM,
    HARASSMENT,
    INAPPROPRIATE_CONTENT,
    FAKE_PROFILE,
    SCAM,
    HATE_SPEECH,
    OTHER
}

data class UserProfile(
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val profileImageUrl: String = "",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val isOnline: Boolean = false,
    val lastActiveAt: Date? = null,
    val location: UserLocation? = null,
    val mutualFriendsCount: Int = 0,
    val distanceMeters: Double? = null,
    val relationshipStatus: RelationshipStatus = RelationshipStatus.NONE,
    val friendsCount: Int = 0,
    val age: Int? = null
)

data class UserLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val city: String = "",
    val country: String = ""
)

data class FriendRequest(
    val requestId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val senderProfile: UserProfile? = null,
    val receiverProfile: UserProfile? = null,
    val status: FriendRequestStatus = FriendRequestStatus.PENDING,
    val message: String = "",
    val sentAt: Date = Date(),
    val updatedAt: Date = Date(),
    val mutualFriendsCount: Int = 0
)

enum class FriendRequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    CANCELLED,
    EXPIRED
}

data class Friendship(
    val friendshipId: String = "",
    val user1Id: String = "",
    val user2Id: String = "",
    val friendProfile: UserProfile? = null,
    val establishedAt: Date = Date(),
    val lastInteractionAt: Date = Date(),
    val isFavorite: Boolean = false,
    val mutualFriendsCount: Int = 0
)

data class BlockedUser(
    val blockId: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedUserProfile: UserProfile? = null,
    val blockedAt: Date = Date(),
    val reason: String = ""
)

data class Report(
    val reportId: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val category: ReportCategory = ReportCategory.OTHER,
    val description: String = "",
    val reportedAt: Date = Date(),
    val status: ReportStatus = ReportStatus.PENDING,
    val evidenceUrls: List<String> = emptyList()
)

enum class ReportStatus {
    PENDING,
    UNDER_REVIEW,
    RESOLVED,
    DISMISSED
}

data class SocialActivity(
    val activityId: String = "",
    val userId: String = "",
    val activityType: ActivityType = ActivityType.FRIEND_ADDED,
    val targetUserId: String = "",
    val targetUserProfile: UserProfile? = null,
    val description: String = "",
    val occurredAt: Date = Date(),
    val isRead: Boolean = false
)

enum class ActivityType {
    FRIEND_ADDED,
    FRIEND_REQUEST_SENT,
    FRIEND_REQUEST_RECEIVED,
    FRIEND_REQUEST_ACCEPTED,
    FRIEND_REQUEST_REJECTED,
    USER_BLOCKED,
    USER_UNBLOCKED,
    PROFILE_VIEWED
}

data class FriendSuggestion(
    val userProfile: UserProfile,
    val suggestionScore: Float = 0f,
    val suggestionReasons: List<SuggestionReason> = emptyList(),
    val mutualFriends: List<UserProfile> = emptyList()
)

data class SuggestionReason(
    val type: SuggestionReasonType,
    val description: String,
    val count: Int = 0
)

enum class SuggestionReasonType {
    NEARBY,
    MUTUAL_FRIENDS,
    MUTUAL_INTERESTS,
    RECENTLY_ACTIVE,
    NEW_USER
}

data class PaginatedResult<T>(
    val items: List<T> = emptyList(),
    val hasMore: Boolean = false,
    val nextPageToken: String? = null,
    val totalCount: Int = 0
)
