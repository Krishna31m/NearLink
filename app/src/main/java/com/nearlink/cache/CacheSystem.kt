package com.nearlink.performance.cache

import androidx.room.*
import com.nearlink.core.data.local.database.NearLinkDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

// ─── Cache Manager ────────────────────────────────────────────────────────────

class CacheManager @Inject constructor(
    private val db: NearLinkDatabase
) {
    private val STALE_THRESHOLD_MS = 24 * 60 * 60 * 1000L // 24 hours

    suspend fun cleanStaleCache() = withContext(Dispatchers.IO) {
        val threshold = System.currentTimeMillis() - STALE_THRESHOLD_MS
        db.postDao().deleteStaleCache(threshold)
        db.userDao().evictStaleCache(threshold)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        db.clearAllTables()
    }
}
