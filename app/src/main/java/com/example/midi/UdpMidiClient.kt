package com.example.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class UdpMidiClient {
    private var socket: DatagramSocket? = null
    private var targetAddress: InetAddress? = null
    private var targetPort: Int = 5004 // Default RTP-MIDI port
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _receivedMidi = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    val receivedMidi: SharedFlow<ByteArray> = _receivedMidi.asSharedFlow()

    fun connect(ipAddress: String, port: Int = 5004) {
        scope.launch {
            try {
                targetAddress = InetAddress.getByName(ipAddress)
                targetPort = port
                if (socket == null) {
                    socket = DatagramSocket()
                }
                launch {
                    val buffer = ByteArray(1024)
                    while(isActive && socket != null) {
                        try {
                            val packet = DatagramPacket(buffer, buffer.size)
                            socket?.receive(packet)
                            _receivedMidi.tryEmit(packet.data.copyOfRange(0, packet.length))
                        } catch (e: Exception) {}
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun sendMidiMessage(vararg data: Byte) {
        scope.launch {
            if (socket != null && targetAddress != null) {
                try {
                    val packet = DatagramPacket(data, data.size, targetAddress, targetPort)
                    socket?.send(packet)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
    
    fun disconnect() {
        socket?.close()
        socket = null
    }
}
