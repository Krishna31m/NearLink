package com.nearlink.features.nearby.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class UserLocationDto(
    @DocumentId val userId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val geoHash: String = "",
    val accuracy: Float = 0f,
    val isOnline: Boolean = false,
    val visibilityState: String = "EVERYONE",
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val lastActive: Long = 0L
)

data class DiscoveryPreferencesDto(
    @DocumentId val userId: String = "",
    val visibilityState: String = "EVERYONE",
    val selectedFriends: List<String> = emptyList(),
    val discoveryRadius: Double = 5.0,
    val showAge: Boolean = true,
    val showDistance: Boolean = true,
    val showExactLocation: Boolean = true,
    val isDiscoverable: Boolean = true,
    val blockedUserIds: List<String> = emptyList()
)

data class NearbyVisibilityDto(
    @DocumentId val userId: String = "",
    val isGhostMode: Boolean = false,
    val isInvisible: Boolean = false,
    val approximateOnly: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UserProfileDto(
    @DocumentId val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val profileImageUrl: String? = null,
    val age: Int = 0,
    val city: String = "",
    val bio: String = "",
    val interests: List<String> = emptyList()
)

data class FriendRequestDto(
    @DocumentId val requestId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)
