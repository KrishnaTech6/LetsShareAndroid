package com.krishna672.letsshare.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.krishna672.letsshare.R
import com.krishna672.letsshare.utils.ScreenCaptureHelper
import com.krishna672.letsshare.utils.ScreenSenderWebSocket
import java.net.URI

class ScreenCaptureService : Service() {
    private var mediaProjection: MediaProjection? = null
    private var imageCaptureHelper: ScreenCaptureHelper? = null
    private var webSocket: ScreenSenderWebSocket? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, createNotification())
        val resultCode = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: return START_NOT_STICKY
        val data = intent.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        val senderId = intent.getStringExtra("senderId") ?: return START_NOT_STICKY

        val mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)

        val socket = ScreenSenderWebSocket(URI("ws://10.0.2.2:8080/ws/screen?role=sender&deviceId=$senderId"))
        socket.connectBlocking() // wait until connected

        webSocket = socket

        imageCaptureHelper = ScreenCaptureHelper(
            this, mediaProjection!!,
            width = 720,
            height = 1280,
            dpi = this.resources.displayMetrics.densityDpi,
        ){ frameBytes ->
            socket.sendFrame(frameBytes)
        }
        imageCaptureHelper?.start()

        return START_STICKY
    }

    private fun createNotification(): Notification {
        val notificationChannelId = "SCREEN_CAPTURE_CHANNEL"

        val channel = NotificationChannel(
            notificationChannelId,
            "Screen Capture",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        return NotificationCompat.Builder(this, notificationChannelId)
            .setContentTitle("Screen Sharing Active")
            .setContentText("Your screen is being shared")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Replace with your app icon
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        imageCaptureHelper?.stop()
        mediaProjection?.stop()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
