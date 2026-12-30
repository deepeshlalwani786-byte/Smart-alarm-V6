package com.smartalarm.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RecurrenceType(val displayName: String) {
    ONCE("Once"),
    DAILY("Daily"),
    ALTERNATE_DAY("Every Alternate Day"),
    WEEKLY("Weekly"),
    EVERY_SUNDAY("Every Sunday"),
    EVERY_WEEKEND("Every Weekend"),
    BANKING_DAYS("All Days (Excl. 2nd/4th Sat & Sun)"),
    MONTHLY("Monthly"),
    BI_MONTHLY("Bi-Monthly (Every 2 Months)"),
    QUARTERLY("Quarterly (Every 3 Months)"),
    YEARLY("Yearly"),
    MULTIPLE_DATES("Multiple Specific Dates")
}

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val hour: Int,
    val minute: Int,
    val startDateIso: String,
    val recurrenceType: RecurrenceType = RecurrenceType.ONCE,
    val selectedDaysOfWeek: List<Int> = emptyList(),
    val customDatesIso: List<String> = emptyList(),
    val categoryName: String = "Personal",
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "Default Alarm",
    val defaultSnoozeMinutes: Int = 10,
    val photoPath: String? = null,
    val speakTitleOnRing: Boolean = true,
    val isEnabled: Boolean = true,
    val skippedDateIso: String? = null,
    val snoozeUntilMillis: Long? = null,
    val nextTriggerMillis: Long? = null
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "checklist_items")
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "missed_alarms")
data class MissedAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val alarmId: Int,
    val title: String,
    val categoryName: String,
    val scheduledMillis: Long,
    val missedAtMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
