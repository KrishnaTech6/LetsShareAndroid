package com.krishna672.letsshare.utils

import android.content.Context
import android.content.Intent
import android.os.Parcel
import android.util.Log
import com.krishna672.letsshare.service.ScreenCaptureService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.URI

object SocketManager {
    private var socket: ScreenSenderWebSocket? = null


    val currentSocket: ScreenSenderWebSocket?
        get() = socket

    // Call this after device registers or application start
    fun connect(context: Context, serverUri: String, deviceId: String) {
        if (socket != null) return
        val wsUri = URI("$serverUri?role=sender&deviceId=$deviceId")
        socket = ScreenSenderWebSocket(wsUri, object : ScreenSenderWebSocket.MessageListener {
            override fun onTextMessage(text: String) {
                handleText(context, text.trim())
            }
            override fun onOpen() { println("Socket connected") }
            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                println("Socket closed: $reason")
                socket = null
                // Optionally attempt reconnect
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        Thread.sleep(2000)
                        connect(context, serverUri, deviceId)
                    } catch (_: Exception) {}
                }
            }
            override fun onError(ex: Exception?) { ex?.printStackTrace() }
        })
        // connect in background thread
        Thread { socket?.connectBlocking() }.start()
    }

    private fun handleText(context: Context, text: String) {
        when (text) {
            "START_STREAM" -> {
                Log.d("SocketManager", "START_STREAM received")
                // Ask service to start streaming, or show permission notification if needed
                val intent = Intent(context, ScreenCaptureService::class.java).apply {
                    action = ScreenCaptureService.ACTION_TRIGGER_START
                }
                context.startService(intent) // service will start as foreground if needed
            }
            "STOP_STREAM" -> {
                val intent = Intent(context, ScreenCaptureService::class.java).apply {
                    action = ScreenCaptureService.ACTION_TRIGGER_STOP
                }
                context.startService(intent)
            }
            else -> {
                println("Unknown control message: $text")
            }
        }
    }

    fun sendText(text: String) {
        socket?.send(text)
    }

    fun close() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }
}
