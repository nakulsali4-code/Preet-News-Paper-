package com.example.suvichar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SuvicharManager

/**
 * Lightweight foreground service that listens for ACTION_SCREEN_ON / ACTION_USER_PRESENT
 * and immediately displays a fresh, FULL Suvichar quote directly on the lock screen
 * (no click or expand needed) using a silent VISIBILITY_PUBLIC custom RemoteViews notification.
 *
 * Works equally for all three staff members: સંદીપ, પંકજ, and નકુલ.
 */
class SuvicharScreenOnService : Service() {

    private var screenReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel(this)
        registerScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!SuvicharManager.isScreenOnEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val quote = SuvicharManager.getDisplayQuote(this)
        val notification = buildNotification(this, quote)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        SuvicharWidgetProvider.updateAll(this, quote)
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterScreenReceiver()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerScreenReceiver() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent?) {
                val action = intent?.action ?: return
                if (action != Intent.ACTION_SCREEN_ON && action != Intent.ACTION_USER_PRESENT) return
                if (!SuvicharManager.isScreenOnEnabled(context)) return

                val lang = SuvicharManager.resolveActiveLanguage(context)
                val nextQuote = SuvicharManager.nextQuote(
                    context = context,
                    lang = lang,
                    debounceMs = 2_000L
                )
                val shownQuote = SuvicharManager.getDisplayQuote(context, lang = lang)
                    .ifBlank { nextQuote }
                postNotification(context, shownQuote)
                SuvicharWidgetProvider.updateAll(context, shownQuote)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        try {
            ContextCompat.registerReceiver(
                this,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenReceiver = receiver
        } catch (_: Exception) {
            screenReceiver = null
        }
    }

    private fun unregisterScreenReceiver() {
        val receiver = screenReceiver ?: return
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
            // Already unregistered
        } finally {
            screenReceiver = null
        }
    }

    companion object {
        const val CHANNEL_ID = "suvichar_screen_on_channel"
        private const val NOTIFICATION_ID = 7001

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "આજનો સુવિચાર (Screen On)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "મોબાઇલની સ્ક્રીન ઓન થાય ત્યારે આખો સુવિચાર લોક-સ્ક્રીન પર બતાવે છે"
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(false)
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun buildNotification(context: Context, quote: String): Notification {
            createNotificationChannel(context)
            val lang = SuvicharManager.resolveActiveLanguage(context)
            val title = SuvicharWidgetProvider.headerFor(lang)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val fullView = RemoteViews(context.packageName, R.layout.notification_suvichar).apply {
                setTextViewText(R.id.suvichar_notif_title, title)
                setTextViewText(R.id.suvichar_notif_body, quote)
                setOnClickPendingIntent(R.id.suvichar_notif_root, openPending)
            }

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_suvichar)
                .setContentTitle(title)
                .setContentText(quote)
                .setCustomContentView(fullView)
                .setCustomBigContentView(fullView)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setSilent(true)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(openPending)
                .build()
        }

        fun postNotification(context: Context, quote: String? = null) {
            try {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val text = quote?.takeIf { it.isNotBlank() } ?: SuvicharManager.getDisplayQuote(context)
                manager.notify(NOTIFICATION_ID, buildNotification(context, text))
            } catch (_: Exception) {
                // Notification permission may be denied on Android 13+
            }
        }

        fun start(context: Context) {
            if (!SuvicharManager.isScreenOnEnabled(context)) return
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, SuvicharScreenOnService::class.java)
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Exception) {
                // On strict background limits, still try refreshing the widget/notification silently
                postNotification(appCtx)
                SuvicharWidgetProvider.updateAll(appCtx)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            try {
                appCtx.stopService(Intent(appCtx, SuvicharScreenOnService::class.java))
            } catch (_: Exception) {
                // Ignore
            }
            try {
                val manager = appCtx.getSystemService(NotificationManager::class.java)
                manager?.cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}
