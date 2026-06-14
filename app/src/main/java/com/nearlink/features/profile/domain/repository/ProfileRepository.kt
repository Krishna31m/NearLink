package com.nearlink.features.profile.domain.repository

import android.net.Uri
import com.nearlink.features.profile.domain.model.GalleryImage
import com.nearlink.features.profile.domain.model.PrivacySettings
import com.nearlink.features.profile.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {

    fun observeProfile(uid: String): Flow<Result<UserProfile>>

    suspend fun getProfile(uid: String): Result<UserProfile>

    suspend fun saveProfile(profile: UserProfile): Result<Unit>

    suspend fun updateProfile(uid: String, fields: Map<String, Any>): Result<Unit>

    suspend fun uploadProfileImage(uid: String, uri: Uri): Result<String>

    suspend fun uploadCoverImage(uid: String, uri: Uri): Result<String>

    suspend fun uploadGalleryImage(uid: String, uri: Uri, order: Int): Result<GalleryImage>

    suspend fun deleteGalleryImage(uid: String, imageId: String, imageUrl: String): Result<Unit>

    suspend fun reorderGalleryImages(uid: String, images: List<GalleryImage>): Result<Unit>

    suspend fun getGalleryImages(uid: String): Result<List<GalleryImage>>

    suspend fun isUsernameAvailable(username: String): Result<Boolean>

    suspend fun updatePrivacySettings(uid: String, settings: PrivacySettings): Result<Unit>

    suspend fun getPrivacySettings(uid: String): Result<PrivacySettings>

    suspend fun updateOnlineStatus(uid: String, isOnline: Boolean): Result<Unit>

    suspend fun getProfileCompletion(uid: String): Result<Int>

    suspend fun deleteProfileImage(uid: String, imageUrl: String): Result<Unit>
}
