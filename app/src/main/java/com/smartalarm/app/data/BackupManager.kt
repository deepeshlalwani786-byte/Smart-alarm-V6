package com.smartalarm.app.data

import android.content.Context
import com.google.gson.GsonBuilder
import com.smartalarm.app.alarm.AlarmScheduler
import com.smartalarm.app.domain.RecurrenceEngine
import com.smartalarm.app.water.WaterConfigEntity
import com.smartalarm.app.water.WaterIntakeLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class SmartAlarmBackupPayload(
    val app: String = "SmartAlarm",
    val schemaVersion: Int = 6,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: UserSettings = UserSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val alarmVolumesByIndex: Map<String, Int> = emptyMap(),
    val checklistItems: List<ChecklistItemEntity> = emptyList(),
    val waterConfig: WaterConfigEntity? = null,
    val waterLogs: List<WaterIntakeLogEntity> = emptyList(),
    val missedAlarms: List<MissedAlarmEntity> = emptyList()
)

data class BackupImportResult(
    val alarmsImported: Int,
    val categoriesImported: Int,
    val tasksImported: Int,
    val waterLogsImported: Int
)

object BackupManager {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun exportJson(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val dao = db.alarmDao()
        val waterDao = db.waterDao()
        val settings = AppPreferencesStore.current(context)

        val alarms = dao.observeAllAlarms().first()
        val categories = dao.observeCategories().first()
        val checklist = dao.observeChecklist().first()
        val missed = dao.observeMissedAlarms().first()
        val waterConfig = waterDao.getConfigOnce()
        val waterLogs = waterDao.observeRecentLogs("1970-01-01").first()

        val volumesByIndex = mutableMapOf<String, Int>()
        alarms.forEachIndexed { idx, alarm ->
            settings.alarmVolumeOverrides[alarm.id]?.let { vol ->
                volumesByIndex[idx.toString()] = vol
            }
        }

        val payload = SmartAlarmBackupPayload(
            settings = settings,
            categories = categories,
            alarms = alarms,
            alarmVolumesByIndex = volumesByIndex,
            checklistItems = checklist,
            waterConfig = waterConfig,
            waterLogs = waterLogs,
            missedAlarms = missed
        )
        AppPreferencesStore.markBackupExported(context)
        gson.toJson(payload)
    }

    suspend fun importJson(
        context: Context,
        jsonString: String,
        replaceExisting: Boolean
    ): BackupImportResult = withContext(Dispatchers.IO) {
        val payload = gson.fromJson(jsonString, SmartAlarmBackupPayload::class.java)
            ?: throw IllegalArgumentException("Backup file could not be read.")
        if (payload.app.isNotBlank() && !payload.app.equals("SmartAlarm", ignoreCase = true)) {
            throw IllegalArgumentException("This file is not a SmartAlarm backup.")
        }

        val db = AppDatabase.getInstance(context)
        val dao = db.alarmDao()
        val waterDao = db.waterDao()

        if (replaceExisting) {
            dao.observeAllAlarms().first().forEach { existing ->
                AlarmScheduler.cancel(context, existing.id)
                dao.deleteAlarm(existing)
            }
            dao.observeChecklist().first().forEach { dao.deleteChecklistItem(it) }
            dao.clearAllMissedAlarms()
            waterDao.observeRecentLogs("1970-01-01").first().forEach { waterDao.deleteLog(it) }
        }

        payload.categories.forEach { cat ->
            dao.insertCategory(cat.copy(id = 0))
        }

        val updatedVolumeOverrides = if (replaceExisting) {
            mutableMapOf()
        } else {
            AppPreferencesStore.current(context).alarmVolumeOverrides.toMutableMap()
        }

        var alarmsCount = 0
        payload.alarms.forEachIndexed { idx, raw ->
            val draft = raw.copy(id = 0, snoozeUntilMillis = null)
            val next = if (draft.isEnabled) RecurrenceEngine.calculateNextTriggerMillis(draft) else null
            val toInsert = draft.copy(nextTriggerMillis = next)
            val newId = dao.upsertAlarm(toInsert).toInt()
            val finalAlarm = toInsert.copy(id = newId)
            if (finalAlarm.isEnabled) {
                AlarmScheduler.schedule(context, finalAlarm)
            }
            payload.alarmVolumesByIndex[idx.toString()]?.let { vol ->
                updatedVolumeOverrides[newId] = vol.coerceIn(0, 100)
            }
            alarmsCount++
        }

        payload.checklistItems.forEach { item ->
            dao.upsertChecklistItem(item.copy(id = 0))
        }

        payload.waterConfig?.let { cfg ->
            waterDao.upsertConfig(cfg.copy(id = 1))
        }

        payload.waterLogs.forEach { log ->
            waterDao.insertLog(log.copy(id = 0))
        }

        payload.missedAlarms.forEach { missed ->
            dao.insertMissedAlarm(missed.copy(id = 0))
        }

        AppPreferencesStore.applyImportedSettings(
            context,
            payload.settings.copy(alarmVolumeOverrides = updatedVolumeOverrides)
        )

        BackupImportResult(
            alarmsImported = alarmsCount,
            categoriesImported = payload.categories.size,
            tasksImported = payload.checklistItems.size,
            waterLogsImported = payload.waterLogs.size
        )
    }
}
