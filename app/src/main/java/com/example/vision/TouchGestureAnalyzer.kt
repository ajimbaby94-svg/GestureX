package com.example.vision

import com.example.domain.model.GestureType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class TouchPoint(
    val x: Float,
    val y: Float
)

data class TouchClassification(
    val gesture: GestureType,
    val velocityPxPerSec: Float
)

object TouchGestureAnalyzer {

    fun classifySingleStroke(
        points: List<TouchPoint>,
        durationMs: Long,
        minSwipeDistancePx: Float = 110f,
        minCircleRadiusPx: Float = 45f
    ): TouchClassification? {
        if (points.size < 2) return null

        val start = points.first()
        val end = points.last()
        val dx = end.x - start.x
        val dy = end.y - start.y
        val netDisplacement = hypot(dx, dy)

        var totalPathLength = 0f
        for (i in 1 until points.size) {
            totalPathLength += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }

        val safeDurationSec = (durationMs.coerceAtLeast(16L)) / 1000f
        val velocity = totalPathLength / safeDurationSec

        // Check circular sweep when path loops back near start or sweeps wide curvature
        if (points.size >= 10 && totalPathLength >= minCircleRadiusPx * 4.5f) {
            val centroidX = points.map { it.x }.average().toFloat()
            val centroidY = points.map { it.y }.average().toFloat()
            val meanRadius = points.map { hypot(it.x - centroidX, it.y - centroidY) }.average().toFloat()

            if (meanRadius >= minCircleRadiusPx && netDisplacement < meanRadius * 1.4f) {
                var totalAngleRad = 0f
                for (i in 1 until points.size) {
                    val a1 = atan2(points[i - 1].y - centroidY, points[i - 1].x - centroidX)
                    val a2 = atan2(points[i].y - centroidY, points[i].x - centroidX)
                    var delta = a2 - a1
                    while (delta > PI) delta -= (2.0 * PI).toFloat()
                    while (delta < -PI) delta += (2.0 * PI).toFloat()
                    totalAngleRad += delta
                }
                if (abs(totalAngleRad) >= (220f * PI / 180f).toFloat()) {
                    return TouchClassification(GestureType.TOUCH_CIRCLE_CW, velocity)
                }
            }
        }

        if (netDisplacement < minSwipeDistancePx) {
            return null
        }

        val gesture = if (abs(dx) >= abs(dy)) {
            if (dx < 0f) GestureType.TOUCH_SWIPE_LEFT else GestureType.TOUCH_SWIPE_RIGHT
        } else {
            if (dy < 0f) GestureType.TOUCH_SWIPE_UP else GestureType.TOUCH_SWIPE_DOWN
        }
        return TouchClassification(gesture, velocity)
    }

    fun classifyPinch(
        initialDistancePx: Float,
        currentDistancePx: Float
    ): GestureType? {
        if (initialDistancePx <= 24f) return null
        val ratio = currentDistancePx / initialDistancePx
        return when {
            ratio <= 0.72f -> GestureType.TOUCH_PINCH_IN
            ratio >= 1.38f -> GestureType.TOUCH_PINCH_OUT
            else -> null
        }
    }
}
