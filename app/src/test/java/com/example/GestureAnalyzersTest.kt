package com.example

import com.example.domain.model.GestureType
import com.example.domain.model.HandLandmarkPoint
import com.example.vision.GestureStabilityFilter
import com.example.vision.TouchGestureAnalyzer
import com.example.vision.TouchPoint
import com.example.vision.WristSwipeDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GestureAnalyzersTest {

    private fun fakeHandAt(x: Float, y: Float): List<HandLandmarkPoint> =
        List(21) { HandLandmarkPoint(x, y, 0f) }

    @Test
    fun `wrist swipe detector recognizes deliberate horizontal and vertical swipes`() {
        val detector = WristSwipeDetector()
        assertNull(detector.pushLandmarks(fakeHandAt(0.70f, 0.50f), 100L))
        assertNull(detector.pushLandmarks(fakeHandAt(0.55f, 0.50f), 180L))
        val swipeLeft = detector.pushLandmarks(fakeHandAt(0.40f, 0.50f), 260L)
        assertEquals(GestureType.HAND_SWIPE_LEFT, swipeLeft)

        // Within cooldown window -> ignored
        assertNull(detector.pushLandmarks(fakeHandAt(0.40f, 0.50f), 400L))
        assertNull(detector.pushLandmarks(fakeHandAt(0.80f, 0.50f), 500L))

        // After cooldown -> swipe right works
        assertNull(detector.pushLandmarks(fakeHandAt(0.30f, 0.50f), 1100L))
        assertNull(detector.pushLandmarks(fakeHandAt(0.50f, 0.50f), 1200L))
        val swipeRight = detector.pushLandmarks(fakeHandAt(0.72f, 0.50f), 1280L)
        assertEquals(GestureType.HAND_SWIPE_RIGHT, swipeRight)
    }

    @Test
    fun `wrist swipe detector rejects small hand jitter`() {
        val detector = WristSwipeDetector()
        assertNull(detector.pushLandmarks(fakeHandAt(0.50f, 0.50f), 100L))
        assertNull(detector.pushLandmarks(fakeHandAt(0.53f, 0.51f), 180L))
        assertNull(detector.pushLandmarks(fakeHandAt(0.49f, 0.52f), 260L))
    }

    @Test
    fun `stability filter enforces confidence threshold hold duration and cooldown`() {
        val filter = GestureStabilityFilter()

        // Below threshold -> rejected
        val lowConf = filter.process(GestureType.CLOSED_FIST, 0.45f, 0.60f, 400L, 1000L, 2000L)
        assertNull(lowConf.activeGesture)
        assertNull(lowConf.triggeredGesture)

        // Hold starts
        val start = filter.process(GestureType.CLOSED_FIST, 0.85f, 0.60f, 400L, 1000L, 3000L)
        assertEquals(GestureType.CLOSED_FIST, start.activeGesture)
        assertEquals(0f, start.holdProgress, 0.01f)
        assertNull(start.triggeredGesture)

        // Halfway
        val mid = filter.process(GestureType.CLOSED_FIST, 0.88f, 0.60f, 400L, 1000L, 3200L)
        assertEquals(0.5f, mid.holdProgress, 0.05f)
        assertNull(mid.triggeredGesture)

        // Hold completed -> triggers once
        val done = filter.process(GestureType.CLOSED_FIST, 0.90f, 0.60f, 400L, 1000L, 3420L)
        assertEquals(GestureType.CLOSED_FIST, done.triggeredGesture)
        assertEquals(1f, done.holdProgress, 0.01f)

        // Subsequent frame during same hold -> does not re-trigger
        val held = filter.process(GestureType.CLOSED_FIST, 0.90f, 0.60f, 400L, 1000L, 3600L)
        assertNull(held.triggeredGesture)
    }

    @Test
    fun `touch analyzer classifies swipes pinch and circular sweep`() {
        val swipeUp = TouchGestureAnalyzer.classifySingleStroke(
            points = listOf(TouchPoint(200f, 500f), TouchPoint(205f, 300f), TouchPoint(210f, 120f)),
            durationMs = 200L
        )
        assertEquals(GestureType.TOUCH_SWIPE_UP, swipeUp?.gesture)
        assertTrue((swipeUp?.velocityPxPerSec ?: 0f) > 500f)

        assertEquals(
            GestureType.TOUCH_PINCH_IN,
            TouchGestureAnalyzer.classifyPinch(initialDistancePx = 300f, currentDistancePx = 180f)
        )
        assertEquals(
            GestureType.TOUCH_PINCH_OUT,
            TouchGestureAnalyzer.classifyPinch(initialDistancePx = 150f, currentDistancePx = 240f)
        )

        val circlePoints = (0..18).map { i ->
            val angle = (i / 18.0) * 2.0 * PI
            TouchPoint(
                x = 300f + (100f * cos(angle)).toFloat(),
                y = 300f + (100f * sin(angle)).toFloat()
            )
        }
        val circle = TouchGestureAnalyzer.classifySingleStroke(circlePoints, durationMs = 500L)
        assertEquals(GestureType.TOUCH_CIRCLE_CW, circle?.gesture)
    }
}
