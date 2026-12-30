package com.smartalarm.app.water

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartalarm.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class WaterActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_LOG_WATER = "com.smartalarm.app.ACTION_LOG_WATER"
        const val ACTION_SNOOZE_WATER = "com.smartalarm.app.ACTION_SNOOZE_WATER"
        const val EXTRA_AMOUNT_ML = "EXTRA_AMOUNT_ML"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val waterDao = AppDatabase.getInstance(context).waterDao()
                val config = waterDao.getConfigOnce() ?: WaterConfigEntity()
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                when (action) {
                    ACTION_LOG_WATER -> {
                        val amount = intent.getIntExtra(EXTRA_AMOUNT_ML, config.cupSizeMl)
                        waterDao.insertLog(
                            WaterIntakeLogEntity(
                                dateIso = LocalDate.now().toString(),
                                amountMl = amount
                            )
                        )
                        if (config.isEnabled) {
                            val nextMillis = WaterReminderScheduler.calculateNextReminderMillis(config)
                            waterDao.upsertConfig(config.copy(nextReminderMillis = nextMillis))
                            WaterReminderScheduler.scheduleAt(context, nextMillis)
                        }
                        manager.cancel(WaterReminderReceiver.NOTIF_ID)
                    }
                    ACTION_SNOOZE_WATER -> {
                        val snoozeMillis = System.currentTimeMillis() + 15 * 60_000L
                        waterDao.upsertConfig(config.copy(isEnabled = true, nextReminderMillis = snoozeMillis))
                        WaterReminderScheduler.scheduleAt(context, snoozeMillis)
                        manager.cancel(WaterReminderReceiver.NOTIF_ID)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
