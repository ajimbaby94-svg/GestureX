package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import com.example.ui.components.AnimatedGestureGuideCanvas
import com.example.ui.components.CameraPreviewBox
import com.example.ui.components.HandSkeletonOverlay
import com.example.ui.components.MetricTile
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.viewmodel.GestureViewModel

@Composable
fun PracticeScreen(
    viewModel: GestureViewModel,
    isExpandedWidth: Boolean,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        viewModel.enterPracticeMode()
        onDispose {
            viewModel.exitPracticeMode()
        }
    }

    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val practiceStats by viewModel.practiceStats.collectAsStateWithLifecycle()
    val mappings by viewModel.mappings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStates()
    }

    var filterSource by remember { mutableStateOf(GestureSource.CAMERA) }
    val filteredGestures = remember(filterSource) {
        GestureType.entries.filter { it.source == filterSource }
    }

    val selected = practiceState.selectedGesture
    val selectedMapping = mappings.find { it.gesture == selected }
    val stat = practiceStats[selected]

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Sandbox Notice
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ANIMATED GUIDE & PRACTICE",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Safe sandbox mode: verifies real detection without triggering OS actions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryEmerald
                )
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = DeepEmeraldContainer,
                border = BorderStroke(1.dp, TelemetryEmerald.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = "Sandbox Active",
                        tint = TelemetryEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SANDBOX",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryEmerald
                    )
                }
            }
        }

        // Source Switcher
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = filterSource == GestureSource.CAMERA,
                onClick = {
                    filterSource = GestureSource.CAMERA
                    viewModel.selectPracticeGesture(GestureType.CLOSED_FIST)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.PanTool, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Camera Hand Gestures") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("practice_filter_camera")
            )
            FilterChip(
                selected = filterSource == GestureSource.TOUCH,
                onClick = {
                    filterSource = GestureSource.TOUCH
                    viewModel.selectPracticeGesture(GestureType.TOUCH_SWIPE_LEFT)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Touch Pad Gestures") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("practice_filter_touch")
            )
        }

        // Gesture Selector Carousel
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredGestures, key = { it.name }) { gesture ->
                val isSelected = gesture == selected
                val passCount = practiceStats[gesture]?.successCount ?: 0
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) ElectricCyan.copy(alpha = 0.16f) else TacticalSlate,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) ElectricCyan else BorderSlate
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.selectPracticeGesture(gesture) }
                        .testTag("practice_chip_${gesture.name}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = gesture.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$passCount verified",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (passCount > 0) TelemetryEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Split or Stacked Guide + Live Sandbox
        if (isExpandedWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                GuideCard(
                    gesture = selected,
                    mappedActionSummary = selectedMapping?.actionSummary() ?: "Unassigned",
                    statPasses = stat?.successCount ?: 0,
                    bestConfidence = stat?.bestConfidence ?: 0f,
                    modifier = Modifier.weight(1f)
                )
                LiveSandboxDetectorCard(
                    gesture = selected,
                    viewModel = viewModel,
                    cameraGranted = permissions.cameraGranted,
                    telemetry = telemetry,
                    practiceState = practiceState,
                    confidenceThreshold = settings.confidenceThreshold,
                    onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            GuideCard(
                gesture = selected,
                mappedActionSummary = selectedMapping?.actionSummary() ?: "Unassigned",
                statPasses = stat?.successCount ?: 0,
                bestConfidence = stat?.bestConfidence ?: 0f,
                modifier = Modifier.fillMaxWidth()
            )
            LiveSandboxDetectorCard(
                gesture = selected,
                viewModel = viewModel,
                cameraGranted = permissions.cameraGranted,
                telemetry = telemetry,
                practiceState = practiceState,
                confidenceThreshold = settings.confidenceThreshold,
                onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun GuideCard(
    gesture: GestureType,
    mappedActionSummary: String,
    statPasses: Int,
    bestConfidence: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = TacticalSlate,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gesture.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ElevatedSlate,
                    border = BorderStroke(1.dp, BorderSlate)
                ) {
                    Text(
                        text = "-> $mappedActionSummary",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(ObsidianVoid),
                contentAlignment = Alignment.Center
            ) {
                AnimatedGestureGuideCanvas(
                    gesture = gesture,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = gesture.instruction,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Verified Passes",
                    value = "$statPasses",
                    accent = TelemetryEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Best Confidence",
                    value = if (bestConfidence > 0f) "${(bestConfidence * 100).toInt()}%" else "--",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LiveSandboxDetectorCard(
    gesture: GestureType,
    viewModel: GestureViewModel,
    cameraGranted: Boolean,
    telemetry: com.example.domain.model.TrackingTelemetryState,
    practiceState: com.example.ui.viewmodel.PracticeSessionState,
    confidenceThreshold: Float,
    onRequestCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMatch = practiceState.liveDetectedGesture == gesture
    val recentlyPassed = (System.currentTimeMillis() - practiceState.lastSuccessTimestampMs) < 2200L && isMatch

    Surface(
        shape = MaterialTheme.shapes.large,
        color = TacticalSlate,
        border = BorderStroke(
            width = 1.dp,
            color = if (recentlyPassed) TelemetryEmerald else BorderSlate
        ),
        modifier = modifier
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
                Text(
                    text = "LIVE PRACTICE VERIFIER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recentlyPassed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Verified",
                            tint = TelemetryEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "VERIFIED!",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TelemetryEmerald
                        )
                    }
                }
            }

            if (gesture.source == GestureSource.CAMERA) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(ObsidianVoid),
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
                            holdProgress = if (isMatch) practiceState.liveHoldProgress else 0f,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = "Camera required",
                                tint = SignalAmber
                            )
                            Text(
                                text = "Grant camera permission to practice live hand detection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onRequestCamera,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Grant Camera")
                            }
                        }
                    }
                }
            } else {
                InteractiveTouchSurface(
                    onTouchGesture = { detected -> viewModel.onTouchGestureDetected(detected) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Detected: ${practiceState.liveDetectedGesture?.displayName ?: "Waiting..."}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMatch) TelemetryEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(practiceState.liveConfidence * 100).toInt()}% / ${(confidenceThreshold * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }

            LinearProgressIndicator(
                progress = { practiceState.liveHoldProgress.coerceIn(0f, 1f) },
                color = if (isMatch && practiceState.liveHoldProgress >= 0.99f) TelemetryEmerald else ElectricCyan,
                trackColor = ElevatedSlate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.small)
            )
        }
    }
}
