package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.example.domain.model.GestureType
import com.example.domain.model.HandLandmarkPoint
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizer

data class FrameRecognitionOutput(
    val gesture: GestureType?,
    val rawLabel: String,
    val confidence: Float,
    val handedness: String,
    val landmarks: List<HandLandmarkPoint>,
    val inferenceLatencyMs: Long
)

class MediaPipeGestureEngine(private val context: Context) {

    @Volatile
    private var recognizer: GestureRecognizer? = null

    @Volatile
    var initializationError: String? = null
        private set

    private var lastTimestampMs: Long = 0L

    @Synchronized
    fun ensureInitialized(minDetectionConfidence: Float = 0.45f): Boolean {
        if (recognizer != null) return true
        return try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("gesture_recognizer.task")
                .build()

            val options = GestureRecognizer.GestureRecognizerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(1)
                .setMinHandDetectionConfidence(minDetectionConfidence)
                .setMinHandPresenceConfidence(minDetectionConfidence)
                .setMinTrackingConfidence(minDetectionConfidence)
                .build()

            recognizer = GestureRecognizer.createFromOptions(context, options)
            initializationError = null
            true
        } catch (t: Throwable) {
            initializationError = "MediaPipe GestureRecognizer init failed: ${t.message ?: t.javaClass.simpleName}"
            recognizer = null
            false
        }
    }

    @Synchronized
    fun analyzeFrame(
        imageProxy: ImageProxy,
        mirrorHorizontally: Boolean
    ): FrameRecognitionOutput {
        val activeRecognizer = recognizer
        if (activeRecognizer == null) {
            if (!ensureInitialized()) {
                return FrameRecognitionOutput(
                    gesture = null,
                    rawLabel = "Init Error",
                    confidence = 0f,
                    handedness = "",
                    landmarks = emptyList(),
                    inferenceLatencyMs = 0L
                )
            }
        }

        val currentRecognizer = recognizer ?: return FrameRecognitionOutput(
            gesture = null,
            rawLabel = "Unavailable",
            confidence = 0f,
            handedness = "",
            landmarks = emptyList(),
            inferenceLatencyMs = 0L
        )

        val startMs = SystemClock.uptimeMillis()
        val rawBitmap = runCatching { imageProxy.toBitmap() }.getOrNull()
            ?: return FrameRecognitionOutput(
                gesture = null,
                rawLabel = "Frame Skipped",
                confidence = 0f,
                handedness = "",
                landmarks = emptyList(),
                inferenceLatencyMs = 0L
            )
        val rotation = imageProxy.imageInfo.rotationDegrees

        val matrix = Matrix().apply {
            if (rotation != 0) {
                postRotate(rotation.toFloat())
            }
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }

        val orientedBitmap = if (rotation != 0 || mirrorHorizontally) {
            Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                matrix,
                false
            )
        } else {
            rawBitmap
        }

        return try {
            val timestamp = maxOf(SystemClock.uptimeMillis(), lastTimestampMs + 1L)
            lastTimestampMs = timestamp

            val mpImage = BitmapImageBuilder(orientedBitmap).build()
            val result = currentRecognizer.recognizeForVideo(mpImage, timestamp)
            val latencyMs = (SystemClock.uptimeMillis() - startMs).coerceAtLeast(1L)

            val landmarks = result.landmarks().firstOrNull()?.map { lm ->
                HandLandmarkPoint(x = lm.x(), y = lm.y(), z = lm.z())
            }.orEmpty()

            val topCategory = result.gestures().firstOrNull()?.firstOrNull()
            val rawName = topCategory?.categoryName() ?: "None"
            val confidence = topCategory?.score() ?: 0f
            val gestureType = GestureType.fromMediaPipeCategory(rawName)
            val handedness = result.handedness().firstOrNull()?.firstOrNull()?.categoryName().orEmpty()

            FrameRecognitionOutput(
                gesture = gestureType,
                rawLabel = rawName,
                confidence = confidence,
                handedness = handedness,
                landmarks = landmarks,
                inferenceLatencyMs = latencyMs
            )
        } finally {
            if (orientedBitmap !== rawBitmap) {
                orientedBitmap.recycle()
            }
            rawBitmap.recycle()
        }
    }

    @Synchronized
    fun close() {
        runCatching { recognizer?.close() }
        recognizer = null
    }
}
