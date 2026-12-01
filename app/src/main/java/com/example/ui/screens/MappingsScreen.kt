package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ActionCategory
import com.example.domain.model.DeviceAction
import com.example.domain.model.GestureMappingUi
import com.example.domain.model.GestureSource
import com.example.domain.model.LaunchableApp
import com.example.ui.components.DispatchResultBanner
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.viewmodel.GestureViewModel
import kotlin.math.roundToInt

private enum class MappingsTab(val label: String) {
    CAMERA("Camera"),
    TOUCH("Touch Pad"),
    CALIBRATION("Calibration")
}

@Composable
fun MappingsScreen(
    viewModel: GestureViewModel,
    modifier: Modifier = Modifier
) {
    val mappings by viewModel.mappings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val launchableApps by viewModel.launchableApps.collectAsStateWithLifecycle()
    val manualResult by viewModel.manualActionResult.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(MappingsTab.CAMERA) }
    var editingMapping by remember { mutableStateOf<GestureMappingUi?>(null) }
    var pickingAppForMapping by remember { mutableStateOf<GestureMappingUi?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GESTURE MAPPINGS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Bind gestures to real Android navigation, media, torch, or installed apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = { viewModel.resetDefaultMappings() },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_defaults_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset defaults", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }

        if (manualResult != null) {
            DispatchResultBanner(result = manualResult!!)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MappingsTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mappings_tab_${tab.name}")
                )
            }
        }

        when (selectedTab) {
            MappingsTab.CAMERA, MappingsTab.TOUCH -> {
                val targetSource = if (selectedTab == MappingsTab.CAMERA) GestureSource.CAMERA else GestureSource.TOUCH
                val filtered = mappings.filter { it.gesture.source == targetSource }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.gesture.name }) { item ->
                        MappingItemCard(
                            mapping = item,
                            onToggleEnabled = { enabled ->
                                viewModel.updateMapping(
                                    gesture = item.gesture,
                                    action = item.action,
                                    targetPackageName = item.targetPackageName,
                                    targetAppLabel = item.targetAppLabel,
                                    isEnabled = enabled
                                )
                            },
                            onEditClick = { editingMapping = item },
                            onTestClick = {
                                viewModel.testAction(
                                    action = item.action,
                                    targetPackageName = item.targetPackageName,
                                    targetAppLabel = item.targetAppLabel
                                )
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            MappingsTab.CALIBRATION -> {
                CalibrationPanel(
                    settings = settings,
                    onConfidenceChange = { viewModel.updateConfidenceThreshold(it) },
                    onHoldDurationChange = { viewModel.updateHoldDuration(it) },
                    onCooldownChange = { viewModel.updateCooldown(it) },
                    onHapticsChange = { viewModel.updateHaptics(it) },
                    onAutoPauseBatteryChange = { viewModel.updateAutoPauseLowBattery(it) },
                    onLowBatteryThresholdChange = { viewModel.updateLowBatteryThreshold(it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Action Picker Dialog
    editingMapping?.let { mapping ->
        ActionPickerDialog(
            mapping = mapping,
            onDismiss = { editingMapping = null },
            onSelectAction = { chosenAction ->
                if (chosenAction == DeviceAction.LAUNCH_CUSTOM_APP) {
                    editingMapping = null
                    viewModel.loadLaunchableApps()
                    pickingAppForMapping = mapping
                } else {
                    viewModel.updateMapping(
                        gesture = mapping.gesture,
                        action = chosenAction,
                        isEnabled = mapping.isEnabled
                    )
                    editingMapping = null
                }
            }
        )
    }

    // Installed App Picker Dialog for Custom App Actions
    pickingAppForMapping?.let { mapping ->
        InstalledAppPickerDialog(
            apps = launchableApps,
            onDismiss = { pickingAppForMapping = null },
            onSelectApp = { app ->
                viewModel.updateMapping(
                    gesture = mapping.gesture,
                    action = DeviceAction.LAUNCH_CUSTOM_APP,
                    targetPackageName = app.packageName,
                    targetAppLabel = app.label,
                    isEnabled = true
                )
                pickingAppForMapping = null
            }
        )
    }
}

@Composable
private fun MappingItemCard(
    mapping: GestureMappingUi,
    onToggleEnabled: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onTestClick: () -> Unit
) {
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
                        text = mapping.gesture.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mapping.actionSummary(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (mapping.action == DeviceAction.UNASSIGNED) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            ElectricCyan
                        }
                    )
                }
                Switch(
                    checked = mapping.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("switch_mapping_${mapping.gesture.name}")
                )
            }

            if (mapping.action.requiresAccessibility) {
                Text(
                    text = "Requires GestureX Accessibility Service${if (mapping.action.minApiLevel >= 28) " • Android 9+" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_mapping_${mapping.gesture.name}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Change action", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Action")
                }

                Button(
                    onClick = onTestClick,
                    enabled = mapping.action != DeviceAction.UNASSIGNED,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("test_mapping_${mapping.gesture.name}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Test action", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test")
                }
            }
        }
    }
}

@Composable
private fun CalibrationPanel(
    settings: com.example.data.preferences.GestureSettings,
    onConfidenceChange: (Float) -> Unit,
    onHoldDurationChange: (Long) -> Unit,
    onCooldownChange: (Long) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAutoPauseBatteryChange: (Boolean) -> Unit,
    onLowBatteryThresholdChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TacticalSlate,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DETECTION THRESHOLDS",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Confidence Threshold", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${(settings.confidenceThreshold * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = settings.confidenceThreshold,
                        onValueChange = onConfidenceChange,
                        valueRange = 0.40f..0.90f
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Hold Stability Duration", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${settings.holdDurationMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = settings.holdDurationMs.toFloat(),
                        onValueChange = { onHoldDurationChange(it.roundToInt().toLong()) },
                        valueRange = 150f..1000f
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Action Cooldown", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${settings.cooldownMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = settings.cooldownMs.toFloat(),
                        onValueChange = { onCooldownChange(it.roundToInt().toLong()) },
                        valueRange = 500f..3000f
                    )
                }

                HorizontalDivider(color = BorderSlate)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Haptic Trigger Pulse", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Vibrate briefly when an action actually executes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange
                    )
                }

                HorizontalDivider(color = BorderSlate)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Low-Battery Engine Guard", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Auto-pause background camera tracking when unplugged and below threshold.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoPauseLowBattery,
                        onCheckedChange = onAutoPauseBatteryChange
                    )
                }

                if (settings.autoPauseLowBattery) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Battery Cutoff Level", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${settings.lowBatteryThresholdPct}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalAmber
                            )
                        }
                        Slider(
                            value = settings.lowBatteryThresholdPct.toFloat(),
                            onValueChange = { onLowBatteryThresholdChange(it.roundToInt()) },
                            valueRange = 5f..35f
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ActionPickerDialog(
    mapping: GestureMappingUi,
    onDismiss: () -> Unit,
    onSelectAction: (DeviceAction) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bind ${mapping.gesture.displayName}") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionCategory.entries.forEach { category ->
                    val actions = DeviceAction.entries.filter { it.category == category }
                    item(key = "header_${category.name}") {
                        Text(
                            text = category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(actions, key = { it.name }) { action ->
                        val isSelected = mapping.action == action
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) ElectricCyan.copy(alpha = 0.16f) else ElevatedSlate,
                            border = BorderStroke(1.dp, if (isSelected) ElectricCyan else BorderSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSelectAction(action) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = action.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) TelemetryEmerald else MaterialTheme.colorScheme.onSurface
                                )
                                if (action == DeviceAction.LAUNCH_CUSTOM_APP) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun InstalledAppPickerDialog(
    apps: List<LaunchableApp>,
    onDismiss: () -> Unit,
    onSelectApp: (LaunchableApp) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Installed App") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Filter installed apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching launchable apps found on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, BorderSlate),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onSelectApp(app) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
