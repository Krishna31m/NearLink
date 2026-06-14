package com.nearlink.features.profile.data.mapper

import com.nearlink.features.profile.data.model.GalleryImageDto
import com.nearlink.features.profile.data.model.PrivacySettingsDto
import com.nearlink.features.profile.data.model.UserProfileDto
import com.nearlink.features.profile.domain.model.GalleryImage
import com.nearlink.features.profile.domain.model.Gender
import com.nearlink.features.profile.domain.model.PrivacySettings
import com.nearlink.features.profile.domain.model.RelationshipStatus
import com.nearlink.features.profile.domain.model.UserProfile

fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    uid = uid,
    username = username,
    fullName = fullName,
    bio = bio,
    profileImageUrl = profileImageUrl,
    coverImageUrl = coverImageUrl,
    gender = runCatching { Gender.valueOf(gender) }.getOrDefault(Gender.UNSPECIFIED),
    age = age,
    city = city,
    collegeOrJob = collegeOrJob,
    relationshipStatus = runCatching { RelationshipStatus.valueOf(relationshipStatus) }.getOrDefault(RelationshipStatus.UNSPECIFIED),
    hobbies = hobbies,
    interests = interests,
    height = height,
    friendCount = friendCount,
    postCount = postCount,
    isOnline = isOnline,
    lastSeen = lastSeen,
    createdAt = createdAt?.time ?: 0L,
    updatedAt = updatedAt?.time ?: 0L,
    profileCompletion = profileCompletion
)

fun UserProfile.toDto(): UserProfileDto = UserProfileDto(
    uid = uid,
    username = username,
    fullName = fullName,
    bio = bio,
    profileImageUrl = profileImageUrl,
    coverImageUrl = coverImageUrl,
    gender = gender.name,
    age = age,
    city = city,
    collegeOrJob = collegeOrJob,
    relationshipStatus = relationshipStatus.name,
    hobbies = hobbies,
    interests = interests,
    height = height,
    friendCount = friendCount,
    postCount = postCount,
    isOnline = isOnline,
    lastSeen = lastSeen,
    profileCompletion = profileCompletion
)

fun UserProfile.toMap(): Map<String, Any?> = mapOf(
    "uid" to uid,
    "username" to username,
    "full_name" to fullName,
    "bio" to bio,
    "profile_image_url" to profileImageUrl,
    "cover_image_url" to coverImageUrl,
    "gender" to gender.name,
    "age" to age,
    "city" to city,
    "college_or_job" to collegeOrJob,
    "relationship_status" to relationshipStatus.name,
    "hobbies" to hobbies,
    "interests" to interests,
    "height" to height,
    "friend_count" to friendCount,
    "post_count" to postCount,
    "is_online" to isOnline,
    "last_seen" to lastSeen,
    "profile_completion" to profileCompletion
)

fun PrivacySettingsDto.toDomain(): PrivacySettings = PrivacySettings(
    isPublicProfile = isPublicProfile,
    showOnlineStatus = showOnlineStatus,
    showLocation = showLocation,
    showFriendList = showFriendList,
    ghostMode = ghostMode
)

fun PrivacySettings.toDto(): PrivacySettingsDto = PrivacySettingsDto(
    isPublicProfile = isPublicProfile,
    showOnlineStatus = showOnlineStatus,
    showLocation = showLocation,
    showFriendList = showFriendList,
    ghostMode = ghostMode
)

fun PrivacySettings.toMap(): Map<String, Any> = mapOf(
    "is_public_profile" to isPublicProfile,
    "show_online_status" to showOnlineStatus,
    "show_location" to showLocation,
    "show_friend_list" to showFriendList,
    "ghost_mode" to ghostMode
)

fun GalleryImageDto.toDomain(): GalleryImage = GalleryImage(
    id = id,
    url = url,
    order = order,
    uploadedAt = uploadedAt?.time ?: 0L
)

fun GalleryImage.toMap(): Map<String, Any?> = mapOf(
    "url" to url,
    "order" to order
)
