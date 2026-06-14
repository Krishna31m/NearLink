package com.nearlink.features.videocall.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.nearlink.features.videocall.domain.model.VideoCall
import com.nearlink.features.videocall.utils.CallNotificationManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// CallForegroundService
// ─────────────────────────────────────────────────────────────────────────────
@AndroidEntryPoint
class CallForegroundService : Service() {

    @Inject lateinit var notifManager: CallNotificationManager

    companion object {
        private const val ACTION_START_OUTGOING = "START_OUTGOING"
        private const val ACTION_START_ACTIVE   = "START_ACTIVE"
        private const val ACTION_STOP           = "STOP"
        private const val EXTRA_CALL_JSON       = "call_json"
        private const val NOTIF_ID              = 2001

        fun startOutgoing(context: Context, call: VideoCall) {
            context.startForegroundService(
                Intent(context, CallForegroundService::class.java).apply {
                    action = ACTION_START_OUTGOING
                    putExtra(EXTRA_CALL_JSON, call.callId)
                }
            )
        }

        fun startActive(context: Context, call: VideoCall) {
            context.startForegroundService(
                Intent(context, CallForegroundService::class.java).apply {
                    action = ACTION_START_ACTIVE
                    putExtra(EXTRA_CALL_JSON, call.callId)
                }
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, CallForegroundService::class.java).apply {
                    action = ACTION_STOP
                }
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_OUTGOING -> startForeground(NOTIF_ID, buildOutgoingNotification())
            ACTION_START_ACTIVE   -> startForeground(NOTIF_ID, buildActiveNotification())
            ACTION_STOP           -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildOutgoingNotification() =
        NotificationCompat.Builder(this, CallNotificationManager.ONGOING_CALL_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Calling…")
            .setContentText("Waiting for answer")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

    private fun buildActiveNotification() =
        NotificationCompat.Builder(this, CallNotificationManager.ONGOING_CALL_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("NearLink Video Call")
            .setContentText("Tap to return to call")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
}
