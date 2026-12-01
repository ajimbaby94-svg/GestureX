package com.example.system

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.DeviceAction
import com.example.domain.model.TorchState
import com.example.domain.model.TorchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TorchController(context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private var torchCameraId: String? = null

    private val _state = MutableStateFlow(TorchState())
    val state: StateFlow<TorchState> = _state.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _state.value = TorchState(
                    status = if (enabled) TorchStatus.ON else TorchStatus.OFF,
                    detail = if (enabled) "Rear flashlight active" else "Rear flashlight ready (OFF)"
                )
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                _state.value = TorchState(
                    status = TorchStatus.UNAVAILABLE,
                    detail = "Torch unavailable (camera lens or ISP busy)"
                )
            }
        }
    }

    init {
        discoverTorchCamera()
    }

    private fun discoverTorchCamera() {
        val manager = cameraManager ?: run {
            _state.value = TorchState(TorchStatus.UNAVAILABLE, "CameraManager service unavailable.")
            return
        }
        runCatching {
            val backTorch = manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
            val anyTorch = backTorch ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            torchCameraId = anyTorch
            if (anyTorch != null) {
                _state.value = TorchState(TorchStatus.OFF, "Rear flashlight ready (OFF)")
                manager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            } else {
                _state.value = TorchState(TorchStatus.UNAVAILABLE, "Device reports no camera flash unit.")
            }
        }.onFailure { err ->
            _state.value = TorchState(
                TorchStatus.UNAVAILABLE,
                "Unable to inspect camera flash: ${err.message ?: "Unknown error"}"
            )
        }
    }

    fun toggleTorch(): ActionDispatchResult {
        val manager = cameraManager ?: return ActionDispatchResult.Unavailable(
            DeviceAction.TORCH_TOGGLE,
            "CameraManager unavailable on this device."
        )
        val cameraId = torchCameraId ?: return ActionDispatchResult.Unavailable(
            DeviceAction.TORCH_TOGGLE,
            "No physical flashlight hardware reported by Android CameraManager."
        )
        val current = _state.value.status
        if (current == TorchStatus.UNAVAILABLE) {
            // Attempt to toggle on if rear camera isn't actively locking it, otherwise explain
            return setTorch(manager, cameraId, enable = true)
        }
        val target = current != TorchStatus.ON
        return setTorch(manager, cameraId, enable = target)
    }

    private fun setTorch(manager: CameraManager, cameraId: String, enable: Boolean): ActionDispatchResult {
        return try {
            manager.setTorchMode(cameraId, enable)
            ActionDispatchResult.Executed(
                DeviceAction.TORCH_TOGGLE,
                if (enable) "Flashlight turned ON via CameraManager" else "Flashlight turned OFF via CameraManager"
            )
        } catch (e: CameraAccessException) {
            val reasonText = when (e.reason) {
                CameraAccessException.CAMERA_IN_USE ->
                    "Torch blocked: camera hardware is currently in use (some devices cannot toggle rear torch while CameraX holds a session)."
                CameraAccessException.MAX_CAMERAS_IN_USE ->
                    "Torch blocked: max concurrent camera streams active on this device."
                CameraAccessException.CAMERA_DISCONNECTED ->
                    "Camera flash unit disconnected."
                CameraAccessException.CAMERA_DISABLED ->
                    "Camera flash disabled by device policy."
                else -> "CameraAccessException (${e.reason}): ${e.message}"
            }
            ActionDispatchResult.Unavailable(DeviceAction.TORCH_TOGGLE, reasonText)
        } catch (e: SecurityException) {
            ActionDispatchResult.Unavailable(
                DeviceAction.TORCH_TOGGLE,
                "SecurityException toggling torch: ${e.message}"
            )
        } catch (e: Exception) {
            ActionDispatchResult.Failed(
                DeviceAction.TORCH_TOGGLE,
                e.message ?: "Failed to toggle torch"
            )
        }
    }

    fun release() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }
}
