package com.nearlink.features.chat.data.datasource.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.nearlink.features.chat.domain.model.MessageStatus
import com.nearlink.features.chat.domain.model.MessageType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter fun fromStringList(value: List<String>): String = json.encodeToString(value)
    @TypeConverter fun toStringList(value: String): List<String> = runCatching { json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())

    @TypeConverter fun fromIntList(value: List<Int>): String = json.encodeToString(value)
    @TypeConverter fun toIntList(value: String): List<Int> = runCatching { json.decodeFromString<List<Int>>(value) }.getOrDefault(emptyList())

    @TypeConverter fun fromStringMap(value: Map<String, String>): String = json.encodeToString(value)
    @TypeConverter fun toStringMap(value: String): Map<String, String> = runCatching { json.decodeFromString<Map<String, String>>(value) }.getOrDefault(emptyMap())

    @TypeConverter fun fromMessageType(type: MessageType): String = type.name
    @TypeConverter fun toMessageType(value: String): MessageType = MessageType.valueOf(value)

    @TypeConverter fun fromMessageStatus(status: MessageStatus): String = status.name
    @TypeConverter fun toMessageStatus(value: String): MessageStatus = MessageStatus.valueOf(value)
}

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val receiverId: String,
    val content: String,
    val type: MessageType,
    val status: MessageStatus,
    val mediaUrl: String?,
    val mediaLocalPath: String?,
    val mediaThumbnailUrl: String?,
    val voiceDurationMs: Long,
    val voiceWaveform: List<Int>,
    val replyToMessageId: String?,
    val replyToContent: String?,
    val replyToSenderId: String?,
    val reactions: Map<String, String>,
    val isDeletedForMe: Boolean,
    val isDeletedForEveryone: Boolean,
    val timestamp: Long,
    val editedAt: Long?,
    val isSynced: Boolean = false
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val participantIds: List<String>,
    val otherUserId: String,
    val otherUserName: String,
    val otherUserPhotoUrl: String?,
    val lastMessage: String,
    val lastMessageType: MessageType,
    val lastMessageSenderId: String,
    val lastMessageTimestamp: Long,
    val unreadCount: Int,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isMuted: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "pending_messages")
data class PendingMessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val receiverId: String,
    val content: String,
    val type: MessageType,
    val mediaLocalPath: String?,
    val voiceDurationMs: Long,
    val voiceWaveform: List<Int>,
    val replyToMessageId: String?,
    val timestamp: Long,
    val retryCount: Int = 0
)
