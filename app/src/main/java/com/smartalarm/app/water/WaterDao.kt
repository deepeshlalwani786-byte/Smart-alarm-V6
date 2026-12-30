package com.smartalarm.app.water

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<WaterConfigEntity?>

    @Query("SELECT * FROM water_config WHERE id = 1 LIMIT 1")
    suspend fun getConfigOnce(): WaterConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: WaterConfigEntity)

    @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso ORDER BY timestampMillis DESC")
    fun observeLogsForDate(dateIso: String): Flow<List<WaterIntakeLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateIso = :dateIso")
    suspend fun getTotalMlForDate(dateIso: String): Int

    @Query("SELECT * FROM water_logs WHERE dateIso >= :fromDateIso ORDER BY timestampMillis ASC")
    fun observeRecentLogs(fromDateIso: String): Flow<List<WaterIntakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterIntakeLogEntity)

    @Delete
    suspend fun deleteLog(log: WaterIntakeLogEntity)
}
