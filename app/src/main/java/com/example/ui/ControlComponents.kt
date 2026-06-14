package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.MaterialTheme
import com.example.data.MidiControl
import com.example.viewmodel.MainViewModel
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KnobControl(
    control: MidiControl,
    viewModel: MainViewModel,
    isEditMode: Boolean
) {
    var value by remember { mutableStateOf(0.5f) } // Default to mid point
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        // Dragging vertically alters value (standard DAW behaviour)
                        val deltaY = -dragAmount.y / (size.height * 0.8f)
                        value = (value + deltaY).coerceIn(0f, 1f)
                        val midiValue = (value * 127).toInt()
                        viewModel.engine.sendControlChange(control.deviceId, control.channel, control.ccOrNote, midiValue)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val diameter = size.minDimension * 0.70f
                val radius = diameter / 2

                // Draw external ticks (synthesizer aesthetic)
                val totalTicks = 11
                val startAngle = 135f
                val sweepAngle = 270f
                val tickLength = 5.dp.toPx()
                val tickOffset = radius + 4.dp.toPx()

                for (i in 0 until totalTicks) {
                    val progress = i.toFloat() / (totalTicks - 1)
                    val angleDeg = startAngle + sweepAngle * progress
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    
                    val innerX = center.x + tickOffset * cos(angleRad).toFloat()
                    val innerY = center.y + tickOffset * sin(angleRad).toFloat()
                    val outerX = center.x + (tickOffset + tickLength) * cos(angleRad).toFloat()
                    val outerY = center.y + (tickOffset + tickLength) * sin(angleRad).toFloat()

                    val isTickActive = progress <= value
                    val tickColor = if (isTickActive) primaryColor else outlineColor.copy(alpha = 0.4f)
                    val tickWidth = if (isTickActive) 2.5.dp.toPx() else 1.5.dp.toPx()

                    drawLine(
                        color = tickColor,
                        start = Offset(innerX, innerY),
                        end = Offset(outerX, outerY),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round
                    )
                }

                // Draw outer track ring
                drawArc(
                    color = outlineColor.copy(alpha = 0.2f),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(diameter, diameter),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Draw active value arc overlay
                drawArc(
                    color = primaryColor,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle * value,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(diameter, diameter),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Draw main rotating knob body (realistic brushed metal SVG vibe)
                val innerRadius = radius - 4.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(surfaceColor, surfaceColor.copy(alpha = 0.85f)),
                        center = center,
                        radius = innerRadius
                    ),
                    radius = innerRadius,
                    center = center
                )

                // Outer border of physical knob body
                drawCircle(
                    color = outlineColor,
                    radius = innerRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Rotated pointer marker notch inside the knob
                val pointerAngleRad = Math.toRadians((startAngle + sweepAngle * value).toDouble())
                val pointerStart = center + Offset(
                    (innerRadius * 0.3f) * cos(pointerAngleRad).toFloat(),
                    (innerRadius * 0.3f) * sin(pointerAngleRad).toFloat()
                )
                val pointerEnd = center + Offset(
                    (innerRadius * 0.9f) * cos(pointerAngleRad).toFloat(),
                    (innerRadius * 0.9f) * sin(pointerAngleRad).toFloat()
                )

                drawLine(
                    color = primaryColor,
                    start = pointerStart,
                    end = pointerEnd,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = control.label,
                    color = onSurface.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = "${(value * 127).toInt()}",
                    color = primaryColor,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                )
            }
        }
    }
    
    if (isEditMode) {
        Box(modifier = Modifier.fillMaxSize().border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp)))
    }
}

