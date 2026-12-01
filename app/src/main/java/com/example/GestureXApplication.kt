package com.example

import android.app.Application
import com.example.data.local.GestureDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.GestureRepository
import com.example.service.CameraGestureCoordinator
import com.example.system.BatteryMonitor
import com.example.system.DeviceActionExecutor
import com.example.system.PackageQueryHelper
import com.example.system.PermissionInspector
import com.example.system.TorchController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GestureXApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: GestureDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var repository: GestureRepository
        private set
    lateinit var permissionInspector: PermissionInspector
        private set
    lateinit var batteryMonitor: BatteryMonitor
        private set
    lateinit var torchController: TorchController
        private set
    lateinit var packageQueryHelper: PackageQueryHelper
        private set
    lateinit var actionExecutor: DeviceActionExecutor
        private set
    lateinit var coordinator: CameraGestureCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        database = GestureDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        repository = GestureRepository(database.gestureDao(), settingsDataStore)
        permissionInspector = PermissionInspector(this)
        batteryMonitor = BatteryMonitor(this).apply { start() }
        torchController = TorchController(this)
        packageQueryHelper = PackageQueryHelper(this)
        actionExecutor = DeviceActionExecutor(this, torchController, permissionInspector)
        coordinator = CameraGestureCoordinator(this, repository, actionExecutor, batteryMonitor)

        appScope.launch {
            repository.ensureDefaultMappingsSeeded()
        }
    }

    override fun onTerminate() {
        batteryMonitor.stop()
        torchController.release()
        super.onTerminate()
    }
}
