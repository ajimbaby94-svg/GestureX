package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.GestureXApplication
import com.example.domain.model.CameraEngineHealth
import com.example.ui.components.MetricTile
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DiagnosticCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.viewmodel.GestureViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    viewModel: GestureViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as GestureXApplication

    val telemetry = viewModel.telemetry.collectAsStateWithLifecycle().value
    val battery = viewModel.battery.collectAsStateWithLifecycle().value
    val permissions = viewModel.permissions.collectAsStateWithLifecycle().value
    val logs = viewModel.logs.collectAsStateWithLifecycle().value

    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "DIAGNOSTICS & RESTRICTIONS",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        // 1. Service Health & Error Recovery Card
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SERVICE HEALTH & RECOVERY",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "Engine Health",
                        value = telemetry.health.label,
                        accent = when (telemetry.health) {
                            CameraEngineHealth.ACTIVE -> TelemetryEmerald
                            CameraEngineHealth.ERROR -> DiagnosticCoral
                            CameraEngineHealth.PAUSED_SCREEN_OFF, CameraEngineHealth.PAUSED_LOW_BATTERY -> SignalAmber
                            else -> ElectricCyan
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Recoveries / Errors",
                        value = "${telemetry.recoveryAttempts} / ${telemetry.consecutiveFailures}",
                        accent = if (telemetry.consecutiveFailures > 0) SignalAmber else TelemetryEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = telemetry.healthDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.requestManualRebind() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("diag_rebind_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rebind Camera")
                    }
                    OutlinedButton(
                        onClick = { viewModel.refreshSystemStates() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("diag_refresh_button")
                    ) {
                        Text("Refresh OS States")
                    }
                }
            }
        }

        // 2. Live Battery & Power Telemetry Card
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = TelemetryEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LIVE BATTERY & POWER",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "Charge",
                        value = if (battery.levelPercent >= 0) "${battery.levelPercent}%" else "--",
                        accent = if (battery.levelPercent in 0..15) DiagnosticCoral else TelemetryEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Source",
                        value = battery.chargeSource,
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Temp",
                        value = "${"%.1f".format(battery.temperatureCelsius)}°C",
                        accent = if (battery.temperatureCelsius >= 40f) SignalAmber else ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "Voltage",
                        value = "${battery.voltageMv} mV",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Power Saver",
                        value = if (battery.isPowerSaveMode) "ON" else "OFF",
                        accent = if (battery.isPowerSaveMode) SignalAmber else TelemetryEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Bg Exemption",
                        value = if (battery.isIgnoringBatteryOptimizations) "Unrestricted" else "Optimized",
                        accent = if (battery.isIgnoringBatteryOptimizations) TelemetryEmerald else SignalAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        context.startActivity(app.permissionInspector.buildBatteryOptimizationSettingsIntent())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("battery_optimization_button")
                ) {
                    Text("Configure Android Battery Optimization")
                }
            }
        }

        // 3. Android Restrictions & Compatibility Matrix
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = SignalAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ANDROID RESTRICTIONS (API ${Build.VERSION.SDK_INT})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                RestrictionRow(
                    title = "Fist-to-Screenshot & Lock Screen",
                    status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && permissions.accessibilityEnabled) {
                        "Ready (API ${Build.VERSION.SDK_INT} + Accessibility)"
                    } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                        "Unavailable on Android < 9 (API 28 required)"
                    } else {
                        "Blocked until Accessibility Service is enabled"
                    },
                    tint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && permissions.accessibilityEnabled) {
                        TelemetryEmerald
                    } else {
                        SignalAmber
                    }
                )
                RestrictionRow(
                    title = "Screen-Off Camera Privacy",
                    status = "Android blocks camera sensor capture while screen is off. GestureX suspends CameraX cleanly on SCREEN_OFF and auto-rebinds on unlock.",
                    tint = ElectricCyan
                )
                RestrictionRow(
                    title = "Background App Launch (BAL)",
                    status = if (permissions.accessibilityEnabled) {
                        "Exempted via GestureAccessibilityService for custom app launches."
                    } else {
                        "Android 10+ blocks background Activity starts unless Accessibility Service is enabled."
                    },
                    tint = if (permissions.accessibilityEnabled) TelemetryEmerald else SignalAmber
                )
                RestrictionRow(
                    title = "Concurrent Camera & Rear Flashlight",
                    status = if (permissions.torchHardwareAvailable) {
                        "Hardware flash present; CameraManager catches CAMERA_IN_USE if device ISP locks torch during CameraX streaming."
                    } else {
                        "No hardware flash unit detected."
                    },
                    tint = if (permissions.torchHardwareAvailable) ElectricCyan else DiagnosticCoral
                )
                RestrictionRow(
                    title = "In-App PointerInput vs System Touch",
                    status = "Touch Pad uses in-app PointerInput (no SYSTEM_ALERT_WINDOW). System-wide gestures use Camera + Accessibility Service.",
                    tint = ElectricCyan
                )
            }
        }

        // 4. Physical Device Test Protocol
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TacticalSlate,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = TelemetryEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "REAL DEVICE TEST CHECKLIST",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text("1. Grant Camera & Notification permissions in Cockpit.", style = MaterialTheme.typography.bodySmall)
                Text("2. Enable 'GestureX Control Service' in Android Accessibility Settings.", style = MaterialTheme.typography.bodySmall)
                Text("3. Open Practice Mode -> verify Closed Fist & Hand Swipes with live 21-pt skeleton.", style = MaterialTheme.typography.bodySmall)
                Text("4. Return to Cockpit, hold Closed Fist -> confirm Android OS screenshot fires.", style = MaterialTheme.typography.bodySmall)
                Text("5. Enable Background Camera Engine switch, press Home, wave Left/Right -> verify Back/Recents outside the app and persistent notification.", style = MaterialTheme.typography.bodySmall)
                Text("6. Lock screen & unlock -> confirm PAUSED_SCREEN_OFF recovery.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // 5. Execution Audit Log
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TacticalSlate,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXECUTION AUDIT LOG (${logs.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = { viewModel.clearLogs() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_logs_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }

                if (logs.isEmpty()) {
                    Text(
                        text = "No gesture or test executions recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.take(25).forEach { entry ->
                        val outcomeColor = when (entry.outcome) {
                            "EXECUTED" -> TelemetryEmerald
                            "UNAVAILABLE" -> SignalAmber
                            else -> DiagnosticCoral
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ElevatedSlate,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${entry.outcome} • ${entry.actionId}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = outcomeColor
                                    )
                                    Text(
                                        text = timeFormat.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${entry.gestureId} (${entry.source}): ${entry.detailMessage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RestrictionRow(
    title: String,
    status: String,
    tint: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = tint
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            color = BorderSlate.copy(alpha = 0.5f),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
