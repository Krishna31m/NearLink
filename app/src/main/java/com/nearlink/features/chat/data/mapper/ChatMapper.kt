package com.nearlink.features.chat.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.nearlink.features.chat.data.datasource.local.entity.ChatEntity
import com.nearlink.features.chat.data.datasource.local.entity.MessageEntity
import com.nearlink.features.chat.domain.model.*

object ChatMapper {

    fun DocumentSnapshot.toMessage(): Message? {
        return try {
            Message(
                id = id,
                chatId = getString("chatId") ?: return null,
                senderId = getString("senderId") ?: return null,
                receiverId = getString("receiverId") ?: return null,
                content = getString("content") ?: "",
                type = MessageType.valueOf(getString("type") ?: MessageType.TEXT.name),
                status = MessageStatus.valueOf(getString("status") ?: MessageStatus.SENT.name),
                mediaUrl = getString("mediaUrl"),
                mediaThumbnailUrl = getString("mediaThumbnailUrl"),
                voiceDurationMs = getLong("voiceDurationMs") ?: 0L,
                voiceWaveform = (get("voiceWaveform") as? List<*>)?.filterIsInstance<Long>()?.map { it.toInt() } ?: emptyList(),
                replyToMessageId = getString("replyToMessageId"),
                replyToContent = getString("replyToContent"),
                replyToSenderId = getString("replyToSenderId"),
                reactions = (get("reactions") as? Map<*, *>)?.entries?.associate { (k, v) -> k.toString() to v.toString() } ?: emptyMap(),
                isDeletedForMe = getBoolean("isDeletedForMe") ?: false,
                isDeletedForEveryone = getBoolean("isDeletedForEveryone") ?: false,
                timestamp = getLong("timestamp") ?: System.currentTimeMillis(),
                editedAt = getLong("editedAt")
            )
        } catch (e: Exception) {
            null
        }
    }

    fun Message.toFirestoreMap(): Map<String, Any?> = mapOf(
        "chatId" to chatId,
        "senderId" to senderId,
        "receiverId" to receiverId,
        "content" to content,
        "type" to type.name,
        "status" to status.name,
        "mediaUrl" to mediaUrl,
        "mediaThumbnailUrl" to mediaThumbnailUrl,
        "voiceDurationMs" to voiceDurationMs,
        "voiceWaveform" to voiceWaveform,
        "replyToMessageId" to replyToMessageId,
        "replyToContent" to replyToContent,
        "replyToSenderId" to replyToSenderId,
        "reactions" to reactions,
        "isDeletedForMe" to isDeletedForMe,
        "isDeletedForEveryone" to isDeletedForEveryone,
        "timestamp" to timestamp,
        "editedAt" to editedAt
    )

    fun DocumentSnapshot.toChat(): Chat? {
        return try {
            Chat(
                id = id,
                participantIds = (get("participantIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                otherUserId = getString("otherUserId") ?: return null,
                otherUserName = getString("otherUserName") ?: "",
                otherUserPhotoUrl = getString("otherUserPhotoUrl"),
                lastMessage = getString("lastMessage") ?: "",
                lastMessageType = MessageType.valueOf(getString("lastMessageType") ?: MessageType.TEXT.name),
                lastMessageSenderId = getString("lastMessageSenderId") ?: "",
                lastMessageTimestamp = getLong("lastMessageTimestamp") ?: 0L,
                unreadCount = (getLong("unreadCount") ?: 0L).toInt(),
                isPinned = getBoolean("isPinned") ?: false,
                isArchived = getBoolean("isArchived") ?: false,
                isMuted = getBoolean("isMuted") ?: false,
                createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
                updatedAt = getLong("updatedAt") ?: System.currentTimeMillis()
            )
        } catch (e: Exception) {
            null
        }
    }

    fun DocumentSnapshot.toUserPresence(): UserPresence = UserPresence(
        userId = id,
        isOnline = getBoolean("isOnline") ?: false,
        lastSeen = getLong("lastSeen") ?: 0L,
        isTypingIn = getString("isTypingIn")
    )

    fun Message.toEntity(): MessageEntity = MessageEntity(
        id = id, chatId = chatId, senderId = senderId, receiverId = receiverId,
        content = content, type = type, status = status, mediaUrl = mediaUrl,
        mediaLocalPath = mediaLocalPath, mediaThumbnailUrl = mediaThumbnailUrl,
        voiceDurationMs = voiceDurationMs, voiceWaveform = voiceWaveform,
        replyToMessageId = replyToMessageId, replyToContent = replyToContent,
        replyToSenderId = replyToSenderId, reactions = reactions,
        isDeletedForMe = isDeletedForMe, isDeletedForEveryone = isDeletedForEveryone,
        timestamp = timestamp, editedAt = editedAt, isSynced = true
    )

    fun MessageEntity.toDomain(): Message = Message(
        id = id, chatId = chatId, senderId = senderId, receiverId = receiverId,
        content = content, type = type, status = status, mediaUrl = mediaUrl,
        mediaLocalPath = mediaLocalPath, mediaThumbnailUrl = mediaThumbnailUrl,
        voiceDurationMs = voiceDurationMs, voiceWaveform = voiceWaveform,
        replyToMessageId = replyToMessageId, replyToContent = replyToContent,
        replyToSenderId = replyToSenderId, reactions = reactions,
        isDeletedForMe = isDeletedForMe, isDeletedForEveryone = isDeletedForEveryone,
        timestamp = timestamp, editedAt = editedAt
    )

    fun Chat.toEntity(): ChatEntity = ChatEntity(
        id = id, participantIds = participantIds, otherUserId = otherUserId,
        otherUserName = otherUserName, otherUserPhotoUrl = otherUserPhotoUrl,
        lastMessage = lastMessage, lastMessageType = lastMessageType,
        lastMessageSenderId = lastMessageSenderId, lastMessageTimestamp = lastMessageTimestamp,
        unreadCount = unreadCount, isPinned = isPinned, isArchived = isArchived,
        isMuted = isMuted, createdAt = createdAt, updatedAt = updatedAt
    )

    fun ChatEntity.toDomain(): Chat = Chat(
        id = id, participantIds = participantIds, otherUserId = otherUserId,
        otherUserName = otherUserName, otherUserPhotoUrl = otherUserPhotoUrl,
        lastMessage = lastMessage, lastMessageType = lastMessageType,
        lastMessageSenderId = lastMessageSenderId, lastMessageTimestamp = lastMessageTimestamp,
        unreadCount = unreadCount, isPinned = isPinned, isArchived = isArchived,
        isMuted = isMuted, createdAt = createdAt, updatedAt = updatedAt
    )
}
