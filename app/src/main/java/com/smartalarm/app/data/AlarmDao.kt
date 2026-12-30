package com.smartalarm.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query(
        "SELECT * FROM alarms ORDER BY isEnabled DESC, " +
            "COALESCE(snoozeUntilMillis, nextTriggerMillis, 9223372036854775807) ASC"
    )
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Int): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmEntity): Long

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Query("SELECT * FROM checklist_items ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeChecklist(): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklistItem(item: ChecklistItemEntity)

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItemEntity)

    @Query("SELECT * FROM missed_alarms ORDER BY missedAtMillis DESC")
    fun observeMissedAlarms(): Flow<List<MissedAlarmEntity>>

    @Query("SELECT COUNT(*) FROM missed_alarms WHERE isRead = 0")
    fun observeUnreadMissedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissedAlarm(item: MissedAlarmEntity)

    @Query("UPDATE missed_alarms SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllMissedAsRead()

    @Delete
    suspend fun deleteMissedAlarm(item: MissedAlarmEntity)

    @Query("DELETE FROM missed_alarms")
    suspend fun clearAllMissedAlarms()
}
