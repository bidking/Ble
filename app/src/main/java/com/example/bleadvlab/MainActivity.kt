package com.example.bleadvlab

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainScreen(this)
            }
        }
    }
}

@Composable
fun MainScreen(activity: ComponentActivity) {
    var currentTab by remember { mutableIntStateOf(1) } // 0: Info, 1: Advertise, 2: Detect
    var log by remember { mutableStateOf("Ready.") }
    var isRunning by remember { mutableStateOf(false) }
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

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Info, contentDescription = "Info") },
                    label = { Text("Info") },
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Bluetooth, contentDescription = "Advertise") },
                    label = { Text("Advertise") },
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Search, contentDescription = "Detect") },
                    label = { Text("Detect") },
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            when (currentTab) {
                0 -> InfoScreen(activity)
                1 -> AdvertiseScreen(isRunning, log, 
                    onStart = { payloads -> 
                        isRunning = true
                        ble.start(payloads) { log = it } 
                    }, 
                    onStop = { 
                        isRunning = false
                        ble.stop()
                        log = "Stopped"
                    }
                )
                2 -> DetectScreen(isRunning, scannedDevices, 
                    onScan = { 
                        scannedDevices = emptyList()
                        ble.startScan { dev -> 
                            if (!scannedDevices.contains(dev)) scannedDevices = scannedDevices + dev
                        }
                    }
                )
            }
        }
    }
}

// ================= SCREEN 1: INFO =================
@Composable
fun InfoScreen(activity: ComponentActivity) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2962FF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Bluetooth LE Spam Debug", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text("App Version: 2.0", color = Color.White)
                Text("Android Version: ${Build.VERSION.RELEASE}", color = Color.White)
                Text("SDK Version: ${Build.VERSION.SDK_INT}", color = Color.White)
                Text("Bluetooth: BLE Supported", color = Color.White)
            }
        }
        
        Spacer(Modifier.height(24.dp))
        Text("Requirements", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("All requirements are met", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(Modifier.height(12.dp))
        RequirementItem("Permissions", Icons.Default.CheckCircle)
        RequirementItem("Bluetooth Adapter", Icons.Default.Bluetooth)
        RequirementItem("Advertisement Service", Icons.Default.Settings)
        RequirementItem("Database (Payloads)", Icons.Default.List)
    }
}

@Composable
fun RequirementItem(title: String, icon: ImageVector) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.Black)
            Spacer(Modifier.width(12.dp))
            Text(title, color = Color.Black, fontWeight = FontWeight.Medium)
        }
    }
}

// ================= SCREEN 2: ADVERTISE =================
data class SpamCategory(val title: String, val target: String, val distance: String, val icon: ImageVector, val payloads: List<String>)

val spamCategories = listOf(
    SpamCategory("Fast Pair", "Target: Android", "Distance: Close", Icons.Default.Android, listOf("03032CFE1EFF0600030080", "03032CFE1EFF0600030081")),
    SpamCategory("Continuity", "Target: iOS", "Distance: Mixed", Icons.Default.PhoneIphone, listOf("0719070E200B1400000000", "0d0e0102030405060708090a0b0c0d0e")),
    SpamCategory("Easy Setup", "Target: Samsung", "Distance: Close", Icons.Default.Settings, listOf("03032CFE1EFF0600030086")),
    SpamCategory("Swift Pair", "Target: Windows", "Distance: Close", Icons.Default.DesktopWindows, listOf("030080")),
    SpamCategory("Lovespouse", "Target: Lovespouse", "Distance: Far", Icons.Default.Favorite, listOf("03032CFE1EFF0600030085"))
)

@Composable
fun AdvertiseScreen(isRunning: Boolean, log: String, onStart: (List<String>) -> Unit, onStop: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text("Advertise", fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text("Select a collection and start BLE advertising", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(spamCategories) { category ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFA5D6A7)),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable {
                        if (!isRunning) onStart(category.payloads)
                    }
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                            Text(category.target, fontSize = 12.sp, color = Color.DarkGray)
                            Text(category.distance, fontSize = 12.sp, color = Color.DarkGray)
                        }
                        Icon(category.icon, contentDescription = null, tint = Color.Black)
                    }
                }
            }
        }
        
        // Indikator Status & Tombol Stop
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(if (isRunning) Color.Green else Color.Gray))
            Spacer(Modifier.width(8.dp))
            Text(if (isRunning) "Status: Spamming..." else "Status: Idle", fontSize = 12.sp, modifier = Modifier.weight(1f))
            Button(onClick = onStop, enabled = isRunning) { Text("STOP") }
        }
    }
}

// ================= SCREEN 3: DETECT =================
@Composable
fun DetectScreen(isRunning: Boolean, devices: List<String>, onScan: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text("Spam Detector", fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text("Detect Flippers and other BLE Spamming Devices", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(Modifier.height(16.dp))
        
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("SCAN RADAR")
        }
        
        Spacer(Modifier.height(16.dp))
        
        Text("Flipper Zero Devices", fontWeight = FontWeight.Bold)
        Text("None detected (Placeholder)", color = Color.Gray, fontSize = 12.sp)
        
        Spacer(Modifier.height(16.dp))
        
        Text("Spam Packages", fontWeight = FontWeight.Bold)
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(devices) { device ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isRunning) Color.Green else Color.Gray))
                    Spacer(Modifier.width(8.dp))
                    Text(device, fontSize = 12.sp)
                }
            }
        }
    }
}
