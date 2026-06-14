package com.nearlink.features.social.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class FriendRequestDto(
    @DocumentId val requestId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val status: String = "PENDING",
    val message: String = "",
    @ServerTimestamp val sentAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val senderUsername: String = "",
    val senderDisplayName: String = "",
    val senderProfileImageUrl: String = "",
    val mutualFriendsCount: Int = 0,
    val senderInterests: List<String> = emptyList(),
    val senderDistanceMeters: Double? = null,
    val senderIsOnline: Boolean = false,
    val senderLastActiveAt: Timestamp? = null
)

data class FriendshipDto(
    @DocumentId val friendshipId: String = "",
    val user1Id: String = "",
    val user2Id: String = "",
    val user1Username: String = "",
    val user2Username: String = "",
    val user1DisplayName: String = "",
    val user2DisplayName: String = "",
    val user1ProfileImageUrl: String = "",
    val user2ProfileImageUrl: String = "",
    @ServerTimestamp val establishedAt: Timestamp? = null,
    val lastInteractionAt: Timestamp? = null,
    val isFavorite: Boolean = false,
    val mutualFriendsCount: Int = 0,
    val user1IsOnline: Boolean = false,
    val user2IsOnline: Boolean = false,
    val user1LastActiveAt: Timestamp? = null,
    val user2LastActiveAt: Timestamp? = null
)

data class BlockedUserDto(
    @DocumentId val blockId: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedUsername: String = "",
    val blockedDisplayName: String = "",
    val blockedProfileImageUrl: String = "",
    val reason: String = "",
    @ServerTimestamp val blockedAt: Timestamp? = null
)

data class ReportDto(
    @DocumentId val reportId: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reportedUsername: String = "",
    val category: String = "OTHER",
    val description: String = "",
    @ServerTimestamp val reportedAt: Timestamp? = null,
    val status: String = "PENDING",
    val evidenceUrls: List<String> = emptyList(),
    val moderatorNotes: String = "",
    val resolvedAt: Timestamp? = null
)

data class SocialActivityDto(
    @DocumentId val activityId: String = "",
    val userId: String = "",
    val activityType: String = "",
    val targetUserId: String = "",
    val targetUsername: String = "",
    val targetDisplayName: String = "",
    val targetProfileImageUrl: String = "",
    val description: String = "",
    @ServerTimestamp val occurredAt: Timestamp? = null,
    val isRead: Boolean = false
)

data class UserPresenceDto(
    @DocumentId val userId: String = "",
    val isOnline: Boolean = false,
    val lastActiveAt: Timestamp? = null,
    val deviceToken: String = ""
)

data class UserProfileDto(
    @DocumentId val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val profileImageUrl: String = "",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val isOnline: Boolean = false,
    val lastActiveAt: Timestamp? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val city: String = "",
    val country: String = "",
    val friendsCount: Int = 0,
    val age: Int? = null,
    val isPrivate: Boolean = false,
    val createdAt: Timestamp? = null
)

data class RequestRateLimitDto(
    @DocumentId val userId: String = "",
    val requestCount: Int = 0,
    val windowStart: Timestamp? = null,
    val lastRequestAt: Timestamp? = null
)
