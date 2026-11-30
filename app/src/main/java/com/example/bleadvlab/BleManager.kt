package com.example.bleadvlab

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import kotlinx.coroutines.*

class BleManager(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
    private var isRunning = false
    private var job: Job? = null

    fun start(hexData: String, logCallback: (String) -> Unit) {
        if (advertiser == null) {
            logCallback("Error: Device does not support BLE Advertising")
            return
        }
        isRunning = true
        job = CoroutineScope(Dispatchers.IO).launch {
            val payload = hexStringToByteArray(hexData)
            while (isRunning) {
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
                }
                delay(300) // Jeda transmisi
                withContext(Dispatchers.Main) {
                    advertiser?.stopAdvertising(callback)
                }
            }
        }
    }

    fun stop() {
        isRunning = false
        job?.cancel()
        try { advertiser?.stopAdvertising(callback) } catch (e: Exception) {}
    }

    private val callback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {}
        override fun onStartFailure(errorCode: Int) {}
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
