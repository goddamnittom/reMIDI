package com.example.midi

import kotlinx.coroutines.flow.MutableSharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

class WebSocketMidiClient {
    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    val receivedMidi = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)

    fun connect(url: String) {
        val request = Request.Builder().url(url).build()
        webSocket?.cancel()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                receivedMidi.tryEmit(bytes.toByteArray())
            }
            // Add JSON string parser for Web MIDI integration
            override fun onMessage(webSocket: WebSocket, text: String) {
                // If the relay sends JSON string e.g. {"status": 144, "data1": 60, "data2": 127}
                // we could parse it, but for simplicity we rely on binary messages.
            }
        })
    }
    
    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        webSocket = null
    }

    // Sends raw MIDI binary
    fun sendMidiMessage(vararg message: Byte) {
        webSocket?.send(ByteString.of(*message))
    }
    
    // Sends a JSON payload tailored for Web MIDI API relay
    fun sendWebMidiMessage(deviceId: String, vararg data: Byte) {
        if (data.isEmpty()) return
        val array = data.map { it.toInt() and 0xFF }
        // Simple JSON formulation without importing extra libs
        val json = """{"targetDevice": "$deviceId", "data": $array}"""
        webSocket?.send(json)
    }
}
