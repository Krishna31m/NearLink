package com.nearlink.features.chat.domain.usecase

import android.net.Uri
import com.nearlink.features.chat.domain.model.*
import com.nearlink.features.chat.domain.repository.MessageRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun sendText(chatId: String, senderId: String, receiverId: String, content: String, replyToId: String? = null) =
        repo.sendTextMessage(chatId, senderId, receiverId, content, replyToId)

    suspend fun sendImage(chatId: String, senderId: String, receiverId: String, uri: Uri) =
        repo.sendImageMessage(chatId, senderId, receiverId, uri)

    suspend fun sendVoice(chatId: String, senderId: String, receiverId: String, path: String, duration: Long, waveform: List<Int>) =
        repo.sendVoiceMessage(chatId, senderId, receiverId, path, duration, waveform)
}

class ReceiveMessagesUseCase @Inject constructor(private val repo: MessageRepository) {
    operator fun invoke(chatId: String): Flow<List<Message>> = repo.observeMessages(chatId)
    fun paginated(chatId: String, pageSize: Int): Flow<List<Message>> = repo.observeMessagesPaginated(chatId, pageSize)
}

class ObserveChatsUseCase @Inject constructor(private val repo: MessageRepository) {
    operator fun invoke(userId: String): Flow<List<Chat>> = repo.observeChats(userId)
    fun pinned(userId: String): Flow<List<Chat>> = repo.observePinnedChats(userId)
    fun archived(userId: String): Flow<List<Chat>> = repo.observeArchivedChats(userId)
}

class GetOrCreateChatUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(currentUserId: String, otherUserId: String) =
        repo.getOrCreateChat(currentUserId, otherUserId)
}

class TypingStatusUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun setTyping(chatId: String, userId: String, isTyping: Boolean) =
        repo.setTypingStatus(chatId, userId, isTyping)

    fun observe(chatId: String, currentUserId: String): Flow<TypingStatus?> =
        repo.observeTypingStatus(chatId, currentUserId)
}

class PresenceUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun setOnline(userId: String) = repo.updatePresence(userId, true)
    suspend fun setOffline(userId: String) = repo.updatePresence(userId, false)
    fun observe(userId: String): Flow<UserPresence> = repo.observeUserPresence(userId)
}

class ArchiveChatUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun archive(chatId: String, userId: String) = repo.archiveChat(chatId, userId)
    suspend fun unarchive(chatId: String, userId: String) = repo.unarchiveChat(chatId, userId)
}

class PinChatUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun pin(chatId: String, userId: String) = repo.pinChat(chatId, userId)
    suspend fun unpin(chatId: String, userId: String) = repo.unpinChat(chatId, userId)
}

class DeleteMessageUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun forMe(messageId: String, chatId: String, userId: String) =
        repo.deleteMessageForMe(messageId, chatId, userId)

    suspend fun forEveryone(messageId: String, chatId: String, senderId: String) =
        repo.deleteMessageForEveryone(messageId, chatId, senderId)
}

class MessageReactionUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun add(messageId: String, chatId: String, userId: String, emoji: String) =
        repo.addReaction(messageId, chatId, userId, emoji)

    suspend fun remove(messageId: String, chatId: String, userId: String) =
        repo.removeReaction(messageId, chatId, userId)
}

class MarkSeenUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: String, userId: String) =
        repo.markMessagesAsSeen(chatId, userId)
}

class SearchMessagesUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun inChat(chatId: String, query: String) = repo.searchMessages(chatId, query)
    suspend fun chats(userId: String, query: String) = repo.searchChats(userId, query)
}

class VoiceNoteUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend fun send(chatId: String, senderId: String, receiverId: String, path: String, duration: Long, waveform: List<Int>) =
        repo.sendVoiceMessage(chatId, senderId, receiverId, path, duration, waveform)
}

class UploadMediaUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: String, senderId: String, receiverId: String, uri: Uri) =
        repo.sendImageMessage(chatId, senderId, receiverId, uri)
}

class ObserveUnreadCountUseCase @Inject constructor(private val repo: MessageRepository) {
    operator fun invoke(userId: String): Flow<Int> = repo.observeTotalUnreadCount(userId)
}

class ObserveChatMediaUseCase @Inject constructor(private val repo: MessageRepository) {
    operator fun invoke(chatId: String): Flow<List<MediaItem>> = repo.observeChatMedia(chatId)
}

class RetryMessageUseCase @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(messageId: String) = repo.retryFailedMessage(messageId)
}
