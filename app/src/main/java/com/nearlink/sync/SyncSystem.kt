package com.nearlink.performance.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nearlink.performance.cache.CacheManager
import com.nearlink.core.data.local.dao.PostDao
import com.nearlink.core.data.local.entity.PostEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@HiltWorker
class FeedSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val postDao: PostDao,
    private val cacheManager: CacheManager
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val uid = auth.currentUser?.uid ?: return@withContext Result.failure()

            val userDoc = firestore.collection("users").document(uid).get().await()
            val following = (userDoc.get("following") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val queryIds = (following + uid).take(10)

            if (queryIds.isEmpty()) return@withContext Result.success()

            val snapshot = firestore.collection("posts")
                .whereIn("userId", queryIds)
                .whereEqualTo("isDeleted", false)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(30)
                .get().await()

            val posts = snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                PostEntity(
                    id = doc.id,
                    userId = data["userId"] as? String ?: "",
                    username = data["username"] as? String ?: "",
                    userAvatar = data["userAvatar"] as? String ?: "",
                    imageUrl = data["imageUrl"] as? String ?: "",
                    caption = data["caption"] as? String ?: "",
                    likeCount = (data["likeCount"] as? Long)?.toInt() ?: 0,
                    commentCount = (data["commentCount"] as? Long)?.toInt() ?: 0,
                    hashtags = (data["hashtags"] as? List<*>)?.joinToString(",") ?: "",
                    location = data["location"] as? String ?: "",
                    aspectRatio = (data["aspectRatio"] as? Double)?.toFloat() ?: 1f,
                    createdAt = (data["createdAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
                )
            }

            postDao.upsertPosts(posts)
            cacheManager.cleanStaleCache()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "feed_sync"

        fun buildRequest(): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<FeedSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
    }
}

@Singleton
class SyncManager @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) {
    private val workManager = WorkManager.getInstance(context)

    fun startPeriodicSync() {
        workManager.enqueueUniquePeriodicWork(
            FeedSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            FeedSyncWorker.buildRequest()
        )
    }

    fun stopPeriodicSync() {
        workManager.cancelUniqueWork(FeedSyncWorker.WORK_NAME)
    }

    fun triggerImmediateSync() {
        val request = OneTimeWorkRequestBuilder<FeedSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        workManager.enqueue(request)
    }
}
