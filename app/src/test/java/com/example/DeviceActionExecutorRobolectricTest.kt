package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.DeviceAction
import com.example.system.DeviceActionExecutor
import com.example.system.PermissionInspector
import com.example.system.TorchController
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceActionExecutorRobolectricTest {

    @Test
    fun `accessibility actions return honest Unavailable when service is disabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspector = PermissionInspector(context)
        val torch = TorchController(context)
        val executor = DeviceActionExecutor(context, torch, inspector)

        val screenshotResult = executor.execute(DeviceAction.TAKE_SCREENSHOT)
        assertTrue(screenshotResult is ActionDispatchResult.Unavailable)
        val reason = (screenshotResult as ActionDispatchResult.Unavailable).reason
        assertTrue(reason.contains("Accessibility", ignoreCase = true))

        val recentsResult = executor.execute(DeviceAction.OPEN_RECENTS)
        assertTrue(recentsResult is ActionDispatchResult.Unavailable)

        torch.release()
    }

    @Test
    fun `volume actions execute against real AudioManager`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspector = PermissionInspector(context)
        val torch = TorchController(context)
        val executor = DeviceActionExecutor(context, torch, inspector)

        val volResult = executor.execute(DeviceAction.VOLUME_UP)
        assertTrue(volResult is ActionDispatchResult.Executed)

        torch.release()
    }

    @Test
    @Config(sdk = [26])
    fun `screenshot action reports Android 9 API 28 restriction on API 26`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspector = PermissionInspector(context)
        val torch = TorchController(context)
        val executor = DeviceActionExecutor(context, torch, inspector)

        val screenshotResult = executor.execute(DeviceAction.TAKE_SCREENSHOT)
        assertTrue(screenshotResult is ActionDispatchResult.Unavailable)
        val reason = (screenshotResult as ActionDispatchResult.Unavailable).reason
        assertTrue(reason.contains("API 28"))

        torch.release()
    }
}
