import os

project_dir = "."

# 1. UPDATE build.gradle.kts (Ubah nama APK)
gradle_kts = """plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.bleadvlab"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.bleadvlab"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    
    // KODE UNTUK MENGUBAH NAMA FILE APK MENJADI BleAdvLab.apk
    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName = "BleAdvLab.apk"
        }
    }

    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2023.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}
"""

# 2. UPDATE BleManager.kt (Tambah fitur Scan & Auto Rotate)
ble_manager = """package com.example.bleadvlab

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import kotlinx.coroutines.*

class BleManager(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
    private var scanner = bluetoothAdapter?.bluetoothLeScanner
    
    private var isRunning = false
    private var job: Job? = null

    // List Payload untuk Auto Rotate
    private val presetPayloads = listOf(
        "0719070E200B1400000000", // Apple
        "030080",                 // Windows
        "03032CFE1EFF0600030080"  // Android Fast Pair
    )

    fun start(isAutoRotate: Boolean, customHex: String, logCallback: (String) -> Unit) {
        if (advertiser == null) {
            logCallback("Error: Device does not support BLE Advertising")
            return
        }
        isRunning = true
        job = CoroutineScope(Dispatchers.IO).launch {
            var index = 0
            while (isRunning) {
                val payloadHex = if (isAutoRotate) {
                    presetPayloads[index % presetPayloads.size]
                } else {
                    customHex
                }
                
                val payload = hexStringToByteArray(payloadHex)
                val data = AdvertiseData.Builder()
                    .addManufacturerData(0x004C, payload)
                    .setIncludeDeviceName(false)
                    .build()
                val settings = AdvertiseSettings.Builder()
                    .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                    .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                    .setConnectable(false).build()
                
                withContext(Dispatchers.Main) {
                    advertiser?.startAdvertising(settings, data, callback)
                    if (isAutoRotate) {
                        val name = when(index % 3) { 0 -> "Apple"; 1 -> "Windows"; else -> "Android" }
                        logCallback("Broadcasting: $name Profile...")
                    }
                }
                delay(300)
                withContext(Dispatchers.Main) {
                    advertiser?.stopAdvertising(callback)
                }
                index++
            }
        }
    }

    fun stop() {
        isRunning = false
        job?.cancel()
        try { advertiser?.stopAdvertising(callback) } catch (e: Exception) {}
    }

    // Fitur Scan Perangkat di Sekitar
    fun startScan(onDeviceFound: (String) -> Unit) {
        scanner?.startScan(object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val name = device.name ?: "Unknown"
                onDeviceFound("$name [${device.address}]")
            }
        })
    }

    private val callback = object : AdvertiseCallback() {}

    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }
}
"""

# 3. UPDATE MainActivity.kt (Tambah UI Switch & Tombol Scan)
main_activity = """package com.example.bleadvlab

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
"""

# 4. UPDATE Workflow (Path APK disesuaikan dengan nama baru)
workflow_yml = """name: Build APK
on: [push, workflow_dispatch]

jobs:
  build:
    runs-on: ubuntu-latest
    permissions:
      contents: write
    steps:
    - name: Checkout Code
      uses: actions/checkout@v4

    - name: Set up JDK 17
      uses: actions/setup-java@v4
      with:
        java-version: '17'
        distribution: 'temurin'

    - name: Setup Gradle
      uses: gradle/actions/setup-gradle@v3
      with:
        gradle-version: 8.6

    - name: Build with Gradle
      run: gradle assembleDebug

    - name: Create Release
      uses: softprops/action-gh-release@v1
      with:
        tag_name: v1.0.${{ github.run_number }}
        name: Release v1.0.${{ github.run_number }}
        files: app/build/outputs/apk/debug/BleAdvLab.apk
      env:
        GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
"""

# Eksekusi penulisan file
files = {
    "app/build.gradle.kts": gradle_kts,
    "app/src/main/java/com/example/bleadvlab/BleManager.kt": ble_manager,
    "app/src/main/java/com/example/bleadvlab/MainActivity.kt": main_activity,
    ".github/workflows/build.yml": workflow_yml
}

for path, content in files.items():
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(content)

print("[SUKSES] Fitur Auto-Rotate, Scan, dan Rename APK berhasil ditambahkan!")
