package com.krishna672.letsshare.utils

import android.provider.Settings
import android.util.Base64
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.net.URI

class ScreenSenderWebSocket(
    private val serverUri: URI
) : WebSocketClient(serverUri) {

    override fun onOpen(handshakedata: ServerHandshake?) {
        println("WebSocket Opened: $serverUri")
    }

    override fun onMessage(message: String?) {
        println("WebSocket Message: $message")
    }

    override fun onClose(code: Int, reason: String?, remote: Boolean) {
        println("WebSocket Closed: $reason")
    }

    override fun onError(ex: Exception?) {
        ex?.printStackTrace()
    }

    fun sendFrame(frameBytes: ByteArray) {
        if (isOpen) {
            send(frameBytes)
        } else {
            println("WebSocket is not open")
        }
    }
}
