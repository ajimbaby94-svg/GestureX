package com.example.data.repository

import com.example.data.local.ExecutionLogEntity
import com.example.data.local.GestureDao
import com.example.data.local.GestureMappingEntity
import com.example.data.local.PracticeStatEntity
import com.example.data.preferences.GestureSettings
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.DeviceAction
import com.example.domain.model.GestureMappingUi
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GestureRepository(
    private val dao: GestureDao,
    val settingsDataStore: SettingsDataStore
) {
    val settings: Flow<GestureSettings> = settingsDataStore.settingsFlow

    val mappings: Flow<List<GestureMappingUi>> = dao.observeMappings().map { entities ->
        val mapById = entities.associateBy { it.gestureId }
        GestureType.entries.map { gesture ->
            val entity = mapById[gesture.name]
            if (entity != null) {
                val action = runCatching { DeviceAction.valueOf(entity.actionId) }
                    .getOrDefault(defaultActionFor(gesture))
                GestureMappingUi(
                    gesture = gesture,
                    action = action,
                    targetPackageName = entity.targetPackageName,
                    targetAppLabel = entity.targetAppLabel,
                    isEnabled = entity.isEnabled
                )
            } else {
                GestureMappingUi(
                    gesture = gesture,
                    action = defaultActionFor(gesture),
                    isEnabled = true
                )
            }
        }
    }

    val recentLogs: Flow<List<ExecutionLogEntity>> = dao.observeRecentLogs()

    val practiceStats: Flow<Map<GestureType, PracticeStatEntity>> =
        dao.observePracticeStats().map { stats ->
            stats.mapNotNull { stat ->
                runCatching { GestureType.valueOf(stat.gestureId) }.getOrNull()?.let { it to stat }
            }.toMap()
        }

    suspend fun ensureDefaultMappingsSeeded() {
        val defaults = GestureType.entries.map { gesture ->
            GestureMappingEntity(
                gestureId = gesture.name,
                source = gesture.source.name,
                actionId = defaultActionFor(gesture).name,
                isEnabled = true
            )
        }
        dao.insertMissingMappings(defaults)
    }

    suspend fun getMappingFor(gesture: GestureType): GestureMappingUi {
        val entity = dao.getMapping(gesture.name)
        return if (entity != null) {
            val action = runCatching { DeviceAction.valueOf(entity.actionId) }
                .getOrDefault(defaultActionFor(gesture))
            GestureMappingUi(
                gesture = gesture,
                action = action,
                targetPackageName = entity.targetPackageName,
                targetAppLabel = entity.targetAppLabel,
                isEnabled = entity.isEnabled
            )
        } else {
            GestureMappingUi(
                gesture = gesture,
                action = defaultActionFor(gesture),
                isEnabled = true
            )
        }
    }

    suspend fun saveMapping(
        gesture: GestureType,
        action: DeviceAction,
        targetPackageName: String? = null,
        targetAppLabel: String? = null,
        isEnabled: Boolean = true
    ) {
        dao.upsertMapping(
            GestureMappingEntity(
                gestureId = gesture.name,
                source = gesture.source.name,
                actionId = action.name,
                targetPackageName = if (action == DeviceAction.LAUNCH_CUSTOM_APP) targetPackageName else null,
                targetAppLabel = if (action == DeviceAction.LAUNCH_CUSTOM_APP) targetAppLabel else null,
                isEnabled = isEnabled
            )
        )
    }

    suspend fun resetDefaults() {
        GestureType.entries.forEach { gesture ->
            dao.upsertMapping(
                GestureMappingEntity(
                    gestureId = gesture.name,
                    source = gesture.source.name,
                    actionId = defaultActionFor(gesture).name,
                    isEnabled = true
                )
            )
        }
    }

    suspend fun recordExecution(
        gesture: GestureType?,
        source: GestureSource,
        result: ActionDispatchResult
    ) {
        val (outcome, detail) = when (result) {
            is ActionDispatchResult.Executed -> "EXECUTED" to result.detail
            is ActionDispatchResult.Unavailable -> "UNAVAILABLE" to result.reason
            is ActionDispatchResult.Failed -> "FAILED" to result.error
        }
        dao.insertLog(
            ExecutionLogEntity(
                timestampMs = result.timestampMs,
                gestureId = gesture?.name ?: "MANUAL_TEST",
                source = source.name,
                actionId = result.action.name,
                outcome = outcome,
                detailMessage = detail
            )
        )
    }

    suspend fun clearLogs() {
        dao.clearLogs()
    }

    suspend fun recordPracticeSuccess(gesture: GestureType, confidence: Float) {
        val existing = dao.getPracticeStat(gesture.name)
        val updated = PracticeStatEntity(
            gestureId = gesture.name,
            successCount = (existing?.successCount ?: 0) + 1,
            bestConfidence = maxOf(existing?.bestConfidence ?: 0f, confidence),
            lastPracticedMs = System.currentTimeMillis()
        )
        dao.upsertPracticeStat(updated)
    }

    companion object {
        fun defaultActionFor(gesture: GestureType): DeviceAction = when (gesture) {
            GestureType.CLOSED_FIST -> DeviceAction.TAKE_SCREENSHOT
            GestureType.HAND_SWIPE_LEFT -> DeviceAction.NAVIGATE_BACK
            GestureType.HAND_SWIPE_RIGHT -> DeviceAction.OPEN_RECENTS
            GestureType.HAND_SWIPE_UP -> DeviceAction.NAVIGATE_HOME
            GestureType.HAND_SWIPE_DOWN -> DeviceAction.OPEN_NOTIFICATIONS
            GestureType.OPEN_PALM -> DeviceAction.MEDIA_PLAY_PAUSE
            GestureType.VICTORY -> DeviceAction.TORCH_TOGGLE
            GestureType.THUMB_UP -> DeviceAction.VOLUME_UP
            GestureType.THUMB_DOWN -> DeviceAction.VOLUME_DOWN
            GestureType.POINTING_UP -> DeviceAction.LAUNCH_CAMERA_APP
            GestureType.I_LOVE_YOU -> DeviceAction.OPEN_QUICK_SETTINGS
            GestureType.TOUCH_SWIPE_LEFT -> DeviceAction.NAVIGATE_BACK
            GestureType.TOUCH_SWIPE_RIGHT -> DeviceAction.OPEN_RECENTS
            GestureType.TOUCH_SWIPE_UP -> DeviceAction.NAVIGATE_HOME
            GestureType.TOUCH_SWIPE_DOWN -> DeviceAction.OPEN_NOTIFICATIONS
            GestureType.TOUCH_DOUBLE_TAP -> DeviceAction.TORCH_TOGGLE
            GestureType.TOUCH_LONG_PRESS -> DeviceAction.TAKE_SCREENSHOT
            GestureType.TOUCH_PINCH_IN -> DeviceAction.VOLUME_DOWN
            GestureType.TOUCH_PINCH_OUT -> DeviceAction.VOLUME_UP
            GestureType.TOUCH_CIRCLE_CW -> DeviceAction.MEDIA_NEXT
        }
    }
}
