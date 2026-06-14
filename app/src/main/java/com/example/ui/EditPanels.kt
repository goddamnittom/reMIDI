package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ControlType
import com.example.data.MidiControl

@Composable
fun EditControlPanel(
    control: MidiControl,
    onUpdate: (MidiControl) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp)
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Edit Control", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Text("X", color = MaterialTheme.colorScheme.error)
                }
            }
            
            Spacer(Modifier.height(8.dp))
            var label by remember { mutableStateOf(control.label) }
            OutlinedTextField(
                value = label,
                onValueChange = { 
                    label = it
                    onUpdate(control.copy(label = it))
                },
                label = { Text("Label") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var cc by remember { mutableStateOf(control.ccOrNote.toString()) }
                OutlinedTextField(
                    value = cc,
                    onValueChange = { 
                        cc = it
                        it.toIntOrNull()?.let { v -> onUpdate(control.copy(ccOrNote = v)) }
                    },
                    label = { Text("CC/Note") },
                    modifier = Modifier.weight(1f)
                )
                
                var channel by remember { mutableStateOf(control.channel.toString()) }
                OutlinedTextField(
                    value = channel,
                    onValueChange = { 
                        channel = it
                        it.toIntOrNull()?.let { v -> onUpdate(control.copy(channel = v)) }
                    },
                    label = { Text("Channel") },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            var targetDevice by remember { mutableStateOf(control.deviceId) }
            OutlinedTextField(
                value = targetDevice,
                onValueChange = {
                    targetDevice = it
                    onUpdate(control.copy(deviceId = it))
                },
                label = { Text("Target Device (ID/Name)") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onUpdate(control.copy(x = control.x - 0.05f)) }) { Text("Left") }
                Button(onClick = { onUpdate(control.copy(x = control.x + 0.05f)) }) { Text("Right") }
                Button(onClick = { onUpdate(control.copy(y = control.y - 0.05f)) }) { Text("Up") }
                Button(onClick = { onUpdate(control.copy(y = control.y + 0.05f)) }) { Text("Down") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onUpdate(control.copy(width = control.width + 0.05f)) }) { Text("W+") }
                Button(onClick = { onUpdate(control.copy(width = control.width - 0.05f)) }) { Text("W-") }
                Button(onClick = { onUpdate(control.copy(height = control.height + 0.05f)) }) { Text("H+") }
                Button(onClick = { onUpdate(control.copy(height = control.height - 0.05f)) }) { Text("H-") }
            }
            
            Spacer(Modifier.height(16.dp))
            Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text("Delete Control")
            }
        }
    }
}

@Composable
fun AddControlDialog(templateId: Int, onDismiss: () -> Unit, onAdd: (MidiControl) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Control") },
        text = {
            Column {
                Text("Select Control Type:")
                ControlType.values().forEach { type ->
                    TextButton(onClick = {
                        val newControl = MidiControl(
                            templateId = templateId,
                            type = type,
                            label = type.name,
                            x = 0.5f, y = 0.5f, width = 0.2f, height = 0.2f,
                            channel = 0, ccOrNote = 1
                        )
                        onAdd(newControl)
                    }) {
                        Text(type.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
