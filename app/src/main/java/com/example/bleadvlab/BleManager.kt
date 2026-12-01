package com.example.bleadvlab

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.util.Log
import kotlinx.coroutines.*

class BleManager(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
    private var scanner = bluetoothAdapter?.bluetoothLeScanner
    
    private var isRunning = false
    private var job: Job? = null

    fun startAdvertising(payloads: List<String>, logCallback: (String) -> Unit) {
        if (advertiser == null) {
            logCallback("Error: BLE Advertising tidak didukung di HP ini.")
            return
        }
        isRunning = true
        job = CoroutineScope(Dispatchers.IO).launch {
            var index = 0
            while (isRunning) {
                try {
                    // Ambil payload dari list secara bergantian
                    val payloadHex = payloads[index % payloads.size]
                    val payloadBytes = hexStringToByteArray(payloadHex)
                    
                    // Setting iklan BLE
                    val data = AdvertiseData.Builder()
                        .addManufacturerData(0x004C, payloadBytes) // Menggunakan Manufacturer ID 0x004C (Apple) sebagai default wrapper
                        .setIncludeDeviceName(false)
                        .build()
                        
                    val settings = AdvertiseSettings.Builder()
                        .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                        .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                        .setConnectable(false)
                        .build()
                    
                    withContext(Dispatchers.Main) {
                        advertiser?.startAdvertising(settings, data, advertiseCallback)
                        logCallback("Mengirim payload: $payloadHex")
                    }
                    
                    delay(400) // Jeda antar rotasi payload
                    
                    withContext(Dispatchers.Main) {
                        advertiser?.stopAdvertising(advertiseCallback)
                    }
                } catch (e: Exception) {
                    Log.e("BLE_ERROR", "Gagal advertising: ${e.message}")
                    delay(1000)
                }
                index++
            }
        }
    }

    fun stopAll() {
        isRunning = false
        job?.cancel()
        try { 
            advertiser?.stopAdvertising(advertiseCallback) 
            scanner?.stopScan(scanCallback)
        } catch (e: Exception) {}
    }

    fun startScan(onDeviceFound: (String) -> Unit) {
        try {
            scanner?.startScan(object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val device = result.device
                    val name = device.name ?: "Unknown"
                    // Filter agar hanya menampilkan perangkat yang punya nama atau sinyal kuat
                    if (name != "Unknown" || result.rssi > -70) {
                        onDeviceFound("$name [${device.address}]")
                    }
                }
            })
        } catch (e: Exception) {
            Log.e("BLE_ERROR", "Gagal scan: ${e.message}")
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            Log.e("BLE_ERROR", "Advertising Gagal: $errorCode")
        }
    }
    
    private val scanCallback = object : ScanCallback() {}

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
