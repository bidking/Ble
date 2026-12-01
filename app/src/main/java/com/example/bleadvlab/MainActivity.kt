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
    var currentTab by remember { mutableIntStateOf(0) }
    var logText by remember { mutableStateOf("Siap.") }
    var isSpamming by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    var scannedDevices by remember { mutableStateOf(listOf<String>()) }
    
    val ble = remember { BleManager(activity) }

    // Pastikan BLE mati saat aplikasi ditutup
    DisposableEffect(Unit) {
        onDispose { ble.stopAll() }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        logText = "Izin Bluetooth diberikan."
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
                0 -> InfoScreen()
                1 -> AdvertiseScreen(
                    isSpamming, activeCategory, logText,
                    onCategoryClick = { category ->
                        if (!isSpamming) {
                            activeCategory = category.title
                            isSpamming = true
                            ble.startAdvertising(category.payloads) { log -> logText = log }
                        }
                    },
                    onStop = {
                        isSpamming = false
                        activeCategory = null
                        ble.stopAll()
                        logText = "Dihentikan."
                    }
                )
                2 -> DetectScreen(
                    scannedDevices,
                    onScan = {
                        scannedDevices = emptyList()
                        ble.startScan { device ->
                            if (!scannedDevices.contains(device)) {
                                scannedDevices = scannedDevices + device
                            }
                        }
                    }
                )
            }
        }
    }
}

// ================= TAB 1: INFO =================
@Composable
fun InfoScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2962FF)), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("BLE Adv Lab v3.0", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text("Status: Ready", color = Color.White)
                Text("Target: Android / iOS / Windows", color = Color.White)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("System Check", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))
        RequirementItem("Bluetooth Adapter", Icons.Default.Bluetooth)
        RequirementItem("BLE Advertising API", Icons.Default.Settings)
        RequirementItem("Location Permission", Icons.Default.LocationOn)
    }
}

@Composable
fun RequirementItem(title: String, icon: ImageVector) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50)), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.Black)
            Spacer(Modifier.width(12.dp))
            Text(title, color = Color.Black, fontWeight = FontWeight.Medium)
        }
    }
}

// ================= TAB 2: ADVERTISE =================
data class SpamCategory(val title: String, val target: String, val icon: ImageVector, val payloads: List<String>)

val spamCategories = listOf(
    SpamCategory("Fast Pair", "Target: Android", Icons.Default.Android, listOf("03032CFE1EFF0600030080", "03032CFE1EFF0600030081", "03032CFE1EFF0600030082")),
    SpamCategory("Continuity", "Target: iOS/Apple", Icons.Default.PhoneIphone, listOf("0719070E200B1400000000", "0d0e0102030405060708090a0b0c0d0e", "2a0e0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20")),
    SpamCategory("Easy Setup", "Target: Samsung", Icons.Default.Settings, listOf("03032CFE1EFF0600030086", "03032CFE1EFF0600030087")),
    SpamCategory("Swift Pair", "Target: Windows", Icons.Default.DesktopWindows, listOf("030080")),
    SpamCategory("Lovespouse", "Target: Adult Toys", Icons.Default.Favorite, listOf("03032CFE1EFF0600030085"))
)

@Composable
fun AdvertiseScreen(
    isSpamming: Boolean, activeCategory: String?, log: String,
    onCategoryClick: (SpamCategory) -> Unit, onStop: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text("Advertise", fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text("Pilih kategori untuk mulai memancarkan sinyal.", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(spamCategories) { category ->
                val isActive = activeCategory == category.title
                val cardColor = if (isActive) Color(0xFF00E676) else Color(0xFFA5D6A7)
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable(enabled = !isSpamming) {
                        onCategoryClick(category)
                    }
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                            Text(category.target, fontSize = 12.sp, color = Color.DarkGray)
                        }
                        Icon(category.icon, contentDescription = null, tint = Color.Black)
                    }
                }
            }
        }
        
        Divider()
        Spacer(Modifier.height(8.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(if (isSpamming) Color.Green else Color.Gray))
            Spacer(Modifier.width(8.dp))
            Text(text = log, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
            Button(onClick = onStop, enabled = isSpamming) { Text("STOP") }
        }
    }
}

// ================= TAB 3: DETECT =================
@Composable
fun DetectScreen(devices: List<String>, onScan: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text("Spam Detector", fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text("Deteksi perangkat BLE di sekitar kamu.", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(Modifier.height(16.dp))
        
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("MULAI SCAN RADAR")
        }
        
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(devices) { device ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color.Blue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(device, fontSize = 12.sp)
                }
            }
        }
    }
}
