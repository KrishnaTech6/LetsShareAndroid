package com.krishna672.letsshare.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.krishna672.letsshare.R
import com.krishna672.letsshare.ui.CapturePermissionActivity
import com.krishna672.letsshare.ui.MainActivity
import com.krishna672.letsshare.utils.ScreenCaptureHelper
import com.krishna672.letsshare.utils.ScreenSenderWebSocket
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service(){
    companion object {
        const val ACTION_START_WITH_RESULT = "ACTION_START_WITH_RESULT"
        const val ACTION_TRIGGER_START = "ACTION_TRIGGER_START"
        const val ACTION_TRIGGER_STOP = "ACTION_TRIGGER_STOP"

        // Keep alive duration after stop (ms)
        const val KEEP_ALIVE_MS = 30 * 60 * 1000L // 30 minutes

        private const val NOTIF_CHANNEL_ID = "SCREEN_CAPTURE_CH"
        private const val NOTIF_ID_FOREGROUND = 1
        private const val NOTIF_ID_PERMISSION = 2001

        // Your WebSocket base URL — encode deviceId when used
        private const val WS_URI_BASE = "ws://10.0.2.2:8080/ws/screen"
    }

    private var mediaProjection: MediaProjection? = null
    private var captureHelper: ScreenCaptureHelper? = null
    private var webSocket: ScreenSenderWebSocket? = null
    private val isStreaming = AtomicBoolean(false)
    private val handler = Handler(Looper.getMainLooper())
    private var keepAliveRunnable: Runnable? = null

    private var senderId: String? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_WITH_RESULT -> {
                val resultCode = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED)
                val data = intent.getParcelableExtra<Intent>("data")
                if (resultCode == Activity.RESULT_OK && data != null) {
                    senderId = getSenderId()
                    startForeground(NOTIF_ID_FOREGROUND, createNotification("Starting screen capture..."))
                    startWebSocket()
                    startProjectionAndCapture(resultCode, data)
                    isStreaming.set(true)
                    cancelKeepAlive()
                } else {
                    stopSelf()
                }
            }
            ACTION_TRIGGER_START -> {
                if (mediaProjection != null) {
                    startStreamingIfNeeded()
                } else {
                    showStartRequestNotification()
                }
            }
            ACTION_TRIGGER_STOP -> {
                stopStreaming()
            }
            else -> {
                // Service restart without intent or unknown action, stop if no projection
                if (mediaProjection == null) {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun getSenderId(): String {
        return android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ANDROID_ID)
            ?: "unknown-device"
    }

    private fun startWebSocket() {
        if (webSocket != null) return
        senderId = senderId ?: getSenderId()
        val encodedDeviceId = URLEncoder.encode(senderId, StandardCharsets.UTF_8.toString())
        val uri = URI("$WS_URI_BASE?role=sender&deviceId=$encodedDeviceId")

        webSocket = ScreenSenderWebSocket(uri, object : ScreenSenderWebSocket.MessageListener {
            override fun onTextMessage(text: String) {
                when (text.trim()) {
                    "START_STREAM" -> {
                        val i = Intent(this@ScreenCaptureService, ScreenCaptureService::class.java)
                        i.action = ACTION_TRIGGER_START
                        startForegroundServiceCompat(i)
                    }
                    "STOP_STREAM" -> {
                        val i = Intent(this@ScreenCaptureService, ScreenCaptureService::class.java)
                        i.action = ACTION_TRIGGER_STOP
                        startForegroundServiceCompat(i)
                    }
                }
            }

            override fun onOpen() {
                println("Sender WS open")
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                webSocket = null
            }

            override fun onError(ex: Exception?) {
                ex?.printStackTrace()
            }
        })
        Thread { webSocket?.connectBlocking() }.start()
    }

    private fun startProjectionAndCapture(resultCode: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        try {
            mediaProjection = mpm.getMediaProjection(resultCode, data)
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
            return
        }

        mediaProjection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                super.onStop()
                stopStreamingImmediate()
            }
        }, handler)

        captureHelper = ScreenCaptureHelper(
            this,
            mediaProjection!!,
            width = 720,
            height = 1280,
            dpi = resources.displayMetrics.densityDpi
        ) { frameBytes ->
            if (isStreaming.get()) {
                webSocket?.sendFrame(frameBytes)
            }
        }
        captureHelper?.start()

        startForeground(NOTIF_ID_FOREGROUND, createNotification("Screen sharing active"))
    }

    private fun startStreamingIfNeeded() {
        if (isStreaming.get()) return

        if (mediaProjection != null && captureHelper != null) {
            isStreaming.set(true)
            startForeground(NOTIF_ID_FOREGROUND, createNotification("Screen sharing active"))
            cancelKeepAlive()
        } else {
            showStartRequestNotification()
        }
    }

    private fun stopStreaming() {
        if (!isStreaming.get()) return

        isStreaming.set(false)
        // Enter keep-alive idle mode (can reduce capture frequency here if you modify ScreenCaptureHelper)
        scheduleKeepAlive()
        startForeground(NOTIF_ID_FOREGROUND, createNotification("Screen sharing paused (idle)"))
    }

    private fun stopStreamingImmediate() {
        isStreaming.set(false)
        try {
            captureHelper?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        captureHelper = null
        try {
            mediaProjection?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaProjection = null
        try {
            webSocket?.close()
        } catch (_: Exception) {
        }
        webSocket = null
        stopSelf()
    }

    private fun scheduleKeepAlive() {
        cancelKeepAlive()
        keepAliveRunnable = Runnable {
            stopStreamingImmediate()
        }
        handler.postDelayed(keepAliveRunnable!!, KEEP_ALIVE_MS)
    }

    private fun cancelKeepAlive() {
        keepAliveRunnable?.let { handler.removeCallbacks(it) }
        keepAliveRunnable = null
    }

    private fun showStartRequestNotification() {
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pi = PendingIntent.getActivity(
            this,
            1001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra("start_streaming", true)
            },
            piFlags
        )

        val notif = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle("Remote screen request")
            .setContentText("Tap to allow remote screen sharing")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // use a proper notification icon!
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID_PERMISSION, notif)

        // Keep service foreground with minimal notification while waiting for permission
        startForeground(NOTIF_ID_FOREGROUND, createNotification("Waiting for permission..."))
    }

    private fun createNotification(text: String): Notification {
        return NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle("LetsShare")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // use your dedicated notification icon here
            .setOngoing(isStreaming.get())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(NOTIF_CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                NOTIF_CHANNEL_ID,
                "Screen Capture",
                NotificationManager.IMPORTANCE_HIGH // HIGH so user sees permission requests etc.
            )
            nm.createNotificationChannel(ch)
        }
    }

    private fun startForegroundServiceCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelKeepAlive()
        try {
            captureHelper?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            mediaProjection?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
