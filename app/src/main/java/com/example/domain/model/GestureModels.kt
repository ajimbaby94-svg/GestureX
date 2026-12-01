package com.example.domain.model

enum class GestureSource {
    CAMERA,
    TOUCH
}

enum class GestureType(
    val source: GestureSource,
    val displayName: String,
    val instruction: String,
    val isInstantaneous: Boolean = false
) {
    CLOSED_FIST(
        source = GestureSource.CAMERA,
        displayName = "Closed Fist",
        instruction = "Curl all four fingers and thumb tightly into your palm and hold steady."
    ),
    HAND_SWIPE_LEFT(
        source = GestureSource.CAMERA,
        displayName = "Hand Swipe Left",
        instruction = "Sweep an open hand briskly from right to left across the frame.",
        isInstantaneous = true
    ),
    HAND_SWIPE_RIGHT(
        source = GestureSource.CAMERA,
        displayName = "Hand Swipe Right",
        instruction = "Sweep an open hand briskly from left to right across the frame.",
        isInstantaneous = true
    ),
    HAND_SWIPE_UP(
        source = GestureSource.CAMERA,
        displayName = "Hand Swipe Up",
        instruction = "Lift your hand sharply upward across the camera field of view.",
        isInstantaneous = true
    ),
    HAND_SWIPE_DOWN(
        source = GestureSource.CAMERA,
        displayName = "Hand Swipe Down",
        instruction = "Drop your hand briskly downward across the camera field of view.",
        isInstantaneous = true
    ),
    OPEN_PALM(
        source = GestureSource.CAMERA,
        displayName = "Open Palm",
        instruction = "Spread all five fingers flat facing the camera and hold steady."
    ),
    VICTORY(
        source = GestureSource.CAMERA,
        displayName = "Victory (V-Sign)",
        instruction = "Extend your index and middle fingers in a V while curling ring and pinky."
    ),
    THUMB_UP(
        source = GestureSource.CAMERA,
        displayName = "Thumb Up",
        instruction = "Point your thumb straight up with remaining fingers curled into the palm."
    ),
    THUMB_DOWN(
        source = GestureSource.CAMERA,
        displayName = "Thumb Down",
        instruction = "Point your thumb straight down with remaining fingers curled."
    ),
    POINTING_UP(
        source = GestureSource.CAMERA,
        displayName = "Pointing Up",
        instruction = "Extend only your index finger straight upward."
    ),
    I_LOVE_YOU(
        source = GestureSource.CAMERA,
        displayName = "I Love You",
        instruction = "Extend thumb, index, and pinky while keeping middle and ring fingers curled."
    ),

    TOUCH_SWIPE_LEFT(
        source = GestureSource.TOUCH,
        displayName = "Touch Swipe Left",
        instruction = "Drag briskly right-to-left across the in-app Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_SWIPE_RIGHT(
        source = GestureSource.TOUCH,
        displayName = "Touch Swipe Right",
        instruction = "Drag briskly left-to-right across the in-app Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_SWIPE_UP(
        source = GestureSource.TOUCH,
        displayName = "Touch Swipe Up",
        instruction = "Flick upward across the in-app Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_SWIPE_DOWN(
        source = GestureSource.TOUCH,
        displayName = "Touch Swipe Down",
        instruction = "Flick downward across the in-app Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_DOUBLE_TAP(
        source = GestureSource.TOUCH,
        displayName = "Double Tap",
        instruction = "Tap twice rapidly anywhere inside the Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_LONG_PRESS(
        source = GestureSource.TOUCH,
        displayName = "Long Press",
        instruction = "Press and hold one finger steady on the Touch Pad.",
        isInstantaneous = true
    ),
    TOUCH_PINCH_IN(
        source = GestureSource.TOUCH,
        displayName = "Two-Finger Pinch In",
        instruction = "Place two fingers on the Touch Pad and bring them together.",
        isInstantaneous = true
    ),
    TOUCH_PINCH_OUT(
        source = GestureSource.TOUCH,
        displayName = "Two-Finger Spread Out",
        instruction = "Place two fingers on the Touch Pad and spread them apart.",
        isInstantaneous = true
    ),
    TOUCH_CIRCLE_CW(
        source = GestureSource.TOUCH,
        displayName = "Circular Sweep",
        instruction = "Draw a continuous circle on the Touch Pad before lifting.",
        isInstantaneous = true
    );

    companion object {
        fun fromMediaPipeCategory(categoryName: String): GestureType? = when (categoryName) {
            "Closed_Fist" -> CLOSED_FIST
            "Open_Palm" -> OPEN_PALM
            "Victory" -> VICTORY
            "Thumb_Up" -> THUMB_UP
            "Thumb_Down" -> THUMB_DOWN
            "Pointing_Up" -> POINTING_UP
            "ILoveYou" -> I_LOVE_YOU
            else -> null
        }
    }
}

