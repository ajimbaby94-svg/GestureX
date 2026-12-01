package com.example.vision

import com.example.domain.model.GestureType

data class StabilityUpdate(
    val activeGesture: GestureType?,
    val holdProgress: Float,
    val triggeredGesture: GestureType?
)

class GestureStabilityFilter {
    private var currentCandidate: GestureType? = null
    private var candidateStartMs: Long = 0L
    private var lastTriggerMs: Long = Long.MIN_VALUE
    private var triggeredCurrentHold: Boolean = false

    fun reset() {
        currentCandidate = null
        candidateStartMs = 0L
        triggeredCurrentHold = false
    }

    fun process(
        detectedGesture: GestureType?,
        confidence: Float,
        confidenceThreshold: Float,
        holdDurationMs: Long,
        cooldownMs: Long,
        nowMs: Long
    ): StabilityUpdate {
        if (detectedGesture == null || confidence < confidenceThreshold) {
            reset()
            return StabilityUpdate(activeGesture = null, holdProgress = 0f, triggeredGesture = null)
        }

        val inCooldown = lastTriggerMs != Long.MIN_VALUE && (nowMs - lastTriggerMs) < cooldownMs

        if (detectedGesture.isInstantaneous) {
            if (!inCooldown) {
                lastTriggerMs = nowMs
                reset()
                return StabilityUpdate(
                    activeGesture = detectedGesture,
                    holdProgress = 1f,
                    triggeredGesture = detectedGesture
                )
            }
            return StabilityUpdate(activeGesture = detectedGesture, holdProgress = 0f, triggeredGesture = null)
        }

        if (detectedGesture != currentCandidate) {
            currentCandidate = detectedGesture
            candidateStartMs = nowMs
            triggeredCurrentHold = false
        }

        if (inCooldown || triggeredCurrentHold) {
            return StabilityUpdate(
                activeGesture = detectedGesture,
                holdProgress = if (triggeredCurrentHold) 1f else 0f,
                triggeredGesture = null
            )
        }

        val elapsed = (nowMs - candidateStartMs).coerceAtLeast(0L)
        val requiredMs = holdDurationMs.coerceAtLeast(100L)
        val progress = (elapsed.toFloat() / requiredMs.toFloat()).coerceIn(0f, 1f)

        return if (elapsed >= requiredMs) {
            triggeredCurrentHold = true
            lastTriggerMs = nowMs
            StabilityUpdate(
                activeGesture = detectedGesture,
                holdProgress = 1f,
                triggeredGesture = detectedGesture
            )
        } else {
            StabilityUpdate(
                activeGesture = detectedGesture,
                holdProgress = progress,
                triggeredGesture = null
            )
        }
    }
}
