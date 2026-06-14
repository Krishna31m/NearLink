package com.nearlink.features.videocall.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.nearlink.features.videocall.domain.model.VideoCall
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val INCOMING_CALL_CHANNEL  = "nearlink_incoming_call"
        const val ONGOING_CALL_CHANNEL   = "nearlink_ongoing_call"
        const val INCOMING_CALL_NOTIF_ID = 1001
        const val ONGOING_CALL_NOTIF_ID  = 1002
        const val ACTION_ACCEPT          = "com.nearlink.ACTION_ACCEPT_CALL"
        const val ACTION_REJECT          = "com.nearlink.ACTION_REJECT_CALL"
        const val EXTRA_CALL_ID          = "call_id"
        const val EXTRA_CALL_JSON        = "call_json"
    }

    private val notifManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init { createChannels() }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val incomingChannel = NotificationChannel(
                INCOMING_CALL_CHANNEL,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description    = "NearLink incoming video calls"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val ongoingChannel = NotificationChannel(
                ONGOING_CALL_CHANNEL,
                "Ongoing Calls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "NearLink ongoing video call"
            }
            notifManager.createNotificationChannels(listOf(incomingChannel, ongoingChannel))
        }
    }

    fun showIncomingCallNotification(call: VideoCall) {
        val acceptIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(ACTION_ACCEPT).putExtra(EXTRA_CALL_ID, call.callId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val rejectIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(ACTION_REJECT).putExtra(EXTRA_CALL_ID, call.callId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fullScreenIntent = PendingIntent.getActivity(
            context, 2,
            Intent(context, Class.forName("com.nearlink.MainActivity")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CALL_ID, call.callId)
                putExtra("screen", "incoming_call")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, INCOMING_CALL_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Incoming Video Call")
            .setContentText(call.callerName)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(fullScreenIntent, true)
            .addAction(android.R.drawable.ic_menu_call, "Accept", acceptIntent)
            .addAction(android.R.drawable.ic_delete, "Decline", rejectIntent)
            .setAutoCancel(true)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notifManager.notify(INCOMING_CALL_NOTIF_ID, notification)
    }

    fun showOngoingCallNotification(callerName: String, duration: String) {
        val notification = NotificationCompat.Builder(context, ONGOING_CALL_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("NearLink — Video Call")
            .setContentText("$callerName · $duration")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .build()
        notifManager.notify(ONGOING_CALL_NOTIF_ID, notification)
    }

    fun dismissCallNotification() {
        notifManager.cancel(INCOMING_CALL_NOTIF_ID)
        notifManager.cancel(ONGOING_CALL_NOTIF_ID)
    }
}