enum class ActionCategory(val label: String) {
    SYSTEM_NAVIGATION("System Navigation (Accessibility)"),
    MEDIA_AUDIO("Media & Volume"),
    HARDWARE("Hardware"),
    CUSTOM_APP("Custom App Launch"),
    NONE("Disabled")
}

enum class DeviceAction(
    val displayName: String,
    val shortLabel: String,
    val category: ActionCategory,
    val requiresAccessibility: Boolean = false,
    val minApiLevel: Int = 24
) {
    TAKE_SCREENSHOT(
        displayName = "Take Screenshot",
        shortLabel = "Screenshot",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true,
        minApiLevel = 28
    ),
    NAVIGATE_BACK(
        displayName = "Navigate Back",
        shortLabel = "Back",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true
    ),
    NAVIGATE_HOME(
        displayName = "Go to Home Screen",
        shortLabel = "Home",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true
    ),
    OPEN_RECENTS(
        displayName = "App Switcher (Recents)",
        shortLabel = "App Switcher",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true
    ),
    OPEN_NOTIFICATIONS(
        displayName = "Expand Notification Shade",
        shortLabel = "Notifications",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true
    ),
    OPEN_QUICK_SETTINGS(
        displayName = "Expand Quick Settings",
        shortLabel = "Quick Settings",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true
    ),
    LOCK_SCREEN(
        displayName = "Lock Device Screen",
        shortLabel = "Lock Screen",
        category = ActionCategory.SYSTEM_NAVIGATION,
        requiresAccessibility = true,
        minApiLevel = 28
    ),
    MEDIA_PLAY_PAUSE(
        displayName = "Media Play / Pause",
        shortLabel = "Play/Pause",
        category = ActionCategory.MEDIA_AUDIO
    ),
    MEDIA_NEXT(
        displayName = "Next Media Track",
        shortLabel = "Next Track",
        category = ActionCategory.MEDIA_AUDIO
    ),
    MEDIA_PREVIOUS(
        displayName = "Previous Media Track",
        shortLabel = "Prev Track",
        category = ActionCategory.MEDIA_AUDIO
    ),
    VOLUME_UP(
        displayName = "Volume Up",
        shortLabel = "Vol +",
        category = ActionCategory.MEDIA_AUDIO
    ),
    VOLUME_DOWN(
        displayName = "Volume Down",
        shortLabel = "Vol -",
        category = ActionCategory.MEDIA_AUDIO
    ),
    VOLUME_MUTE_TOGGLE(
        displayName = "Toggle Media Mute",
        shortLabel = "Mute Toggle",
        category = ActionCategory.MEDIA_AUDIO
    ),
    TORCH_TOGGLE(
        displayName = "Toggle Rear Flashlight",
        shortLabel = "Flashlight",
        category = ActionCategory.HARDWARE
    ),
    LAUNCH_CAMERA_APP(
        displayName = "Launch System Camera",
        shortLabel = "Open Camera",
        category = ActionCategory.CUSTOM_APP
    ),
    LAUNCH_BROWSER_APP(
        displayName = "Launch Web Browser",
        shortLabel = "Open Browser",
        category = ActionCategory.CUSTOM_APP
    ),
    LAUNCH_DIALER_APP(
        displayName = "Launch Phone Dialer",
        shortLabel = "Open Dialer",
        category = ActionCategory.CUSTOM_APP
    ),
    LAUNCH_SETTINGS_APP(
        displayName = "Launch Android Settings",
        shortLabel = "Open Settings",
        category = ActionCategory.CUSTOM_APP
    ),
    LAUNCH_CUSTOM_APP(
        displayName = "Launch Selected App",
        shortLabel = "Custom App",
        category = ActionCategory.CUSTOM_APP
    ),
    UNASSIGNED(
        displayName = "Unassigned",
        shortLabel = "None",
        category = ActionCategory.NONE
    )
}

