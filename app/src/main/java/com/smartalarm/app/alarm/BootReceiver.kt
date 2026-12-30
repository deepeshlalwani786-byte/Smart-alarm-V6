package com.smartalarm.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.data.MissedAlarmEntity
import com.smartalarm.app.data.RecurrenceType
import com.smartalarm.app.domain.RecurrenceEngine
import com.smartalarm.app.water.WaterReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validAction = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!validAction) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val dao = db.alarmDao()
                val nowMillis = System.currentTimeMillis()

                dao.getEnabledAlarms().forEach { alarm ->
                    val scheduled = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                    if (scheduled != null && scheduled < nowMillis - 60_000L) {
                        dao.insertMissedAlarm(
                            MissedAlarmEntity(
                                alarmId = alarm.id,
                                title = alarm.title,
                                categoryName = alarm.categoryName,
                                scheduledMillis = scheduled,
                                missedAtMillis = nowMillis,
                                isRead = false
                            )
                        )
                    }

                    if (alarm.recurrenceType == RecurrenceType.ONCE && scheduled != null && scheduled <= nowMillis) {
                        dao.upsertAlarm(alarm.copy(isEnabled = false, snoozeUntilMillis = null, nextTriggerMillis = null))
                    } else {
                        val next = RecurrenceEngine.calculateNextTriggerMillis(alarm.copy(snoozeUntilMillis = null))
                        val refreshed = alarm.copy(
                            snoozeUntilMillis = null,
                            nextTriggerMillis = next,
                            isEnabled = next != null
                        )
                        dao.upsertAlarm(refreshed)
                        if (refreshed.isEnabled) {
                            AlarmScheduler.schedule(context, refreshed)
                        }
                    }
                }

                val waterDao = db.waterDao()
                val waterConfig = waterDao.getConfigOnce()
                if (waterConfig != null && waterConfig.isEnabled) {
                    val nextWater = WaterReminderScheduler.calculateNextReminderMillis(waterConfig)
                    waterDao.upsertConfig(waterConfig.copy(nextReminderMillis = nextWater))
                    WaterReminderScheduler.scheduleAt(context, nextWater)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
