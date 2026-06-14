package com.nearlink.features.profile.data.repository

import android.net.Uri
import com.nearlink.core.data.datasource.FirebaseStorageDataSource
import com.nearlink.features.profile.data.datasource.ProfileRemoteDataSource
import com.nearlink.features.profile.data.mapper.toDomain
import com.nearlink.features.profile.data.mapper.toMap
import com.nearlink.features.profile.domain.model.GalleryImage
import com.nearlink.features.profile.domain.model.PrivacySettings
import com.nearlink.features.profile.domain.model.UserProfile
import com.nearlink.features.profile.domain.repository.ProfileRepository
import com.nearlink.features.profile.utils.ProfileCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val remoteDataSource: ProfileRemoteDataSource,
    private val storageDataSource: FirebaseStorageDataSource,
    private val cache: ProfileCache
) : ProfileRepository {

    override fun observeProfile(uid: String): Flow<Result<UserProfile>> =
        remoteDataSource.observeProfile(uid)
            .map { result -> result.map { it.toDomain() } }
            .onEach { result ->
                result.onSuccess { profile -> cache.put(uid, profile) }
            }

    override suspend fun getProfile(uid: String): Result<UserProfile> {
        cache.get(uid)?.let { return Result.success(it) }
        return remoteDataSource.getProfile(uid).map { dto ->
            val profile = dto.toDomain()
            cache.put(uid, profile)
            profile
        }
    }

    override suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        val dataMap = profile.toMap()
            .filterValues { it != null }
            .plus("username" to profile.username.lowercase())
            .mapValues { it.value as Any }
        return remoteDataSource.saveProfile(profile.uid, dataMap).also { result ->
            if (result.isSuccess) cache.put(profile.uid, profile)
        }
    }

    override suspend fun updateProfile(uid: String, fields: Map<String, Any>): Result<Unit> {
        return remoteDataSource.updateProfile(uid, fields).also { result ->
            if (result.isSuccess) cache.invalidate(uid)
        }
    }

    override suspend fun uploadProfileImage(uid: String, uri: Uri): Result<String> =
        storageDataSource.uploadProfileImage(uid, uri)

    override suspend fun uploadCoverImage(uid: String, uri: Uri): Result<String> =
        storageDataSource.uploadCoverImage(uid, uri)

    override suspend fun uploadGalleryImage(uid: String, uri: Uri, order: Int): Result<GalleryImage> {
        val urlResult = storageDataSource.uploadGalleryImage(uid, uri, order)
        return urlResult.mapCatching { url ->
            val galleryData = mapOf<String, Any?>("url" to url, "order" to order)
            val id = remoteDataSource.addGalleryImage(uid, galleryData).getOrThrow()
            GalleryImage(id = id, url = url, order = order, uploadedAt = System.currentTimeMillis())
        }
    }

    override suspend fun deleteGalleryImage(uid: String, imageId: String, imageUrl: String): Result<Unit> {
        storageDataSource.deleteImage(imageUrl)
        return remoteDataSource.deleteGalleryImage(uid, imageId)
    }

    override suspend fun reorderGalleryImages(uid: String, images: List<GalleryImage>): Result<Unit> =
        remoteDataSource.updateGalleryOrder(uid, images.map { it.id to it.order })

    override suspend fun getGalleryImages(uid: String): Result<List<GalleryImage>> =
        remoteDataSource.getGalleryImages(uid).map { dtos -> dtos.map { it.toDomain() } }

    override suspend fun isUsernameAvailable(username: String): Result<Boolean> =
        remoteDataSource.isUsernameAvailable(username.lowercase())

    override suspend fun updatePrivacySettings(uid: String, settings: PrivacySettings): Result<Unit> =
        remoteDataSource.updatePrivacySettings(uid, settings.toMap())

    override suspend fun getPrivacySettings(uid: String): Result<PrivacySettings> =
        remoteDataSource.getPrivacySettings(uid).map { it.toDomain() }

    override suspend fun updateOnlineStatus(uid: String, isOnline: Boolean): Result<Unit> =
        remoteDataSource.updateOnlineStatus(uid, isOnline)

    override suspend fun getProfileCompletion(uid: String): Result<Int> =
        getProfile(uid).map { it.profileCompletion }

    override suspend fun deleteProfileImage(uid: String, imageUrl: String): Result<Unit> =
        storageDataSource.deleteImage(imageUrl)
}
