package com.nearlink

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.nearlink.core.common.constants.NotificationChannels
import com.nearlink.core.utils.OnlineStatusManager
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class NearLinkApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var onlineStatusManager: OnlineStatusManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.ERROR)
            .build()

    override fun onCreate() {
        super.onCreate()

        initializeFirebase()
        initializeTimber()
        createNotificationChannels()
        onlineStatusManager.register()
    }

    private fun initializeFirebase() {
        FirebaseApp.initializeApp(this)
        
        // App Check is currently causing 403 errors because it's not configured in the console.
        // Uncomment this once you have registered your app and added the SHA-256 to Firebase Console.
        /*
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        if (BuildConfig.DEBUG) {
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else {
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
        */
        
        FirebaseCrashlytics.getInstance().apply {
            setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)
            setCustomKey("app_version", BuildConfig.VERSION_NAME)
            setCustomKey("build_type", BuildConfig.BUILD_TYPE)
        }
    }

    private fun initializeTimber() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashReportingTree())
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            val channels = listOf(
                NotificationChannel(
                    NotificationChannels.CHANNEL_MESSAGES,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time message notifications"
                    enableLights(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    NotificationChannels.CHANNEL_CALLS,
                    "Calls",
                    NotificationManager.IMPORTANCE_MAX
                ).apply {
                    description = "Incoming call notifications"
                    enableLights(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    NotificationChannels.CHANNEL_FRIEND_REQUESTS,
                    "Friend Requests",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Friend request notifications"
                },
                NotificationChannel(
                    NotificationChannels.CHANNEL_SOCIAL,
                    "Social",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Likes, comments, and other social notifications"
                },
                NotificationChannel(
                    NotificationChannels.CHANNEL_GENERAL,
                    "General",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "General app notifications"
                },
            )

            notificationManager.createNotificationChannels(channels)
        }
    }

    private inner class CrashReportingTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == Log.VERBOSE || priority == Log.DEBUG) return
            t?.let {
                FirebaseCrashlytics.getInstance().recordException(it)
            }
        }
    }
}
