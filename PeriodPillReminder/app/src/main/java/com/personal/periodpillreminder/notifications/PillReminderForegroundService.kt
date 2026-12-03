package com.personal.periodpillreminder.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.personal.periodpillreminder.MainActivity
import com.personal.periodpillreminder.R

class PillReminderForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_MARK_TAKEN -> {
                dismissReminder()
                return START_NOT_STICKY
            }
            ACTION_START_REMINDER, null -> {
                val doseLabel = intent?.getStringExtra(EXTRA_DOSE_LABEL) ?: "dose"
                createNotificationChannel()
                val notification = buildOngoingNotification(doseLabel)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_STICKY
    }

    private fun dismissReminder() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Persistent 6:30 AM and 6:30 PM reminders during medication days (Day 15–24)."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildOngoingNotification(doseLabel: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(this, PillReminderForegroundService::class.java).apply {
            action = ACTION_MARK_TAKEN
        }
        val takenPendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_TAKEN,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pill_notification)
            .setContentTitle("Period Pill Reminder ($doseLabel)")
            .setContentText(NOTIFICATION_TEXT)
            .setStyle(NotificationCompat.BigTextStyle().bigText(NOTIFICATION_TEXT))
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, "Taken", takenPendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "pill_reminder_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_REMINDER = "com.personal.periodpillreminder.ACTION_START_REMINDER"
        const val ACTION_MARK_TAKEN = "com.personal.periodpillreminder.ACTION_MARK_TAKEN"
        const val EXTRA_DOSE_LABEL = "extra_dose_label"
        const val NOTIFICATION_TEXT = "Time to take your pill (morning & evening dose)."

        private const val REQUEST_CODE_OPEN_APP = 2001
        private const val REQUEST_CODE_TAKEN = 2002

        fun stopIfRunning(context: Context) {
            val stopIntent = Intent(context, PillReminderForegroundService::class.java)
            context.stopService(stopIntent)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.cancel(NOTIFICATION_ID)
        }
    }
}
