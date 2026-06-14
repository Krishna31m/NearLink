package com.nearlink.core.navigation

// ── Route Definitions ─────────────────────────────────────────────────────────
sealed class Screen(val route: String) {

    // Auth Flow
    data object Splash : Screen("splash")
    data object Onboarding : Screen("onboarding")
    data object Login : Screen("login")
    data object Signup : Screen("signup")
    data object ForgotPassword : Screen("forgot_password")
    data object EmailVerification : Screen("email_verification")

    // Profile Setup Flow
    data object ProfileSetup : Screen("profile_setup")
    data object ProfileSetupGallery : Screen("profile_setup_gallery")

    // Main Shell (hosts bottom nav)
    data object MainShell : Screen("main_shell")

    // Bottom Nav Tabs
    data object Home : Screen("home")
    data object Nearby : Screen("nearby")
    data object Chats : Screen("chats")
    data object Calls : Screen("calls")
    data object Profile : Screen("profile")

    // Chat
    data object ChatDetail : Screen("chat_detail/{chatId}/{userId}") {
        fun createRoute(chatId: String, userId: String) = "chat_detail/$chatId/$userId"
        const val ARG_CHAT_ID = "chatId"
        const val ARG_USER_ID = "userId"
    }

    // Calls
    data object AudioCall : Screen("audio_call/{callId}/{userId}/{isOutgoing}") {
        fun createRoute(callId: String, userId: String, isOutgoing: Boolean) =
            "audio_call/$callId/$userId/$isOutgoing"
        const val ARG_CALL_ID = "callId"
        const val ARG_USER_ID = "userId"
        const val ARG_IS_OUTGOING = "isOutgoing"
    }
    data object VideoCall : Screen("video_call/{callId}/{userId}/{isOutgoing}") {
        fun createRoute(callId: String, userId: String, isOutgoing: Boolean) =
            "video_call/$callId/$userId/$isOutgoing"
        const val ARG_CALL_ID = "callId"
        const val ARG_USER_ID = "userId"
        const val ARG_IS_OUTGOING = "isOutgoing"
    }
    data object CallHistory : Screen("call_history")

    // Profile
    data object UserProfile : Screen("user_profile/{userId}") {
        fun createRoute(userId: String) = "user_profile/$userId"
        const val ARG_USER_ID = "userId"
    }
    data object EditProfile : Screen("edit_profile")

    // Social
    data object PostDetail : Screen("post_detail/{postId}") {
        fun createRoute(postId: String) = "post_detail/$postId"
        const val ARG_POST_ID = "postId"
    }
    data object CreatePost : Screen("create_post")

    // Discovery & Requests
    data object FriendRequests : Screen("friend_requests")
    data object Notifications : Screen("notifications")
    data object Search : Screen("search")

    // Settings
    data object Settings : Screen("settings")
    data object PrivacySettings : Screen("privacy_settings")
    data object NotificationSettings : Screen("notification_settings")
    data object BlockedUsers : Screen("blocked_users")
    data object AccountSettings : Screen("account_settings")
}

// ── Nav Graph Route Groups ────────────────────────────────────────────────────
object NavGraph {
    const val AUTH = "auth_graph"
    const val PROFILE_SETUP = "profile_setup_graph"
    const val MAIN = "main_graph"
}
