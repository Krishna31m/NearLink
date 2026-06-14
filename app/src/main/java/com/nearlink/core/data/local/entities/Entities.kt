package com.nearlink.core.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["uid"], unique = true)])
data class UserEntity(
    @PrimaryKey val uid: String,
    val username: String = "",
    val fullName: String = "",
    val email: String = "",
    val profileImageUrl: String = "",
    val coverImageUrl: String = "",
    val bio: String = "",
    val city: String = "",
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val isVerified: Boolean = false,
    val followerCount: Int = 0,
    val followingCount: Int = 0,
    val postCount: Int = 0,
    val cachedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chats", indices = [Index(value = ["chatId"], unique = true)])
data class ChatEntity(
    @PrimaryKey val chatId: String,
    val otherUserId: String = "",
    val otherUserName: String = "",
    val otherUserImageUrl: String = "",
    val lastMessage: String = "",
    val lastMessageType: String = "text",
    val lastMessageTime: Long = 0L,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isOtherUserOnline: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["messageId"], unique = true),
        Index(value = ["chatId"]),
    ],
)
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val text: String = "",
    val type: String = "text", // text | image | voice | system
    val mediaUrl: String = "",
    val replyToMessageId: String = "",
    val replyToText: String = "",
    val isRead: Boolean = false,
    val isDelivered: Boolean = false,
    val isDeletedForMe: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val reactions: String = "{}",   // JSON map userId->emoji
    val timestamp: Long = 0L,
    val localUri: String = "",       // for optimistic UI before upload
    val isSending: Boolean = false,
)

@Entity(tableName = "notifications", indices = [Index(value = ["notificationId"], unique = true)])
data class NotificationEntity(
    @PrimaryKey val notificationId: String,
    val type: String = "",           // message | call | friend_request | like | comment
    val fromUserId: String = "",
    val fromUserName: String = "",
    val fromUserImageUrl: String = "",
    val title: String = "",
    val body: String = "",
    val referenceId: String = "",    // chatId | postId | callId
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "posts", indices = [Index(value = ["id"], unique = true)])
data class PostEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val username: String,
    val userAvatar: String,
    val imageUrl: String,
    val caption: String,
    val likeCount: Int,
    val commentCount: Int,
    val hashtags: String,
    val location: String,
    val aspectRatio: Float,
    val createdAt: Long,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_history")
data class CallHistoryEntity(
    @PrimaryKey val callId: String,
    val localUserId: String,
    val remoteUserId: String,
    val remoteUserName: String,
    val remoteUserAvatar: String,
    val direction: String,
    val status: String,
    val startTime: Long,
    val endTime: Long,
    val durationSeconds: Long,
    val type: String = "AUDIO"
)
