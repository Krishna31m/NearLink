package com.nearlink.features.nearby.domain.model

data class UserLocation(
    val userId: String,
    val latitude: Double,
    val longitude: Double,
    val geoHash: String,
    val accuracy: Float,
    val timestamp: Long,
    val isOnline: Boolean,
    val visibilityState: VisibilityState,
    val lastActive: Long
)

data class NearbyUser(
    val userId: String,
    val displayName: String,
    val username: String,
    val profileImageUrl: String?,
    val age: Int,
    val city: String,
    val bio: String,
    val interests: List<String>,
    val distanceKm: Double,
    val isOnline: Boolean,
    val lastActive: Long,
    val latitude: Double,
    val longitude: Double,
    val friendStatus: FriendStatus,
    val mutualFriendsCount: Int,
    val isBlocked: Boolean
)

data class DiscoveryPreferences(
    val userId: String,
    val visibilityState: VisibilityState = VisibilityState.EVERYONE,
    val selectedFriends: List<String> = emptyList(), // For SELECTED_FRIENDS mode
    val discoveryRadius: DiscoveryRadius = DiscoveryRadius.FIVE_KM,
    val showAge: Boolean = true,
    val showDistance: Boolean = true,
    val showExactLocation: Boolean = true,
    val isDiscoverable: Boolean = true,
    val blockedUserIds: List<String> = emptyList()
)

data class LocationUpdate(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long
)

enum class VisibilityState {
    EVERYONE,           // Everyone can see
    FRIENDS_ONLY,      // Only friends can see
    SELECTED_FRIENDS,  // Only selected friends can see
    GHOST_MODE        // Nobody can see
}

enum class DiscoveryRadius(val km: Double, val label: String) {
    ONE_KM(1.0, "1 km"),
    FIVE_KM(5.0, "5 km"),
    TEN_KM(10.0, "10 km"),
    TWENTY_FIVE_KM(25.0, "25 km")
}

enum class FriendStatus {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    FRIENDS,
    BLOCKED
}

enum class DiscoveryMode {
    MAP,
    CARDS,
    GRID
}

data class NearbyFilter(
    val radius: DiscoveryRadius = DiscoveryRadius.FIVE_KM,
    val minAge: Int = 18,
    val maxAge: Int = 60,
    val showOnlineOnly: Boolean = false,
    val interests: List<String> = emptyList()
)
