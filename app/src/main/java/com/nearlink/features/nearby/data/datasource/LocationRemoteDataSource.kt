package com.nearlink.features.nearby.data.datasource

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nearlink.features.nearby.data.model.UserLocationDto
import com.nearlink.features.nearby.domain.model.LocationUpdate
import com.nearlink.core.utils.GeoHashUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRemoteDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedLocationClient: FusedLocationProviderClient,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    companion object {
        private const val COLLECTION_LOCATIONS = "user_locations"
        private const val UPDATE_INTERVAL = 10_000L
        private const val FASTEST_INTERVAL = 5_000L
        private const val MIN_DISPLACEMENT = 10f
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<LocationUpdate> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL)
            .setMinUpdateIntervalMillis(FASTEST_INTERVAL)
            .setMinUpdateDistanceMeters(MIN_DISPLACEMENT)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    trySend(
                        LocationUpdate(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            accuracy = loc.accuracy,
                            timestamp = loc.time
                        )
                    )
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            request, callback, Looper.getMainLooper()
        )

        awaitClose { fusedLocationClient.removeLocationUpdates(callback) }
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): LocationUpdate? {
        return try {
            val loc = fusedLocationClient.lastLocation.await() ?: return null
            LocationUpdate(
                latitude = loc.latitude,
                longitude = loc.longitude,
                accuracy = loc.accuracy,
                timestamp = loc.time
            )
        } catch (e: Exception) { null }
    }

    suspend fun updateLocationInFirestore(update: LocationUpdate): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return try {
            val geoHash = GeoHashUtils.encode(update.latitude, update.longitude)
            val dto = UserLocationDto(
                userId = uid,
                latitude = update.latitude,
                longitude = update.longitude,
                geoHash = geoHash,
                accuracy = update.accuracy,
                isOnline = true,
                lastActive = update.timestamp
            )
            firestore.collection(COLLECTION_LOCATIONS).document(uid).set(dto).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun setOnlineStatus(isOnline: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return try {
            firestore.collection(COLLECTION_LOCATIONS).document(uid)
                .update(
                    mapOf(
                        "isOnline" to isOnline,
                        "lastActive" to System.currentTimeMillis()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    fun observeNearbyLocations(geoHashes: List<String>): Flow<List<UserLocationDto>> =
        callbackFlow {
            val listenerRegistrations = geoHashes.map { prefix ->
                firestore.collection(COLLECTION_LOCATIONS)
                    .whereGreaterThanOrEqualTo("geoHash", prefix)
                    .whereLessThanOrEqualTo("geoHash", prefix + "\uf8ff")
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) return@addSnapshotListener
                        val locations = snapshot?.documents?.mapNotNull {
                            it.toObject(UserLocationDto::class.java)
                        } ?: emptyList()
                        trySend(locations)
                    }
            }
            awaitClose { listenerRegistrations.forEach { it.remove() } }
        }

    fun observeUserOnlinePresence(userIds: List<String>): Flow<Map<String, Boolean>> =
        callbackFlow {
            if (userIds.isEmpty()) { trySend(emptyMap()); close(); return@callbackFlow }
            val reg = firestore.collection(COLLECTION_LOCATIONS)
                .whereIn("userId", userIds.take(10))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val presence = snapshot?.documents?.associate {
                        (it.getString("userId") ?: "") to (it.getBoolean("isOnline") ?: false)
                    } ?: emptyMap()
                    trySend(presence)
                }
            awaitClose { reg.remove() }
        }

    fun isGpsEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
               lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    suspend fun deleteLocationData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Not authenticated"))
        return try {
            firestore.collection(COLLECTION_LOCATIONS).document(uid).delete().await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }
}
