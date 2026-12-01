package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GestureDao {
    @Query("SELECT * FROM gesture_mappings")
    fun observeMappings(): Flow<List<GestureMappingEntity>>

    @Query("SELECT * FROM gesture_mappings WHERE gestureId = :gestureId LIMIT 1")
    suspend fun getMapping(gestureId: String): GestureMappingEntity?

    @Query("SELECT COUNT(*) FROM gesture_mappings")
    suspend fun mappingCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingMappings(mappings: List<GestureMappingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMapping(mapping: GestureMappingEntity)

    @Query("SELECT * FROM execution_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeRecentLogs(): Flow<List<ExecutionLogEntity>>

    @Insert
    suspend fun insertLog(log: ExecutionLogEntity)

    @Query("DELETE FROM execution_logs")
    suspend fun clearLogs()

    @Query("SELECT * FROM practice_stats")
    fun observePracticeStats(): Flow<List<PracticeStatEntity>>

    @Query("SELECT * FROM practice_stats WHERE gestureId = :gestureId LIMIT 1")
    suspend fun getPracticeStat(gestureId: String): PracticeStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPracticeStat(stat: PracticeStatEntity)
}
