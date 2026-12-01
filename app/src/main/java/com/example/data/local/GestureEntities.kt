package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gesture_mappings")
data class GestureMappingEntity(
    @PrimaryKey val gestureId: String,
    val source: String,
    val actionId: String,
    val targetPackageName: String? = null,
    val targetAppLabel: String? = null,
    val isEnabled: Boolean = true
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val gestureId: String,
    val source: String,
    val actionId: String,
    val outcome: String,
    val detailMessage: String
)

@Entity(tableName = "practice_stats")
data class PracticeStatEntity(
    @PrimaryKey val gestureId: String,
    val successCount: Int,
    val bestConfidence: Float,
    val lastPracticedMs: Long
)
