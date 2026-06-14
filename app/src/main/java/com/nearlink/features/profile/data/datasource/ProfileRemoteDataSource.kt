package com.nearlink.features.profile.data.datasource

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nearlink.features.profile.data.model.GalleryImageDto
import com.nearlink.features.profile.data.model.PrivacySettingsDto
import com.nearlink.features.profile.data.model.UserProfileDto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_PROFILE_SETTINGS = "profile_settings"
        const val COLLECTION_GALLERY = "user_gallery"
    }

    fun observeProfile(uid: String): Flow<Result<UserProfileDto>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val dto = snapshot.toObject(UserProfileDto::class.java)
                    if (dto != null) trySend(Result.success(dto))
                    else trySend(Result.failure(Exception("Failed to parse profile")))
                } else {
                    trySend(Result.failure(Exception("Profile not found")))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getProfile(uid: String): Result<UserProfileDto> = runCatching {
        val snapshot = firestore.collection(COLLECTION_USERS).document(uid).get().await()
        snapshot.toObject(UserProfileDto::class.java) ?: throw Exception("Profile not found")
    }

    suspend fun saveProfile(uid: String, data: Map<String, Any?>): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun updateProfile(uid: String, fields: Map<String, Any>): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update(fields)
            .await()
    }

    suspend fun isUsernameAvailable(username: String, currentUid: String = ""): Result<Boolean> = runCatching {
        val query = firestore.collection(COLLECTION_USERS)
            .whereEqualTo("username", username.lowercase())
            .get()
            .await()
        query.documents.none { it.id != currentUid }
    }

    suspend fun getGalleryImages(uid: String): Result<List<GalleryImageDto>> = runCatching {
        val snapshot = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_GALLERY)
            .orderBy("order")
            .get()
            .await()
        snapshot.toObjects(GalleryImageDto::class.java)
    }

    suspend fun addGalleryImage(uid: String, data: Map<String, Any?>): Result<String> = runCatching {
        val ref = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_GALLERY)
            .add(data)
            .await()
        ref.id
    }

    suspend fun deleteGalleryImage(uid: String, imageId: String): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_GALLERY)
            .document(imageId)
            .delete()
            .await()
    }

    suspend fun updateGalleryOrder(uid: String, images: List<Pair<String, Int>>): Result<Unit> = runCatching {
        val batch = firestore.batch()
        images.forEach { (id, order) ->
            val ref = firestore.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_GALLERY)
                .document(id)
            batch.update(ref, "order", order)
        }
        batch.commit().await()
    }

    suspend fun getPrivacySettings(uid: String): Result<PrivacySettingsDto> = runCatching {
        val snapshot = firestore.collection(COLLECTION_PROFILE_SETTINGS)
            .document(uid)
            .get()
            .await()
        snapshot.toObject(PrivacySettingsDto::class.java) ?: PrivacySettingsDto()
    }

    suspend fun updatePrivacySettings(uid: String, data: Map<String, Any>): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_PROFILE_SETTINGS)
            .document(uid)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun updateOnlineStatus(uid: String, isOnline: Boolean): Result<Unit> = runCatching {
        firestore.collection(COLLECTION_USERS).document(uid).update(
            mapOf(
                "is_online" to isOnline,
                "last_seen" to System.currentTimeMillis()
            )
        ).await()
    }
}
