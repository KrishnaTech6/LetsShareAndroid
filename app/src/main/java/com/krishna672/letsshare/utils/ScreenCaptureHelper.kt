package com.krishna672.letsshare.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import androidx.core.graphics.createBitmap

class ScreenCaptureHelper(
    private val context: Context,
    private val mediaProjection: MediaProjection,
    private val width: Int,
    private val height: Int,
    private val dpi: Int,
    private val onFrameCaptured: (ByteArray) -> Unit
) {
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null

    private var isCapturing = false
    private val handler = Handler(Looper.getMainLooper())
    private val captureRunnable = object : Runnable {
        override fun run() {
            captureFrame()
            if (isCapturing) {
                handler.postDelayed(this, 300) // capture every 300ms
            }
        }
    }

    val callback = object : VirtualDisplay.Callback() {
        override fun onStopped() {
            super.onStopped()
            stop() // clean up if display stops unexpectedly
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            super.onStop()
            stop() // Clean up when projection stops
        }
    }

    fun start() {
        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        // Required for Android 14+
        mediaProjection.registerCallback(projectionCallback, handler)
        virtualDisplay = mediaProjection.createVirtualDisplay(
            "ScreenCapture",
            width,
            height,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            callback,
            handler
        )

        isCapturing = true
        handler.post(captureRunnable)
    }

    fun stop() {
        isCapturing = false
        handler.removeCallbacks(captureRunnable)
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection.unregisterCallback(projectionCallback)
    }

    private fun captureFrame() {
        val image = imageReader?.acquireLatestImage() ?: return

        try {
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * width

            val bitmap = createBitmap(width + rowPadding / pixelStride, height)
            bitmap.copyPixelsFromBuffer(buffer)

            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 30, stream)
            val byteArray = stream.toByteArray()

            onFrameCaptured(byteArray)
        } finally {
            image.close()
        }
    }

}
