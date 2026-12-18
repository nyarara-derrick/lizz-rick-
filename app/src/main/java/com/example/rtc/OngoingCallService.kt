package com.example.rtc

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.UsApplication
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class OngoingCallService : Service() {

    companion object {
        private const val TAG = "OngoingCallService"
        const val CHANNEL_ID = "us_ongoing_call"
        const val CHANNEL_NAME = "Us Call"
        const val NOTIFICATION_ID = 4102

        const val ACTION_START_OR_UPDATE = "com.example.rtc.ACTION_START_CALL"
        const val ACTION_END_CALL = "com.example.rtc.ACTION_END_CALL"
        const val ACTION_STOP_SERVICE = "com.example.rtc.ACTION_STOP_CALL_SERVICE"

        const val EXTRA_PEER_NAME = "extra_peer_name"
        const val EXTRA_IS_VIDEO = "extra_is_video"
        const val EXTRA_STATUS_LABEL = "extra_status_label"

        private val _endCallRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val endCallRequests: SharedFlow<Unit> = _endCallRequests.asSharedFlow()

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var lastForegroundServiceTypes: Int = 0
            private set

        fun resolveForegroundServiceType(context: Context, isVideo: Boolean): Int {
            val safeCtx = context.applicationContext ?: context
            val hasMic = ContextCompat.checkSelfPermission(
                safeCtx,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val hasCamera = ContextCompat.checkSelfPermission(
                safeCtx,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                return 0
            }

            var types = 0
            if (hasMic) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            if (isVideo && hasCamera) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            }
            return types
        }

        fun hasStartableCallPermission(context: Context, isVideo: Boolean): Boolean {
            val safeCtx = context.applicationContext ?: context
            val hasMic = ContextCompat.checkSelfPermission(
                safeCtx,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) return true
            return isVideo && ContextCompat.checkSelfPermission(
                safeCtx,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun startOrUpdate(
            context: Context,
            peerName: String,
            isVideo: Boolean,
            statusLabel: String
        ) {
            val safeCtx = context.applicationContext ?: UsApplication.appContextOrNull() ?: context
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !hasStartableCallPermission(safeCtx, isVideo)
            ) {
                Log.w(TAG, "Skipping OngoingCallService start on Android 14+ without mic/camera permission")
                return
            }

            val intent = Intent(safeCtx, OngoingCallService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_PEER_NAME, peerName)
                putExtra(EXTRA_IS_VIDEO, isVideo)
                putExtra(EXTRA_STATUS_LABEL, statusLabel)
            }
            runCatching {
                ContextCompat.startForegroundService(safeCtx, intent)
            }.onFailure { ex ->
                Log.w(TAG, "Unable to start OngoingCallService in foreground", ex)
            }
        }

        fun stop(context: Context) {
            val safeCtx = context.applicationContext ?: UsApplication.appContextOrNull() ?: context
            runCatching {
                safeCtx.stopService(Intent(safeCtx, OngoingCallService::class.java))
            }.onFailure { ex ->
                Log.w(TAG, "Unable to stop OngoingCallService", ex)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_END_CALL -> {
                _endCallRequests.tryEmit(Unit)
                stopCallForeground()
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopCallForeground()
                return START_NOT_STICKY
            }
        }

        val peerName = intent?.getStringExtra(EXTRA_PEER_NAME)?.takeIf { it.isNotBlank() } ?: "Partner"
        val isVideo = intent?.getBooleanExtra(EXTRA_IS_VIDEO, false) ?: false
        val defaultStatus = if (isVideo) "Ongoing video call • Tap to return" else "Ongoing voice call • Tap to return"
        val statusLabel = intent?.getStringExtra(EXTRA_STATUS_LABEL)?.takeIf { it.isNotBlank() } ?: defaultStatus

        val fgsType = resolveForegroundServiceType(this, isVideo)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && fgsType == 0) {
            Log.w(TAG, "Cannot promote OngoingCallService without granted mic/camera runtime permission")
            stopCallForeground()
            return START_NOT_STICKY
        }

        val notification = buildCallNotification(
            peerName = peerName,
            isVideo = isVideo,
            statusLabel = statusLabel
        )

        val started = runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            isRunning = true
            lastForegroundServiceTypes = fgsType
        }.onFailure { ex ->
            Log.e(TAG, "ServiceCompat.startForeground failed", ex)
            stopCallForeground()
        }.isSuccess

        return if (started) START_NOT_STICKY else START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        lastForegroundServiceTypes = 0
        super.onDestroy()
    }

    private fun stopCallForeground() {
        isRunning = false
        lastForegroundServiceTypes = 0
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing voice and video call controls"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    internal fun buildCallNotification(
        peerName: String,
        isVideo: Boolean,
        statusLabel: String
    ): Notification {
        ensureNotificationChannel()
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endCallIntent = Intent(this, OngoingCallService::class.java).apply {
            action = ACTION_END_CALL
        }
        val endCallPendingIntent = PendingIntent.getService(
            this,
            1,
            endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isVideo) "Video call with $peerName" else "Voice call with $peerName"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle(title)
            .setContentText(statusLabel)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "End Call",
                endCallPendingIntent
            )
            .build()
    }
}
