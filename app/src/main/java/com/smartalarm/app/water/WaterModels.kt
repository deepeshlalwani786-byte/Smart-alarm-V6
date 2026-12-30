package com.smartalarm.app.water

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_config")
data class WaterConfigEntity(
    @PrimaryKey val id: Int = 1,
    val isEnabled: Boolean = false,
    val dailyGoalMl: Int = 2500,
    val cupSizeMl: Int = 250,
    val intervalMinutes: Int = 60,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 22,
    val endMinute: Int = 0,
    val nextReminderMillis: Long? = null
)

@Entity(tableName = "water_logs")
data class WaterIntakeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val amountMl: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)
