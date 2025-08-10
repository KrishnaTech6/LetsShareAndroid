package com.krishna672.letsshare.utils

import android.provider.Settings
import android.util.Base64
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.net.URI

class ScreenSenderWebSocket(
    private val serverUri: URI,
    private val listener: MessageListener? = null
) : WebSocketClient(serverUri) {
    interface MessageListener {
        fun onTextMessage(text: String)
        fun onOpen()
        fun onClose(code: Int, reason: String?, remote: Boolean)
        fun onError(ex: Exception?)
    }

    override fun onOpen(handshakedata: ServerHandshake?) {
        println("WebSocket Opened: $serverUri")
        listener?.onOpen()
    }

    override fun onMessage(message: String?) {
        println("WebSocket Message: $message")
        if (message != null) listener?.onTextMessage(message)
    }

    override fun onClose(code: Int, reason: String?, remote: Boolean) {
        println("WebSocket Closed: $reason")
        listener?.onClose(code, reason, remote)
    }

    override fun onError(ex: Exception?) {
        ex?.printStackTrace()
        listener?.onError(ex)
    }

    fun sendFrame(frameBytes: ByteArray) {
        if (isOpen) {
            send(frameBytes)
        } else {
            println("WebSocket is not open")
        }
    }
}
