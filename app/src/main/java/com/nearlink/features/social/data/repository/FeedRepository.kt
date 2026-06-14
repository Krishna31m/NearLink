package com.nearlink.features.social.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.features.social.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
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
    private val PAGE_SIZE = 15L

    fun getHomeFeed(lastDocumentId: String? = null): Flow<Result<FeedPage>> = flow {
        try {
            val currentUserId = auth.currentUser?.uid ?: throw Exception("Not authenticated")
            
            // For a "discovery" app, we might want to show all nearby posts or popular posts
            // Here we'll show recent posts from everyone for "Discovery" or just following for "Social"
            // Requirement says "Social Feed", usually means following, but Discovery is also key.
            // Let's implement a general discovery feed.
            
            var query = postsCollection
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

    suspend fun createPost(request: CreatePostRequest): Result<Post> = coroutineScope {
        try {
            val currentUser = auth.currentUser ?: throw Exception("Not authenticated")
            val userDoc = usersCollection.document(currentUser.uid).get().await()
            val username = userDoc.getString("username") ?: ""
            val userAvatar = userDoc.getString("avatarUrl") ?: ""

            // Upload multiple images
            val imageUrls = request.imageUris.map { uri ->
                async {
                    val compressedBytes = compressImage(uri)
                    val imageRef = storage.reference.child("posts/\${UUID.randomUUID()}.jpg")
                    imageRef.putBytes(compressedBytes).await()
                    imageRef.downloadUrl.await().toString()
                }
            }.awaitAll()

            val aspectRatio = getAspectRatio(request.imageUris.first())
            val hashtags = extractHashtags(request.caption) + request.hashtags

            val post = Post(
                userId = currentUser.uid,
                username = username,
                userAvatar = userAvatar,
                imageUrls = imageUrls,
                caption = request.caption,
                hashtags = hashtags.distinct(),
                location = request.location,
                aspectRatio = aspectRatio
            )

            val docRef = postsCollection.add(post).await()
            val createdPost = post.copy(id = docRef.id)
            
            // Update user post count
            usersCollection.document(currentUser.uid).update("postCount", FieldValue.increment(1))
            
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

            Result.success(!isLiked)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, text: String): Result<Comment> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("Not authenticated")
            val userDoc = usersCollection.document(currentUser.uid).get().await()
            val comment = Comment(
                postId = postId,
                userId = currentUser.uid,
                username = userDoc.getString("username") ?: "",
                userAvatar = userDoc.getString("avatarUrl") ?: "",
                text = text
            )
            val docRef = firestore.collection("posts/$postId/comments").add(comment).await()
            postsCollection.document(postId).update("commentCount", FieldValue.increment(1))
            Result.success(comment.copy(id = docRef.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getComments(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = firestore.collection("posts/$postId/comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val comments = snapshot?.documents?.mapNotNull { it.toObject(Comment::class.java) } ?: emptyList()
                trySend(comments)
            }
        awaitClose { listener.remove() }
    }

    private fun compressImage(uri: Uri): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream) ?: throw Exception("Failed to decode image")
        val maxDimension = 1280
        val scaledBitmap = if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
            val scale = maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else bitmap
        val outputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return outputStream.toByteArray()
    }

    private fun getAspectRatio(uri: Uri): Float {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { 
            BitmapFactory.decodeStream(it, null, options)
        }
        return if (options.outHeight > 0) options.outWidth.toFloat() / options.outHeight else 1f
    }

    private fun extractHashtags(text: String): List<String> =
        Regex("#(\\w+)").findAll(text).map { it.groupValues[1].lowercase() }.toList()
}
