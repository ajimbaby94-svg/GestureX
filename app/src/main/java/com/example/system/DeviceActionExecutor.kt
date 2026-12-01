package com.example.system

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.DeviceAction
import com.example.service.GestureAccessibilityService

class DeviceActionExecutor(
    private val context: Context,
    private val torchController: TorchController,
    private val permissionInspector: PermissionInspector
) {

    fun execute(
        action: DeviceAction,
        targetPackageName: String? = null,
        targetAppLabel: String? = null,
        hapticsEnabled: Boolean = false
    ): ActionDispatchResult {
        val result = when (action) {
            DeviceAction.UNASSIGNED -> ActionDispatchResult.Unavailable(
                action,
                "Gesture is currently unassigned."
            )
            DeviceAction.TAKE_SCREENSHOT -> performScreenshot()
            DeviceAction.LOCK_SCREEN -> performLockScreen()
            DeviceAction.NAVIGATE_BACK -> performGlobalNav(action, AccessibilityService.GLOBAL_ACTION_BACK, "Back")
            DeviceAction.NAVIGATE_HOME -> performGlobalNav(action, AccessibilityService.GLOBAL_ACTION_HOME, "Home")
            DeviceAction.OPEN_RECENTS -> performGlobalNav(action, AccessibilityService.GLOBAL_ACTION_RECENTS, "App Switcher (Recents)")
            DeviceAction.OPEN_NOTIFICATIONS -> performGlobalNav(action, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Notifications")
            DeviceAction.OPEN_QUICK_SETTINGS -> performGlobalNav(action, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Quick Settings")
            DeviceAction.MEDIA_PLAY_PAUSE -> dispatchMediaKey(action, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play/Pause")
            DeviceAction.MEDIA_NEXT -> dispatchMediaKey(action, KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track")
            DeviceAction.MEDIA_PREVIOUS -> dispatchMediaKey(action, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track")
            DeviceAction.VOLUME_UP -> adjustVolume(action, AudioManager.ADJUST_RAISE, "Volume raised")
            DeviceAction.VOLUME_DOWN -> adjustVolume(action, AudioManager.ADJUST_LOWER, "Volume lowered")
            DeviceAction.VOLUME_MUTE_TOGGLE -> adjustVolume(action, AudioManager.ADJUST_TOGGLE_MUTE, "Media mute toggled")
            DeviceAction.TORCH_TOGGLE -> torchController.toggleTorch()
            DeviceAction.LAUNCH_CAMERA_APP -> launchIntent(
                action,
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                "System Camera"
            )
            DeviceAction.LAUNCH_BROWSER_APP -> launchIntent(
                action,
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
                "Web Browser"
            )
            DeviceAction.LAUNCH_DIALER_APP -> launchIntent(
                action,
                Intent(Intent.ACTION_DIAL),
                "Phone Dialer"
            )
            DeviceAction.LAUNCH_SETTINGS_APP -> launchIntent(
                action,
                Intent(Settings.ACTION_SETTINGS),
                "Android Settings"
            )
            DeviceAction.LAUNCH_CUSTOM_APP -> launchCustomPackage(targetPackageName, targetAppLabel)
        }

        if (hapticsEnabled && result is ActionDispatchResult.Executed) {
            triggerHapticPulse()
        }
        return result
    }

    private fun performScreenshot(): ActionDispatchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return ActionDispatchResult.Unavailable(
                DeviceAction.TAKE_SCREENSHOT,
                "Android 9 (API 28) or higher is required for Accessibility GLOBAL_ACTION_TAKE_SCREENSHOT (current API ${Build.VERSION.SDK_INT})."
            )
        }
        val service = GestureAccessibilityService.currentInstance()
            ?: return accessibilityUnavailable(DeviceAction.TAKE_SCREENSHOT)

        val ok = service.performSystemAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        return if (ok) {
            ActionDispatchResult.Executed(
                DeviceAction.TAKE_SCREENSHOT,
                "Captured screenshot via Accessibility GLOBAL_ACTION_TAKE_SCREENSHOT"
            )
        } else {
            ActionDispatchResult.Failed(
                DeviceAction.TAKE_SCREENSHOT,
                "Android AccessibilityService rejected GLOBAL_ACTION_TAKE_SCREENSHOT."
            )
        }
    }

    private fun performLockScreen(): ActionDispatchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return ActionDispatchResult.Unavailable(
                DeviceAction.LOCK_SCREEN,
                "Android 9 (API 28) or higher is required for GLOBAL_ACTION_LOCK_SCREEN (current API ${Build.VERSION.SDK_INT})."
            )
        }
        val service = GestureAccessibilityService.currentInstance()
            ?: return accessibilityUnavailable(DeviceAction.LOCK_SCREEN)

        val ok = service.performSystemAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        return if (ok) {
            ActionDispatchResult.Executed(
                DeviceAction.LOCK_SCREEN,
                "Locked screen via Accessibility GLOBAL_ACTION_LOCK_SCREEN"
            )
        } else {
            ActionDispatchResult.Failed(
                DeviceAction.LOCK_SCREEN,
                "Android AccessibilityService rejected GLOBAL_ACTION_LOCK_SCREEN."
            )
        }
    }

    private fun performGlobalNav(
        action: DeviceAction,
        globalActionId: Int,
        label: String
    ): ActionDispatchResult {
        val service = GestureAccessibilityService.currentInstance()
            ?: return accessibilityUnavailable(action)

        val ok = service.performSystemAction(globalActionId)
        return if (ok) {
            ActionDispatchResult.Executed(action, "Executed $label via GestureAccessibilityService")
        } else {
            ActionDispatchResult.Failed(action, "AccessibilityService returned false for $label")
        }
    }

    private fun accessibilityUnavailable(action: DeviceAction): ActionDispatchResult {
        val osSaysEnabled = permissionInspector.isAccessibilityServiceEnabled()
        val reason = if (osSaysEnabled) {
            "GestureX Accessibility Service is binding or was stopped by Android; toggle it off and on in Accessibility Settings."
        } else {
            "GestureX Accessibility Service is disabled. Enable it in Android Settings -> Accessibility to run ${action.shortLabel}."
        }
        return ActionDispatchResult.Unavailable(action, reason)
    }

    private fun dispatchMediaKey(action: DeviceAction, keyCode: Int, label: String): ActionDispatchResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionDispatchResult.Unavailable(action, "AudioManager service unavailable.")

        return try {
            val eventTime = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
            ActionDispatchResult.Executed(action, "Dispatched media key ($label) via AudioManager")
        } catch (e: Exception) {
            ActionDispatchResult.Failed(action, e.message ?: "Failed to dispatch media key")
        }
    }

    private fun adjustVolume(action: DeviceAction, direction: Int, label: String): ActionDispatchResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionDispatchResult.Unavailable(action, "AudioManager service unavailable.")

        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            ActionDispatchResult.Executed(action, "$label ($current / $max)")
        } catch (e: SecurityException) {
            ActionDispatchResult.Unavailable(
                action,
                "Audio volume blocked by Do Not Disturb / system policy: ${e.message}"
            )
        } catch (e: Exception) {
            ActionDispatchResult.Failed(action, e.message ?: "Volume adjustment failed")
        }
    }

    private fun launchCustomPackage(packageName: String?, appLabel: String?): ActionDispatchResult {
        if (packageName.isNullOrBlank()) {
            return ActionDispatchResult.Unavailable(
                DeviceAction.LAUNCH_CUSTOM_APP,
                "No target app selected. Pick an installed app in Mappings."
            )
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionDispatchResult.Unavailable(
                DeviceAction.LAUNCH_CUSTOM_APP,
                "App '$packageName' is not installed or has no launcher activity."
            )
        return launchIntent(
            DeviceAction.LAUNCH_CUSTOM_APP,
            launchIntent,
            appLabel ?: packageName
        )
    }

    private fun launchIntent(
        action: DeviceAction,
        intent: Intent,
        label: String
    ): ActionDispatchResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) {
            return ActionDispatchResult.Unavailable(
                action,
                "No installed Android app handles $label."
            )
        }

        val inForeground = isAppInForeground()
        val accessibilityService = GestureAccessibilityService.currentInstance()

        return try {
            when {
                inForeground -> {
                    context.startActivity(intent)
                    ActionDispatchResult.Executed(action, "Launched $label")
                }
                accessibilityService != null -> {
                    if (accessibilityService.launchActivityFromService(intent)) {
                        ActionDispatchResult.Executed(
                            action,
                            "Launched $label from background via AccessibilityService"
                        )
                    } else {
                        ActionDispatchResult.Failed(action, "AccessibilityService could not start $label.")
                    }
                }
                else -> {
                    ActionDispatchResult.Unavailable(
                        action,
                        "Android 10+ Background Activity Launch (BAL) blocks opening $label from background unless GestureX Accessibility Service is enabled."
                    )
                }
            }
        } catch (e: ActivityNotFoundException) {
            ActionDispatchResult.Unavailable(action, "Target activity not found for $label.")
        } catch (e: SecurityException) {
            ActionDispatchResult.Unavailable(action, "Launch blocked by Android security policy: ${e.message}")
        } catch (e: Exception) {
            ActionDispatchResult.Failed(action, e.message ?: "Failed to launch $label")
        }
    }

    private fun isAppInForeground(): Boolean {
        return runCatching {
            val info = ActivityManager.RunningAppProcessInfo()
            ActivityManager.getMyMemoryState(info)
            info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND ||
                info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
        }.getOrDefault(false)
    }

    private fun triggerHapticPulse() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vm?.defaultVibrator
                vibrator?.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(28L)
                }
            }
        }
    }
}
