package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ControlType
import com.example.data.MidiControl
import com.example.viewmodel.MainViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidiControllerScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: () -> Unit
) {
    val controls by viewModel.activeControls.collectAsStateWithLifecycle()
    val isMidiLearnMode by viewModel.isMidiLearnMode.collectAsStateWithLifecycle()
    val controlToLearn by viewModel.controlToLearn.collectAsStateWithLifecycle()
    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var selectedControl by remember { mutableStateOf<MidiControl?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MIDI Controller", fontWeight = FontWeight.Bold) },
                actions = {
                    val bpm by viewModel.currentBpm.collectAsStateWithLifecycle()
                    val beatPulse by viewModel.beatPulse.collectAsStateWithLifecycle()
                    val isInternal by viewModel.isInternalClock.collectAsStateWithLifecycle()

                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .background(if (beatPulse) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (beatPulse) 1f else 0.3f), RoundedCornerShape(8.dp))
                            .pointerInput(isInternal) {
                                if (isInternal) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val delta = -dragAmount.y / 2f
                                        if (kotlin.math.abs(delta) >= 1f) {
                                           val newBpm = (viewModel.internalBpm.value + delta.toInt()).coerceIn(20, 300)
                                           viewModel.internalBpm.value = newBpm
                                        }
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    viewModel.isInternalClock.value = !viewModel.isInternalClock.value
                                })
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(if (beatPulse) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (isInternal) "INT BPM" else "EXT BPM", fontSize = 9.sp, color = MaterialTheme.colorScheme.primary.copy(alpha=0.7f), fontWeight = FontWeight.Bold, lineHeight = 9.sp)
                                Text(bpm, fontSize = 16.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                            }
                        }
                    }
                    TextButton(onClick = { 
                        viewModel.isMidiLearnMode.value = !viewModel.isMidiLearnMode.value
                        if (!viewModel.isMidiLearnMode.value) viewModel.controlToLearn.value = null
                    }) {
                        Text("LEARN", color = if (isMidiLearnMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { 
                        isEditMode = !isEditMode 
                        if (!isEditMode) selectedControl = null
                    }) {
                        Icon(
                            imageVector = if (isEditMode) Icons.Default.PlayArrow else Icons.Default.Build,
                            contentDescription = "Toggle Edit Mode"
                        )
                    }
                    if (isEditMode) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, "Add Control")
                        }
                    } else {
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Default.Settings, "Settings")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val canvasWidth = constraints.maxWidth.toFloat()
            val canvasHeight = constraints.maxHeight.toFloat()
            
            // Draw a subtle grid in edit mode
            if (isEditMode) {
                val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = size.width / 10
                    for (i in 0..10) {
                        drawLine(gridColor,
                            start = Offset(i * step, 0f),
                            end = Offset(i * step, size.height),
                            strokeWidth = 2f
                        )
                    }
                    for (i in 0..10) {
                        drawLine(gridColor,
                            start = Offset(0f, i * step),
                            end = Offset(size.width, i * step),
                            strokeWidth = 2f
                        )
                    }
                }
            }

            // Real-time Oscilloscope
            val scopeData by viewModel.oscilloscopeData.collectAsStateWithLifecycle()
            val scopeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                val width = size.width
                val height = size.height
                // Draw it at the top half, or just right across the middle
                val midY = height * 0.1f // Position it near the top
                val amplitude = height * 0.05f 
                val wavePath = androidx.compose.ui.graphics.Path()
                
                wavePath.moveTo(0f, midY - (scopeData[0] * amplitude))
                for (i in 1 until scopeData.size) {
                    val x = (i.toFloat() / (scopeData.size - 1)) * width
                    val y = midY - (scopeData[i] * amplitude)
                    wavePath.lineTo(x, y)
                }
                
                drawPath(
                    path = wavePath,
                    color = scopeColor,
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            }

            controls.forEach { control ->
                val isTarget = isMidiLearnMode && controlToLearn?.id == control.id
                val borderMod = if (isTarget) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)) else Modifier

                var offsetX by remember(control.id, control.x, canvasWidth) { mutableStateOf(control.x * canvasWidth) }
                var offsetY by remember(control.id, control.y, canvasHeight) { mutableStateOf(control.y * canvasHeight) }

                val modeActive = isEditMode || isMidiLearnMode
                val handleSelect = {
                    if (isMidiLearnMode) viewModel.controlToLearn.value = control
                    else if (isEditMode) selectedControl = control
                }

                Box(
                    modifier = Modifier
                        .offset(
                            x = offsetX.dp / LocalDensity.current.density,
                            y = offsetY.dp / LocalDensity.current.density
                        )
                        .size(
                            width = (control.width * canvasWidth).dp / LocalDensity.current.density,
                            height = (control.height * canvasHeight).dp / LocalDensity.current.density
                        )
                        .then(borderMod)
                        .then(
                            if (modeActive) {
                                Modifier
                                    .pointerInput(control.id) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                viewModel.updateControl(
                                                    control.copy(
                                                        x = offsetX / canvasWidth,
                                                        y = offsetY / canvasHeight
                                                    )
                                                )
                                            }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            offsetX += dragAmount.x
                                            offsetY += dragAmount.y
                                        }
                                    }
                                    .pointerInput(control.id, "tap") {
                                        detectTapGestures(onTap = { handleSelect() })
                                    }
                            } else Modifier
                        )
                ) {
                    when (control.type) {
                        ControlType.PAD -> PadControl(control, viewModel, modeActive)
                        ControlType.KNOB -> KnobControl(control, viewModel, modeActive)
                        ControlType.SLIDER_V -> VerticalSliderControl(control, viewModel, modeActive)
                        ControlType.SLIDER_H -> HorizontalSliderControl(control, viewModel, modeActive)
                        ControlType.BUTTON -> ButtonControl(control, viewModel, modeActive)
                        ControlType.PIANO -> PianoControl(control, viewModel, modeActive)
                    }
                }
            }

            // Edit Properties Panel
            AnimatedVisibility(
                visible = isEditMode && selectedControl != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                selectedControl?.let { c ->
                    EditControlPanel(
                        control = c,
                        onUpdate = { updated ->
                            viewModel.updateControl(updated)
                            selectedControl = updated
                        },
                        onDelete = {
                            viewModel.deleteControl(c.id)
                            selectedControl = null
                        },
                        onClose = { selectedControl = null }
                    )
                }
            }
            
            if (showAddDialog) {
                AddControlDialog(
                    templateId = viewModel.activeTemplateId.value ?: 0,
                    onDismiss = { showAddDialog = false },
                    onAdd = { c ->
                        viewModel.addControl(c)
                        showAddDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun PadControl(
    control: MidiControl,
    viewModel: MainViewModel,
    isEditMode: Boolean
) {
    var isPressed by remember { mutableStateOf(false) }
    var currentVelocity by remember { mutableStateOf(100) }
    var activePressure by remember { mutableStateOf(0f) }

    // Dynamic coloring based on touch pressure and state
    val scaleFactor = (currentVelocity.toFloat() / 127f).coerceIn(0.3f, 1f)
    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f + 0.35f * scaleFactor)
    
    val bgColor = if (isPressed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f + 0.3f * scaleFactor)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val borderColor = if (isEditMode) {
        MaterialTheme.colorScheme.onSurface
    } else if (isPressed) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f + 0.5f * scaleFactor)
    } else {
        MaterialTheme.colorScheme.outline
    }

    val textColor = if (isPressed) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(
                width = if (isPressed || isEditMode) 3.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(isEditMode) {
                if (isEditMode) {
                    // Touch events are intercepted by parent for Drag & Drop in edit mode
                } else {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull()
                            
                            if (change != null) {
                                val pressure = change.pressure
                                // On Android emulator / some screens, pressure is constant 1.0f or 0.0f.
                                // If it is variable, scale it, otherwise let's estimate or fallback to 100.
                                val calVelocity = if (pressure <= 0f || pressure == 1.0f) {
                                    100
                                } else {
                                    (pressure * 127).toInt().coerceIn(1, 127)
                                }
                                
                                val currentlyPressed = change.pressed
                                if (currentlyPressed && !isPressed) {
                                    isPressed = true
                                    currentVelocity = calVelocity
                                    activePressure = pressure
                                    viewModel.engine.sendNoteOn(control.deviceId, control.channel, control.ccOrNote, calVelocity)
                                } else if (currentlyPressed && isPressed) {
                                    // Touch is held, track pressure changes (Polyphonic Aftertouch / Channel Pressure vibe)
                                    if (calVelocity != currentVelocity) {
                                        currentVelocity = calVelocity
                                        activePressure = pressure
                                        // Send Channel Pressure
                                        viewModel.engine.sendChannelPressure(control.deviceId, control.channel, calVelocity)
                                    }
                                } else if (!currentlyPressed && isPressed) {
                                    isPressed = false
                                    viewModel.engine.sendNoteOff(control.deviceId, control.channel, control.ccOrNote)
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle glow effect
        if (isPressed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glowColor)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = control.label,
                color = textColor,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "NOTE ${control.ccOrNote}",
                color = if (isPressed) textColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp
            )
            if (isPressed) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "VEL: $currentVelocity",
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
