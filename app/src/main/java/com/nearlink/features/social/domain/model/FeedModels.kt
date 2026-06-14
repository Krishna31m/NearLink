package com.nearlink.features.social.domain.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Post(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val imageUrls: List<String> = emptyList(), // Requirement: up to 5 photos
    val caption: String = "",
    val likes: List<String> = emptyList(),
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val saveCount: Int = 0,
    val hashtags: List<String> = emptyList(),
    val location: String = "",
    val aspectRatio: Float = 1f,
    val isDeleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val date: Date? get() = createdAt?.toDate()
}

data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val text: String = "",
    val likes: List<String> = emptyList(),
    val likeCount: Int = 0,
    val replyCount: Int = 0,
    val parentCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FeedPage(
    val posts: List<Post>,
    val lastDocumentId: String?,
    val hasMore: Boolean
)

data class CreatePostRequest(
    val imageUris: List<android.net.Uri>, // Requirement: max 5 photos
    val caption: String,
    val hashtags: List<String> = emptyList(),
    val location: String = ""
)
