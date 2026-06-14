package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "midi_templates")
data class MidiTemplate(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class ControlType {
    KNOB, SLIDER_V, SLIDER_H, BUTTON, PAD, PIANO
}

@Entity(tableName = "midi_controls")
data class MidiControl(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val templateId: Int, // FK
    val type: ControlType,
    val label: String,
    val x: Float, // Relative X coordinate (0.0 to 1.0)
    val y: Float, // Relative Y coordinate (0.0 to 1.0)
    val width: Float,
    val height: Float,
    val channel: Int,
    val ccOrNote: Int,
    val deviceId: String = "All",
    val color: Long = 0xFF4A6572 // Long ARGB
)
