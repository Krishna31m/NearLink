package com.nearlink.features.nearby.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.nearby.data.datasource.LocationRemoteDataSource
import com.nearlink.features.nearby.data.datasource.NearbyFirestoreDataSource
import com.nearlink.features.nearby.data.mapper.*
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.domain.repository.NearbyRepository
import com.nearlink.core.utils.GeoHashUtils
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NearbyRepositoryImpl @Inject constructor(
    private val locationDataSource: LocationRemoteDataSource,
    private val firestoreDataSource: NearbyFirestoreDataSource,
    private val auth: FirebaseAuth
) : NearbyRepository {

    private val currentLocation = MutableStateFlow<LocationUpdate?>(null)
    private var locationJob: Job? = null

    override suspend fun updateUserLocation(update: LocationUpdate): Result<Unit> {
        currentLocation.value = update
        return locationDataSource.updateLocationInFirestore(update)
    }

    override fun observeNearbyUsers(filter: NearbyFilter): Flow<List<NearbyUser>> {
        val currentUid = auth.currentUser?.uid ?: return flowOf(emptyList())

        return currentLocation
            .filterNotNull()
            .distinctUntilChangedBy { loc ->
                GeoHashUtils.encode(loc.latitude, loc.longitude, 5)
            }
            .flatMapLatest { location ->
                val geoHashes = getSearchHashes(location.latitude, location.longitude, filter.radius.km)
                firestoreDataSource.observeDiscoverableUserLocations(geoHashes)
                    .flatMapLatest { locationDtos ->
                        if (locationDtos.isEmpty()) return@flatMapLatest flowOf(emptyList())

                        val blockedIds = firestoreDataSource.getBlockedUserIds(currentUid).toSet()
                        val filteredLocations = locationDtos
                            .filter { it.userId != currentUid && it.userId !in blockedIds }
                            .filter { locDto ->
                                GeoHashUtils.distanceKm(
                                    location.latitude, location.longitude,
                                    locDto.latitude, locDto.longitude
                                ) <= filter.radius.km
                            }

                        if (filteredLocations.isEmpty()) return@flatMapLatest flowOf(emptyList())

                        // Fetch profiles and preferences in parallel outside the loop to avoid N+1 issues and main thread blocking
                        val userIds = filteredLocations.map { it.userId }
                        
                        flow {
                            val profiles = firestoreDataSource.getUserProfiles(userIds)
                            val profileMap = profiles.associateBy { it.userId }
                            
                            val prefsMap = firestoreDataSource.getDiscoveryPreferencesBulk(userIds)
                            val statusMap = firestoreDataSource.getFriendStatusesBulk(currentUid, userIds)

                            val users = filteredLocations.mapNotNull { locDto ->
                                val profile = profileMap[locDto.userId] ?: return@mapNotNull null
                                val prefsDto = prefsMap[locDto.userId]
                                val prefs = prefsDto?.toDomain() ?: DiscoveryPreferences(locDto.userId)

                                if (!prefs.isDiscoverable) return@mapNotNull null

                                val friendStatus = statusMap[locDto.userId] ?: FriendStatus.NONE
                                if (friendStatus == FriendStatus.BLOCKED) return@mapNotNull null

                                // Privacy Check
                                val canSee = when (prefs.visibilityState) {
                                    VisibilityState.EVERYONE -> true
                                    VisibilityState.FRIENDS_ONLY -> friendStatus == FriendStatus.FRIENDS
                                    VisibilityState.SELECTED_FRIENDS -> currentUid in prefs.selectedFriends
                                    VisibilityState.GHOST_MODE -> false
                                }
                                if (!canSee) return@mapNotNull null

                                // Mutual friends still expensive, but we've removed many other calls
                                val dist = GeoHashUtils.distanceKm(
                                    location.latitude, location.longitude,
                                    locDto.latitude, locDto.longitude
                                )

                                if (filter.showOnlineOnly && !locDto.isOnline) return@mapNotNull null

                                NearbyUser(
                                    userId = profile.userId,
                                    displayName = profile.displayName,
                                    username = profile.username,
                                    profileImageUrl = profile.profileImageUrl,
                                    age = profile.age,
                                    city = profile.city,
                                    bio = profile.bio,
                                    interests = profile.interests,
                                    distanceKm = dist,
                                    isOnline = locDto.isOnline,
                                    lastActive = locDto.lastActive,
                                    latitude = locDto.latitude,
                                    longitude = locDto.longitude,
                                    friendStatus = friendStatus,
                                    mutualFriendsCount = 0, // Placeholder or fetch bulk
                                    isBlocked = false
                                )
                            }.filter { user ->
                                (filter.interests.isEmpty() ||
                                        filter.interests.any { it in user.interests }) &&
                                        user.age in filter.minAge..filter.maxAge
                            }.sortedBy { it.distanceKm }

                            emit(users)
                        }.flowOn(Dispatchers.IO)
                    }
            }.flowOn(Dispatchers.IO)
    }

    override suspend fun getDiscoveryPreferences(userId: String): Result<DiscoveryPreferences> {
        return try {
            val dto = firestoreDataSource.getDiscoveryPreferences(userId)
                ?: return Result.success(DiscoveryPreferences(userId = userId))
            Result.success(dto.toDomain())
        } catch (e: Exception) { Result.failure(e) }
    }

    override suspend fun updateDiscoveryPreferences(prefs: DiscoveryPreferences): Result<Unit> =
        firestoreDataSource.saveDiscoveryPreferences(prefs.toDto())

    override suspend fun toggleVisibility(state: VisibilityState): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return firestoreDataSource.updateVisibilityState(uid, state)
    }

    override suspend fun updateRadius(radius: DiscoveryRadius): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return firestoreDataSource.updateDiscoveryRadius(uid, radius.km)
    }

    override suspend fun sendFriendRequest(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return firestoreDataSource.sendFriendRequest(uid, targetUserId)
    }

    override suspend fun blockNearbyUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return firestoreDataSource.blockUser(uid, targetUserId)
    }

    override suspend fun getNearbyUserDetail(userId: String): Result<NearbyUser> {
        val currentUid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return try {
            val profile = firestoreDataSource.getUserProfile(userId)
                ?: return Result.failure(Exception("User not found"))

            val friendStatus = firestoreDataSource.getFriendStatus(currentUid, userId)
            val mutualCount = firestoreDataSource.getMutualFriendCount(currentUid, userId)

            val user = NearbyUser(
                userId = profile.userId,
                displayName = profile.displayName,
                username = profile.username,
                profileImageUrl = profile.profileImageUrl,
                age = profile.age,
                city = profile.city,
                bio = profile.bio,
                interests = profile.interests,
                distanceKm = 0.0,
                isOnline = false,
                lastActive = System.currentTimeMillis(),
                latitude = 0.0,
                longitude = 0.0,
                friendStatus = friendStatus,
                mutualFriendsCount = mutualCount,
                isBlocked = false
            )
            Result.success(user)
        } catch (e: Exception) { Result.failure(e) }
    }

    override fun observeOnlinePresence(userIds: List<String>): Flow<Map<String, Boolean>> =
        locationDataSource.observeUserOnlinePresence(userIds)

    override suspend fun startLocationTracking(): Result<Unit> {
        locationJob?.cancel()
        locationJob = CoroutineScope(Dispatchers.IO).launch {
            locationDataSource.observeLocationUpdates().collect { update ->
                updateUserLocation(update)
            }
        }
        return Result.success(Unit)
    }

    override suspend fun stopLocationTracking(): Result<Unit> {
        locationJob?.cancel()
        locationJob = null
        locationDataSource.setOnlineStatus(false)
        return Result.success(Unit)
    }

    private fun getSearchHashes(lat: Double, lon: Double, radiusKm: Double): List<String> {
        val precision = GeoHashUtils.getPrecisionForRadius(radiusKm)
        val center = GeoHashUtils.encode(lat, lon, precision)
        return GeoHashUtils.getNeighbors(center)
    }

    fun updateCurrentLocation(update: LocationUpdate) {
        currentLocation.value = update
    }
}
