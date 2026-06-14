package com.nearlink.core.data.local.dao

import androidx.room.*
import com.nearlink.core.data.local.entity.*
import kotlinx.coroutines.flow.Flow

// ── User DAO ──────────────────────────────────────────────────────────────────
@Dao
interface UserDao {
    @Upsert
    suspend fun upsertUser(user: UserEntity)

    @Upsert
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query("SELECT * FROM users WHERE uid = :uid")
    fun observeUser(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid")
    suspend fun getUser(uid: String): UserEntity?

    @Query("DELETE FROM users WHERE uid = :uid")
    suspend fun deleteUser(uid: String)

    @Query("DELETE FROM users WHERE cachedAt < :expiryTime")
    suspend fun evictStaleCache(expiryTime: Long)

    @Query("SELECT * FROM users WHERE uid IN (:uids)")
    suspend fun getUsersByIds(uids: List<String>): List<UserEntity>
}

// ── Chat DAO ──────────────────────────────────────────────────────────────────
@Dao
interface ChatDao {
    @Upsert
    suspend fun upsertChat(chat: ChatEntity)

    @Upsert
    suspend fun upsertChats(chats: List<ChatEntity>)

    @Query("SELECT * FROM chats WHERE isArchived = 0 ORDER BY isPinned DESC, lastMessageTime DESC")
    fun observeActiveChats(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE isArchived = 1 ORDER BY lastMessageTime DESC")
    fun observeArchivedChats(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE chatId = :chatId")
    fun observeChat(chatId: String): Flow<ChatEntity?>

    @Query("SELECT * FROM chats WHERE chatId = :chatId")
    suspend fun getChat(chatId: String): ChatEntity?

    @Query("UPDATE chats SET unreadCount = 0 WHERE chatId = :chatId")
    suspend fun clearUnread(chatId: String)

    @Query("UPDATE chats SET isPinned = :pinned WHERE chatId = :chatId")
    suspend fun setPinned(chatId: String, pinned: Boolean)

    @Query("UPDATE chats SET isArchived = :archived WHERE chatId = :chatId")
    suspend fun setArchived(chatId: String, archived: Boolean)

    @Query("DELETE FROM chats WHERE chatId = :chatId")
    suspend fun deleteChat(chatId: String)

    @Query("SELECT SUM(unreadCount) FROM chats WHERE isArchived = 0")
    fun observeTotalUnread(): Flow<Int?>
}

// ── Message DAO ───────────────────────────────────────────────────────────────
@Dao
interface MessageDao {
    @Upsert
    suspend fun upsertMessage(message: MessageEntity)

    @Upsert
    suspend fun upsertMessages(messages: List<MessageEntity>)

    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId AND isDeletedForMe = 0
        ORDER BY timestamp DESC 
        LIMIT :limit OFFSET :offset
    """)
    suspend fun getMessages(chatId: String, limit: Int, offset: Int): List<MessageEntity>

    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId AND isDeletedForMe = 0
        ORDER BY timestamp DESC 
        LIMIT :limit
    """)
    fun observeLatestMessages(chatId: String, limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE messageId = :messageId")
    suspend fun getMessage(messageId: String): MessageEntity?

    @Query("UPDATE messages SET isRead = 1 WHERE chatId = :chatId AND senderId != :myUserId")
    suspend fun markChatRead(chatId: String, myUserId: String)

    @Query("UPDATE messages SET isDeletedForMe = 1 WHERE messageId = :messageId")
    suspend fun deleteForMe(messageId: String)

    @Query("UPDATE messages SET isDeletedForEveryone = 1, text = '' WHERE messageId = :messageId")
    suspend fun deleteForEveryone(messageId: String)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteChatMessages(chatId: String)

    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId AND text LIKE '%' || :query || '%' AND isDeletedForMe = 0
        ORDER BY timestamp DESC
    """)
    suspend fun searchMessages(chatId: String, query: String): List<MessageEntity>

    @Query("UPDATE messages SET isSending = 0, isDelivered = 1 WHERE messageId = :messageId")
    suspend fun markDelivered(messageId: String)
}

// ── Post DAO ──────────────────────────────────────────────────────────────────
@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY createdAt DESC LIMIT :limit")
    fun observeFeedPosts(limit: Int = 50): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserPosts(userId: String): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId")
    suspend fun getPost(postId: String): PostEntity?

    @Upsert
    suspend fun upsertPosts(posts: List<PostEntity>)

    @Upsert
    suspend fun upsertPost(post: PostEntity)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePost(postId: String)

    @Query("DELETE FROM posts WHERE cachedAt < :threshold")
    suspend fun deleteStaleCache(threshold: Long)
}

// ── Call History DAO ──────────────────────────────────────────────────────────
@Dao
interface CallHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(call: CallHistoryEntity)

    @Query("SELECT * FROM call_history WHERE localUserId = :userId ORDER BY startTime DESC")
    fun observeCallHistory(userId: String): Flow<List<CallHistoryEntity>>

    @Query("SELECT COUNT(*) FROM call_history WHERE localUserId = :userId AND status = 'MISSED' AND direction = 'INCOMING'")
    fun observeMissedCallCount(userId: String): Flow<Int>

    @Query("DELETE FROM call_history WHERE callId = :callId")
    suspend fun deleteCall(callId: String)

    @Query("DELETE FROM call_history WHERE localUserId = :userId")
    suspend fun clearHistory(userId: String)
}

// ── Notification DAO ──────────────────────────────────────────────────────────
@Dao
interface NotificationDao {
    @Upsert
    suspend fun upsertNotification(notification: NotificationEntity)

    @Upsert
    suspend fun upsertNotifications(notifications: List<NotificationEntity>)

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("UPDATE notifications SET isRead = 1 WHERE notificationId = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE notificationId = :id")
    suspend fun deleteNotification(id: String)

    @Query("DELETE FROM notifications WHERE timestamp < :cutoff")
    suspend fun deleteOldNotifications(cutoff: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}
