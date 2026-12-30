package com.smartalarm.app.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.water.WaterConfigEntity
import com.smartalarm.app.water.WaterIntakeLogEntity
import com.smartalarm.app.water.WaterReminderReceiver
import com.smartalarm.app.water.WaterReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class WaterViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).waterDao()
    private val todayIso: String get() = LocalDate.now().toString()

    val config: StateFlow<WaterConfigEntity> = dao.observeConfig()
        .map { it ?: WaterConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WaterConfigEntity())

    val todayLogs: StateFlow<List<WaterIntakeLogEntity>> = dao.observeLogsForDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentLogs: StateFlow<List<WaterIntakeLogEntity>> =
        dao.observeRecentLogs(LocalDate.now().minusDays(6).toString())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun logWater(amountMl: Int) {
        if (amountMl <= 0) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertLog(
                WaterIntakeLogEntity(
                    dateIso = LocalDate.now().toString(),
                    amountMl = amountMl
                )
            )
            val current = dao.getConfigOnce() ?: WaterConfigEntity()
            if (current.isEnabled) {
                val nextMillis = WaterReminderScheduler.calculateNextReminderMillis(current)
                dao.upsertConfig(current.copy(nextReminderMillis = nextMillis))
                WaterReminderScheduler.scheduleAt(getApplication(), nextMillis)
            }
        }
    }

    fun deleteLog(log: WaterIntakeLogEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteLog(log)
        }
    }

    fun updateSettings(
        isEnabled: Boolean? = null,
        dailyGoalMl: Int? = null,
        cupSizeMl: Int? = null,
        intervalMinutes: Int? = null,
        startHour: Int? = null,
        startMinute: Int? = null,
        endHour: Int? = null,
        endMinute: Int? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getConfigOnce() ?: WaterConfigEntity()
            val updatedBase = current.copy(
                isEnabled = isEnabled ?: current.isEnabled,
                dailyGoalMl = (dailyGoalMl ?: current.dailyGoalMl).coerceIn(250, 10000),
                cupSizeMl = (cupSizeMl ?: current.cupSizeMl).coerceIn(50, 2000),
                intervalMinutes = (intervalMinutes ?: current.intervalMinutes).coerceIn(5, 720),
                startHour = (startHour ?: current.startHour).coerceIn(0, 23),
                startMinute = (startMinute ?: current.startMinute).coerceIn(0, 59),
                endHour = (endHour ?: current.endHour).coerceIn(0, 23),
                endMinute = (endMinute ?: current.endMinute).coerceIn(0, 59)
            )

            val nextMillis = if (updatedBase.isEnabled) {
                WaterReminderScheduler.calculateNextReminderMillis(updatedBase)
            } else {
                null
            }
            val finalConfig = updatedBase.copy(nextReminderMillis = nextMillis)
            dao.upsertConfig(finalConfig)

            if (finalConfig.isEnabled) {
                WaterReminderScheduler.scheduleAt(getApplication(), nextMillis)
            } else {
                WaterReminderScheduler.cancel(getApplication())
            }
        }
    }

    fun sendTestNotification() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, WaterReminderReceiver::class.java).apply {
            putExtra(WaterReminderReceiver.EXTRA_IS_TEST, true)
        }
        ctx.sendBroadcast(intent)
    }
}
