package com.nearlink.features.profile.domain.model

data class UserProfile(
    val uid: String = "",
    val username: String = "",
    val fullName: String = "",
    val bio: String = "",
    val profileImageUrl: String = "",
    val coverImageUrl: String = "",
    val gender: Gender = Gender.UNSPECIFIED,
    val age: Int = 0,
    val city: String = "",
    val collegeOrJob: String = "",
    val relationshipStatus: RelationshipStatus = RelationshipStatus.UNSPECIFIED,
    val hobbies: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val height: Int = 0,
    val galleryImages: List<String> = emptyList(),
    val friendCount: Int = 0,
    val postCount: Int = 0,
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val profileCompletion: Int = 0,
    val privacySettings: PrivacySettings = PrivacySettings()
)

enum class Gender(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    NON_BINARY("Non-binary"),
    PREFER_NOT_TO_SAY("Prefer not to say"),
    UNSPECIFIED("Unspecified")
}

enum class RelationshipStatus(val displayName: String) {
    SINGLE("Single"),
    IN_A_RELATIONSHIP("In a Relationship"),
    MARRIED("Married"),
    DIVORCED("Divorced"),
    WIDOWED("Widowed"),
    COMPLICATED("It's Complicated"),
    UNSPECIFIED("Prefer not to say")
}

data class PrivacySettings(
    val isPublicProfile: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val showLocation: Boolean = true,
    val showFriendList: Boolean = true,
    val ghostMode: Boolean = false
)

data class GalleryImage(
    val id: String = "",
    val url: String = "",
    val order: Int = 0,
    val uploadedAt: Long = 0L
)

data class ProfileCompletion(
    val percentage: Int = 0,
    val incompleteFields: List<String> = emptyList(),
    val isOnboardingComplete: Boolean = false
)
