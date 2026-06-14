package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ControlType
import com.example.data.MidiControl
import com.example.data.MidiRepository
import com.example.data.MidiTemplate
import com.example.midi.MidiEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = androidx.room.Room.databaseBuilder(
        application, AppDatabase::class.java, "midi-database"
    ).fallbackToDestructiveMigration().build()
    private val repository = MidiRepository(db.midiDao())
    
    val engine = MidiEngine(application)

    private val prefs = application.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    
    val isDarkMode = MutableStateFlow(prefs.getBoolean("is_dark_mode", true))

    fun setDarkMode(isDark: Boolean) {
        prefs.edit().putBoolean("is_dark_mode", isDark).apply()
        isDarkMode.value = isDark
    }

    val isMidiLearnMode = MutableStateFlow(false)
    val controlToLearn = MutableStateFlow<MidiControl?>(null)

    val templates: StateFlow<List<MidiTemplate>> = repository.allTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val oscilloscopeData = MutableStateFlow(FloatArray(100) { 0f })
    private var currentMidiValue = 0f

    val isInternalClock = MutableStateFlow(true)
    val internalBpm = MutableStateFlow(120)
    val currentBpm = MutableStateFlow("120")
    val beatPulse = MutableStateFlow(false)
    private val clockIntervals = LongArray(24)
    private var clockIndex = 0

    private val _activeTemplateId = MutableStateFlow<Int?>(null)
    val activeTemplateId: StateFlow<Int?> = _activeTemplateId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeControls: StateFlow<List<MidiControl>> = _activeTemplateId.flatMapLatest { id ->
        if (id == null) {
            MutableStateFlow(emptyList())
        } else {
            repository.getControlsForTemplate(id)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            var nextBeatTime = System.currentTimeMillis()
            while(true) {
                if (isInternalClock.value) {
                    val currentBpmVal = internalBpm.value
                    currentBpm.value = currentBpmVal.toString()
                    
                    val delayMs = (60000L / currentBpmVal)
                    val now = System.currentTimeMillis()
                    
                    if (now >= nextBeatTime) {
                        beatPulse.value = true
                        
                        kotlinx.coroutines.delay(50)
                        beatPulse.value = false
                        
                        // Move to next exact beat to avoid drift
                        nextBeatTime += delayMs
                    }
                    
                    val timeToWait = (nextBeatTime - System.currentTimeMillis()).coerceIn(5L, 100L)
                    kotlinx.coroutines.delay(timeToWait)
                } else {
                    kotlinx.coroutines.delay(100)
                    nextBeatTime = System.currentTimeMillis()
                }
            }
        }

        viewModelScope.launch {
            while(true) {
                val data = oscilloscopeData.value.copyOf()
                System.arraycopy(data, 1, data, 0, data.size - 1)
                data[data.size - 1] = currentMidiValue
                oscilloscopeData.value = data
                
                // Decay the currentMidiValue towards 0 for sharp peaks
                currentMidiValue *= 0.7f 
                if (kotlin.math.abs(currentMidiValue) < 0.01f) currentMidiValue = 0f
                
                kotlinx.coroutines.delay(32) // ~30fps visualizer updates
            }
        }

        viewModelScope.launch {
            engine.outgoingMidi.collect { msg ->
                if (msg.isNotEmpty()) {
                    val v = if (msg.size > 2) (msg[2].toInt() and 0xFF) / 127f else 0.8f
                    currentMidiValue = (v * 2f) - 1f // Range -1 to 1
                }
            }
        }

        viewModelScope.launch {
            engine.incomingMidi.collect { msg ->
                if (msg.isNotEmpty()) {
                    val v = if (msg.size > 2) (msg[2].toInt() and 0xFF) / 127f else 0.8f
                    currentMidiValue = (v * 2f) - 1f // Range -1 to 1

                    val status = msg[0].toInt() and 0xFF
                    
                    if (status == 0xF8) {
                        val now = System.nanoTime()
                        val oldest = clockIntervals[clockIndex]
                        clockIntervals[clockIndex] = now
                        clockIndex = (clockIndex + 1) % 24
                        
                        if (oldest != 0L) {
                            val durationNs = now - oldest
                            val durationSec = durationNs / 1_000_000_000.0
                            val bpmCalc = 60.0 / durationSec
                            if (bpmCalc in 20.0..300.0) {
                                currentBpm.value = String.format(java.util.Locale.US, "%.2f", bpmCalc)
                            }
                        }
                    } else if (msg.size >= 3) {
                        val d1 = msg[1].toInt() and 0x7F
                        val type = status and 0xF0
                        val channel = status and 0x0F
                        
                        if (isMidiLearnMode.value && controlToLearn.value != null) {
                            if (type == 0xB0 || type == 0x90) { // CC or Note On
                                val current = controlToLearn.value!!
                                val updated = current.copy(channel = channel, ccOrNote = d1)
                                updateControl(updated)
                                controlToLearn.value = null
                                isMidiLearnMode.value = false
                            }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            templates.collect { list ->
                if (list.isNotEmpty()) {
                    if (_activeTemplateId.value == null) {
                        _activeTemplateId.value = list.first().id
                    }
                    // Auto-migration check: If 4x4 Drum Grid is missing from the list, insert it automatically
                    if (list.none { it.name == "4x4 Drum Grid" }) {
                        viewModelScope.launch {
                            val drumGridId = repository.insertTemplate(MidiTemplate(name = "4x4 Drum Grid"))
                            for (row in 0 until 4) {
                                for (col in 0 until 4) {
                                    val padNum = row * 4 + col + 1
                                    val gmNote = 36 + (row * 4 + col)
                                    val padName = when (gmNote) {
                                        36 -> "KICK"
                                        37 -> "RIM"
                                        38 -> "SNARE"
                                        39 -> "CLAP"
                                        40 -> "SNARE2"
                                        41 -> "LOW TOM"
                                        42 -> "CH CH"
                                        43 -> "MID TOM"
                                        44 -> "PEDAL"
                                        45 -> "HI TOM"
                                        46 -> "OH"
                                        47 -> "MID TOM2"
                                        48 -> "CRASH"
                                        49 -> "HI TOM2"
                                        50 -> "RIDE"
                                        else -> "PAD $padNum"
                                    }
                                    repository.insertControl(
                                        MidiControl(
                                            templateId = drumGridId.toInt(),
                                            type = ControlType.PAD,
                                            label = padName,
                                            x = 0.04f + col * 0.24f,
                                            y = 0.04f + row * 0.23f,
                                            width = 0.21f,
                                            height = 0.20f,
                                            channel = 9,
                                            ccOrNote = gmNote
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else if (list.isEmpty()) {
                    // Create default template 1: Hybrid Synthesizer Controller
                    val newId = repository.insertTemplate(MidiTemplate(name = "TR-808 Hybrid Bass"))
                    
                    // 8 Knobs (Top row)
                    for (i in 0 until 8) {
                        repository.insertControl(MidiControl(templateId = newId.toInt(), type = ControlType.KNOB, label = "K${i+1}", x = 0.02f + i * 0.12f, y = 0.05f, width = 0.1f, height = 0.15f, channel = 0, ccOrNote = 20 + i))
                    }
                    
                    // 8 Pads (Middle right)
                    for (i in 0 until 4) {
                        repository.insertControl(MidiControl(templateId = newId.toInt(), type = ControlType.PAD, label = "P${i+1}", x = 0.5f + i * 0.12f, y = 0.25f, width = 0.1f, height = 0.15f, channel = 9, ccOrNote = 36 + i))
                        repository.insertControl(MidiControl(templateId = newId.toInt(), type = ControlType.PAD, label = "P${i+5}", x = 0.5f + i * 0.12f, y = 0.42f, width = 0.1f, height = 0.15f, channel = 9, ccOrNote = 40 + i))
                    }

                    // 1 Piano 25-key (Bottom)
                    repository.insertControl(MidiControl(templateId = newId.toInt(), type = ControlType.PIANO, label = "Keys", x = 0.05f, y = 0.65f, width = 0.9f, height = 0.3f, channel = 0, ccOrNote = 48))
                    
                    // Create default template 2: 4x4 Drum Grid Controller
                    val drumGridId = repository.insertTemplate(MidiTemplate(name = "4x4 Drum Grid"))
                    for (row in 0 until 4) {
                        for (col in 0 until 4) {
                            val padNum = row * 4 + col + 1
                            val gmNote = 36 + (row * 4 + col) // GM standard drum pitch notes starting from C1 Kick
                            val padName = when (gmNote) {
                                36 -> "KICK"
                                37 -> "RIM"
                                38 -> "SNARE"
                                39 -> "CLAP"
                                40 -> "SNARE2"
                                41 -> "LOW TOM"
                                42 -> "CH CH" // Closed Hat
                                43 -> "MID TOM"
                                44 -> "PEDAL"
                                45 -> "HI TOM"
                                46 -> "OH" // Open Hat
                                47 -> "MID TOM2"
                                48 -> "CRASH"
                                49 -> "HI TOM2"
                                50 -> "RIDE"
                                else -> "PAD $padNum"
                            }
                            repository.insertControl(
                                MidiControl(
                                    templateId = drumGridId.toInt(),
                                    type = ControlType.PAD,
                                    label = padName,
                                    x = 0.04f + col * 0.24f,
                                    y = 0.04f + row * 0.23f,
                                    width = 0.21f,
                                    height = 0.20f,
                                    channel = 9, // Drum channel CC maps to 10
                                    ccOrNote = gmNote
                                )
                            )
                        }
                    }

                    _activeTemplateId.value = newId.toInt()
                }
            }
        }
    }
    
    fun setActiveTemplate(id: Int) {
        _activeTemplateId.value = id
    }

    fun addTemplate(name: String) {
        viewModelScope.launch {
            val id = repository.insertTemplate(MidiTemplate(name = name))
            _activeTemplateId.value = id.toInt()
        }
    }
    
    fun addControl(control: MidiControl) {
        viewModelScope.launch {
            repository.insertControl(control)
        }
    }
    
    fun updateControl(control: MidiControl) {
        viewModelScope.launch {
            repository.updateControl(control)
        }
    }
    
    fun deleteControl(id: Int) {
        viewModelScope.launch {
            repository.deleteControlById(id)
        }
    }
}
