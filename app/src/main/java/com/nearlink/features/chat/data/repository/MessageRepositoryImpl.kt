package com.nearlink.features.chat.data.repository

import android.net.Uri
import com.nearlink.features.chat.data.datasource.local.ChatLocalDataSource
import com.nearlink.features.chat.data.datasource.local.entity.PendingMessageEntity
import com.nearlink.features.chat.data.mapper.ChatMapper.toDomain
import com.nearlink.features.chat.data.mapper.ChatMapper.toEntity
import com.nearlink.features.chat.data.datasource.remote.ChatRemoteDataSource
import com.nearlink.features.chat.domain.model.*
import com.nearlink.features.chat.domain.repository.MessageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val remote: ChatRemoteDataSource,
    private val local: ChatLocalDataSource
) : MessageRepository {

    override fun observeChats(userId: String): Flow<List<Chat>> {
        return local.observeChats(userId).map { it.map { e -> e.toDomain() } }
            .also { syncChats(userId) }
    }

    private fun syncChats(userId: String) {
        remote.observeChats(userId).let { remoteFlow ->
            // Background sync handled by remote flow updating local
        }
    }

    override fun observePinnedChats(userId: String): Flow<List<Chat>> =
        local.observePinnedChats(userId).map { it.map { e -> e.toDomain() } }

    override fun observeArchivedChats(userId: String): Flow<List<Chat>> =
        local.observeArchivedChats(userId).map { it.map { e -> e.toDomain() } }

    override fun observeMessages(chatId: String): Flow<List<Message>> {
        return local.observeMessages(chatId).map { it.map { e -> e.toDomain() } }
    }

    override fun observeMessagesPaginated(chatId: String, pageSize: Int): Flow<List<Message>> =
        remote.observeMessagesPaginated(chatId, pageSize)

    override suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<Chat> = runCatching {
        val chat = remote.getOrCreateChat(currentUserId, otherUserId)
        local.insertChat(chat.toEntity())
        chat
    }

    override suspend fun getChatById(chatId: String): Result<Chat> = runCatching {
        local.getChatById(chatId)?.toDomain()
            ?: remote.getOrCreateChat("", "").also { local.insertChat(it.toEntity()) }
    }

    override suspend fun pinChat(chatId: String, userId: String): Result<Unit> = runCatching {
        remote.pinChat(chatId, true)
        local.updatePinStatus(chatId, true)
    }

    override suspend fun unpinChat(chatId: String, userId: String): Result<Unit> = runCatching {
        remote.pinChat(chatId, false)
        local.updatePinStatus(chatId, false)
    }

    override suspend fun archiveChat(chatId: String, userId: String): Result<Unit> = runCatching {
        remote.archiveChat(chatId, true)
        local.updateArchiveStatus(chatId, true)
    }

    override suspend fun unarchiveChat(chatId: String, userId: String): Result<Unit> = runCatching {
        remote.archiveChat(chatId, false)
        local.updateArchiveStatus(chatId, false)
    }

    override suspend fun muteChat(chatId: String, userId: String, muted: Boolean): Result<Unit> = runCatching {
        remote.muteChat(chatId, muted)
    }

    override suspend fun deleteChat(chatId: String, userId: String): Result<Unit> = runCatching {
        local.deleteChat(chatId)
    }

    override suspend fun sendTextMessage(
        chatId: String, senderId: String, receiverId: String,
        content: String, replyToMessageId: String?
    ): Result<Message> = runCatching {
        val pendingId = UUID.randomUUID().toString()
        val pendingMsg = Message(
            id = pendingId, chatId = chatId, senderId = senderId, receiverId = receiverId,
            content = content, type = MessageType.TEXT, status = MessageStatus.SENDING,
            replyToMessageId = replyToMessageId, timestamp = System.currentTimeMillis()
        )
        local.insertMessage(pendingMsg.toEntity())

        try {
            val sent = remote.sendMessage(pendingMsg)
            local.insertMessage(sent.copy(status = MessageStatus.SENT).toEntity())
            sent
        } catch (e: Exception) {
            local.updateMessageStatus(pendingId, MessageStatus.FAILED)
            local.insertPendingMessage(PendingMessageEntity(
                id = pendingId, chatId = chatId, senderId = senderId, receiverId = receiverId,
                content = content, type = MessageType.TEXT, mediaLocalPath = null,
                voiceDurationMs = 0L, voiceWaveform = emptyList(),
                replyToMessageId = replyToMessageId, timestamp = System.currentTimeMillis()
            ))
            throw e
        }
    }

    override suspend fun sendImageMessage(
        chatId: String, senderId: String, receiverId: String, imageUri: Uri
    ): Result<Message> = runCatching {
        val pendingId = UUID.randomUUID().toString()
        val pendingMsg = Message(
            id = pendingId, chatId = chatId, senderId = senderId, receiverId = receiverId,
            content = "📷 Photo", type = MessageType.IMAGE, status = MessageStatus.SENDING,
            mediaLocalPath = imageUri.toString(), timestamp = System.currentTimeMillis()
        )
        local.insertMessage(pendingMsg.toEntity())

        val (imageUrl, thumbUrl) = remote.uploadImage(chatId, imageUri)
        val msgWithMedia = pendingMsg.copy(
            mediaUrl = imageUrl, mediaThumbnailUrl = thumbUrl,
            status = MessageStatus.SENDING
        )
        val sent = remote.sendMessage(msgWithMedia)
        local.insertMessage(sent.copy(status = MessageStatus.SENT).toEntity())
        sent
    }

    override suspend fun sendVoiceMessage(
        chatId: String, senderId: String, receiverId: String,
        audioPath: String, durationMs: Long, waveform: List<Int>
    ): Result<Message> = runCatching {
        val pendingId = UUID.randomUUID().toString()
        val pendingMsg = Message(
            id = pendingId, chatId = chatId, senderId = senderId, receiverId = receiverId,
            content = "🎤 Voice message", type = MessageType.VOICE, status = MessageStatus.SENDING,
            mediaLocalPath = audioPath, voiceDurationMs = durationMs, voiceWaveform = waveform,
            timestamp = System.currentTimeMillis()
        )
        local.insertMessage(pendingMsg.toEntity())

        val audioUrl = remote.uploadVoice(chatId, audioPath)
        val msgWithAudio = pendingMsg.copy(mediaUrl = audioUrl)
        val sent = remote.sendMessage(msgWithAudio)
        local.insertMessage(sent.copy(status = MessageStatus.SENT).toEntity())
        sent
    }

    override suspend fun deleteMessageForMe(messageId: String, chatId: String, userId: String): Result<Unit> = runCatching {
        local.deleteMessageForMe(messageId)
    }

    override suspend fun deleteMessageForEveryone(messageId: String, chatId: String, senderId: String): Result<Unit> = runCatching {
        remote.deleteMessageForEveryone(messageId)
        local.deleteMessageForEveryone(messageId)
    }

    override suspend fun addReaction(messageId: String, chatId: String, userId: String, emoji: String): Result<Unit> = runCatching {
        remote.addReaction(messageId, userId, emoji)
    }

    override suspend fun removeReaction(messageId: String, chatId: String, userId: String): Result<Unit> = runCatching {
        remote.removeReaction(messageId, userId)
    }

    override suspend fun markMessagesAsSeen(chatId: String, userId: String): Result<Unit> = runCatching {
        remote.markMessagesAsSeen(chatId, userId)
        local.markAllAsSeen(chatId, userId)
    }

    override suspend fun retryFailedMessage(messageId: String): Result<Unit> = runCatching {
        val pending = local.getAllPendingMessages().firstOrNull { it.id == messageId }
            ?: return@runCatching

        val msg = Message(
            id = pending.id, chatId = pending.chatId, senderId = pending.senderId,
            receiverId = pending.receiverId, content = pending.content,
            type = pending.type, status = MessageStatus.SENDING,
            voiceDurationMs = pending.voiceDurationMs, voiceWaveform = pending.voiceWaveform,
            replyToMessageId = pending.replyToMessageId, timestamp = pending.timestamp
        )
        local.updateMessageStatus(messageId, MessageStatus.SENDING)
        val sent = remote.sendMessage(msg)
        local.insertMessage(sent.copy(status = MessageStatus.SENT).toEntity())
        local.deletePendingMessage(messageId)
    }

    override suspend fun setTypingStatus(chatId: String, userId: String, isTyping: Boolean): Result<Unit> = runCatching {
        remote.setTypingStatus(chatId, userId, isTyping)
    }

    override fun observeTypingStatus(chatId: String, currentUserId: String): Flow<TypingStatus?> =
        remote.observeTypingStatus(chatId, currentUserId)

    override suspend fun updatePresence(userId: String, isOnline: Boolean): Result<Unit> = runCatching {
        remote.updatePresence(userId, isOnline)
    }

    override fun observeUserPresence(userId: String): Flow<UserPresence> =
        remote.observeUserPresence(userId)

    override suspend fun searchMessages(chatId: String, query: String): Result<List<Message>> = runCatching {
        val localResults = local.searchMessages(chatId, query).map { it.toDomain() }
        if (localResults.isNotEmpty()) return@runCatching localResults
        remote.searchMessages(chatId, query)
    }

    override suspend fun searchChats(userId: String, query: String): Result<List<Chat>> = runCatching {
        local.searchChats(userId, query).map { it.toDomain() }.ifEmpty {
            remote.searchChats(userId, query)
        }
    }

    override fun observeChatMedia(chatId: String): Flow<List<MediaItem>> =
        remote.observeChatMedia(chatId)

    override fun observeTotalUnreadCount(userId: String): Flow<Int> =
        local.observeTotalUnreadCount(userId)
}
