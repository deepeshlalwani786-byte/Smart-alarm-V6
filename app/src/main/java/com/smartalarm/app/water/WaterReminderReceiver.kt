package com.smartalarm.app.water

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.smartalarm.app.MainActivity
import com.smartalarm.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class WaterReminderReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "smart_alarm_water_channel"
        const val NOTIF_ID = 8801
        const val EXTRA_IS_TEST = "EXTRA_IS_TEST"

        fun showHydrationNotification(
            context: Context,
            consumedMl: Int,
            goalMl: Int,
            cupSizeMl: Int
        ) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Drink Water Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Periodic hydration reminders"
            }
            manager.createNotificationChannel(channel)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("OPEN_TAB", 1) // Water is tab index 1 in 4-tab bar
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                8802,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val logIntent = Intent(context, WaterActionReceiver::class.java).apply {
                action = WaterActionReceiver.ACTION_LOG_WATER
                putExtra(WaterActionReceiver.EXTRA_AMOUNT_ML, cupSizeMl)
            }
            val logPendingIntent = PendingIntent.getBroadcast(
                context,
                8803,
                logIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, WaterActionReceiver::class.java).apply {
                action = WaterActionReceiver.ACTION_SNOOZE_WATER
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                8804,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val pct = if (goalMl > 0) ((consumedMl * 100) / goalMl).coerceAtMost(100) else 0
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Time to Drink Water")
                .setContentText("Today's progress: $consumedMl / $goalMl ml ($pct%)")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .addAction(0, "+$cupSizeMl ml", logPendingIntent)
                .addAction(0, "Snooze 15m", snoozePendingIntent)
                .build()

            manager.notify(NOTIF_ID, notification)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val waterDao = AppDatabase.getInstance(context).waterDao()
                val config = waterDao.getConfigOnce() ?: WaterConfigEntity()
                val todayIso = LocalDate.now().toString()
                val consumed = waterDao.getTotalMlForDate(todayIso)

                if (isTest || config.isEnabled) {
                    showHydrationNotification(
                        context = context,
                        consumedMl = consumed,
                        goalMl = config.dailyGoalMl,
                        cupSizeMl = config.cupSizeMl
                    )
                }

                if (!isTest && config.isEnabled) {
                    val nextMillis = WaterReminderScheduler.calculateNextReminderMillis(config)
                    waterDao.upsertConfig(config.copy(nextReminderMillis = nextMillis))
                    WaterReminderScheduler.scheduleAt(context, nextMillis)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
