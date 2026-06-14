package com.nearlink.features.chat.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class MessageType {
    TEXT, IMAGE, VOICE, SYSTEM, EMOJI
}

enum class MessageStatus {
    SENDING, SENT, DELIVERED, SEEN, FAILED
}

@Parcelize
data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val content: String = "",
    val type: MessageType = MessageType.TEXT,
    val status: MessageStatus = MessageStatus.SENDING,
    val mediaUrl: String? = null,
    val mediaLocalPath: String? = null,
    val mediaThumbnailUrl: String? = null,
    val voiceDurationMs: Long = 0L,
    val voiceWaveform: List<Int> = emptyList(),
    val replyToMessageId: String? = null,
    val replyToContent: String? = null,
    val replyToSenderId: String? = null,
    val reactions: Map<String, String> = emptyMap(), // userId -> emoji
    val isDeletedForMe: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val editedAt: Long? = null
) : Parcelable

@Parcelize
data class Chat(
    val id: String = "",
    val participantIds: List<String> = emptyList(),
    val otherUserId: String = "",
    val otherUserName: String = "",
    val otherUserPhotoUrl: String? = null,
    val lastMessage: String = "",
    val lastMessageType: MessageType = MessageType.TEXT,
    val lastMessageSenderId: String = "",
    val lastMessageTimestamp: Long = 0L,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class UserPresence(
    val userId: String = "",
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val isTypingIn: String? = null // chatId
) : Parcelable

data class TypingStatus(
    val chatId: String = "",
    val userId: String = "",
    val isTyping: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class MessageReaction(
    val messageId: String = "",
    val chatId: String = "",
    val userId: String = "",
    val emoji: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class MediaItem(
    val id: String = "",
    val chatId: String = "",
    val messageId: String = "",
    val url: String = "",
    val thumbnailUrl: String? = null,
    val type: MessageType = MessageType.IMAGE,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatSearchResult(
    val messages: List<Message> = emptyList(),
    val chats: List<Chat> = emptyList()
)
