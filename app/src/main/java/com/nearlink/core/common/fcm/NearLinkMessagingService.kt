package com.nearlink.core.common.fcm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nearlink.MainActivity
import com.nearlink.core.common.constants.NotificationChannels
import com.nearlink.core.common.constants.NotificationIds
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.utils.CallNotificationManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class NearLinkMessagingService : FirebaseMessagingService() {

    @Inject lateinit var notificationManager: NotificationManager
    @Inject lateinit var firestore: FirebaseFirestore
    @Inject lateinit var callNotificationManager: CallNotificationManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.d("New FCM token: $token")
        // Token update should be handled by an Auth/User repository
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        Timber.d("FCM message received: $data")

        val type = data["type"] ?: return

        when (type) {
            "INCOMING_CALL" -> handleIncomingCall(data)
            "CALL_ENDED", "CALL_CANCELLED" -> callNotificationManager.dismissCallNotification()
            "message" -> showMessageNotification(data)
            "friend_request" -> showFriendRequestNotification(data)
            else -> showGeneralNotification(data)
        }
    }

    private fun handleIncomingCall(data: Map<String, String>) {
        val callId = data["callId"] ?: return
        serviceScope.launch {
            try {
                val snap = firestore.collection("video_calls").document(callId).get().await()
                val raw = snap.data ?: return@launch
                val call = VideoCall(
                    callId       = raw["callId"] as? String ?: "",
                    channelName  = raw["channelName"] as? String ?: "",
                    callerId     = raw["callerId"] as? String ?: "",
                    callerName   = raw["callerName"] as? String ?: "",
                    callerAvatar = raw["callerAvatar"] as? String ?: "",
                    calleeId     = raw["calleeId"] as? String ?: "",
                    calleeName   = raw["calleeName"] as? String ?: "",
                    calleeAvatar = raw["calleeAvatar"] as? String ?: "",
                    callType     = CallType.valueOf((raw["callType"] as? String) ?: "VIDEO"),
                    agoraToken   = raw["agoraToken"] as? String ?: "",
                    uid          = (raw["uid"] as? Long)?.toInt() ?: 0,
                )
                callNotificationManager.showIncomingCallNotification(call)
            } catch (e: Exception) {
                Timber.e(e, "Error handling incoming call FCM")
            }
        }
    }

    private fun showMessageNotification(data: Map<String, String>) {
        val title = data["title"] ?: "New Message"
        val body = data["body"] ?: ""
        val chatId = data["chatId"] ?: ""
        
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("screen", "chat")
            putExtra("chatId", chatId)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_MESSAGES)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        notificationManager.notify(NotificationIds.MESSAGE_NOTIFICATION_ID, notification)
    }

    private fun showFriendRequestNotification(data: Map<String, String>) {
        val title = data["title"] ?: "Friend Request"
        val body = data["body"] ?: ""
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_FRIEND_REQUESTS)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(NotificationIds.FRIEND_REQUEST_NOTIFICATION_ID, notification)
    }

    private fun showGeneralNotification(data: Map<String, String>) {
        val title = data["title"] ?: "NearLink"
        val body = data["body"] ?: ""
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_GENERAL)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
