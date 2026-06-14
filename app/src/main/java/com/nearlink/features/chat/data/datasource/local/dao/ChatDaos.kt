package com.nearlink.features.chat.data.datasource.local.dao

import androidx.room.*
import com.nearlink.features.chat.data.datasource.local.entity.ChatEntity
import com.nearlink.features.chat.data.datasource.local.entity.MessageEntity
import com.nearlink.features.chat.data.datasource.local.entity.PendingMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 AND isDeletedForEveryone = 0 ORDER BY timestamp DESC")
    fun observeMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isDeletedForMe = 0 AND isDeletedForEveryone = 0 ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getMessagesPaged(chatId: String, limit: Int, offset: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Query("UPDATE messages SET status = :status WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: String, status: String)

    @Query("UPDATE messages SET isDeletedForMe = 1 WHERE id = :messageId")
    suspend fun deleteForMe(messageId: String)

    @Query("UPDATE messages SET isDeletedForEveryone = 1, content = '' WHERE id = :messageId")
    suspend fun deleteForEveryone(messageId: String)

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND content LIKE '%' || :query || '%' AND isDeletedForMe = 0 AND isDeletedForEveryone = 0 ORDER BY timestamp DESC")
    suspend fun searchMessages(chatId: String, query: String): List<MessageEntity>

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteAllMessagesInChat(chatId: String)

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId AND status != 'SEEN' AND senderId != :userId AND isDeletedForMe = 0")
    fun observeUnreadCount(chatId: String, userId: String): Flow<Int>

    @Query("UPDATE messages SET status = 'SEEN' WHERE chatId = :chatId AND senderId != :userId AND status != 'SEEN'")
    suspend fun markAllAsSeen(chatId: String, userId: String)
}

@Dao
interface ChatDao {

    @Query("SELECT * FROM chats WHERE :userId IN (participantIds) AND isArchived = 0 ORDER BY isPinned DESC, lastMessageTimestamp DESC")
    fun observeChats(userId: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE :userId IN (participantIds) AND isPinned = 1 AND isArchived = 0 ORDER BY lastMessageTimestamp DESC")
    fun observePinnedChats(userId: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE :userId IN (participantIds) AND isArchived = 1 ORDER BY lastMessageTimestamp DESC")
    fun observeArchivedChats(userId: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE otherUserId = :otherUserId LIMIT 1")
    suspend fun getChatByOtherUserId(otherUserId: String): ChatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChats(chats: List<ChatEntity>)

    @Update
    suspend fun updateChat(chat: ChatEntity)

    @Query("UPDATE chats SET isPinned = :pinned WHERE id = :chatId")
    suspend fun updatePinStatus(chatId: String, pinned: Boolean)

    @Query("UPDATE chats SET isArchived = :archived WHERE id = :chatId")
    suspend fun updateArchiveStatus(chatId: String, archived: Boolean)

    @Query("UPDATE chats SET unreadCount = :count WHERE id = :chatId")
    suspend fun updateUnreadCount(chatId: String, count: Int)

    @Query("UPDATE chats SET lastMessage = :lastMessage, lastMessageType = :lastMessageType, lastMessageSenderId = :senderId, lastMessageTimestamp = :timestamp WHERE id = :chatId")
    suspend fun updateLastMessage(chatId: String, lastMessage: String, lastMessageType: String, senderId: String, timestamp: Long)

    @Query("SELECT SUM(unreadCount) FROM chats WHERE :userId IN (participantIds)")
    fun observeTotalUnreadCount(userId: String): Flow<Int>

    @Query("SELECT * FROM chats WHERE otherUserName LIKE '%' || :query || '%' AND :userId IN (participantIds)")
    suspend fun searchChats(userId: String, query: String): List<ChatEntity>

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)
}

@Dao
interface PendingMessageDao {

    @Query("SELECT * FROM pending_messages ORDER BY timestamp ASC")
    suspend fun getAllPendingMessages(): List<PendingMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingMessage(message: PendingMessageEntity)

    @Query("DELETE FROM pending_messages WHERE id = :messageId")
    suspend fun deletePendingMessage(messageId: String)

    @Query("UPDATE pending_messages SET retryCount = retryCount + 1 WHERE id = :messageId")
    suspend fun incrementRetryCount(messageId: String)

    @Query("SELECT COUNT(*) FROM pending_messages")
    fun observePendingCount(): Flow<Int>
}
