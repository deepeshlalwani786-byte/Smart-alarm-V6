package com.smartalarm.app.timer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.smartalarm.app.MainActivity

class TimerReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "smart_alarm_timer_channel"
        const val NOTIF_ID = 6601
        const val EXTRA_LABEL = "EXTRA_TIMER_LABEL"
        const val ACTION_DISMISS_TIMER = "com.smartalarm.app.ACTION_DISMISS_TIMER"

        fun showTimerFinishedNotification(context: Context, label: String) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Countdown Timer Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a countdown timer finishes"
                enableVibration(true)
                setSound(
                    alarmSound,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            manager.createNotificationChannel(channel)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("OPEN_TAB", 2) // Timer is tab index 2 in 4-tab bar
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                6602,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissIntent = Intent(context, TimerReceiver::class.java).apply {
                action = ACTION_DISMISS_TIMER
            }
            val dismissPending = PendingIntent.getBroadcast(
                context,
                6603,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(label.ifBlank { "Countdown Timer Finished" })
                .setContentText("Time is up!")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .addAction(0, "Stop Timer", dismissPending)
                .build()

            manager.notify(NOTIF_ID, notification)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (intent.action == ACTION_DISMISS_TIMER) {
            manager.cancel(NOTIF_ID)
            return
        }
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Countdown Timer Finished"
        showTimerFinishedNotification(context, label)
    }
}
