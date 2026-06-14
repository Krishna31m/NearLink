package com.nearlink.feed.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Post(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val imageUrl: String = "",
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
)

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

data class PostLike(
    val postId: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SavedPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val post: Post? = null,
    @ServerTimestamp val savedAt: Timestamp? = null
)

data class FeedPage(
    val posts: List<Post>,
    val lastDocumentId: String?,
    val hasMore: Boolean
)

data class CreatePostRequest(
    val imageUri: android.net.Uri,
    val caption: String,
    val hashtags: List<String>,
    val location: String
)
