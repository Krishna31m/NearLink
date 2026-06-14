package com.nearlink.core.domain.model

import com.google.firebase.Timestamp

// ── User ──────────────────────────────────────────────────────────────────────
data class User(
    val uid: String = "",
    val username: String = "",
    val fullName: String = "",
    val email: String = "",
    val profileImageUrl: String = "",
    val coverImageUrl: String = "",
    val galleryImages: List<String> = emptyList(),
    val bio: String = "",
    val gender: String = "",
    val age: Int = 0,
    val city: String = "",
    val collegeOrJob: String = "",
    val relationshipStatus: String = "",
    val height: String = "",
    val interests: List<String> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val isVerified: Boolean = false,
    val isAdmin: Boolean = false,
    val isBanned: Boolean = false,
    val fcmToken: String = "",
    val friendsCount: Int = 0,
    val postsCount: Int = 0,
    val followersCount: Int = 0,
    val ghostMode: Boolean = false,
    val discoverable: Boolean = true,
    val createdAt: Long = 0L,
    // Transient / computed
    val distanceKm: Double? = null,
    val friendStatus: FriendStatus = FriendStatus.NONE,
)

enum class FriendStatus { NONE, SENT, RECEIVED, FRIENDS, BLOCKED }

// ── Location ──────────────────────────────────────────────────────────────────
data class UserLocation(
    val uid: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val geohash: String = "",
    val updatedAt: Long = 0L,
)

// ── Friend Request ────────────────────────────────────────────────────────────
data class FriendRequest(
    val requestId: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val fromUser: User? = null,
    val status: String = "pending",   // pending | accepted | rejected
    val createdAt: Long = 0L,
)

// ── Post ──────────────────────────────────────────────────────────────────────
data class Post(
    val postId: String = "",
    val userId: String = "",
    val user: User? = null,
    val imageUrls: List<String> = emptyList(),
    val caption: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isSavedByMe: Boolean = false,
    val createdAt: Long = 0L,
)

data class Comment(
    val commentId: String = "",
    val postId: String = "",
    val userId: String = "",
    val user: User? = null,
    val text: String = "",
    val createdAt: Long = 0L,
)

// ── Chat ──────────────────────────────────────────────────────────────────────
data class Chat(
    val chatId: String = "",
    val participants: List<String> = emptyList(),
    val otherUser: User? = null,
    val lastMessage: Message? = null,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val updatedAt: Long = 0L,
)

data class Message(
    val messageId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val text: String = "",
    val type: MessageType = MessageType.TEXT,
    val mediaUrl: String = "",
    val thumbnailUrl: String = "",
    val voiceNoteDurationSec: Int = 0,
    val replyTo: ReplyInfo? = null,
    val isRead: Boolean = false,
    val isDelivered: Boolean = false,
    val isDeletedForMe: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),   // userId -> emoji
    val timestamp: Long = 0L,
    // Local only
    val isSending: Boolean = false,
    val localUri: String = "",
)

data class ReplyInfo(
    val messageId: String = "",
    val senderId: String = "",
    val text: String = "",
    val type: MessageType = MessageType.TEXT,
    val mediaUrl: String = "",
)

enum class MessageType { TEXT, IMAGE, VOICE, SYSTEM }

// ── Typing ────────────────────────────────────────────────────────────────────
data class TypingStatus(
    val userId: String = "",
    val isTyping: Boolean = false,
    val timestamp: Long = 0L,
)

// ── Call ──────────────────────────────────────────────────────────────────────
data class Call(
    val callId: String = "",
    val callerId: String = "",
    val receiverId: String = "",
    val callerUser: User? = null,
    val receiverUser: User? = null,
    val type: CallType = CallType.AUDIO,
    val status: CallStatus = CallStatus.RINGING,
    val startedAt: Long = 0L,
    val endedAt: Long = 0L,
    val durationSeconds: Int = 0,
    val endReason: String = "",       // completed | missed | rejected | cancelled
)

enum class CallType { AUDIO, VIDEO }
enum class CallStatus { RINGING, ONGOING, ENDED, MISSED, REJECTED }

// ── Notification ─────────────────────────────────────────────────────────────
data class AppNotification(
    val notificationId: String = "",
    val type: NotificationType = NotificationType.GENERAL,
    val fromUserId: String = "",
    val fromUser: User? = null,
    val title: String = "",
    val body: String = "",
    val referenceId: String = "",
    val isRead: Boolean = false,
    val timestamp: Long = 0L,
)

enum class NotificationType {
    MESSAGE, CALL, FRIEND_REQUEST, FRIEND_ACCEPT,
    LIKE, COMMENT, GENERAL,
}

// ── Report ────────────────────────────────────────────────────────────────────
data class Report(
    val reportId: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reportedContentId: String = "",
    val contentType: String = "",   // user | post | message
    val reason: String = "",
    val description: String = "",
    val status: String = "pending", // pending | reviewed | actioned
    val createdAt: Long = 0L,
)
