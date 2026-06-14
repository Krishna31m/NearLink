package com.nearlink.features.nearby.domain.repository

import com.nearlink.features.nearby.domain.model.*
import kotlinx.coroutines.flow.Flow

interface NearbyRepository {
    suspend fun updateUserLocation(update: LocationUpdate): Result<Unit>
    fun observeNearbyUsers(filter: NearbyFilter): Flow<List<NearbyUser>>
    suspend fun getDiscoveryPreferences(userId: String): Result<DiscoveryPreferences>
    suspend fun updateDiscoveryPreferences(prefs: DiscoveryPreferences): Result<Unit>
    suspend fun toggleVisibility(state: VisibilityState): Result<Unit>
    suspend fun updateRadius(radius: DiscoveryRadius): Result<Unit>
    suspend fun sendFriendRequest(targetUserId: String): Result<Unit>
    suspend fun blockNearbyUser(targetUserId: String): Result<Unit>
    suspend fun getNearbyUserDetail(userId: String): Result<NearbyUser>
    fun observeOnlinePresence(userIds: List<String>): Flow<Map<String, Boolean>>
    suspend fun startLocationTracking(): Result<Unit>
    suspend fun stopLocationTracking(): Result<Unit>
}
