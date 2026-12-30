package com.smartalarm.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartalarm.app.alarm.AlarmScheduler
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.data.CategoryEntity
import com.smartalarm.app.data.ChecklistItemEntity
import com.smartalarm.app.data.MissedAlarmEntity
import com.smartalarm.app.data.RecurrenceType
import com.smartalarm.app.data.UserSettings
import com.smartalarm.app.domain.RecurrenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

sealed class AlarmListMode(val title: String) {
    data object Today : AlarmListMode("Today")
    data object Tomorrow : AlarmListMode("Tomorrow")
    data object ThisWeek : AlarmListMode("This Week")
    data object All : AlarmListMode("All Alarms")
    data object Skipped : AlarmListMode("Skipped Alarms")
    data class Category(val name: String) : AlarmListMode(name)
}

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).alarmDao()

    val settings: StateFlow<UserSettings> = AppPreferencesStore.observe(application)

    val allAlarms: StateFlow<List<AlarmEntity>> = dao.observeAllAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = dao.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checklistItems: StateFlow<List<ChecklistItemEntity>> = dao.observeChecklist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missedAlarms: StateFlow<List<MissedAlarmEntity>> = dao.observeMissedAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadMissedCount: StateFlow<Int> = dao.observeUnreadMissedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedCalendarDate = MutableStateFlow(LocalDate.now())
    val selectedCalendarDate: StateFlow<LocalDate> = _selectedCalendarDate.asStateFlow()

    val calendarDateAlarms: StateFlow<List<AlarmEntity>> =
        combine(allAlarms, _selectedCalendarDate) { alarms, date ->
            alarms.filter { RecurrenceEngine.occursOnDate(it, date) }
                .sortedWith(compareBy({ it.hour }, { it.minute }))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
    }

    fun filterAlarmsForMode(alarms: List<AlarmEntity>, mode: AlarmListMode, query: String): List<AlarmEntity> {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val endOfWeek = today.plusDays(7)

        val baseList = when (mode) {
            is AlarmListMode.All -> alarms
            is AlarmListMode.Today -> alarms.filter { alarm ->
                val trigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                (alarm.isEnabled && trigger != null && RecurrenceEngine.millisToLocalDate(trigger) == today) ||
                    RecurrenceEngine.occursOnDate(alarm, today)
            }
            is AlarmListMode.Tomorrow -> alarms.filter { alarm ->
                val trigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                (alarm.isEnabled && trigger != null && RecurrenceEngine.millisToLocalDate(trigger) == tomorrow) ||
                    RecurrenceEngine.occursOnDate(alarm, tomorrow)
            }
            is AlarmListMode.ThisWeek -> alarms.filter { alarm ->
                val trigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                if (!alarm.isEnabled || trigger == null) {
                    false
                } else {
                    val d = RecurrenceEngine.millisToLocalDate(trigger)
                    !d.isBefore(today) && !d.isAfter(endOfWeek)
                }
            }
            is AlarmListMode.Skipped -> alarms.filter { it.skippedDateIso != null }
            is AlarmListMode.Category -> alarms.filter {
                it.categoryName.equals(mode.name, ignoreCase = true)
            }
        }

        return if (query.isBlank()) {
            baseList
        } else {
            baseList.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.categoryName.contains(query, ignoreCase = true)
            }
        }
    }

    fun saveAlarm(draft: AlarmEntity, volumeOverride: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = AppPreferencesStore.current(getApplication())
            val isNew = draft.id == 0
            val shouldEnable = if (isNew && draft.recurrenceType == RecurrenceType.ONCE) {
                prefs.autoEnableOneTimeAlarm
            } else {
                draft.isEnabled
            }
            val prepared = draft.copy(isEnabled = shouldEnable)
            val computedNext = if (shouldEnable) RecurrenceEngine.calculateNextTriggerMillis(prepared) else null
            val toSave = prepared.copy(nextTriggerMillis = computedNext, snoozeUntilMillis = null)
            val newId = dao.upsertAlarm(toSave).toInt()
            val finalId = if (toSave.id == 0) newId else toSave.id
            val finalAlarm = toSave.copy(id = finalId)

            AppPreferencesStore.setAlarmVolumeOverride(getApplication(), finalId, volumeOverride)

            if (finalAlarm.isEnabled) {
                AlarmScheduler.schedule(getApplication(), finalAlarm)
            } else {
                AlarmScheduler.cancel(getApplication(), finalAlarm.id)
            }
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val base = alarm.copy(isEnabled = enabled, snoozeUntilMillis = null)
            val next = if (enabled) RecurrenceEngine.calculateNextTriggerMillis(base) else null
            val updated = base.copy(nextTriggerMillis = next)
            dao.upsertAlarm(updated)
            if (enabled) AlarmScheduler.schedule(getApplication(), updated)
            else AlarmScheduler.cancel(getApplication(), updated.id)
        }
    }

    fun toggleSkipNextOccurrence(alarm: AlarmEntity) {
        if (alarm.recurrenceType == RecurrenceType.ONCE) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = if (alarm.skippedDateIso == null) {
                val currentNext = alarm.nextTriggerMillis
                    ?: RecurrenceEngine.calculateNextTriggerMillis(alarm)
                val skipDate = currentNext?.let { RecurrenceEngine.millisToLocalDate(it).toString() }
                val skipped = alarm.copy(skippedDateIso = skipDate, snoozeUntilMillis = null)
                skipped.copy(nextTriggerMillis = RecurrenceEngine.calculateNextTriggerMillis(skipped))
            } else {
                val restored = alarm.copy(skippedDateIso = null)
                restored.copy(nextTriggerMillis = RecurrenceEngine.calculateNextTriggerMillis(restored))
            }
            dao.upsertAlarm(updated)
            if (updated.isEnabled) AlarmScheduler.schedule(getApplication(), updated)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancel(getApplication(), alarm.id)
            AppPreferencesStore.setAlarmVolumeOverride(getApplication(), alarm.id, null)
            alarm.photoPath?.let { runCatching { File(it).delete() } }
            dao.deleteAlarm(alarm)
        }
    }

    fun addCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCategory(CategoryEntity(name = clean, isDefault = false))
        }
    }

    suspend fun copyPhotoToInternalStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val destFile = File(ctx.filesDir, "alarm_photo_${UUID.randomUUID()}.jpg")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun addChecklistItem(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertChecklistItem(ChecklistItemEntity(text = text.trim()))
        }
    }

    fun toggleChecklistItem(item: ChecklistItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertChecklistItem(item.copy(isCompleted = !item.isCompleted))
        }
    }

    fun deleteChecklistItem(item: ChecklistItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteChecklistItem(item)
        }
    }

    fun markAllMissedRead() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.markAllMissedAsRead()
        }
    }

    fun deleteMissedAlarm(item: MissedAlarmEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteMissedAlarm(item)
        }
    }

    fun clearAllMissedAlarms() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllMissedAlarms()
        }
    }

    suspend fun findAlarmById(alarmId: Int): AlarmEntity? = withContext(Dispatchers.IO) {
        dao.getAlarmById(alarmId)
    }
}
