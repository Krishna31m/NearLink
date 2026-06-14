package com.nearlink.features.chat.data.datasource.remote

import android.net.Uri
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.features.chat.data.mapper.ChatMapper.toChat
import com.nearlink.features.chat.data.mapper.ChatMapper.toFirestoreMap
import com.nearlink.features.chat.data.mapper.ChatMapper.toMessage
import com.nearlink.features.chat.data.mapper.ChatMapper.toUserPresence
import com.nearlink.features.chat.domain.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    private val chatsRef = firestore.collection("chats")
    private val messagesRef = firestore.collection("messages")
    private val presenceRef = firestore.collection("user_presence")
    private val typingRef = firestore.collection("typing_status")

    fun observeChats(userId: String): Flow<List<Chat>> = callbackFlow {
        val listener = chatsRef
            .whereArrayContains("participantIds", userId)
            .whereEqualTo("isArchived", false)
            .orderBy("isPinned", Query.Direction.DESCENDING)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val chats = snapshot?.documents?.mapNotNull { it.toChat() } ?: emptyList()
                trySend(chats)
            }
        awaitClose { listener.remove() }
    }

    fun observePinnedChats(userId: String): Flow<List<Chat>> = callbackFlow {
        val listener = chatsRef
            .whereArrayContains("participantIds", userId)
            .whereEqualTo("isPinned", true)
            .whereEqualTo("isArchived", false)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.documents?.mapNotNull { it.toChat() } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    fun observeArchivedChats(userId: String): Flow<List<Chat>> = callbackFlow {
        val listener = chatsRef
            .whereArrayContains("participantIds", userId)
            .whereEqualTo("isArchived", true)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.documents?.mapNotNull { it.toChat() } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    fun observeMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = messagesRef
            .whereEqualTo("chatId", chatId)
            .whereEqualTo("isDeletedForEveryone", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val messages = snapshot?.documents?.mapNotNull { it.toMessage() } ?: emptyList()
                trySend(messages)
            }
        awaitClose { listener.remove() }
    }

    fun observeMessagesPaginated(chatId: String, pageSize: Int): Flow<List<Message>> = callbackFlow {
        val listener = messagesRef
            .whereEqualTo("chatId", chatId)
            .whereEqualTo("isDeletedForEveryone", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(pageSize.toLong())
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.documents?.mapNotNull { it.toMessage() } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Chat {
        val existing = chatsRef
            .whereArrayContains("participantIds", currentUserId)
            .get().await()
            .documents.mapNotNull { it.toChat() }
            .firstOrNull { it.participantIds.contains(otherUserId) }

        if (existing != null) return existing

        val chatId = UUID.randomUUID().toString()
        val chatData = mapOf(
            "participantIds" to listOf(currentUserId, otherUserId),
            "otherUserId" to otherUserId,
            "otherUserName" to "",
            "lastMessage" to "",
            "lastMessageType" to MessageType.TEXT.name,
            "lastMessageSenderId" to "",
            "lastMessageTimestamp" to System.currentTimeMillis(),
            "unreadCount" to 0,
            "isPinned" to false,
            "isArchived" to false,
            "isMuted" to false,
            "createdAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )
        chatsRef.document(chatId).set(chatData).await()
        return chatsRef.document(chatId).get().await().toChat()!!
    }

    suspend fun sendMessage(message: Message): Message {
        val docRef = if (message.id.isBlank()) messagesRef.document() else messagesRef.document(message.id)
        val msgWithId = message.copy(id = docRef.id)
        docRef.set(msgWithId.toFirestoreMap()).await()

        chatsRef.document(message.chatId).update(
            mapOf(
                "lastMessage" to when (message.type) {
                    MessageType.IMAGE -> "📷 Photo"
                    MessageType.VOICE -> "🎤 Voice message"
                    MessageType.TEXT -> message.content
                    else -> message.content
                },
                "lastMessageType" to message.type.name,
                "lastMessageSenderId" to message.senderId,
                "lastMessageTimestamp" to message.timestamp,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()

        chatsRef.document(message.chatId).update(
            "unreadCount", FieldValue.increment(1)
        ).await()

        return msgWithId
    }

    suspend fun uploadImage(chatId: String, imageUri: Uri): Pair<String, String> {
        val imageId = UUID.randomUUID().toString()
        
        val imageUrl = retryUpload {
            val ref = storage.reference.child("chats/$chatId/images/$imageId.jpg")
            ref.putFile(imageUri).await()
            ref.downloadUrl.await().toString()
        }

        val thumbUrl = retryUpload {
            val ref = storage.reference.child("chats/$chatId/thumbs/$imageId.jpg")
            ref.putFile(imageUri).await()
            ref.downloadUrl.await().toString()
        }

        return Pair(imageUrl, thumbUrl)
    }

    suspend fun uploadVoice(chatId: String, audioPath: String): String {
        val audioId = UUID.randomUUID().toString()
        val audioUri = Uri.parse(audioPath)
        return retryUpload {
            val audioRef = storage.reference.child("chats/$chatId/voice/$audioId.m4a")
            audioRef.putFile(audioUri).await()
            audioRef.downloadUrl.await().toString()
        }
    }

    private suspend fun <T> retryUpload(block: suspend () -> T): T {
        var lastException: Exception? = null
        for (attempt in 1..3) {
            try {
                return block()
            } catch (e: Exception) {
                lastException = e
                if (attempt < 3) kotlinx.coroutines.delay(1000L * attempt)
            }
        }
        throw lastException ?: Exception("Upload failed after 3 attempts")
    }

    suspend fun updateMessageStatus(messageId: String, status: MessageStatus) {
        messagesRef.document(messageId).update("status", status.name).await()
    }

    suspend fun deleteMessageForEveryone(messageId: String) {
        messagesRef.document(messageId).update(
            mapOf("isDeletedForEveryone" to true, "content" to "", "mediaUrl" to null)
        ).await()
    }

    suspend fun addReaction(messageId: String, userId: String, emoji: String) {
        messagesRef.document(messageId).update("reactions.$userId", emoji).await()
    }

    suspend fun removeReaction(messageId: String, userId: String) {
        messagesRef.document(messageId).update("reactions.$userId", FieldValue.delete()).await()
    }

    suspend fun markMessagesAsSeen(chatId: String, userId: String) {
        val batch = firestore.batch()
        val unseenMessages = messagesRef
            .whereEqualTo("chatId", chatId)
            .whereNotEqualTo("senderId", userId)
            .whereNotEqualTo("status", MessageStatus.SEEN.name)
            .get().await()

        unseenMessages.documents.forEach { doc ->
            batch.update(doc.reference, "status", MessageStatus.SEEN.name)
        }
        batch.update(chatsRef.document(chatId), "unreadCount", 0)
        batch.commit().await()
    }

    suspend fun pinChat(chatId: String, pin: Boolean) {
        chatsRef.document(chatId).update("isPinned", pin).await()
    }

    suspend fun archiveChat(chatId: String, archive: Boolean) {
        chatsRef.document(chatId).update("isArchived", archive).await()
    }

    suspend fun muteChat(chatId: String, muted: Boolean) {
        chatsRef.document(chatId).update("isMuted", muted).await()
    }

    suspend fun setTypingStatus(chatId: String, userId: String, isTyping: Boolean) {
        typingRef.document("${chatId}_$userId").set(
            mapOf(
                "chatId" to chatId,
                "userId" to userId,
                "isTyping" to isTyping,
                "timestamp" to System.currentTimeMillis()
            )
        ).await()
    }

    fun observeTypingStatus(chatId: String, currentUserId: String): Flow<TypingStatus?> = callbackFlow {
        val listener = typingRef
            .whereEqualTo("chatId", chatId)
            .whereNotEqualTo("userId", currentUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val typing = snapshot?.documents?.firstOrNull { doc ->
                    (doc.getBoolean("isTyping") == true) &&
                    (System.currentTimeMillis() - (doc.getLong("timestamp") ?: 0L) < 5000)
                }
                if (typing != null) {
                    trySend(TypingStatus(
                        chatId = typing.getString("chatId") ?: "",
                        userId = typing.getString("userId") ?: "",
                        isTyping = true,
                        timestamp = typing.getLong("timestamp") ?: 0L
                    ))
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun updatePresence(userId: String, isOnline: Boolean) {
        presenceRef.document(userId).set(
            mapOf(
                "isOnline" to isOnline,
                "lastSeen" to System.currentTimeMillis()
            ), com.google.firebase.firestore.SetOptions.merge()
        ).await()
    }

    fun observeUserPresence(userId: String): Flow<UserPresence> = callbackFlow {
        val listener = presenceRef.document(userId).addSnapshotListener { snapshot, error ->
            if (error != null) { close(error); return@addSnapshotListener }
            val presence = snapshot?.toUserPresence() ?: UserPresence(userId = userId)
            trySend(presence)
        }
        awaitClose { listener.remove() }
    }

    suspend fun searchMessages(chatId: String, query: String): List<Message> {
        return messagesRef
            .whereEqualTo("chatId", chatId)
            .whereEqualTo("isDeletedForEveryone", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get().await()
            .documents.mapNotNull { it.toMessage() }
            .filter { it.content.contains(query, ignoreCase = true) }
    }

    suspend fun searchChats(userId: String, query: String): List<Chat> {
        return chatsRef
            .whereArrayContains("participantIds", userId)
            .get().await()
            .documents.mapNotNull { it.toChat() }
            .filter { it.otherUserName.contains(query, ignoreCase = true) }
    }

    fun observeChatMedia(chatId: String): Flow<List<MediaItem>> = callbackFlow {
        val listener = messagesRef
            .whereEqualTo("chatId", chatId)
            .whereIn("type", listOf(MessageType.IMAGE.name, MessageType.VOICE.name))
            .whereEqualTo("isDeletedForEveryone", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val media = snapshot?.documents?.mapNotNull { doc ->
                    val msg = doc.toMessage() ?: return@mapNotNull null
                    MediaItem(
                        id = msg.id, chatId = msg.chatId, messageId = msg.id,
                        url = msg.mediaUrl ?: return@mapNotNull null,
                        thumbnailUrl = msg.mediaThumbnailUrl,
                        type = msg.type, timestamp = msg.timestamp
                    )
                } ?: emptyList()
                trySend(media)
            }
        awaitClose { listener.remove() }
    }
}
