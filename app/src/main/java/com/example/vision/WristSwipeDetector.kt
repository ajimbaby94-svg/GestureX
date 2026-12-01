package com.example.vision

import com.example.domain.model.GestureType
import com.example.domain.model.HandLandmarkPoint
import kotlin.math.abs

class WristSwipeDetector(
    private val minDisplacement: Float = 0.22f,
    private val maxWindowMs: Long = 420L,
    private val minAxisDominanceRatio: Float = 1.55f,
    private val swipeCooldownMs: Long = 750L
) {
    private data class Sample(
        val x: Float,
        val y: Float,
        val timestampMs: Long
    )

    private val window = ArrayDeque<Sample>()
    private var lastSwipeAtMs: Long = Long.MIN_VALUE

    fun reset() {
        window.clear()
    }

    fun pushLandmarks(landmarks: List<HandLandmarkPoint>, timestampMs: Long): GestureType? {
        if (landmarks.size < 10) {
            return null
        }
        // Palm center: midpoint of Wrist (0) and Middle Finger MCP (9)
        val wrist = landmarks[0]
        val middleMcp = landmarks[9]
        val centerX = (wrist.x + middleMcp.x) * 0.5f
        val centerY = (wrist.y + middleMcp.y) * 0.5f

        window.addLast(Sample(centerX, centerY, timestampMs))
        while (window.isNotEmpty() && (timestampMs - window.first().timestampMs) > maxWindowMs) {
            window.removeFirst()
        }

        val inCooldown = lastSwipeAtMs != Long.MIN_VALUE && (timestampMs - lastSwipeAtMs) < swipeCooldownMs
        if (window.size < 3 || inCooldown) {
            return null
        }

        val oldest = window.first()
        val dx = centerX - oldest.x
        val dy = centerY - oldest.y
        val absDx = abs(dx)
        val absDy = abs(dy)

        val detected = when {
            absDx >= minDisplacement && absDx >= absDy * minAxisDominanceRatio -> {
                if (dx < 0f) GestureType.HAND_SWIPE_LEFT else GestureType.HAND_SWIPE_RIGHT
            }
            absDy >= minDisplacement && absDy >= absDx * minAxisDominanceRatio -> {
                if (dy < 0f) GestureType.HAND_SWIPE_UP else GestureType.HAND_SWIPE_DOWN
            }
            else -> null
        }

        if (detected != null) {
            lastSwipeAtMs = timestampMs
            window.clear()
        }
        return detected
    }
}
