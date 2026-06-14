package com.nearlink.config

import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavController
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.analytics.ktx.logEvent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.ktx.messaging
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsManager @Inject constructor(
    private val analytics: FirebaseAnalytics
) {
    fun logScreenView(screenName: String, screenClass: String) {
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            param(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
        }
    }

    fun logPostCreated(postId: String) {
        analytics.logEvent("post_created") { param("post_id", postId) }
    }

    fun logPostLiked(postId: String) {
        analytics.logEvent("post_liked") { param("post_id", postId) }
    }

    fun logMessageSent(chatId: String, messageType: String) {
        analytics.logEvent("message_sent") {
            param("chat_id", chatId)
            param("message_type", messageType)
        }
    }

    fun logCallStarted(callType: String) {
        analytics.logEvent("call_started") { param("call_type", callType) }
    }

    fun logUserSignUp(method: String) {
        analytics.logEvent(FirebaseAnalytics.Event.SIGN_UP) {
            param(FirebaseAnalytics.Param.METHOD, method)
        }
    }

    fun logUserLogin(method: String) {
        analytics.logEvent(FirebaseAnalytics.Event.LOGIN) {
            param(FirebaseAnalytics.Param.METHOD, method)
        }
    }

    fun logSearch(query: String) {
        analytics.logEvent(FirebaseAnalytics.Event.SEARCH) {
            param(FirebaseAnalytics.Param.SEARCH_TERM, query)
        }
    }

    fun logFriendRequestSent() {
        analytics.logEvent("friend_request_sent", Bundle.EMPTY)
    }

    fun setUserId(userId: String) {
        analytics.setUserId(userId)
    }

    fun setUserProperty(name: String, value: String) {
        analytics.setUserProperty(name, value)
    }
}

@Composable
fun TrackScreenView(
    navController: NavController,
    analyticsManager: AnalyticsManager
) {
    LaunchedEffect(Unit) {
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val screenName = destination.route ?: "unknown"
            analyticsManager.logScreenView(screenName, screenName)
        }
    }
}
