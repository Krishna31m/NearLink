package com.nearlink.features.social.data.mapper

import com.nearlink.features.social.data.model.*
import com.nearlink.features.social.domain.model.*
import java.util.Date

fun FriendRequestDto.toDomain(): FriendRequest = FriendRequest(
    requestId = requestId,
    senderId = senderId,
    receiverId = receiverId,
    senderProfile = UserProfile(
        userId = senderId,
        username = senderUsername,
        displayName = senderDisplayName,
        profileImageUrl = senderProfileImageUrl,
        interests = senderInterests,
        isOnline = senderIsOnline,
        lastActiveAt = senderLastActiveAt?.toDate(),
        distanceMeters = senderDistanceMeters,
        mutualFriendsCount = mutualFriendsCount
    ),
    status = FriendRequestStatus.valueOf(status),
    message = message,
    sentAt = sentAt?.toDate() ?: Date(),
    updatedAt = updatedAt?.toDate() ?: Date(),
    mutualFriendsCount = mutualFriendsCount
)

fun FriendshipDto.toDomain(currentUserId: String): Friendship {
    val isFriend1 = user1Id == currentUserId
    return Friendship(
        friendshipId = friendshipId,
        user1Id = user1Id,
        user2Id = user2Id,
        friendProfile = UserProfile(
            userId = if (isFriend1) user2Id else user1Id,
            username = if (isFriend1) user2Username else user1Username,
            displayName = if (isFriend1) user2DisplayName else user1DisplayName,
            profileImageUrl = if (isFriend1) user2ProfileImageUrl else user1ProfileImageUrl,
            isOnline = if (isFriend1) user2IsOnline else user1IsOnline,
            lastActiveAt = if (isFriend1) user2LastActiveAt?.toDate() else user1LastActiveAt?.toDate(),
            mutualFriendsCount = mutualFriendsCount
        ),
        establishedAt = establishedAt?.toDate() ?: Date(),
        lastInteractionAt = lastInteractionAt?.toDate() ?: Date(),
        isFavorite = isFavorite,
        mutualFriendsCount = mutualFriendsCount
    )
}

fun BlockedUserDto.toDomain(): BlockedUser = BlockedUser(
    blockId = blockId,
    blockerId = blockerId,
    blockedUserId = blockedUserId,
    blockedUserProfile = UserProfile(
        userId = blockedUserId,
        username = blockedUsername,
        displayName = blockedDisplayName,
        profileImageUrl = blockedProfileImageUrl
    ),
    blockedAt = blockedAt?.toDate() ?: Date(),
    reason = reason
)

fun ReportDto.toDomain(): Report = Report(
    reportId = reportId,
    reporterId = reporterId,
    reportedUserId = reportedUserId,
    category = ReportCategory.valueOf(category),
    description = description,
    reportedAt = reportedAt?.toDate() ?: Date(),
    status = ReportStatus.valueOf(status),
    evidenceUrls = evidenceUrls
)

fun SocialActivityDto.toDomain(): SocialActivity = SocialActivity(
    activityId = activityId,
    userId = userId,
    activityType = ActivityType.valueOf(activityType),
    targetUserId = targetUserId,
    targetUserProfile = UserProfile(
        userId = targetUserId,
        username = targetUsername,
        displayName = targetDisplayName,
        profileImageUrl = targetProfileImageUrl
    ),
    description = description,
    occurredAt = occurredAt?.toDate() ?: Date(),
    isRead = isRead
)

fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    userId = userId,
    username = username,
    displayName = displayName,
    profileImageUrl = profileImageUrl,
    bio = bio,
    interests = interests,
    isOnline = isOnline,
    lastActiveAt = lastActiveAt?.toDate(),
    location = if (latitude != null && longitude != null) UserLocation(
        latitude = latitude,
        longitude = longitude,
        city = city,
        country = country
    ) else null,
    friendsCount = friendsCount,
    age = age
)
