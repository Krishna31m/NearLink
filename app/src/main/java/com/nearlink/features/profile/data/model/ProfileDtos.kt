package com.nearlink.features.profile.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class UserProfileDto(
    @DocumentId
    val uid: String = "",
    val username: String = "",
    @get:PropertyName("full_name") @set:PropertyName("full_name")
    var fullName: String = "",
    val bio: String = "",
    @get:PropertyName("profile_image_url") @set:PropertyName("profile_image_url")
    var profileImageUrl: String = "",
    @get:PropertyName("cover_image_url") @set:PropertyName("cover_image_url")
    var coverImageUrl: String = "",
    val gender: String = "UNSPECIFIED",
    val age: Int = 0,
    val city: String = "",
    @get:PropertyName("college_or_job") @set:PropertyName("college_or_job")
    var collegeOrJob: String = "",
    @get:PropertyName("relationship_status") @set:PropertyName("relationship_status")
    var relationshipStatus: String = "UNSPECIFIED",
    val hobbies: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val height: Int = 0,
    @get:PropertyName("friend_count") @set:PropertyName("friend_count")
    var friendCount: Int = 0,
    @get:PropertyName("post_count") @set:PropertyName("post_count")
    var postCount: Int = 0,
    @get:PropertyName("is_online") @set:PropertyName("is_online")
    var isOnline: Boolean = false,
    @get:PropertyName("last_seen") @set:PropertyName("last_seen")
    var lastSeen: Long = 0L,
    @get:PropertyName("created_at") @set:PropertyName("created_at")
    @ServerTimestamp var createdAt: Date? = null,
    @get:PropertyName("updated_at") @set:PropertyName("updated_at")
    @ServerTimestamp var updatedAt: Date? = null,
    @get:PropertyName("profile_completion") @set:PropertyName("profile_completion")
    var profileCompletion: Int = 0
)

data class PrivacySettingsDto(
    @get:PropertyName("is_public_profile") @set:PropertyName("is_public_profile")
    var isPublicProfile: Boolean = true,
    @get:PropertyName("show_online_status") @set:PropertyName("show_online_status")
    var showOnlineStatus: Boolean = true,
    @get:PropertyName("show_location") @set:PropertyName("show_location")
    var showLocation: Boolean = true,
    @get:PropertyName("show_friend_list") @set:PropertyName("show_friend_list")
    var showFriendList: Boolean = true,
    @get:PropertyName("ghost_mode") @set:PropertyName("ghost_mode")
    var ghostMode: Boolean = false
)

data class GalleryImageDto(
    @DocumentId
    val id: String = "",
    val url: String = "",
    val order: Int = 0,
    @get:PropertyName("uploaded_at") @set:PropertyName("uploaded_at")
    @ServerTimestamp var uploadedAt: Date? = null
)
