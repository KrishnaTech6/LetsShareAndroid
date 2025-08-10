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
import com.krishna672.letsshare.utils.ScreenCaptureHelper
import com.krishna672.letsshare.utils.ScreenSenderWebSocket
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    companion object {
        const val ACTION_START_WITH_RESULT = "ACTION_START_WITH_RESULT"
        const val ACTION_TRIGGER_START = "ACTION_TRIGGER_START"
        const val ACTION_TRIGGER_STOP = "ACTION_TRIGGER_STOP"

        // keep alive duration after stop (ms). Tune as needed.
        const val KEEP_ALIVE_MS = 30 * 60 * 1000L // 30 minutes
    }

    private var mediaProjection: MediaProjection? = null
    private var captureHelper: ScreenCaptureHelper? = null
    private var webSocket: ScreenSenderWebSocket? = null
    private val isStreaming = AtomicBoolean(false)
    private val handler = Handler(Looper.getMainLooper())
    private var keepAliveRunnable: Runnable? = null

    private var senderId: String? = null
    private val wsUriBase = "ws://10.0.2.2:8080/ws/screen"

    override fun onCreate() {
        super.onCreate()
        // service created
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_WITH_RESULT -> {
                // resultCode + data provided, start projection and streaming immediately
                val resultCode = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED)
                val data = intent.getParcelableExtra<Intent>("data")
                senderId = getSenderId()
                startForeground(1, createNotification("Starting screen capture..."))
                Log.d("ScreenCaptureService", "Starting screen capture...")
                startWebSocket()
                startProjectionAndCapture(resultCode, data)
                isStreaming.set(true)
                cancelKeepAlive()
            }

            ACTION_TRIGGER_START -> {
                // server asked to start: if projection already exists, start streaming,
                // else show notification that leads to permission activity
                if (mediaProjection != null) {
                    startStreamingIfNeeded()
                } else {
                    showStartRequestNotification()
                }
            }

            ACTION_TRIGGER_STOP -> {
                // server asked to stop streaming
                stopStreaming()
            }

            else -> {
                // No action - service might be started by startService; keep it around if needed
            }
        }

        // ensure service stays if streaming or projection held
        return START_STICKY
    }

    private fun startWebSocket() {
        if (webSocket != null) return
        senderId = senderId ?: getSenderId()
        val uri = URI("$wsUriBase?role=sender&deviceId=$senderId")
        webSocket = ScreenSenderWebSocket(uri, object : ScreenSenderWebSocket.MessageListener {
            override fun onTextMessage(text: String) {
                // server can also request start/stop over ws
                when (text.trim()) {
                    "START_STREAM" -> {
                        Log.d("ScreenCaptureService", "Received START_STREAM")
                        val i = Intent(this@ScreenCaptureService, ScreenCaptureService::class.java)
                        i.action = ACTION_TRIGGER_START
                        startService(i)
                    }

                    "STOP_STREAM" -> {
                        val i = Intent(this@ScreenCaptureService, ScreenCaptureService::class.java)
                        i.action = ACTION_TRIGGER_STOP
                        startService(i)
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

    private fun getSenderId(): String {
        return android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }

    private fun startProjectionAndCapture(resultCode: Int, data: Intent?) {
        if (data == null) return
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = mpm.getMediaProjection(resultCode, data)
        mediaProjection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                super.onStop()
                stopStreamingImmediate()
            }
        }, handler)

        // start capture helper (same as your existing ScreenCaptureHelper)
        captureHelper = ScreenCaptureHelper(
            this,
            mediaProjection!!,
            width = 720,
            height = 1280,
            dpi = resources.displayMetrics.densityDpi
        ) { frameBytes ->

            // only send when streaming flag true
            if (isStreaming.get()) {
                Log.d("ScreenCaptureService", "Sending frame")
                webSocket?.sendFrame(frameBytes)
            }
        }
        captureHelper?.start()
        // ensure notification shows active state
        startForeground(1, createNotification("Screen sharing active"))
    }

    private fun startStreamingIfNeeded() {
        if (isStreaming.get()) return
        // if projection exists and capture helper exists, just set streaming true
        if (mediaProjection != null && captureHelper != null) {
            isStreaming.set(true)
            startForeground(1, createNotification("Screen sharing active"))
            cancelKeepAlive()
        } else {
            // no projection, prompt permission
            showStartRequestNotification()
        }
    }

    private fun stopStreaming() {
        if (!isStreaming.get()) return
        isStreaming.set(false)
        // after stop, keep projection active for a while to allow quick restart
        scheduleKeepAlive()
        startForeground(1, createNotification("Screen sharing paused (idle)"))
    }

    private fun stopStreamingImmediate() {
        isStreaming.set(false)
        captureHelper?.stop()
        captureHelper = null
        mediaProjection?.stop()
        mediaProjection = null
        webSocket?.close()
        webSocket = null
        stopSelf()
    }

    private fun scheduleKeepAlive() {
        cancelKeepAlive()
        keepAliveRunnable = Runnable {
            // keep-alive expired => stop projection to save battery
            stopStreamingImmediate()
        }
        handler.postDelayed(keepAliveRunnable!!, KEEP_ALIVE_MS)
    }

    private fun cancelKeepAlive() {
        keepAliveRunnable?.let { handler.removeCallbacks(it) }
        keepAliveRunnable = null
    }

    private fun showStartRequestNotification() {
        val channelId = ensureChannel()
        // Open CapturePermissionActivity when user taps the notification
        val pi = PendingIntent.getActivity(
            this, 1001,
            Intent(this, CapturePermissionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or (PendingIntent.FLAG_IMMUTABLE)
        )

        val n = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Remote screen request")
            .setContentText("Tap to allow remote screen sharing")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(2001, n)
        // Make sure service is foreground so system doesn't kill it
        startForeground(1, createNotification("Waiting for permission..."))
    }

    private fun createNotification(text: String): Notification {
        val channelId = ensureChannel()
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("LetsShare")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(isStreaming.get())
            .build()
    }

    private fun ensureChannel(): String {
        val chId = "SCREEN_CAPTURE_CH"
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(chId) == null) {
            val ch =
                NotificationChannel(chId, "Screen Capture", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        return chId
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelKeepAlive()
        captureHelper?.stop()
        mediaProjection?.stop()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
