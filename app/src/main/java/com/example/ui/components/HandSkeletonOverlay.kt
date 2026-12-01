package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.model.GestureType
import com.example.domain.model.HandLandmarkPoint
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TelemetryEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val HAND_CONNECTIONS: List<Pair<Int, Int>> = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,         // Thumb
    0 to 5, 5 to 6, 6 to 7, 7 to 8,         // Index
    0 to 9, 9 to 10, 10 to 11, 11 to 12,    // Middle
    0 to 13, 13 to 14, 14 to 15, 15 to 16,  // Ring
    0 to 17, 17 to 18, 18 to 19, 19 to 20,  // Pinky
    5 to 9, 9 to 13, 13 to 17               // Palm arch
)

@Composable
fun HandSkeletonOverlay(
    landmarks: List<HandLandmarkPoint>,
    holdProgress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (landmarks.size < 21) return@Canvas

        val accent = if (holdProgress >= 0.99f) TelemetryEmerald else ElectricCyan

        // Bone connections
        for ((startIdx, endIdx) in HAND_CONNECTIONS) {
            val a = landmarks[startIdx]
            val b = landmarks[endIdx]
            drawLine(
                color = accent.copy(alpha = 0.88f),
                start = Offset(a.x * size.width, a.y * size.height),
                end = Offset(b.x * size.width, b.y * size.height),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        // Wrist hold progress ring
        val wrist = landmarks[0]
        val wristCenter = Offset(wrist.x * size.width, wrist.y * size.height)
        if (holdProgress > 0.02f) {
            drawCircle(
                color = BorderSlate.copy(alpha = 0.6f),
                radius = 28f,
                center = wristCenter,
                style = Stroke(width = 6f)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * holdProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(wristCenter.x - 28f, wristCenter.y - 28f),
                size = androidx.compose.ui.geometry.Size(56f, 56f),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        // Joint nodes (fingertips highlighted brighter)
        val fingerTips = setOf(4, 8, 12, 16, 20)
        landmarks.forEachIndexed { index, pt ->
            val center = Offset(pt.x * size.width, pt.y * size.height)
            val isTip = index in fingerTips
            drawCircle(
                color = if (isTip) TelemetryEmerald else Color.White,
                radius = if (isTip) 9f else 6f,
                center = center
            )
            drawCircle(
                color = accent.copy(alpha = 0.45f),
                radius = if (isTip) 15f else 10f,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }
    }
}

@Composable
fun AnimatedGestureGuideCanvas(
    gesture: GestureType,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "gesture_guide")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gesture_phase"
    )
    val linearPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "linear_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle telemetry grid
        val gridStep = w / 6f
        for (i in 1..5) {
            drawLine(
                color = BorderSlate.copy(alpha = 0.25f),
                start = Offset(gridStep * i, 0f),
                end = Offset(gridStep * i, h),
                strokeWidth = 1f
            )
        }
        val hStep = h / 4f
        for (j in 1..3) {
            drawLine(
                color = BorderSlate.copy(alpha = 0.25f),
                start = Offset(0f, hStep * j),
                end = Offset(w, hStep * j),
                strokeWidth = 1f
            )
        }

        if (gesture.source == com.example.domain.model.GestureSource.TOUCH) {
            drawTouchGuide(gesture, linearPhase, phase)
        } else {
            drawHandWireframeGuide(gesture, phase, linearPhase)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTouchGuide(
    gesture: GestureType,
    linearPhase: Float,
    pulsePhase: Float
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val spanX = size.width * 0.28f
    val spanY = size.height * 0.26f

    when (gesture) {
        GestureType.TOUCH_SWIPE_LEFT,
        GestureType.TOUCH_SWIPE_RIGHT,
        GestureType.TOUCH_SWIPE_UP,
        GestureType.TOUCH_SWIPE_DOWN -> {
            val (start, end) = when (gesture) {
                GestureType.TOUCH_SWIPE_LEFT -> Offset(cx + spanX, cy) to Offset(cx - spanX, cy)
                GestureType.TOUCH_SWIPE_RIGHT -> Offset(cx - spanX, cy) to Offset(cx + spanX, cy)
                GestureType.TOUCH_SWIPE_UP -> Offset(cx, cy + spanY) to Offset(cx, cy - spanY)
                else -> Offset(cx, cy - spanY) to Offset(cx, cy + spanY)
            }
            val current = Offset(
                start.x + (end.x - start.x) * linearPhase,
                start.y + (end.y - start.y) * linearPhase
            )
            drawLine(
                color = ElectricCyan.copy(alpha = 0.35f),
                start = start,
                end = end,
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ElectricCyan,
                start = start,
                end = current,
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawCircle(color = TelemetryEmerald, radius = 16f, center = current)
            drawCircle(color = TelemetryEmerald.copy(alpha = 0.35f), radius = 28f, center = current, style = Stroke(3f))
        }
        GestureType.TOUCH_DOUBLE_TAP -> {
            val r = 18f + pulsePhase * 34f
            drawCircle(color = ElectricCyan, radius = 16f, center = Offset(cx, cy))
            drawCircle(color = ElectricCyan.copy(alpha = 1f - pulsePhase), radius = r, center = Offset(cx, cy), style = Stroke(4f))
            drawCircle(color = TelemetryEmerald.copy(alpha = 0.6f), radius = r * 0.65f, center = Offset(cx, cy), style = Stroke(3f))
        }
        GestureType.TOUCH_LONG_PRESS -> {
            drawCircle(color = SignalAmber.copy(alpha = 0.25f), radius = 56f, center = Offset(cx, cy))
            drawArc(
                color = TelemetryEmerald,
                startAngle = -90f,
                sweepAngle = 360f * linearPhase,
                useCenter = false,
                topLeft = Offset(cx - 56f, cy - 56f),
                size = androidx.compose.ui.geometry.Size(112f, 112f),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
            drawCircle(color = ElectricCyan, radius = 18f, center = Offset(cx, cy))
        }
        GestureType.TOUCH_PINCH_IN,
        GestureType.TOUCH_PINCH_OUT -> {
            val t = if (gesture == GestureType.TOUCH_PINCH_IN) 1f - linearPhase else linearPhase
            val sep = 28f + t * 88f
            val p1 = Offset(cx - sep, cy + sep * 0.35f)
            val p2 = Offset(cx + sep, cy - sep * 0.35f)
            drawLine(color = ElectricCyan.copy(alpha = 0.4f), start = p1, end = p2, strokeWidth = 4f)
            drawCircle(color = TelemetryEmerald, radius = 15f, center = p1)
            drawCircle(color = ElectricCyan, radius = 15f, center = p2)
        }
        GestureType.TOUCH_CIRCLE_CW -> {
            val radius = minOf(size.width, size.height) * 0.28f
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.25f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(5f)
            )
            val sweep = 360f * linearPhase
            drawArc(
                color = ElectricCyan,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
            val angleRad = ((-90f + sweep) * PI / 180.0)
            val dot = Offset(
                cx + (radius * cos(angleRad)).toFloat(),
                cy + (radius * sin(angleRad)).toFloat()
            )
            drawCircle(color = TelemetryEmerald, radius = 14f, center = dot)
        }
        else -> Unit
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHandWireframeGuide(
    gesture: GestureType,
    phase: Float,
    linearPhase: Float
) {
    // Compute normalized 21-point hand posture and animate motion
    val shiftX = when (gesture) {
        GestureType.HAND_SWIPE_LEFT -> (0.20f - 0.40f * linearPhase)
        GestureType.HAND_SWIPE_RIGHT -> (-0.20f + 0.40f * linearPhase)
        else -> 0f
    }
    val shiftY = when (gesture) {
        GestureType.HAND_SWIPE_UP -> (0.14f - 0.28f * linearPhase)
        GestureType.HAND_SWIPE_DOWN -> (-0.14f + 0.28f * linearPhase)
        else -> 0f
    }

    // Finger extension ratios (0f = curled, 1f = extended)
    val (thumbExt, indexExt, middleExt, ringExt, pinkyExt) = when (gesture) {
        GestureType.CLOSED_FIST -> listOf(0.15f + (1f - phase) * 0.45f, 0.1f + (1f - phase) * 0.7f, 0.1f + (1f - phase) * 0.7f, 0.1f + (1f - phase) * 0.7f, 0.1f + (1f - phase) * 0.7f)
        GestureType.OPEN_PALM,
        GestureType.HAND_SWIPE_LEFT,
        GestureType.HAND_SWIPE_RIGHT,
        GestureType.HAND_SWIPE_UP,
        GestureType.HAND_SWIPE_DOWN -> listOf(1f, 1f, 1f, 1f, 1f)
        GestureType.VICTORY -> listOf(0.25f, 1f, 1f, 0.15f, 0.15f)
        GestureType.THUMB_UP -> listOf(1f, 0.12f, 0.12f, 0.12f, 0.12f)
        GestureType.THUMB_DOWN -> listOf(1f, 0.12f, 0.12f, 0.12f, 0.12f)
        GestureType.POINTING_UP -> listOf(0.25f, 1f, 0.15f, 0.15f, 0.15f)
        GestureType.I_LOVE_YOU -> listOf(1f, 1f, 0.15f, 0.15f, 1f)
        else -> listOf(1f, 1f, 1f, 1f, 1f)
    }

    val invertY = gesture == GestureType.THUMB_DOWN
    val cx = 0.5f + shiftX
    val cy = 0.68f + shiftY

    fun pt(nx: Float, ny: Float): Offset {
        val yMapped = if (invertY) (1f - ny) else ny
        return Offset((nx + shiftX) * size.width, (yMapped + shiftY) * size.height)
    }

    // Build synthetic 21 points cleanly matching MediaPipe topology
    val pts = MutableList(21) { Offset.Zero }
    pts[0] = pt(0.50f, 0.80f) // Wrist

    // Thumb (1..4)
    val thumbDir = if (gesture == GestureType.THUMB_UP || gesture == GestureType.THUMB_DOWN) -0.02f else -0.18f
    val thumbUp = if (gesture == GestureType.THUMB_UP || gesture == GestureType.THUMB_DOWN) 0.34f else 0.16f
    pts[1] = pt(0.41f, 0.72f)
    pts[2] = pt(0.36f, 0.62f)
    pts[3] = pt(0.36f + thumbDir * 0.5f * thumbExt, 0.62f - thumbUp * 0.5f * thumbExt)
    pts[4] = pt(0.36f + thumbDir * thumbExt, 0.62f - thumbUp * thumbExt)

    // Helper for 4 fingers
    fun populateFinger(baseIdx: Int, mcpX: Float, mcpY: Float, tipY: Float, splayX: Float, ext: Float) {
        pts[baseIdx] = pt(mcpX, mcpY)
        val fullLen = mcpY - tipY
        val actualLen = fullLen * ext
        val curlDrop = (1f - ext) * 0.08f
        pts[baseIdx + 1] = pt(mcpX + splayX * 0.35f, mcpY - actualLen * 0.42f + curlDrop * 0.3f)
        pts[baseIdx + 2] = pt(mcpX + splayX * 0.70f, mcpY - actualLen * 0.75f + curlDrop * 0.8f)
        pts[baseIdx + 3] = pt(mcpX + splayX, mcpY - actualLen + curlDrop * 1.4f)
    }

    populateFinger(5, 0.42f, 0.53f, 0.22f, if (gesture == GestureType.VICTORY) -0.06f else -0.03f, indexExt)
    populateFinger(9, 0.49f, 0.51f, 0.18f, if (gesture == GestureType.VICTORY) 0.05f else 0.0f, middleExt)
    populateFinger(13, 0.56f, 0.53f, 0.22f, 0.03f, ringExt)
    populateFinger(17, 0.63f, 0.57f, 0.29f, 0.06f, pinkyExt)

    // Motion arrow for hand swipes
    if (gesture == GestureType.HAND_SWIPE_LEFT || gesture == GestureType.HAND_SWIPE_RIGHT ||
        gesture == GestureType.HAND_SWIPE_UP || gesture == GestureType.HAND_SWIPE_DOWN
    ) {
        val trailStart = Offset(size.width * 0.5f, size.height * 0.5f)
        val trailEnd = Offset(cx * size.width, cy * size.height * 0.82f)
        drawLine(
            color = TelemetryEmerald.copy(alpha = 0.5f),
            start = trailStart,
            end = trailEnd,
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }

    // Draw bones
    for ((a, b) in HAND_CONNECTIONS) {
        drawLine(
            color = ElectricCyan.copy(alpha = 0.9f),
            start = pts[a],
            end = pts[b],
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }

    // Draw joints
    val tips = setOf(4, 8, 12, 16, 20)
    pts.forEachIndexed { idx, p ->
        val isTip = idx in tips
        drawCircle(
            color = if (isTip) TelemetryEmerald else Color.White,
            radius = if (isTip) 8f else 5f,
            center = p
        )
    }
}
