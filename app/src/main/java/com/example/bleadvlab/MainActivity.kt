package com.example.bleadvlab

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppScreen(this)
                }
            }
        }
    }
}

@Composable
fun AppScreen(activity: ComponentActivity) {
    var log by remember { mutableStateOf("Ready.") }
    var hex by remember { mutableStateOf("0719070E200B1400000000") }
    var isRunning by remember { mutableStateOf(false) }
    var isAutoRotate by remember { mutableStateOf(true) }
    var scannedDevices by remember { mutableStateOf(listOf<String>()) }
    
    val ble = remember { BleManager(activity) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        log = "Permissions resolved."
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permLauncher.launch(arrayOf(
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.ACCESS_FINE_LOCATION
            ))
        }
    }

    Column(Modifier.padding(16.dp)) {
        Text("BLE Adv Lab", style = MaterialTheme.typography.headlineSmall)
        
        Spacer(Modifier.height(8.dp))
        
        // Fitur Auto Rotate
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = isAutoRotate, onCheckedChange = { isAutoRotate = it })
            Spacer(Modifier.width(8.dp))
            Text("Auto-Rotate Payload (Apple/Win/Android)")
        }

        Spacer(Modifier.height(8.dp))
        
        // Manual Input (Disabled kalau auto rotate nyala)
        OutlinedTextField(
            value = hex, onValueChange = { hex = it },
            label = { Text("Custom Hex (Manual)") }, 
            modifier = Modifier.fillMaxWidth(),
            enabled = !isAutoRotate
        )
        
        Spacer(Modifier.height(16.dp))
        
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { isRunning = true; ble.start(isAutoRotate, hex) { log = it } }, enabled = !isRunning) { Text("START") }
            Button(onClick = { isRunning = false; ble.stop(); log = "Stopped" }, enabled = isRunning) { Text("STOP") }
        }

        Spacer(Modifier.height(16.dp))
        
        // Fitur Scan
        Button(onClick = { 
            scannedDevices = emptyList()
            ble.startScan { device -> 
                if (!scannedDevices.contains(device)) {
                    scannedDevices = scannedDevices + device 
                }
            } 
        }, modifier = Modifier.fillMaxWidth()) {
            Text("SCAN PERANGKAT SEKITAR")
        }

        Spacer(Modifier.height(8.dp))
        
        Text("Log: $log", color = MaterialTheme.colorScheme.primary)
        
        Spacer(Modifier.height(8.dp))
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(scannedDevices) { device ->
                Text(device, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
