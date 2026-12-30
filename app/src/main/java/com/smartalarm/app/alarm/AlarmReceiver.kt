package com.smartalarm.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.data.RecurrenceType
import com.smartalarm.app.domain.RecurrenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        if (alarmId == -1) return

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra("ALARM_ID", alarmId)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).alarmDao()
                val alarm = dao.getAlarmById(alarmId) ?: return@launch

                val nowMillis = System.currentTimeMillis()
                val wasSnoozed = alarm.snoozeUntilMillis != null

                val updated = when {
                    alarm.recurrenceType == RecurrenceType.ONCE -> {
                        alarm.copy(
                            isEnabled = false,
                            snoozeUntilMillis = null,
                            nextTriggerMillis = null
                        )
                    }
                    wasSnoozed && alarm.nextTriggerMillis != null && alarm.nextTriggerMillis > nowMillis -> {
                        alarm.copy(snoozeUntilMillis = null)
                    }
                    else -> {
                        val base = alarm.copy(
                            snoozeUntilMillis = null,
                            skippedDateIso = null
                        )
                        val nextTrigger = RecurrenceEngine.calculateNextTriggerMillis(
                            base,
                            LocalDateTime.now().plusMinutes(1)
                        )
                        base.copy(
                            nextTriggerMillis = nextTrigger,
                            isEnabled = nextTrigger != null
                        )
                    }
                }

                dao.upsertAlarm(updated)
                if (updated.isEnabled) {
                    AlarmScheduler.schedule(context, updated)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
