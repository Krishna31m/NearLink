package com.nearlink.core.common.constants

object AppConstants {
    // App
    const val APP_NAME = "NearLink"
    const val BASE_URL = "https://us-central1-nearlink-app.cloudfunctions.net/"

    // Storage
    const val DATABASE_NAME = "nearlink_db"
    const val DATASTORE_NAME = "nearlink_prefs"
    const val ENCRYPTED_PREFS_NAME = "nearlink_secure_prefs"

    // Firestore Collections
    object Collections {
        const val USERS = "users"
        const val CHATS = "chats"
        const val MESSAGES = "messages"
        const val CALLS = "calls"
        const val FRIENDS = "friends"
        const val FRIEND_REQUESTS = "friend_requests"
        const val POSTS = "posts"
        const val COMMENTS = "comments"
        const val NOTIFICATIONS = "notifications"
        const val REPORTS = "reports"
        const val BLOCKED_USERS = "blocked_users"
        const val LOCATIONS = "locations"
        const val PRESENCE = "presence"
        const val FCM_TOKENS = "fcm_tokens"
    }

    // Firebase Storage Paths
    object StoragePaths {
        const val PROFILE_IMAGES = "profile_images"
        const val COVER_IMAGES = "cover_images"
        const val GALLERY_IMAGES = "gallery_images"
        const val POST_IMAGES = "post_images"
        const val CHAT_IMAGES = "chat_images"
        const val VOICE_NOTES = "voice_notes"
    }

    // DataStore Keys
    object PrefsKeys {
        const val USER_ID = "user_id"
        const val IS_LOGGED_IN = "is_logged_in"
        const val IS_PROFILE_COMPLETE = "is_profile_complete"
        const val HAS_SEEN_ONBOARDING = "has_seen_onboarding"
        const val THEME_MODE = "theme_mode"
        const val NOTIFICATION_ENABLED = "notification_enabled"
        const val GHOST_MODE = "ghost_mode"
        const val DISCOVERY_RADIUS_KM = "discovery_radius_km"
        const val LAST_KNOWN_LAT = "last_known_lat"
        const val LAST_KNOWN_LNG = "last_known_lng"
        const val APP_LOCK_ENABLED = "app_lock_enabled"
        const val BIOMETRIC_ENABLED = "biometric_enabled"
    }

    // Encrypted Prefs Keys
    object SecureKeys {
        const val REFRESH_TOKEN = "refresh_token"
        const val ZEGOCLOUD_TOKEN = "zegocloud_token"
    }

    // Nearby
    const val DEFAULT_NEARBY_RADIUS_KM = 5.0
    const val MIN_NEARBY_RADIUS_KM = 1.0
    const val MAX_NEARBY_RADIUS_KM = 25.0
    const val LOCATION_UPDATE_INTERVAL_MS = 30_000L
    const val LOCATION_FASTEST_INTERVAL_MS = 15_000L
    const val GEOHASH_PRECISION = 6

    // Pagination
    const val PAGE_SIZE = 20
    const val CHAT_PAGE_SIZE = 30

    // Media
    const val MAX_POST_IMAGES = 5
    const val MAX_GALLERY_IMAGES = 5
    const val IMAGE_COMPRESSION_QUALITY = 80
    const val MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024L // 5 MB
    const val MAX_VOICE_NOTE_SECONDS = 120

    // Timeouts
    const val CALL_RING_TIMEOUT_SECONDS = 45L
    const val TYPING_INDICATOR_TIMEOUT_MS = 3000L

    // Validation
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_BIO_LENGTH = 200
    const val MAX_USERNAME_LENGTH = 30
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_CAPTION_LENGTH = 500

    // Rate limiting
    const val MAX_MESSAGES_PER_MINUTE = 60
    const val MAX_FRIEND_REQUESTS_PER_DAY = 50
    const val MAX_REPORTS_PER_DAY = 10
}

object NotificationChannels {
    const val CHANNEL_MESSAGES = "nearlink_messages"
    const val CHANNEL_CALLS = "nearlink_calls"
    const val CHANNEL_FRIEND_REQUESTS = "nearlink_friend_requests"
    const val CHANNEL_SOCIAL = "nearlink_social"
    const val CHANNEL_GENERAL = "nearlink_general"
}

object NotificationIds {
    const val MESSAGE_NOTIFICATION_ID = 1001
    const val CALL_NOTIFICATION_ID = 1002
    const val FRIEND_REQUEST_NOTIFICATION_ID = 1003
    const val SOCIAL_NOTIFICATION_ID = 1004
    const val CALL_FOREGROUND_ID = 2001
    const val LOCATION_FOREGROUND_ID = 2002
}
