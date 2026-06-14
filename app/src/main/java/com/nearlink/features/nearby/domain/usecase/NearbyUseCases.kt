package com.nearlink.features.nearby.domain.usecase

import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.domain.repository.NearbyRepository
import com.nearlink.core.utils.GeoHashUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UpdateLocationUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(latitude: Double, longitude: Double, accuracy: Float): Result<Unit> {
        val update = LocationUpdate(
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy,
            timestamp = System.currentTimeMillis()
        )
        return repository.updateUserLocation(update)
    }
}

class GetNearbyUsersUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    operator fun invoke(filter: NearbyFilter): Flow<List<NearbyUser>> =
        repository.observeNearbyUsers(filter)
}

class ToggleVisibilityUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(state: VisibilityState): Result<Unit> =
        repository.toggleVisibility(state)
}

class RadiusFilterUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(radius: DiscoveryRadius): Result<Unit> =
        repository.updateRadius(radius)
}

class GeoHashUseCase @Inject constructor() {
    fun encode(lat: Double, lon: Double, precision: Int = 9): String =
        GeoHashUtils.encode(lat, lon, precision)

    fun getSearchHashes(lat: Double, lon: Double, radiusKm: Double): List<String> {
        val precision = GeoHashUtils.getPrecisionForRadius(radiusKm)
        val center = GeoHashUtils.encode(lat, lon, precision)
        return GeoHashUtils.getNeighbors(center)
    }
}

class DistanceCalculationUseCase @Inject constructor() {
    operator fun invoke(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
        GeoHashUtils.distanceKm(lat1, lon1, lat2, lon2)

    fun formatDistance(distanceKm: Double, approximate: Boolean = false): String =
        if (approximate) GeoHashUtils.approximateDistance(distanceKm)
        else GeoHashUtils.formatDistance(distanceKm)
}

class SendFriendRequestUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(targetUserId: String): Result<Unit> =
        repository.sendFriendRequest(targetUserId)
}

class BlockNearbyUserUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(targetUserId: String): Result<Unit> =
        repository.blockNearbyUser(targetUserId)
}

class GetDiscoveryPreferencesUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(userId: String): Result<DiscoveryPreferences> =
        repository.getDiscoveryPreferences(userId)
}

class UpdateDiscoveryPreferencesUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(prefs: DiscoveryPreferences): Result<Unit> =
        repository.updateDiscoveryPreferences(prefs)
}

class GetNearbyUserDetailUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    suspend operator fun invoke(userId: String): Result<NearbyUser> =
        repository.getNearbyUserDetail(userId)
}

class ObserveOnlinePresenceUseCase @Inject constructor(
    private val repository: NearbyRepository
) {
    operator fun invoke(userIds: List<String>): Flow<Map<String, Boolean>> =
        repository.observeOnlinePresence(userIds)
}
