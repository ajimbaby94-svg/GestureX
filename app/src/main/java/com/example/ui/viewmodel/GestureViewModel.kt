package com.example.ui.viewmodel

import android.app.Application
import androidx.camera.core.Preview
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.GestureXApplication
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.PracticeStatEntity
import com.example.data.preferences.GestureSettings
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.BatteryTelemetryState
import com.example.domain.model.DeviceAction
import com.example.domain.model.DispatchMode
import com.example.domain.model.GestureMappingUi
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import com.example.domain.model.LaunchableApp
import com.example.domain.model.PermissionStatusState
import com.example.domain.model.TorchState
import com.example.domain.model.TrackingTelemetryState
import com.example.service.GestureAccessibilityService
import com.example.service.GestureEngineService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PracticeSessionState(
    val selectedGesture: GestureType = GestureType.CLOSED_FIST,
    val liveDetectedGesture: GestureType? = null,
    val liveConfidence: Float = 0f,
    val liveHoldProgress: Float = 0f,
    val lastSuccessTimestampMs: Long = 0L,
    val sessionPasses: Int = 0
)

class GestureViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GestureXApplication
    private val repository = app.repository
    private val coordinator = app.coordinator
    private val permissionInspector = app.permissionInspector
    private val batteryMonitor = app.batteryMonitor
    private val torchController = app.torchController
    private val packageQueryHelper = app.packageQueryHelper

    val telemetry: StateFlow<TrackingTelemetryState> = coordinator.telemetry

    val battery: StateFlow<BatteryTelemetryState> = batteryMonitor.state

    val torch: StateFlow<TorchState> = torchController.state

    val settings: StateFlow<GestureSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GestureSettings()
    )

    val mappings: StateFlow<List<GestureMappingUi>> = repository.mappings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val logs: StateFlow<List<ExecutionLogEntity>> = repository.recentLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val practiceStats: StateFlow<Map<GestureType, PracticeStatEntity>> =
        repository.practiceStats.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    private val _permissions = MutableStateFlow(permissionInspector.inspect())
    val permissions: StateFlow<PermissionStatusState> = _permissions.asStateFlow()

    private val _launchableApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    val launchableApps: StateFlow<List<LaunchableApp>> = _launchableApps.asStateFlow()

    private val _practiceState = MutableStateFlow(PracticeSessionState())
    val practiceState: StateFlow<PracticeSessionState> = _practiceState.asStateFlow()

    private val _manualActionResult = MutableStateFlow<ActionDispatchResult?>(null)
    val manualActionResult: StateFlow<ActionDispatchResult?> = _manualActionResult.asStateFlow()

    private var lastPracticePassRecordedMs: Long = 0L

    init {
        viewModelScope.launch {
            GestureAccessibilityService.isConnected.collect {
                refreshSystemStates()
            }
        }
        loadLaunchableApps()
    }

    fun refreshSystemStates() {
        _permissions.value = permissionInspector.inspect()
        batteryMonitor.refresh()
    }

    fun loadLaunchableApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _launchableApps.value = packageQueryHelper.loadLaunchableApps()
        }
    }

    fun attachCameraPreview(surfaceProvider: Preview.SurfaceProvider?, owner: LifecycleOwner) {
        coordinator.attachPreviewSurface(surfaceProvider, owner)
    }

    fun detachCameraPreview(owner: LifecycleOwner) {
        coordinator.detachPreviewSurface(owner)
    }

    fun startForegroundEngine(): Boolean {
        refreshSystemStates()
        if (!_permissions.value.cameraGranted) {
            return false
        }
        GestureEngineService.start(app)
        return true
    }

    fun stopForegroundEngine() {
        GestureEngineService.stop(app)
    }

    fun requestManualRebind() {
        coordinator.requestManualRebind()
    }

    fun toggleCameraLens() {
        viewModelScope.launch {
            repository.settingsDataStore.updateUseFrontCamera(!settings.value.useFrontCamera)
        }
    }

    fun toggleFlashlight() {
        viewModelScope.launch(Dispatchers.IO) {
            val result = app.actionExecutor.execute(
                action = DeviceAction.TORCH_TOGGLE,
                hapticsEnabled = settings.value.hapticsEnabled
            )
            repository.recordExecution(null, GestureSource.CAMERA, result)
            _manualActionResult.value = result
        }
    }

    fun testAction(
        action: DeviceAction,
        targetPackageName: String? = null,
        targetAppLabel: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = app.actionExecutor.execute(
                action = action,
                targetPackageName = targetPackageName,
                targetAppLabel = targetAppLabel,
                hapticsEnabled = settings.value.hapticsEnabled
            )
            repository.recordExecution(null, GestureSource.TOUCH, result)
            _manualActionResult.value = result
        }
    }

    fun clearManualResult() {
        _manualActionResult.value = null
    }

    fun onTouchGestureDetected(gesture: GestureType) {
        if (telemetry.value.dispatchMode == DispatchMode.PRACTICE_SANDBOX) {
            handlePracticeSignal(gesture, 1f, 1f)
            return
        }
        coordinator.dispatchTouchGesture(gesture)
    }

    fun enterPracticeMode() {
        coordinator.setDispatchMode(DispatchMode.PRACTICE_SANDBOX) { gesture, conf, progress ->
            handlePracticeSignal(gesture, conf, progress)
        }
    }

    fun exitPracticeMode() {
        coordinator.setDispatchMode(DispatchMode.LIVE_EXECUTION, null)
    }

    fun selectPracticeGesture(gesture: GestureType) {
        _practiceState.update {
            it.copy(
                selectedGesture = gesture,
                liveDetectedGesture = null,
                liveConfidence = 0f,
                liveHoldProgress = 0f
            )
        }
    }

    private fun handlePracticeSignal(
        gesture: GestureType,
        confidence: Float,
        holdProgress: Float
    ) {
        val target = _practiceState.value.selectedGesture
        val now = System.currentTimeMillis()
        val matchedTarget = gesture == target
        val completed = matchedTarget && holdProgress >= 0.99f && (now - lastPracticePassRecordedMs) > 1000L

        if (completed) {
            lastPracticePassRecordedMs = now
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordPracticeSuccess(target, confidence)
            }
        }

        _practiceState.update { state ->
            state.copy(
                liveDetectedGesture = gesture,
                liveConfidence = confidence,
                liveHoldProgress = if (matchedTarget) holdProgress else 0f,
                lastSuccessTimestampMs = if (completed) now else state.lastSuccessTimestampMs,
                sessionPasses = if (completed) state.sessionPasses + 1 else state.sessionPasses
            )
        }
    }

    fun updateMapping(
        gesture: GestureType,
        action: DeviceAction,
        targetPackageName: String? = null,
        targetAppLabel: String? = null,
        isEnabled: Boolean = true
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMapping(gesture, action, targetPackageName, targetAppLabel, isEnabled)
        }
    }

    fun resetDefaultMappings() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetDefaults()
        }
    }

    fun clearLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearLogs()
        }
    }

    fun updateConfidenceThreshold(value: Float) {
        viewModelScope.launch { repository.settingsDataStore.updateConfidenceThreshold(value) }
    }

    fun updateHoldDuration(ms: Long) {
        viewModelScope.launch { repository.settingsDataStore.updateHoldDurationMs(ms) }
    }

    fun updateCooldown(ms: Long) {
        viewModelScope.launch { repository.settingsDataStore.updateCooldownMs(ms) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updateHapticsEnabled(enabled) }
    }

    fun updateAutoPauseLowBattery(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updateAutoPauseLowBattery(enabled) }
    }

    fun updateLowBatteryThreshold(pct: Int) {
        viewModelScope.launch { repository.settingsDataStore.updateLowBatteryThreshold(pct) }
    }
}
