package com.nearlink.feed.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val auth: FirebaseAuth,
    @ApplicationContext private val context: Context
) {
    private val postsCollection = firestore.collection("posts")
    private val usersCollection = firestore.collection("users")
    private val PAGE_SIZE = 12L

    fun getHomeFeed(lastDocumentId: String? = null): Flow<Result<FeedPage>> = flow {
        try {
            val currentUserId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            val userDoc = usersCollection.document(currentUserId).get().await()
            val following = (userDoc.get("following") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val queryIds = (following + currentUserId).take(10)

            var query = postsCollection
                .whereIn("userId", queryIds)
                .whereEqualTo("isDeleted", false)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PAGE_SIZE)

            if (lastDocumentId != null) {
                val lastDoc = postsCollection.document(lastDocumentId).get().await()
                query = query.startAfter(lastDoc)
            }

            val snapshot = query.get().await()
            val posts = snapshot.documents.mapNotNull { it.toObject(Post::class.java) }
            val lastId = snapshot.documents.lastOrNull()?.id
            emit(Result.success(FeedPage(posts, lastId, posts.size >= PAGE_SIZE)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    fun getRealtimeFeed(): Flow<List<Post>> = callbackFlow {
        val currentUserId = auth.currentUser?.uid ?: run { close(); return@callbackFlow }
        val listener = postsCollection
            .whereEqualTo("isDeleted", false)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(PAGE_SIZE)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val posts = snapshot?.documents?.mapNotNull { it.toObject(Post::class.java) } ?: emptyList()
                trySend(posts)
            }
        awaitClose { listener.remove() }
    }

    fun getUserPosts(userId: String): Flow<List<Post>> = callbackFlow {
        val listener = postsCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isDeleted", false)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val posts = snapshot?.documents?.mapNotNull { it.toObject(Post::class.java) } ?: emptyList()
                trySend(posts)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createPost(request: CreatePostRequest): Result<Post> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("Not authenticated")
            val userDoc = usersCollection.document(currentUser.uid).get().await()
            val username = userDoc.getString("username") ?: ""
            val userAvatar = userDoc.getString("avatarUrl") ?: ""

            val compressedBytes = compressImage(request.imageUri)
            val imageRef = storage.reference.child("posts/${UUID.randomUUID()}.jpg")
            imageRef.putBytes(compressedBytes).await()
            val imageUrl = imageRef.downloadUrl.await().toString()

            val aspectRatio = getAspectRatio(request.imageUri)
            val hashtags = extractHashtags(request.caption) + request.hashtags

            val post = Post(
                userId = currentUser.uid,
                username = username,
                userAvatar = userAvatar,
                imageUrl = imageUrl,
                caption = request.caption,
                hashtags = hashtags.distinct(),
                location = request.location,
                aspectRatio = aspectRatio
            )

            val docRef = postsCollection.add(post).await()
            val createdPost = post.copy(id = docRef.id)
            firestore.runTransaction { transaction ->
                val userRef = usersCollection.document(currentUser.uid)
                transaction.update(userRef, "postCount", FieldValue.increment(1))
            }.await()
            Result.success(createdPost)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLike(postId: String): Result<Boolean> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            val postRef = postsCollection.document(postId)
            var isLiked = false

            firestore.runTransaction { transaction ->
                val post = transaction.get(postRef).toObject(Post::class.java) ?: throw Exception("Post not found")
                isLiked = currentUserId in post.likes
                if (isLiked) {
                    transaction.update(postRef, "likes", FieldValue.arrayRemove(currentUserId))
                    transaction.update(postRef, "likeCount", FieldValue.increment(-1))
                } else {
                    transaction.update(postRef, "likes", FieldValue.arrayUnion(currentUserId))
                    transaction.update(postRef, "likeCount", FieldValue.increment(1))
                }
            }.await()

            if (!isLiked) {
                val post = postRef.get().await().toObject(Post::class.java)
                if (post != null && post.userId != currentUserId) {
                    firestore.collection("notifications").add(
                        mapOf(
                            "type" to "like",
                            "fromUserId" to currentUserId,
                            "toUserId" to post.userId,
                            "postId" to postId,
                            "postImage" to post.imageUrl,
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(!isLiked)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, text: String, parentCommentId: String = ""): Result<Comment> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("Not authenticated")
            val userDoc = usersCollection.document(currentUser.uid).get().await()
            val comment = Comment(
                postId = postId,
                userId = currentUser.uid,
                username = userDoc.getString("username") ?: "",
                userAvatar = userDoc.getString("avatarUrl") ?: "",
                text = text,
                parentCommentId = parentCommentId
            )
            val docRef = firestore.collection("posts/$postId/comments").add(comment).await()
            firestore.runTransaction { transaction ->
                val postRef = postsCollection.document(postId)
                transaction.update(postRef, "commentCount", FieldValue.increment(1))
            }.await()
            Result.success(comment.copy(id = docRef.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = firestore.collection("posts/$postId/comments")
            .whereEqualTo("parentCommentId", "")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val comments = snapshot?.documents?.mapNotNull { it.toObject(Comment::class.java) } ?: emptyList()
                trySend(comments)
            }
        awaitClose { listener.remove() }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            val post = postsCollection.document(postId).get().await().toObject(Post::class.java)
                ?: throw Exception("Post not found")
            if (post.userId != currentUserId) throw Exception("Unauthorized")
            postsCollection.document(postId).update("isDeleted", true).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun savePost(postId: String): Result<Boolean> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            val savedRef = firestore.collection("users/$currentUserId/saved")
            val existing = savedRef.whereEqualTo("postId", postId).get().await()
            if (existing.isEmpty) {
                savedRef.add(SavedPost(userId = currentUserId, postId = postId)).await()
                postsCollection.document(postId).update("saveCount", FieldValue.increment(1)).await()
                Result.success(true)
            } else {
                existing.documents.forEach { it.reference.delete().await() }
                postsCollection.document(postId).update("saveCount", FieldValue.increment(-1)).await()
                Result.success(false)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getSavedPosts(): Flow<List<Post>> = callbackFlow {
        val currentUserId = auth.currentUser?.uid ?: run { close(); return@callbackFlow }
        val listener = firestore.collection("users/$currentUserId/saved")
            .orderBy("savedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val postIds = snapshot?.documents?.mapNotNull { it.getString("postId") } ?: emptyList()
                if (postIds.isEmpty()) { trySend(emptyList()); return@addSnapshotListener }
                postsCollection.whereIn(com.google.firebase.firestore.FieldPath.documentId(), postIds.take(10))
                    .get()
                    .addOnSuccessListener { postSnapshot ->
                        val posts = postSnapshot.documents.mapNotNull { it.toObject(Post::class.java) }
                        trySend(posts)
                    }
            }
        awaitClose { listener.remove() }
    }

    private fun compressImage(uri: Uri): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
        val bitmap = BitmapFactory.decodeStream(inputStream, null, options) ?: throw Exception("Failed to decode image")
        val maxDimension = 1080
        val scaledBitmap = if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
            val scale = maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else bitmap
        val outputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        return outputStream.toByteArray()
    }

    private fun getAspectRatio(uri: Uri): Float {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val inputStream = context.contentResolver.openInputStream(uri)
        BitmapFactory.decodeStream(inputStream, null, options)
        return if (options.outHeight > 0) options.outWidth.toFloat() / options.outHeight else 1f
    }

    private fun extractHashtags(text: String): List<String> =
        Regex("#(\\w+)").findAll(text).map { it.groupValues[1].lowercase() }.toList()
}
