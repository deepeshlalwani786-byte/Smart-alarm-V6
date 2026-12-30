package com.smartalarm.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartalarm.app.water.WaterConfigEntity
import com.smartalarm.app.water.WaterDao
import com.smartalarm.app.water.WaterIntakeLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        AlarmEntity::class,
        CategoryEntity::class,
        ChecklistItemEntity::class,
        WaterConfigEntity::class,
        WaterIntakeLogEntity::class,
        MissedAlarmEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun waterDao(): WaterDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_config` (
                        `id` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `dailyGoalMl` INTEGER NOT NULL,
                        `cupSizeMl` INTEGER NOT NULL,
                        `intervalMinutes` INTEGER NOT NULL,
                        `startHour` INTEGER NOT NULL,
                        `startMinute` INTEGER NOT NULL,
                        `endHour` INTEGER NOT NULL,
                        `endMinute` INTEGER NOT NULL,
                        `nextReminderMillis` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `missed_alarms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `alarmId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `scheduledMillis` INTEGER NOT NULL,
                        `missedAtMillis` INTEGER NOT NULL,
                        `isRead` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_alarm_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance

                CoroutineScope(Dispatchers.IO).launch {
                    val dao = instance.alarmDao()
                    if (dao.getCategoryCount() == 0) {
                        listOf("Personal", "Work", "Family", "Anniversary").forEach { name ->
                            dao.insertCategory(CategoryEntity(name = name, isDefault = true))
                        }
                    }
                    val waterDao = instance.waterDao()
                    if (waterDao.getConfigOnce() == null) {
                        waterDao.upsertConfig(WaterConfigEntity())
                    }
                }
                instance
            }
        }
    }
}