@Composable
fun VerticalSliderControl(control: MidiControl, viewModel: MainViewModel, isEditMode: Boolean) {
    var value by remember { mutableStateOf(0.5f) } // Default to mid point
    val color1 = MaterialTheme.colorScheme.primary
    val color2 = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull()
                            if (change != null && change.pressed) {
                                change.consume()
                                val rawY = change.position.y
                                val clampedY = rawY.coerceIn(0f, size.height.toFloat())
                                val newValue = 1f - (clampedY / size.height)
                                if (newValue != value) {
                                    value = newValue.coerceIn(0f, 1f)
                                    viewModel.engine.sendControlChange(control.deviceId, control.channel, control.ccOrNote, (value * 127).toInt())
                                }
                            }
                        }
                    }
                }
            }
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
        )
        // Fill
        val fillHeight = value
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(3.dp)
        ) {
            // Gradient Active Slider Fill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(fillHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(color1, color2)))
            ) {
                // Slider thumb handle line overlay at the top of the fill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.8f))
                )
            }
        }

        // Concentrated textual overlays for value label
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = control.label,
                color = onSurface.copy(alpha = 0.8f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${(value * 127).toInt()}",
                color = color1,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
            Text(
                text = "CC ${control.ccOrNote}",
                color = onSurface.copy(alpha = 0.4f),
                fontWeight = FontWeight.W500,
                fontSize = 8.sp
            )
        }

        if (isEditMode) {
            Box(modifier = Modifier.fillMaxSize().border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
fun HorizontalSliderControl(control: MidiControl, viewModel: MainViewModel, isEditMode: Boolean) {
    var value by remember { mutableStateOf(0f) }
    val color1 = MaterialTheme.colorScheme.primary
    val color2 = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val newValue = (change.position.x / size.width)
                        if (newValue != value) {
                            value = newValue.coerceIn(0f, 1f)
                            viewModel.engine.sendControlChange(control.deviceId, control.channel, control.ccOrNote, (value * 127).toInt())
                        }
                    }
                }
            }
    ) {
        // Track
        Box(modifier = Modifier.fillMaxSize().padding(vertical = 16.dp, horizontal = 8.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)))
        // Fill
        val fillWidth = value
        Box(modifier = Modifier.fillMaxSize().padding(vertical = 16.dp, horizontal = 8.dp).padding(4.dp)) {
            Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(fillWidth).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(listOf(color2, color1))))
        }
        Text(control.label, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f), fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.align(Alignment.Center))
        if (isEditMode) {
            Box(modifier = Modifier.fillMaxSize().border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
fun PianoControl(control: MidiControl, viewModel: MainViewModel, isEditMode: Boolean) {
    val whiteKeys = 15 // C to C (2 octaves)
    val numKeys = 25
    val activeNotes = remember { mutableStateMapOf<Int, Int>() } // note -> pressure

    val primaryColor = MaterialTheme.colorScheme.primary
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(if (isEditMode) 2.dp else 1.dp, if (isEditMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val changes = event.changes

                            // simplistic multi-touch for keys
                            val currentTouches = changes.filter { it.pressed }.map { it.position.x to (it.pressure * 127).toInt().coerceIn(1, 127) }
                            val newActiveNotes = mutableMapOf<Int, Int>()

                            for ((x, pressure) in currentTouches) {
                                // determine which key this x maps to.
                                // The keys are drawn such that white keys take up 1/15th of the width
                                val whiteKeyIndex = (x / size.width * whiteKeys).toInt().coerceIn(0, whiteKeys - 1)
                                
                                // map whiteKeyIndex to base midi note
                                val isBlackKey = false // simplify for hit detection initially, or implement proper hit detection
                                
                                // proper hit detection
                                val whiteKeyWidth = size.width / whiteKeys
                                val blackKeyWidth = whiteKeyWidth * 0.6f
                                val blackKeyHeight = size.height * 0.6f
                                
                                var hitNote = -1
                                
                                // Check black keys first
                                for (i in 0 until numKeys) {
                                    val isBlack = isBlackKey(i)
                                    if (isBlack) {
                                        val whiteIdx = getWhiteKeyIndex(i)
                                        val centerOffsetX = whiteIdx * whiteKeyWidth
                                        if (x >= centerOffsetX - blackKeyWidth/2 && x <= centerOffsetX + blackKeyWidth/2) {
                                            // might be touching a black key, check Y
                                            val lastY = changes.find { it.position.x == x }?.position?.y ?: 0f // approx
                                            if (lastY < blackKeyHeight) {
                                                hitNote = control.ccOrNote + i
                                                break
                                            }
                                        }
                                    }
                                }
                                
                                if (hitNote == -1) {
                                    // Hit white key
                                    val midiOffset = getMidiOffsetFromWhiteIndex(whiteKeyIndex)
                                    hitNote = control.ccOrNote + midiOffset
                                }
                                
                                if (hitNote != -1) {
                                    newActiveNotes[hitNote] = pressure
                                }
                            }

                            // Send Note Off for stopped notes
                            for (note in activeNotes.keys) {
                                if (!newActiveNotes.containsKey(note)) {
                                    viewModel.engine.sendNoteOff(control.deviceId, control.channel, note)
                                    activeNotes.remove(note)
                                }
                            }

                            // Send Note On / Pressure for new / updated notes
                            for ((note, pressure) in newActiveNotes) {
                                if (!activeNotes.containsKey(note)) {
                                    viewModel.engine.sendNoteOn(control.deviceId, control.channel, note, pressure)
                                    activeNotes[note] = pressure
                                } else if (activeNotes[note] != pressure) {
                                    // Note Aftertouch (Polyphonic Key Pressure) but we can use channel pressure for simplicity if pad
                                    // Or simply keep track
                                    activeNotes[note] = pressure
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val whiteKeyWidth = size.width / whiteKeys
            
            // Draw white keys
            for (i in 0 until whiteKeys) {
                val offset = getMidiOffsetFromWhiteIndex(i)
                val midiNote = control.ccOrNote + offset
                val isPressed = activeNotes.containsKey(midiNote)
                val color = if (isPressed) primaryColor else Color.White
                
                drawRect(
                    color = color,
                    topLeft = Offset(i * whiteKeyWidth, 0f),
                    size = Size(whiteKeyWidth, size.height)
                )
                
                // key separator
                if (i > 0) {
                    drawLine(
                        color = Color.Black,
                        start = Offset(i * whiteKeyWidth, 0f),
                        end = Offset(i * whiteKeyWidth, size.height),
                        strokeWidth = 2f
                    )
                }
            }

            // Draw black keys
            val blackKeyWidth = whiteKeyWidth * 0.6f
            val blackKeyHeight = size.height * 0.6f
            for (i in 0 until numKeys) {
                if (isBlackKey(i)) {
                    val whiteIdx = getWhiteKeyIndex(i)
                    val midiNote = control.ccOrNote + i
                    val isPressed = activeNotes.containsKey(midiNote)
                    val color = if (isPressed) primaryColor else Color.Black
                    
                    drawRect(
                        color = color,
                        topLeft = Offset(whiteIdx * whiteKeyWidth - blackKeyWidth / 2, 0f),
                        size = Size(blackKeyWidth, blackKeyHeight)
                    )
                }
            }
        }
    }
}

fun isBlackKey(index: Int): Boolean {
    val octavePos = index % 12
    return octavePos == 1 || octavePos == 3 || octavePos == 6 || octavePos == 8 || octavePos == 10
}

fun getWhiteKeyIndex(index: Int): Int {
    val octave = index / 12
    val octavePos = index % 12
    val whiteKeysInOctave = 7
    val base = octave * whiteKeysInOctave
    return base + when (octavePos) {
        0 -> 0 // C
        1 -> 1 // C#
        2 -> 1 // D
        3 -> 2 // D#
        4 -> 2 // E
        5 -> 3 // F
        6 -> 4 // F#
        7 -> 4 // G
        8 -> 5 // G#
        9 -> 5 // A
        10 -> 6 // A#
        11 -> 6 // B
        else -> 0
    }
}

fun getMidiOffsetFromWhiteIndex(whiteIndex: Int): Int {
    val octave = whiteIndex / 7
    val pos = whiteIndex % 7
    val base = octave * 12
    return base + when (pos) {
        0 -> 0 // C
        1 -> 2 // D
        2 -> 4 // E
        3 -> 5 // F
        4 -> 7 // G
        5 -> 9 // A
        6 -> 11 // B
        else -> 0
    }
}

@Composable
fun ButtonControl(control: MidiControl, viewModel: MainViewModel, isEditMode: Boolean) {
    var isPressed by remember { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CircleShape)
            .background(if (isPressed) color else MaterialTheme.colorScheme.surfaceVariant)
            .border(if (isEditMode) 2.dp else 1.dp, if (isEditMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, CircleShape)
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val currentlyPressed = event.changes.any { it.pressed }
                            if (currentlyPressed && !isPressed) {
                                isPressed = true
                                viewModel.engine.sendControlChange(control.deviceId, control.channel, control.ccOrNote, 127)
                            } else if (!currentlyPressed && isPressed) {
                                isPressed = false
                                viewModel.engine.sendControlChange(control.deviceId, control.channel, control.ccOrNote, 0)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(control.label, color = if (isPressed) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

