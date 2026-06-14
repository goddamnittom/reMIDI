package com.example.midi

import android.content.Context
import android.media.midi.MidiManager
import com.example.data.MidiControl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MidiEngine(context: Context) {
    private val midiManager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    val usbClient = MidiUsbClient(midiManager)
    val udpClient = UdpMidiClient()
    val webSocketClient = WebSocketMidiClient()
    
    private val scope = CoroutineScope(Dispatchers.Default)
    val incomingMidi = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    val outgoingMidi = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)

    init {
        scope.launch {
            usbClient.receivedMidi.collect { incomingMidi.tryEmit(it) }
        }
        scope.launch {
            udpClient.receivedMidi.collect { incomingMidi.tryEmit(it) }
        }
        scope.launch {
            webSocketClient.receivedMidi.collect { incomingMidi.tryEmit(it) }
        }
    }

    // 0: USB, 1: UDP, 2: WebSocket Relay
    private val _connectionMode = MutableStateFlow(0)
    val connectionMode: StateFlow<Int> = _connectionMode.asStateFlow()
    
    fun setConnectionMode(mode: Int) {
        _connectionMode.value = mode
    }

    // Connect UDP
    fun connectUdp(ip: String, port: Int = 5004) {
        udpClient.connect(ip, port)
    }

    // Connect WebSocket
    fun connectWebSocket(url: String) {
        webSocketClient.connect(url)
    }

    fun sendControlChange(deviceId: String, channel: Int, cc: Int, value: Int) {
        val status = (0xB0 + (channel and 0x0F)).toByte()
        dispatchMidi(deviceId, status, cc.toByte(), value.toByte())
    }

    fun sendNoteOn(deviceId: String, channel: Int, note: Int, velocity: Int) {
        val status = (0x90 + (channel and 0x0F)).toByte()
        dispatchMidi(deviceId, status, note.toByte(), velocity.toByte())
    }

    fun sendNoteOff(deviceId: String, channel: Int, note: Int) {
        val status = (0x80 + (channel and 0x0F)).toByte()
        dispatchMidi(deviceId, status, note.toByte(), 0.toByte())
    }

    fun sendChannelPressure(deviceId: String, channel: Int, pressure: Int) {
        val status = (0xD0 + (channel and 0x0F)).toByte()
        dispatchMidi(deviceId, status, pressure.toByte())
    }

    private fun dispatchMidi(deviceId: String, vararg data: Byte) {
        outgoingMidi.tryEmit(data)
        when (_connectionMode.value) {
            0 -> usbClient.sendMidiMessage(*data)
            1 -> udpClient.sendMidiMessage(*data)
            2 -> webSocketClient.sendWebMidiMessage(deviceId, *data)
        }
    }
}
