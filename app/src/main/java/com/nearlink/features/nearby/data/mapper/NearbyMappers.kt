package com.nearlink.features.nearby.data.mapper

import com.nearlink.features.nearby.data.model.*
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.core.utils.GeoHashUtils

fun UserLocationDto.toDomain(): UserLocation = UserLocation(
    userId = userId,
    latitude = latitude,
    longitude = longitude,
    geoHash = geoHash,
    accuracy = accuracy,
    timestamp = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    isOnline = isOnline,
    visibilityState = visibilityState.toVisibilityState(),
    lastActive = lastActive
)

fun DiscoveryPreferencesDto.toDomain(): DiscoveryPreferences = DiscoveryPreferences(
    userId = userId,
    visibilityState = visibilityState.toVisibilityState(),
    selectedFriends = selectedFriends,
    discoveryRadius = discoveryRadius.toDiscoveryRadius(),
    showAge = showAge,
    showDistance = showDistance,
    showExactLocation = showExactLocation,
    isDiscoverable = isDiscoverable,
    blockedUserIds = blockedUserIds
)

fun DiscoveryPreferences.toDto(): DiscoveryPreferencesDto = DiscoveryPreferencesDto(
    userId = userId,
    visibilityState = visibilityState.name,
    selectedFriends = selectedFriends,
    discoveryRadius = discoveryRadius.km,
    showAge = showAge,
    showDistance = showDistance,
    showExactLocation = showExactLocation,
    isDiscoverable = isDiscoverable,
    blockedUserIds = blockedUserIds
)

fun String.toVisibilityState(): VisibilityState = try {
    VisibilityState.valueOf(this)
} catch (e: Exception) {
    VisibilityState.EVERYONE
}

fun Double.toDiscoveryRadius(): DiscoveryRadius = when {
    this <= 1.0 -> DiscoveryRadius.ONE_KM
    this <= 5.0 -> DiscoveryRadius.FIVE_KM
    this <= 10.0 -> DiscoveryRadius.TEN_KM
    else -> DiscoveryRadius.TWENTY_FIVE_KM
}

fun buildNearbyUser(
    profileDto: UserProfileDto,
    locationDto: UserLocationDto,
    currentLat: Double,
    currentLon: Double,
    friendStatus: FriendStatus,
    mutualCount: Int,
    prefs: DiscoveryPreferencesDto?
): NearbyUser {
    val distance = GeoHashUtils.distanceKm(
        currentLat, currentLon,
        locationDto.latitude, locationDto.longitude
    )
    return NearbyUser(
        userId = profileDto.userId,
        displayName = profileDto.displayName,
        username = profileDto.username,
        profileImageUrl = profileDto.profileImageUrl,
        age = profileDto.age,
        city = profileDto.city,
        bio = profileDto.bio,
        interests = profileDto.interests,
        distanceKm = distance,
        isOnline = locationDto.isOnline,
        lastActive = locationDto.lastActive,
        latitude = locationDto.latitude,
        longitude = locationDto.longitude,
        friendStatus = friendStatus,
        mutualFriendsCount = mutualCount,
        isBlocked = false
    )
}
