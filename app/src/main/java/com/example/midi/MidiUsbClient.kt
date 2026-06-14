package com.example.midi

import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.media.midi.MidiManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

class MidiUsbClient(private val midiManager: MidiManager?) {

    private val _connectedDevices = MutableStateFlow<List<MidiDeviceInfo>>(emptyList())
    val connectedDevices: StateFlow<List<MidiDeviceInfo>> = _connectedDevices.asStateFlow()

    private var activeDevice: MidiDevice? = null
    private var activePort: MidiInputPort? = null
    private var activeOutputPort: MidiOutputPort? = null

    private val _receivedMidi = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    val receivedMidi: SharedFlow<ByteArray> = _receivedMidi.asSharedFlow()

    init {
        if (midiManager != null) {
            refreshDevices()
            midiManager.registerDeviceCallback(object : MidiManager.DeviceCallback() {
                override fun onDeviceAdded(device: MidiDeviceInfo?) { refreshDevices() }
                override fun onDeviceRemoved(device: MidiDeviceInfo?) { refreshDevices() }
            }, Handler(Looper.getMainLooper()))
        }
    }

    private fun refreshDevices() {
        if (midiManager != null) {
            _connectedDevices.value = midiManager.devices.toList()
        }
    }

    fun connectDevice(info: MidiDeviceInfo) {
        midiManager?.openDevice(info, { device ->
            activeDevice = device
            if (device != null && info.inputPortCount > 0) {
                activePort = device.openInputPort(0)
            }
            if (device != null && info.outputPortCount > 0) {
                activeOutputPort = device.openOutputPort(0)
                activeOutputPort?.connect(object : MidiReceiver() {
                    override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                        _receivedMidi.tryEmit(msg.copyOfRange(offset, offset + count))
                    }
                })
            }
        }, Handler(Looper.getMainLooper()))
    }

    fun sendMidiMessage(vararg data: Byte) {
        try {
            activePort?.send(data, 0, data.size)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
    
    fun disconnect() {
        try {
            activePort?.close()
            activeOutputPort?.close()
            activeDevice?.close()
            activePort = null
            activeOutputPort = null
            activeDevice = null
        } catch (e: Exception) { e.printStackTrace() }
    }
}
