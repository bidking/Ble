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

    fun start(payloadList: List<String>, logCallback: (String) -> Unit) {
        if (advertiser == null) {
            logCallback("Error: BLE tidak didukung.")
            return
        }
        if (payloadList.isEmpty()) return
        
        isRunning = true
        job = CoroutineScope(Dispatchers.IO).launch {
            var index = 0
            while (isRunning) {
                try {
                    val payloadHex = payloadList[index % payloadList.size]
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
                        logCallback("Broadcasting: ${payloadList.size} Payloads (Idx: $index)")
                    }
                    delay(600) 
                    
                    withContext(Dispatchers.Main) {
                        advertiser?.stopAdvertising(callback)
                    }
                } catch (e: Exception) {
                    Log.e("BLE_ERROR", "Error: ${e.message}")
                    delay(1000)
                }
                index++
            }
        }
    }

    fun stop() {
        isRunning = false
        job?.cancel()
        try { 
            advertiser?.stopAdvertising(callback) 
            scanner?.stopScan(null)
        } catch (e: Exception) {}
    }

    fun startScan(onDeviceFound: (String) -> Unit) {
        try {
            scanner?.startScan(object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val device = result.device
                    val name = device.name ?: "Unknown Device"
                    onDeviceFound("$name [${device.address}]")
                }
            })
        } catch (e: Exception) {
            Log.e("BLE_ERROR", "Scan error: ${e.message}")
        }
    }

    private val callback = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            Log.e("BLE_ERROR", "Advertising failed: $errorCode")
        }
    }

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
