package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.GestureXApplication
import com.example.domain.model.CameraEngineHealth
import com.example.domain.model.DeviceAction
import com.example.domain.model.TorchStatus
import com.example.ui.components.CameraPreviewBox
import com.example.ui.components.DispatchResultBanner
import com.example.ui.components.HandSkeletonOverlay
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DiagnosticCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.viewmodel.GestureViewModel

@Composable
fun CockpitScreen(
    viewModel: GestureViewModel,
    isExpandedWidth: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as GestureXApplication

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val torch by viewModel.torch.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val manualResult by viewModel.manualActionResult.collectAsStateWithLifecycle()

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStates()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStates()
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "GESTUREX COCKPIT",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Real CameraX + MediaPipe Hand Tracking & OS Automation",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val healthColor = when (telemetry.health) {
                CameraEngineHealth.ACTIVE -> TelemetryEmerald
                CameraEngineHealth.INITIALIZING, CameraEngineHealth.RECOVERING -> ElectricCyan
                CameraEngineHealth.PAUSED_SCREEN_OFF, CameraEngineHealth.PAUSED_LOW_BATTERY -> SignalAmber
                CameraEngineHealth.ERROR -> DiagnosticCoral
                CameraEngineHealth.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = healthColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, healthColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = telemetry.health.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = healthColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Live OS Readiness Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                label = "Camera",
                value = if (permissions.cameraGranted) "Granted" else "Grant Access",
                icon = if (permissions.cameraGranted) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                tint = if (permissions.cameraGranted) TelemetryEmerald else SignalAmber,
                onClick = {
                    if (!permissions.cameraGranted) {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    } else {
                        viewModel.refreshSystemStates()
                    }
                },
                testTag = "pill_camera_permission"
            )

            StatusPill(
                label = "Accessibility",
                value = if (permissions.accessibilityEnabled) "Connected" else "Enable Service",
                icon = Icons.Rounded.AccessibilityNew,
                tint = if (permissions.accessibilityEnabled) TelemetryEmerald else SignalAmber,
                onClick = {
                    context.startActivity(app.permissionInspector.buildAccessibilitySettingsIntent())
                },
                testTag = "pill_accessibility"
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                StatusPill(
                    label = "Notifications",
                    value = if (permissions.notificationsGranted) "Granted" else "Grant Access",
                    icon = Icons.Rounded.NotificationsActive,
                    tint = if (permissions.notificationsGranted) TelemetryEmerald else SignalAmber,
                    onClick = {
                        if (!permissions.notificationsGranted) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.refreshSystemStates()
                        }
                    },
                    testTag = "pill_notifications"
                )
            }

            StatusPill(
                label = "Torch",
                value = when (torch.status) {
                    TorchStatus.ON -> "Active (ON)"
                    TorchStatus.OFF -> "Ready (OFF)"
                    TorchStatus.UNAVAILABLE -> "Unavailable"
                },
                icon = if (torch.status == TorchStatus.ON) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                tint = when (torch.status) {
                    TorchStatus.ON -> ElectricCyan
                    TorchStatus.OFF -> TelemetryEmerald
                    TorchStatus.UNAVAILABLE -> DiagnosticCoral
                },
                onClick = { viewModel.toggleFlashlight() },
                testTag = "pill_torch"
            )

            StatusPill(
                label = "Battery",
                value = if (battery.levelPercent >= 0) {
                    "${battery.levelPercent}%${if (battery.isCharging) " ⚡" else ""}"
                } else "Reading...",
                icon = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                tint = when {
                    battery.levelPercent in 0..15 && !battery.isCharging -> DiagnosticCoral
                    battery.isCharging -> TelemetryEmerald
                    else -> ElectricCyan
                },
                onClick = { viewModel.refreshSystemStates() },
                testTag = "pill_battery"
            )
        }

        // Main Split or Stacked Cockpit
        if (isExpandedWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                CameraViewportCard(
                    viewModel = viewModel,
                    cameraGranted = permissions.cameraGranted,
                    telemetry = telemetry,
                    confidenceThreshold = settings.confidenceThreshold,
                    onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1.1f)
                )
                EngineControlsColumn(
                    viewModel = viewModel,
                    permissionsGranted = permissions.cameraGranted,
                    telemetry = telemetry,
                    torchStatus = torch.status,
                    useFrontCamera = settings.useFrontCamera,
                    onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                    displayResult = manualResult ?: telemetry.lastDispatchResult,
                    modifier = Modifier.weight(0.9f)
                )
            }
        } else {
            CameraViewportCard(
                viewModel = viewModel,
                cameraGranted = permissions.cameraGranted,
                telemetry = telemetry,
                confidenceThreshold = settings.confidenceThreshold,
                onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth()
            )
            EngineControlsColumn(
                viewModel = viewModel,
                permissionsGranted = permissions.cameraGranted,
                telemetry = telemetry,
                torchStatus = torch.status,
                useFrontCamera = settings.useFrontCamera,
                onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                displayResult = manualResult ?: telemetry.lastDispatchResult,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CameraViewportCard(
    viewModel: GestureViewModel,
    cameraGranted: Boolean,
    telemetry: com.example.domain.model.TrackingTelemetryState,
    confidenceThreshold: Float,
    onRequestCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = TacticalSlate,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .aspectRatio(3f / 4f)
                    .align(Alignment.CenterHorizontally)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(ElevatedSlate, ObsidianVoid)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (cameraGranted) {
                    CameraPreviewBox(
                        cameraGranted = true,
                        onAttachPreview = { provider, owner ->
                            viewModel.attachCameraPreview(provider, owner)
                        },
                        onDetachPreview = { owner ->
                            viewModel.detachCameraPreview(owner)
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    HandSkeletonOverlay(
                        landmarks = telemetry.landmarks,
                        holdProgress = telemetry.holdProgress,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top live telemetry HUD
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianVoid.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${"%.0f".format(telemetry.fps)} FPS • ${telemetry.inferenceLatencyMs}ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (telemetry.handedness.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ObsidianVoid.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, BorderSlate)
                            ) {
                                Text(
                                    text = "${telemetry.handedness.uppercase()} HAND • ${telemetry.landmarks.size} PTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelemetryEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Bottom gesture detection & stability hold bar
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianVoid.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = telemetry.detectedGesture?.displayName ?: telemetry.rawLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (telemetry.detectedGesture != null) TelemetryEmerald else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(telemetry.confidence * 100).toInt()}% (min ${(confidenceThreshold * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (telemetry.confidence >= confidenceThreshold) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { telemetry.holdProgress.coerceIn(0f, 1f) },
                                color = if (telemetry.holdProgress >= 0.99f) TelemetryEmerald else ElectricCyan,
                                trackColor = ElevatedSlate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideocamOff,
                            contentDescription = "Camera access required",
                            tint = SignalAmber,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Camera Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "GestureX processes real camera frames on-device via MediaPipe. No frames leave your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRequestCamera,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("grant_camera_button")
                        ) {
                            Text("Grant Camera Permission")
                        }
                    }
                }
            }

            Text(
                text = telemetry.healthDetail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EngineControlsColumn(
    viewModel: GestureViewModel,
    permissionsGranted: Boolean,
    telemetry: com.example.domain.model.TrackingTelemetryState,
    torchStatus: TorchStatus,
    useFrontCamera: Boolean,
    onRequestCamera: () -> Unit,
    displayResult: com.example.domain.model.ActionDispatchResult?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Real Foreground Service Switch Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TacticalSlate,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Camera Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (telemetry.isForegroundServiceActive) {
                                "ForegroundService (type=camera) active. Continues tracking outside GestureX."
                            } else {
                                "Start real camera ForegroundService from foreground UI for system-wide hand control."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = telemetry.isForegroundServiceActive,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (!viewModel.startForegroundEngine()) {
                                    onRequestCamera()
                                }
                            } else {
                                viewModel.stopForegroundEngine()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = TelemetryEmerald
                        ),
                        modifier = Modifier.testTag("fgs_engine_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "Engine Mode",
                        value = if (telemetry.isForegroundServiceActive) "FGS Camera" else "In-App Only",
                        accent = if (telemetry.isForegroundServiceActive) TelemetryEmerald else ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Last Trigger",
                        value = telemetry.lastTriggeredGesture?.displayName ?: "Waiting",
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hardware & Quick Action Controls
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TacticalSlate,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "HARDWARE & QUICK ACTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.toggleCameraLens() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("flip_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch camera lens",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useFrontCamera) "Front Lens" else "Rear Lens")
                    }

                    OutlinedButton(
                        onClick = { viewModel.toggleFlashlight() },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (torchStatus == TorchStatus.ON) ElectricCyan else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchStatus == TorchStatus.ON) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Toggle flashlight",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (torchStatus == TorchStatus.ON) "Torch ON" else "Torch OFF")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.testAction(DeviceAction.TAKE_SCREENSHOT) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("test_screenshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Screenshot,
                            contentDescription = "Trigger screenshot",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Screenshot")
                    }

                    if (permissionsGranted) {
                        OutlinedButton(
                            onClick = { viewModel.requestManualRebind() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("rebind_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rebind camera",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (displayResult != null) {
            DispatchResultBanner(result = displayResult)
        }
    }
}
