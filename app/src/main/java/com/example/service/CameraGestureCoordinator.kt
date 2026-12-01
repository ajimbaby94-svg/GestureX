package com.example.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.example.data.preferences.GestureSettings
import com.example.data.repository.GestureRepository
import com.example.domain.model.BatteryTelemetryState
import com.example.domain.model.CameraEngineHealth
import com.example.domain.model.DispatchMode
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import com.example.domain.model.TrackingTelemetryState
import com.example.system.BatteryMonitor
import com.example.system.DeviceActionExecutor
import com.example.vision.GestureStabilityFilter
import com.example.vision.MediaPipeGestureEngine
import com.example.vision.WristSwipeDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraGestureCoordinator(
    private val context: Context,
    private val repository: GestureRepository,
    private val actionExecutor: DeviceActionExecutor,
    private val batteryMonitor: BatteryMonitor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val mediaPipeEngine = MediaPipeGestureEngine(context)
    private val wristSwipeDetector = WristSwipeDetector()
    private val stabilityFilter = GestureStabilityFilter()

    private val _telemetry = MutableStateFlow(TrackingTelemetryState())
    val telemetry: StateFlow<TrackingTelemetryState> = _telemetry.asStateFlow()

    @Volatile
    private var currentSettings = GestureSettings()

    @Volatile
    private var practiceCallback: ((GestureType, Float, Float) -> Unit)? = null

    private var activeCameraOwner: LifecycleOwner? = null
    private var previewSurfaceProvider: Preview.SurfaceProvider? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var cameraStateObserver: Observer<CameraState>? = null

    private var engineRequestedByUiOrService: Boolean = false
    private var screenReceiverRegistered: Boolean = false
    private var frameCounter = 0
    private var framesInCurrentSession = 0
    private var sessionErrorEvents = 0
    private var hasTriedFallbackLens = false
    private var isInternalFallbackSwitch = false
    private var fpsWindowStartMs = SystemClock.uptimeMillis()
    private var pendingDetachRunnable: Runnable? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (engineRequestedByUiOrService) {
                        unbindCameraInternal(
                            health = CameraEngineHealth.PAUSED_SCREEN_OFF,
                            detail = "Camera suspended while screen is off (Android hardware privacy restriction)."
                        )
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    if (engineRequestedByUiOrService) {
                        rebindCameraIfEligible()
                    }
                }
            }
        }
    }

    init {
        scope.launch {
            repository.settings.collect { settings ->
                val lensChanged = settings.useFrontCamera != currentSettings.useFrontCamera
                currentSettings = settings
                _telemetry.update { it.copy(useFrontCamera = settings.useFrontCamera) }
                if (lensChanged && engineRequestedByUiOrService && activeCameraOwner != null) {
                    if (isInternalFallbackSwitch) {
                        isInternalFallbackSwitch = false
                    } else {
                        hasTriedFallbackLens = false
                    }
                    rebindCameraIfEligible()
                }
            }
        }
        scope.launch {
            batteryMonitor.state.collect { battery ->
                enforceBatteryGuardIfNeeded(battery)
            }
        }
    }

    fun setDispatchMode(
        mode: DispatchMode,
        onPracticeProgress: ((GestureType, Float, Float) -> Unit)? = null
    ) {
        practiceCallback = onPracticeProgress
        stabilityFilter.reset()
        wristSwipeDetector.reset()
        _telemetry.update { it.copy(dispatchMode = mode, holdProgress = 0f) }
    }

    fun setForegroundServiceActive(active: Boolean) {
        _telemetry.update { it.copy(isForegroundServiceActive = active) }
    }

    fun attachPreviewSurface(surfaceProvider: Preview.SurfaceProvider?, owner: LifecycleOwner) {
        pendingDetachRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDetachRunnable = null

        previewSurfaceProvider = surfaceProvider
        if (surfaceProvider != null && !_telemetry.value.isForegroundServiceActive) {
            hasTriedFallbackLens = false
            startCameraSession(owner, isServiceOwner = false)
        } else if (engineRequestedByUiOrService && activeCameraOwner != null) {
            rebindCameraIfEligible()
        }
    }

    fun detachPreviewSurface(owner: LifecycleOwner) {
        pendingDetachRunnable?.let { mainHandler.removeCallbacks(it) }
        val detachAction = Runnable {
            previewSurfaceProvider = null
            if (!_telemetry.value.isForegroundServiceActive && activeCameraOwner === owner) {
                stopCameraSession(resetFgs = false)
            } else if (_telemetry.value.isForegroundServiceActive && activeCameraOwner != null) {
                rebindCameraIfEligible()
            }
        }
        pendingDetachRunnable = detachAction
        mainHandler.postDelayed(detachAction, 180L)
    }

    fun startCameraSession(owner: LifecycleOwner, isServiceOwner: Boolean) {
        if (!hasCameraPermission()) {
            _telemetry.update {
                it.copy(
                    isCameraActive = false,
                    health = CameraEngineHealth.ERROR,
                    healthDetail = "Camera permission not granted. Grant CAMERA access to start hand tracking."
                )
            }
            return
        }

        val battery = batteryMonitor.state.value
        if (shouldBlockForBattery(battery)) {
            _telemetry.update {
                it.copy(
                    isCameraActive = false,
                    health = CameraEngineHealth.PAUSED_LOW_BATTERY,
                    healthDetail = "Paused: battery (${battery.levelPercent}%) is at or below ${currentSettings.lowBatteryThresholdPct}% guard."
                )
            }
            return
        }

        activeCameraOwner = owner
        engineRequestedByUiOrService = true
        if (isServiceOwner) {
            _telemetry.update { it.copy(isForegroundServiceActive = true) }
        }
        registerScreenStateReceiver()
        rebindCameraIfEligible()
    }

    fun stopCameraSession(resetFgs: Boolean = true) {
        pendingDetachRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingDetachRunnable = null
        engineRequestedByUiOrService = false
        activeCameraOwner = null
        hasTriedFallbackLens = false
        unregisterScreenStateReceiver()
        unbindCameraInternal(
            health = CameraEngineHealth.IDLE,
            detail = "Tracking engine stopped."
        )
        if (resetFgs) {
            _telemetry.update { it.copy(isForegroundServiceActive = false) }
        }
    }

    fun requestManualRebind() {
        val owner = activeCameraOwner ?: return
        if (!hasCameraPermission()) return
        hasTriedFallbackLens = false
        _telemetry.update {
            it.copy(
                health = CameraEngineHealth.INITIALIZING,
                healthDetail = "Rebinding CameraX pipeline...",
                recoveryAttempts = it.recoveryAttempts + 1,
                consecutiveFailures = 0
            )
        }
        startCameraSession(owner, _telemetry.value.isForegroundServiceActive)
    }

    fun dispatchTouchGesture(gesture: GestureType) {
        if (_telemetry.value.dispatchMode == DispatchMode.PRACTICE_SANDBOX) {
            practiceCallback?.invoke(gesture, 1f, 1f)
            _telemetry.update {
                it.copy(
                    detectedGesture = gesture,
                    rawLabel = gesture.displayName,
                    confidence = 1f,
                    holdProgress = 1f,
                    lastTriggeredGesture = gesture,
                    lastTriggeredAtMs = System.currentTimeMillis()
                )
            }
            return
        }
        executeMappedGesture(gesture, GestureSource.TOUCH)
    }

    private fun rebindCameraIfEligible() {
        val owner = activeCameraOwner ?: return
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isInteractive) {
            unbindCameraInternal(
                health = CameraEngineHealth.PAUSED_SCREEN_OFF,
                detail = "Waiting for screen unlock before resuming camera."
            )
            return
        }

        if (!hasCameraPermission()) {
            unbindCameraInternal(
                health = CameraEngineHealth.ERROR,
                detail = "Camera permission revoked."
            )
            return
        }

        _telemetry.update {
            it.copy(
                health = CameraEngineHealth.INITIALIZING,
                healthDetail = "Initializing MediaPipe & CameraX..."
            )
        }

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (!engineRequestedByUiOrService || activeCameraOwner !== owner) return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val initialized = mediaPipeEngine.ensureInitialized(
                    minDetectionConfidence = (currentSettings.confidenceThreshold - 0.1f).coerceIn(0.35f, 0.7f)
                )
                if (!initialized) {
                    _telemetry.update {
                        it.copy(
                            isCameraActive = false,
                            health = CameraEngineHealth.ERROR,
                            healthDetail = mediaPipeEngine.initializationError ?: "MediaPipe model failed to load."
                        )
                    }
                    return@addListener
                }

                val preferredSelector = if (currentSettings.useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val selector = when {
                    provider.hasCamera(preferredSelector) -> preferredSelector
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> {
                        _telemetry.update {
                            it.copy(
                                isCameraActive = false,
                                health = CameraEngineHealth.ERROR,
                                healthDetail = "No usable camera lens detected on this device."
                            )
                        }
                        return@addListener
                    }
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            try {
                                processCameraFrame(imageProxy)
                            } finally {
                                imageProxy.close()
                            }
                        }
                    }

                detachCameraStateObserver()
                provider.unbindAll()

                framesInCurrentSession = 0
                sessionErrorEvents = 0
                fpsWindowStartMs = SystemClock.uptimeMillis()
                frameCounter = 0

                val surfaceProvider = previewSurfaceProvider
                val camera = if (surfaceProvider != null) {
                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { it.surfaceProvider = surfaceProvider }
                    provider.bindToLifecycle(owner, selector, preview, imageAnalysis)
                } else {
                    provider.bindToLifecycle(owner, selector, imageAnalysis)
                }

                boundCamera = camera
                observeCameraState(camera, owner, provider, selector)

                _telemetry.update {
                    it.copy(
                        isCameraActive = true,
                        isPreviewAttached = surfaceProvider != null,
                        health = CameraEngineHealth.ACTIVE,
                        healthDetail = if (it.isForegroundServiceActive) {
                            "Streaming in background Foreground Service"
                        } else {
                            "Streaming live in Cockpit"
                        },
                        consecutiveFailures = 0
                    )
                }
            } catch (e: Exception) {
                handleCameraBindFailure(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun observeCameraState(
        camera: Camera,
        owner: LifecycleOwner,
        provider: ProcessCameraProvider,
        boundSelector: CameraSelector
    ) {
        val observer = Observer<CameraState> { state ->
            val err = state.error
            if (err != null) {
                sessionErrorEvents++
                val errorName = cameraStateErrorLabel(err.code)
                val isCritical = err.type == CameraState.ErrorType.CRITICAL ||
                    err.code == CameraState.ERROR_STREAM_CONFIG ||
                    err.code == CameraState.ERROR_CAMERA_FATAL_ERROR ||
                    err.code == CameraState.ERROR_CAMERA_DISABLED

                if (framesInCurrentSession == 0 && (sessionErrorEvents >= 2 || isCritical)) {
                    // Break CameraX's infinite 2.5s HAL retry loop on broken virtual/disconnected cameras
                    val fallbackSelector = if (boundSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    if (!hasTriedFallbackLens && provider.hasCamera(fallbackSelector)) {
                        hasTriedFallbackLens = true
                        isInternalFallbackSwitch = true
                        val switchToFront = fallbackSelector == CameraSelector.DEFAULT_FRONT_CAMERA
                        _telemetry.update {
                            it.copy(
                                health = CameraEngineHealth.RECOVERING,
                                healthDetail = "Primary camera failed ($errorName). Switching to ${if (switchToFront) "Front" else "Rear"} lens...",
                                recoveryAttempts = it.recoveryAttempts + 1,
                                consecutiveFailures = it.consecutiveFailures + 1
                            )
                        }
                        scope.launch {
                            repository.settingsDataStore.updateUseFrontCamera(switchToFront)
                        }
                    } else {
                        unbindCameraInternal(
                            health = CameraEngineHealth.ERROR,
                            detail = "Camera HAL stopped ($errorName). Tap Rebind Camera or check physical camera hardware."
                        )
                        _telemetry.update {
                            it.copy(consecutiveFailures = it.consecutiveFailures + 1)
                        }
                    }
                } else {
                    _telemetry.update {
                        it.copy(
                            health = CameraEngineHealth.RECOVERING,
                            healthDetail = "Camera session warning ($errorName) — attempting recovery..."
                        )
                    }
                }
            } else if (state.type == CameraState.Type.OPEN && framesInCurrentSession > 0) {
                _telemetry.update {
                    it.copy(
                        isCameraActive = true,
                        health = CameraEngineHealth.ACTIVE,
                        consecutiveFailures = 0
                    )
                }
            }
        }
        cameraStateObserver = observer
        camera.cameraInfo.cameraState.observe(owner, observer)
    }

    private fun detachCameraStateObserver() {
        val prevCamera = boundCamera
        val prevObserver = cameraStateObserver
        if (prevCamera != null && prevObserver != null) {
            prevCamera.cameraInfo.cameraState.removeObserver(prevObserver)
        }
        boundCamera = null
        cameraStateObserver = null
    }

    private fun cameraStateErrorLabel(code: Int): String = when (code) {
        CameraState.ERROR_MAX_CAMERAS_IN_USE -> "MAX_CAMERAS_IN_USE"
        CameraState.ERROR_CAMERA_IN_USE -> "CAMERA_IN_USE"
        CameraState.ERROR_OTHER_RECOVERABLE_ERROR -> "RECOVERABLE_HAL_ERROR"
        CameraState.ERROR_STREAM_CONFIG -> "STREAM_CONFIG_UNSUPPORTED"
        CameraState.ERROR_CAMERA_DISABLED -> "CAMERA_DISABLED"
        CameraState.ERROR_CAMERA_FATAL_ERROR -> "CAMERA_FATAL_ERROR"
        CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED -> "DND_CAMERA_BLOCKED"
        else -> "CAMERA_ERROR_$code"
    }

    private fun processCameraFrame(imageProxy: androidx.camera.core.ImageProxy) {
        framesInCurrentSession++
        val output = mediaPipeEngine.analyzeFrame(
            imageProxy = imageProxy,
            mirrorHorizontally = currentSettings.useFrontCamera
        )
        val nowUptime = SystemClock.uptimeMillis()
        val nowWall = System.currentTimeMillis()

        frameCounter++
        val elapsedWindow = nowUptime - fpsWindowStartMs
        val measuredFps = if (elapsedWindow >= 600L) {
            val fps = (frameCounter * 1000f) / elapsedWindow.toFloat()
            frameCounter = 0
            fpsWindowStartMs = nowUptime
            fps
        } else {
            _telemetry.value.fps
        }

        val swipeGesture = wristSwipeDetector.pushLandmarks(output.landmarks, nowUptime)
        val candidateGesture = swipeGesture ?: output.gesture
        val candidateConfidence = if (swipeGesture != null) 0.92f else output.confidence

        val stability = stabilityFilter.process(
            detectedGesture = candidateGesture,
            confidence = candidateConfidence,
            confidenceThreshold = currentSettings.confidenceThreshold,
            holdDurationMs = currentSettings.holdDurationMs,
            cooldownMs = currentSettings.cooldownMs,
            nowMs = nowUptime
        )

        val currentMode = _telemetry.value.dispatchMode
        if (currentMode == DispatchMode.PRACTICE_SANDBOX && stability.activeGesture != null) {
            practiceCallback?.invoke(
                stability.activeGesture,
                candidateConfidence,
                stability.holdProgress
            )
        }

        _telemetry.update {
            it.copy(
                isCameraActive = true,
                health = CameraEngineHealth.ACTIVE,
                fps = measuredFps,
                inferenceLatencyMs = output.inferenceLatencyMs,
                lastFrameTimestampMs = nowWall,
                detectedGesture = stability.activeGesture,
                rawLabel = swipeGesture?.displayName ?: output.rawLabel,
                confidence = candidateConfidence,
                handedness = output.handedness,
                landmarks = output.landmarks,
                holdProgress = stability.holdProgress
            )
        }

        val triggered = stability.triggeredGesture
        if (triggered != null) {
            _telemetry.update {
                it.copy(
                    lastTriggeredGesture = triggered,
                    lastTriggeredAtMs = nowWall
                )
            }
            if (currentMode == DispatchMode.LIVE_EXECUTION) {
                executeMappedGesture(triggered, GestureSource.CAMERA)
            }
        }
    }

    private fun executeMappedGesture(gesture: GestureType, source: GestureSource) {
        scope.launch(Dispatchers.IO) {
            val mapping = repository.getMappingFor(gesture)
            if (!mapping.isEnabled) return@launch
            val result = actionExecutor.execute(
                action = mapping.action,
                targetPackageName = mapping.targetPackageName,
                targetAppLabel = mapping.targetAppLabel,
                hapticsEnabled = currentSettings.hapticsEnabled
            )
            repository.recordExecution(gesture, source, result)
            _telemetry.update { it.copy(lastDispatchResult = result) }
        }
    }

    private fun handleCameraBindFailure(error: Exception) {
        val currentFailures = _telemetry.value.consecutiveFailures + 1
        _telemetry.update {
            it.copy(
                isCameraActive = false,
                consecutiveFailures = currentFailures,
                health = if (currentFailures <= 2) CameraEngineHealth.RECOVERING else CameraEngineHealth.ERROR,
                healthDetail = "Camera bind error (${error.javaClass.simpleName}): ${error.message ?: "Hardware busy"}"
            )
        }
        if (currentFailures <= 2 && engineRequestedByUiOrService) {
            val backoffMs = currentFailures * 1200L
            mainHandler.postDelayed({
                if (engineRequestedByUiOrService) {
                    _telemetry.update { it.copy(recoveryAttempts = it.recoveryAttempts + 1) }
                    rebindCameraIfEligible()
                }
            }, backoffMs)
        }
    }

    private fun unbindCameraInternal(health: CameraEngineHealth, detail: String) {
        detachCameraStateObserver()
        runCatching { cameraProvider?.unbindAll() }
        wristSwipeDetector.reset()
        stabilityFilter.reset()
        _telemetry.update {
            it.copy(
                isCameraActive = false,
                isPreviewAttached = false,
                health = health,
                healthDetail = detail,
                fps = 0f,
                landmarks = emptyList(),
                detectedGesture = null,
                holdProgress = 0f
            )
        }
    }

    private fun enforceBatteryGuardIfNeeded(battery: BatteryTelemetryState) {
        if (!engineRequestedByUiOrService) return
        if (shouldBlockForBattery(battery)) {
            unbindCameraInternal(
                health = CameraEngineHealth.PAUSED_LOW_BATTERY,
                detail = "Auto-paused at ${battery.levelPercent}% battery to protect remaining charge."
            )
        } else if (_telemetry.value.health == CameraEngineHealth.PAUSED_LOW_BATTERY && battery.isCharging) {
            rebindCameraIfEligible()
        }
    }

    private fun shouldBlockForBattery(battery: BatteryTelemetryState): Boolean {
        return currentSettings.autoPauseLowBattery &&
            battery.levelPercent in 1..currentSettings.lowBatteryThresholdPct &&
            !battery.isCharging
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(screenReceiver, filter)
        }
        screenReceiverRegistered = true
    }

    private fun unregisterScreenStateReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { context.unregisterReceiver(screenReceiver) }
        screenReceiverRegistered = false
    }
}
