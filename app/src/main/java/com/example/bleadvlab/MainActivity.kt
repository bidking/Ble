package com.example.bleadvlab

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    val ble = remember { BleManager(activity) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        log = "Permissions resolved."
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permLauncher.launch(arrayOf(
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            ))
        }
    }

    Column(Modifier.padding(16.dp)) {
        Text("BLE Advertisement Lab", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = hex, onValueChange = { hex = it },
            label = { Text("Hex Payload") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { isRunning = true; ble.start(hex) { log = it } }, enabled = !isRunning) { Text("START") }
            Button(onClick = { isRunning = false; ble.stop(); log = "Stopped" }, enabled = isRunning) { Text("STOP") }
        }
        Spacer(Modifier.height(16.dp))
        Text("Log: $log")
    }
}
