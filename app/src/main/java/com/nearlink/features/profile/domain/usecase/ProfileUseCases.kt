package com.nearlink.features.profile.domain.usecase

import android.net.Uri
import com.nearlink.features.profile.domain.model.GalleryImage
import com.nearlink.features.profile.domain.model.PrivacySettings
import com.nearlink.features.profile.domain.model.ProfileCompletion
import com.nearlink.features.profile.domain.model.UserProfile
import com.nearlink.features.profile.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String): Result<UserProfile> = repository.getProfile(uid)

    fun observe(uid: String): Flow<Result<UserProfile>> = repository.observeProfile(uid)
}

class SaveProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(profile: UserProfile): Result<Unit> {
        val validationError = validateProfile(profile)
        if (validationError != null) return Result.failure(Exception(validationError))
        return repository.saveProfile(profile)
    }

    private fun validateProfile(profile: UserProfile): String? {
        if (profile.username.isBlank()) return "Username is required"
        if (profile.username.length < 3) return "Username must be at least 3 characters"
        if (profile.username.length > 30) return "Username must be at most 30 characters"
        if (!profile.username.matches(Regex("^[a-zA-Z0-9_.]+$"))) return "Username can only contain letters, numbers, underscores, and dots"
        if (profile.fullName.isBlank()) return "Full name is required"
        if (profile.fullName.length > 50) return "Full name must be at most 50 characters"
        if (profile.age < 18) return "You must be at least 18 years old"
        if (profile.age > 100) return "Please enter a valid age"
        return null
    }
}

class UpdateProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String, fields: Map<String, Any>): Result<Unit> =
        repository.updateProfile(uid, fields)
}

class UploadImageUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend fun uploadProfileImage(uid: String, uri: Uri): Result<String> =
        repository.uploadProfileImage(uid, uri)

    suspend fun uploadCoverImage(uid: String, uri: Uri): Result<String> =
        repository.uploadCoverImage(uid, uri)

    suspend fun uploadGalleryImage(uid: String, uri: Uri, order: Int): Result<GalleryImage> =
        repository.uploadGalleryImage(uid, uri, order)
}

class DeleteImageUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend fun deleteGalleryImage(uid: String, imageId: String, imageUrl: String): Result<Unit> =
        repository.deleteGalleryImage(uid, imageId, imageUrl)

    suspend fun deleteProfileImage(uid: String, imageUrl: String): Result<Unit> =
        repository.deleteProfileImage(uid, imageUrl)
}

class ProfileCompletionUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(profile: UserProfile): ProfileCompletion {
        val totalFields = 12
        var completedFields = 0
        val incompleteFields = mutableListOf<String>()

        if (profile.profileImageUrl.isNotBlank()) completedFields++ else incompleteFields.add("Profile Photo")
        if (profile.fullName.isNotBlank()) completedFields++ else incompleteFields.add("Full Name")
        if (profile.username.isNotBlank()) completedFields++ else incompleteFields.add("Username")
        if (profile.bio.isNotBlank()) completedFields++ else incompleteFields.add("Bio")
        if (profile.age > 0) completedFields++ else incompleteFields.add("Age")
        if (profile.gender.name != "UNSPECIFIED") completedFields++ else incompleteFields.add("Gender")
        if (profile.city.isNotBlank()) completedFields++ else incompleteFields.add("City")
        if (profile.collegeOrJob.isNotBlank()) completedFields++ else incompleteFields.add("College / Job")
        if (profile.relationshipStatus.name != "UNSPECIFIED") completedFields++ else incompleteFields.add("Relationship Status")
        if (profile.hobbies.isNotEmpty()) completedFields++ else incompleteFields.add("Hobbies")
        if (profile.interests.isNotEmpty()) completedFields++ else incompleteFields.add("Interests")
        if (profile.coverImageUrl.isNotBlank()) completedFields++ else incompleteFields.add("Cover Photo")

        val percentage = ((completedFields.toFloat() / totalFields) * 100).toInt()
        val isOnboardingComplete = profile.username.isNotBlank() &&
                profile.fullName.isNotBlank() &&
                profile.profileImageUrl.isNotBlank() &&
                profile.gender.name != "UNSPECIFIED" &&
                profile.age > 0

        return ProfileCompletion(
            percentage = percentage,
            incompleteFields = incompleteFields,
            isOnboardingComplete = isOnboardingComplete
        )
    }
}

class CheckUsernameAvailabilityUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(username: String): Result<Boolean> =
        repository.isUsernameAvailable(username)
}

class UpdatePrivacySettingsUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String, settings: PrivacySettings): Result<Unit> =
        repository.updatePrivacySettings(uid, settings)
}

class GetPrivacySettingsUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String): Result<PrivacySettings> =
        repository.getPrivacySettings(uid)
}

class GetGalleryImagesUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String): Result<List<GalleryImage>> =
        repository.getGalleryImages(uid)
}

class ReorderGalleryUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(uid: String, images: List<GalleryImage>): Result<Unit> =
        repository.reorderGalleryImages(uid, images)
}
