package com.nearlink.features.chat.data.datasource.local

import com.nearlink.features.chat.data.datasource.local.dao.ChatDao
import com.nearlink.features.chat.data.datasource.local.dao.MessageDao
import com.nearlink.features.chat.data.datasource.local.dao.PendingMessageDao
import com.nearlink.features.chat.data.datasource.local.entity.ChatEntity
import com.nearlink.features.chat.data.datasource.local.entity.MessageEntity
import com.nearlink.features.chat.data.datasource.local.entity.PendingMessageEntity
import com.nearlink.features.chat.domain.model.MessageStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatLocalDataSource @Inject constructor(
    private val messageDao: MessageDao,
    private val chatDao: ChatDao,
    private val pendingMessageDao: PendingMessageDao
) {
    // Messages
    fun observeMessages(chatId: String): Flow<List<MessageEntity>> = messageDao.observeMessages(chatId)
    suspend fun getMessageById(messageId: String): MessageEntity? = messageDao.getMessageById(messageId)
    suspend fun insertMessage(message: MessageEntity) = messageDao.insertMessage(message)
    suspend fun insertMessages(messages: List<MessageEntity>) = messageDao.insertMessages(messages)
    suspend fun updateMessage(message: MessageEntity) = messageDao.updateMessage(message)
    suspend fun updateMessageStatus(messageId: String, status: MessageStatus) = messageDao.updateMessageStatus(messageId, status.name)
    suspend fun deleteMessageForMe(messageId: String) = messageDao.deleteForMe(messageId)
    suspend fun deleteMessageForEveryone(messageId: String) = messageDao.deleteForEveryone(messageId)
    suspend fun searchMessages(chatId: String, query: String): List<MessageEntity> = messageDao.searchMessages(chatId, query)
    fun observeUnreadCount(chatId: String, userId: String): Flow<Int> = messageDao.observeUnreadCount(chatId, userId)
    suspend fun markAllAsSeen(chatId: String, userId: String) = messageDao.markAllAsSeen(chatId, userId)

    // Chats
    fun observeChats(userId: String): Flow<List<ChatEntity>> = chatDao.observeChats(userId)
    fun observePinnedChats(userId: String): Flow<List<ChatEntity>> = chatDao.observePinnedChats(userId)
    fun observeArchivedChats(userId: String): Flow<List<ChatEntity>> = chatDao.observeArchivedChats(userId)
    suspend fun getChatById(chatId: String): ChatEntity? = chatDao.getChatById(chatId)
    suspend fun getChatByOtherUserId(otherUserId: String): ChatEntity? = chatDao.getChatByOtherUserId(otherUserId)
    suspend fun insertChat(chat: ChatEntity) = chatDao.insertChat(chat)
    suspend fun insertChats(chats: List<ChatEntity>) = chatDao.insertChats(chats)
    suspend fun updateChat(chat: ChatEntity) = chatDao.updateChat(chat)
    suspend fun updatePinStatus(chatId: String, pinned: Boolean) = chatDao.updatePinStatus(chatId, pinned)
    suspend fun updateArchiveStatus(chatId: String, archived: Boolean) = chatDao.updateArchiveStatus(chatId, archived)
    fun observeTotalUnreadCount(userId: String): Flow<Int> = chatDao.observeTotalUnreadCount(userId)
    suspend fun searchChats(userId: String, query: String): List<ChatEntity> = chatDao.searchChats(userId, query)
    suspend fun deleteChat(chatId: String) = chatDao.deleteChat(chatId)

    // Pending messages
    suspend fun getAllPendingMessages(): List<PendingMessageEntity> = pendingMessageDao.getAllPendingMessages()
    suspend fun insertPendingMessage(msg: PendingMessageEntity) = pendingMessageDao.insertPendingMessage(msg)
    suspend fun deletePendingMessage(messageId: String) = pendingMessageDao.deletePendingMessage(messageId)
    suspend fun incrementRetryCount(messageId: String) = pendingMessageDao.incrementRetryCount(messageId)
    fun observePendingCount(): Flow<Int> = pendingMessageDao.observePendingCount()
}
