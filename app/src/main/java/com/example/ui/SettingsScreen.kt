package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    var ipAddress by remember { mutableStateOf("192.168.1.100") }
    var port by remember { mutableStateOf("5004") }
    
    val connectionMode by viewModel.engine.connectionMode.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val activeTemplateId by viewModel.activeTemplateId.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            item {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode", modifier = Modifier.weight(1f))
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.setDarkMode(it) }
                    )
                }
                
                Spacer(Modifier.height(24.dp))
                Text("Connectivity", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                
                Row {
                    RadioButton(selected = connectionMode == 0, onClick = { viewModel.engine.setConnectionMode(0) })
                    Text("USB MIDI", modifier = Modifier.padding(top = 12.dp))
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = connectionMode == 1, onClick = { viewModel.engine.setConnectionMode(1) })
                    Text("Wi-Fi (UDP)", modifier = Modifier.padding(top = 12.dp))
                }
                Row {
                    RadioButton(selected = connectionMode == 2, onClick = { viewModel.engine.setConnectionMode(2) })
                    Text("Web MIDI API (WS Relay)", modifier = Modifier.padding(top = 12.dp))
                }
                
                if (connectionMode == 1) {
                    OutlinedTextField(
                        value = ipAddress,
                        onValueChange = { ipAddress = it },
                        label = { Text("Target IP Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it },
                        label = { Text("Port") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { viewModel.engine.connectUdp(ipAddress, port.toIntOrNull() ?: 5004) }) {
                        Text("Connect Wi-Fi")
                    }
                } else if (connectionMode == 2) {
                    var wsUrl by remember { mutableStateOf("ws://192.168.1.100:8080/midi") }
                    OutlinedTextField(
                        value = wsUrl,
                        onValueChange = { wsUrl = it },
                        label = { Text("WebSocket URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { viewModel.engine.connectWebSocket(wsUrl) }) {
                        Text("Connect WebSocket")
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                Text("MIDI Templates", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
            }

            items(templates) { template ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { viewModel.setActiveTemplate(template.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (activeTemplateId == template.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(template.name, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            
            item {
                Spacer(Modifier.height(8.dp))
                var newTemplateName by remember { mutableStateOf("") }
                Row {
                    OutlinedTextField(
                        value = newTemplateName,
                        onValueChange = { newTemplateName = it },
                        label = { Text("New Template") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newTemplateName.isNotBlank()) {
                                viewModel.addTemplate(newTemplateName)
                                newTemplateName = ""
                            }
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}
