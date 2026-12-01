package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.GestureXApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GestureEngineService : LifecycleService() {

    private lateinit var coordinator: CameraGestureCoordinator
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        val app = application as GestureXApplication
        coordinator = app.coordinator
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if (intent?.action == ACTION_STOP) {
            stopEngineAndService()
            return START_NOT_STICKY
        }

        val hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCameraPermission) {
            coordinator.setForegroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(
            statusText = "Starting background hand-tracking camera..."
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (_: SecurityException) {
            coordinator.setForegroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        coordinator.startCameraSession(this, isServiceOwner = true)

        lifecycleScope.launch {
            coordinator.telemetry.collectLatest { telemetry ->
                if (!telemetry.isForegroundServiceActive) return@collectLatest
                val label = when {
                    telemetry.isCameraActive -> {
                        val gesturePart = telemetry.detectedGesture?.displayName ?: "Watching for hand"
                        "${telemetry.health.label} • ${"%.0f".format(telemetry.fps)} FPS • $gesturePart"
                    }
                    else -> "${telemetry.health.label}: ${telemetry.healthDetail}"
                }
                notificationManager.notify(NOTIFICATION_ID, buildNotification(label))
            }
        }

        return START_STICKY
    }

    private fun stopEngineAndService() {
        coordinator.stopCameraSession(resetFgs = true)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (::coordinator.isInitialized && coordinator.telemetry.value.isForegroundServiceActive) {
            coordinator.stopCameraSession(resetFgs = true)
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.fgs_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.fgs_channel_description)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, GestureEngineService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("GestureX Engine Active")
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop Engine",
                stopPendingIntent
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "gesturex_tracking_channel"
        const val NOTIFICATION_ID = 4401
        const val ACTION_START = "com.example.gesturex.ACTION_START_ENGINE"
        const val ACTION_STOP = "com.example.gesturex.ACTION_STOP_ENGINE"

        fun start(context: Context) {
            val intent = Intent(context, GestureEngineService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, GestureEngineService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
