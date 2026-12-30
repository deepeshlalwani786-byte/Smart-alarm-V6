package com.smartalarm.app.water

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object WaterReminderScheduler {

    private const val WATER_REQUEST_CODE = 77001

    fun calculateNextReminderMillis(
        config: WaterConfigEntity,
        fromDateTime: LocalDateTime = LocalDateTime.now(),
        overrideDelayMinutes: Int? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!config.isEnabled) return null

        val delayMins = (overrideDelayMinutes ?: config.intervalMinutes).coerceAtLeast(1)
        val candidate = fromDateTime.plusMinutes(delayMins.toLong())

        val startTime = LocalTime.of(config.startHour.coerceIn(0, 23), config.startMinute.coerceIn(0, 59))
        val endTime = LocalTime.of(config.endHour.coerceIn(0, 23), config.endMinute.coerceIn(0, 59))

        val adjusted: LocalDateTime = when {
            startTime == endTime -> candidate
            endTime.isAfter(startTime) -> {
                val windowStart = LocalDateTime.of(candidate.toLocalDate(), startTime)
                val windowEnd = LocalDateTime.of(candidate.toLocalDate(), endTime)
                when {
                    candidate.isBefore(windowStart) -> windowStart
                    candidate.isAfter(windowEnd) -> windowStart.plusDays(1)
                    else -> candidate
                }
            }
            else -> {
                val candTime = candidate.toLocalTime()
                val inQuietGap = candTime.isAfter(endTime) && candTime.isBefore(startTime)
                if (inQuietGap) {
                    LocalDateTime.of(candidate.toLocalDate(), startTime)
                } else {
                    candidate
                }
            }
        }

        return adjusted.atZone(zoneId).toInstant().toEpochMilli()
    }

    fun scheduleAt(context: Context, triggerMillis: Long?) {
        if (triggerMillis == null || triggerMillis <= System.currentTimeMillis()) {
            cancel(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            WATER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            WATER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
