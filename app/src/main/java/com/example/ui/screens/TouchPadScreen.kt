package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import com.example.ui.components.DispatchResultBanner
import com.example.ui.components.MetricTile
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.viewmodel.GestureViewModel
import com.example.vision.TouchGestureAnalyzer
import com.example.vision.TouchPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Composable
fun TouchPadScreen(
    viewModel: GestureViewModel,
    modifier: Modifier = Modifier
) {
    val mappings by viewModel.mappings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val manualResult by viewModel.manualActionResult.collectAsStateWithLifecycle()

    var lastTouchGesture by remember { mutableStateOf<GestureType?>(null) }
    var lastVelocity by remember { mutableFloatStateOf(0f) }

    val touchMappings = remember(mappings) {
        mappings.filter { it.gesture.source == GestureSource.TOUCH }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "IN-APP TOUCH PAD",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Explicit Play-Policy & Architecture Distinction Notice (Requirement 3)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = DeepCyanContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "In-app vs system-wide notice",
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "In-App PointerInput Surface: Touch gestures work directly inside this GestureX deck without requiring invasive SYSTEM_ALERT_WINDOW screen overlays. For hands-free system-wide control in other apps, use Camera Hand Tracking + Accessibility Service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        InteractiveTouchSurface(
            onTouchGesture = { gesture, velocity ->
                lastTouchGesture = gesture
                lastVelocity = velocity
                viewModel.onTouchGestureDetected(gesture)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .testTag("touch_pad_canvas")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Last Touch Gesture",
                value = lastTouchGesture?.displayName ?: "Ready",
                accent = TelemetryEmerald,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Stroke Velocity",
                value = if (lastVelocity > 0f) "${lastVelocity.toInt()} px/s" else "--",
                accent = ElectricCyan,
                modifier = Modifier.weight(1f)
            )
        }

        val activeResult = manualResult ?: telemetry.lastDispatchResult
        if (activeResult != null) {
            DispatchResultBanner(result = activeResult)
        }

        // Active Touch Bindings Quick Reference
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
                Text(
                    text = "ACTIVE TOUCH BINDINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                touchMappings.forEach { mapping ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mapping.gesture.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (mapping.isEnabled) mapping.actionSummary() else "Paused",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (mapping.isEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun InteractiveTouchSurface(
    onTouchGesture: (GestureType) -> Unit,
    modifier: Modifier = Modifier
) {
    InteractiveTouchSurface(
        onTouchGesture = { gesture, _ -> onTouchGesture(gesture) },
        modifier = modifier
    )
}

@Composable
fun InteractiveTouchSurface(
    onTouchGesture: (GestureType, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val trailPoints = remember { mutableStateListOf<Offset>() }
    val activePointers = remember { mutableStateListOf<Offset>() }

    var lastTapUpMs by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianVoid,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var stroke = mutableListOf<TouchPoint>()
                    var strokeStartMs = 0L
                    var initialPinchDist = 0f
                    var pinchTriggered = false
                    var longPressTriggered = false
                    var longPressJob: Job? = null

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        activePointers.clear()
                        pressed.forEach { activePointers.add(it.position) }

                        when (event.type) {
                            PointerEventType.Press -> {
                                if (pressed.size == 1) {
                                    val p = pressed.first().position
                                    strokeStartMs = System.currentTimeMillis()
                                    stroke = mutableListOf(TouchPoint(p.x, p.y))
                                    trailPoints.clear()
                                    trailPoints.add(p)
                                    pinchTriggered = false
                                    longPressTriggered = false
                                    initialPinchDist = 0f

                                    longPressJob?.cancel()
                                    longPressJob = scope.launch {
                                        delay(520L)
                                        if (stroke.size >= 1) {
                                            val start = stroke.first()
                                            val maxMove = stroke.maxOfOrNull {
                                                hypot(it.x - start.x, it.y - start.y)
                                            } ?: 0f
                                            if (maxMove < 28f && !pinchTriggered) {
                                                longPressTriggered = true
                                                onTouchGesture(GestureType.TOUCH_LONG_PRESS, 0f)
                                            }
                                        }
                                    }
                                } else if (pressed.size >= 2) {
                                    longPressJob?.cancel()
                                    val a = pressed[0].position
                                    val b = pressed[1].position
                                    initialPinchDist = hypot(b.x - a.x, b.y - a.y)
                                    pinchTriggered = false
                                }
                            }

                            PointerEventType.Move -> {
                                if (pressed.size >= 2) {
                                    longPressJob?.cancel()
                                    val a = pressed[0].position
                                    val b = pressed[1].position
                                    val currentDist = hypot(b.x - a.x, b.y - a.y)
                                    if (initialPinchDist <= 1f) {
                                        initialPinchDist = currentDist
                                    } else if (!pinchTriggered) {
                                        val pinch = TouchGestureAnalyzer.classifyPinch(
                                            initialDistancePx = initialPinchDist,
                                            currentDistancePx = currentDist
                                        )
                                        if (pinch != null) {
                                            pinchTriggered = true
                                            onTouchGesture(pinch, 0f)
                                        }
                                    }
                                } else if (pressed.size == 1) {
                                    val p = pressed.first().position
                                    stroke.add(TouchPoint(p.x, p.y))
                                    trailPoints.add(p)
                                    if (stroke.size > 1) {
                                        val start = stroke.first()
                                        if (hypot(p.x - start.x, p.y - start.y) > 28f) {
                                            longPressJob?.cancel()
                                        }
                                    }
                                }
                            }

                            PointerEventType.Release -> {
                                longPressJob?.cancel()
                                if (pressed.isEmpty() && !pinchTriggered && !longPressTriggered && stroke.isNotEmpty()) {
                                    val now = System.currentTimeMillis()
                                    val duration = (now - strokeStartMs).coerceAtLeast(16L)
                                    val classification = TouchGestureAnalyzer.classifySingleStroke(
                                        points = stroke,
                                        durationMs = duration
                                    )
                                    if (classification != null) {
                                        onTouchGesture(classification.gesture, classification.velocityPxPerSec)
                                        lastTapUpMs = 0L
                                    } else {
                                        val end = stroke.last()
                                        val endOffset = Offset(end.x, end.y)
                                        val distFromPrevTap = hypot(
                                            endOffset.x - lastTapPos.x,
                                            endOffset.y - lastTapPos.y
                                        )
                                        if ((now - lastTapUpMs) in 40L..300L && distFromPrevTap < 72f) {
                                            onTouchGesture(GestureType.TOUCH_DOUBLE_TAP, 0f)
                                            lastTapUpMs = 0L
                                        } else {
                                            lastTapUpMs = now
                                            lastTapPos = endOffset
                                        }
                                    }
                                    stroke.clear()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 8
                val rows = 6
                val stepX = size.width / cols
                val stepY = size.height / rows
                for (i in 1 until cols) {
                    drawLine(
                        color = BorderSlate.copy(alpha = 0.3f),
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = 1f
                    )
                }
                for (j in 1 until rows) {
                    drawLine(
                        color = BorderSlate.copy(alpha = 0.3f),
                        start = Offset(0f, stepY * j),
                        end = Offset(size.width, stepY * j),
                        strokeWidth = 1f
                    )
                }

                if (trailPoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(trailPoints.first().x, trailPoints.first().y)
                        for (i in 1 until trailPoints.size) {
                            lineTo(trailPoints[i].x, trailPoints[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = ElectricCyan,
                        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (activePointers.size >= 2) {
                    drawLine(
                        color = TelemetryEmerald.copy(alpha = 0.7f),
                        start = activePointers[0],
                        end = activePointers[1],
                        strokeWidth = 4f
                    )
                }

                activePointers.forEach { pt ->
                    drawCircle(color = TelemetryEmerald, radius = 16f, center = pt)
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.45f),
                        radius = 30f,
                        center = pt,
                        style = Stroke(width = 3f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = "Touch telemetry surface",
                    tint = ElectricCyan.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Swipe • Circle • Double Tap • Long Press • 2-Finger Pinch",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
