package com.example.bleadvlab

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
