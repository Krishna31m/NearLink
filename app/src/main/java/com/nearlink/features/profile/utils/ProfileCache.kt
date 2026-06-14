package com.nearlink.features.profile.utils

import com.nearlink.features.profile.domain.model.UserProfile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileCache @Inject constructor() {

    private val maxSize = 50
    private val cache = LinkedHashMap<String, CachedProfile>(maxSize, 0.75f, true)
    private val ttlMs = 5 * 60 * 1000L // 5 minutes

    data class CachedProfile(
        val profile: UserProfile,
        val cachedAt: Long = System.currentTimeMillis()
    )

    fun put(uid: String, profile: UserProfile) {
        synchronized(cache) {
            if (cache.size >= maxSize) {
                val oldest = cache.keys.first()
                cache.remove(oldest)
            }
            cache[uid] = CachedProfile(profile)
        }
    }

    fun get(uid: String): UserProfile? {
        synchronized(cache) {
            val cached = cache[uid] ?: return null
            if (System.currentTimeMillis() - cached.cachedAt > ttlMs) {
                cache.remove(uid)
                return null
            }
            return cached.profile
        }
    }

    fun invalidate(uid: String) {
        synchronized(cache) { cache.remove(uid) }
    }

    fun clear() {
        synchronized(cache) { cache.clear() }
    }

    fun isValid(uid: String): Boolean {
        val cached = synchronized(cache) { cache[uid] } ?: return false
        return System.currentTimeMillis() - cached.cachedAt <= ttlMs
    }
}
