package com.nearlink.features.chat.domain.repository

import android.net.Uri
import com.nearlink.features.chat.domain.model.*
import kotlinx.coroutines.flow.Flow

interface MessageRepository {

    // Chat operations
    fun observeChats(userId: String): Flow<List<Chat>>
    fun observePinnedChats(userId: String): Flow<List<Chat>>
    fun observeArchivedChats(userId: String): Flow<List<Chat>>
    suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<Chat>
    suspend fun getChatById(chatId: String): Result<Chat>
    suspend fun pinChat(chatId: String, userId: String): Result<Unit>
    suspend fun unpinChat(chatId: String, userId: String): Result<Unit>
    suspend fun archiveChat(chatId: String, userId: String): Result<Unit>
    suspend fun unarchiveChat(chatId: String, userId: String): Result<Unit>
    suspend fun muteChat(chatId: String, userId: String, muted: Boolean): Result<Unit>
    suspend fun deleteChat(chatId: String, userId: String): Result<Unit>

    // Message operations
    fun observeMessages(chatId: String): Flow<List<Message>>
    fun observeMessagesPaginated(chatId: String, pageSize: Int): Flow<List<Message>>
    suspend fun sendTextMessage(chatId: String, senderId: String, receiverId: String, content: String, replyToMessageId: String? = null): Result<Message>
    suspend fun sendImageMessage(chatId: String, senderId: String, receiverId: String, imageUri: Uri): Result<Message>
    suspend fun sendVoiceMessage(chatId: String, senderId: String, receiverId: String, audioPath: String, durationMs: Long, waveform: List<Int>): Result<Message>
    suspend fun deleteMessageForMe(messageId: String, chatId: String, userId: String): Result<Unit>
    suspend fun deleteMessageForEveryone(messageId: String, chatId: String, senderId: String): Result<Unit>
    suspend fun addReaction(messageId: String, chatId: String, userId: String, emoji: String): Result<Unit>
    suspend fun removeReaction(messageId: String, chatId: String, userId: String): Result<Unit>
    suspend fun markMessagesAsSeen(chatId: String, userId: String): Result<Unit>
    suspend fun retryFailedMessage(messageId: String): Result<Unit>

    // Typing status
    suspend fun setTypingStatus(chatId: String, userId: String, isTyping: Boolean): Result<Unit>
    fun observeTypingStatus(chatId: String, currentUserId: String): Flow<TypingStatus?>

    // Presence
    suspend fun updatePresence(userId: String, isOnline: Boolean): Result<Unit>
    fun observeUserPresence(userId: String): Flow<UserPresence>

    // Search
    suspend fun searchMessages(chatId: String, query: String): Result<List<Message>>
    suspend fun searchChats(userId: String, query: String): Result<List<Chat>>

    // Media
    fun observeChatMedia(chatId: String): Flow<List<MediaItem>>

    // Unread
    fun observeTotalUnreadCount(userId: String): Flow<Int>
}
