import os

main_activity_code = """package com.example.bleadvlab

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

    DisposableEffect(Unit) {
        onDispose { ble.stop() }
    }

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
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = isAutoRotate, onCheckedChange = { isAutoRotate = it })
            Spacer(Modifier.width(8.dp))
            Text("Auto-Rotate Payload")
        }

        Spacer(Modifier.height(8.dp))
        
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
        
        // UI Daftar Perangkat dengan Indikator Hijau
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(scannedDevices) { device ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    // Indikator (Hijau jika Running, Abu-abu jika Stop)
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) Color.Green else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(device, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
"""

file_path = "app/src/main/java/com/example/bleadvlab/MainActivity.kt"

# Pastikan folder target ada
os.makedirs(os.path.dirname(file_path), exist_ok=True)

# Tulis file
with open(file_path, "w") as f:
    f.write(main_activity_code)

print(f"[SUKSES] File {file_path} berhasil diperbarui dengan indikator hijau!")
print("Silakan jalankan:")
print("1. git add .")
print("2. git commit -m 'feat: add green spam indicator'")
print("3. git push")