sealed interface ActionDispatchResult {
    val action: DeviceAction
    val timestampMs: Long

    data class Executed(
        override val action: DeviceAction,
        val detail: String,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : ActionDispatchResult

    data class Unavailable(
        override val action: DeviceAction,
        val reason: String,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : ActionDispatchResult

    data class Failed(
        override val action: DeviceAction,
        val error: String,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : ActionDispatchResult
}

data class HandLandmarkPoint(
    val x: Float,
    val y: Float,
    val z: Float
)

enum class CameraEngineHealth(val label: String) {
    IDLE("Standby"),
    INITIALIZING("Initializing"),
    ACTIVE("Streaming"),
    PAUSED_SCREEN_OFF("Paused (Screen Off)"),
    PAUSED_LOW_BATTERY("Paused (Low Battery)"),
    RECOVERING("Recovering"),
    ERROR("Unavailable / Error")
}

enum class DispatchMode {
    LIVE_EXECUTION,
    PRACTICE_SANDBOX
}

data class TrackingTelemetryState(
    val isCameraActive: Boolean = false,
    val isPreviewAttached: Boolean = false,
    val isForegroundServiceActive: Boolean = false,
    val useFrontCamera: Boolean = true,
    val health: CameraEngineHealth = CameraEngineHealth.IDLE,
    val healthDetail: String = "Camera analyzer idle. Grant Camera permission to start.",
    val consecutiveFailures: Int = 0,
    val recoveryAttempts: Int = 0,
    val fps: Float = 0f,
    val inferenceLatencyMs: Long = 0L,
    val lastFrameTimestampMs: Long = 0L,
    val detectedGesture: GestureType? = null,
    val rawLabel: String = "None",
    val confidence: Float = 0f,
    val handedness: String = "",
    val landmarks: List<HandLandmarkPoint> = emptyList(),
    val holdProgress: Float = 0f,
    val dispatchMode: DispatchMode = DispatchMode.LIVE_EXECUTION,
    val lastDispatchResult: ActionDispatchResult? = null,
    val lastTriggeredGesture: GestureType? = null,
    val lastTriggeredAtMs: Long = 0L
)

data class GestureMappingUi(
    val gesture: GestureType,
    val action: DeviceAction,
    val targetPackageName: String? = null,
    val targetAppLabel: String? = null,
    val isEnabled: Boolean = true
) {
    fun actionSummary(): String =
        if (action == DeviceAction.LAUNCH_CUSTOM_APP && !targetAppLabel.isNullOrBlank()) {
            "Launch $targetAppLabel"
        } else {
            action.displayName
        }
}

data class LaunchableApp(
    val packageName: String,
    val label: String
)

data class BatteryTelemetryState(
    val levelPercent: Int = -1,
    val isCharging: Boolean = false,
    val chargeSource: String = "Unknown",
    val temperatureCelsius: Float = 0f,
    val voltageMv: Int = 0,
    val healthLabel: String = "Unknown",
    val isPowerSaveMode: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false
)

data class PermissionStatusState(
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val accessibilityEnabled: Boolean = false,
    val torchHardwareAvailable: Boolean = false,
    val frontCameraAvailable: Boolean = false,
    val backCameraAvailable: Boolean = false
)

enum class TorchStatus {
    OFF,
    ON,
    UNAVAILABLE
}

data class TorchState(
    val status: TorchStatus = TorchStatus.UNAVAILABLE,
    val detail: String = "Checking flashlight hardware..."
)
