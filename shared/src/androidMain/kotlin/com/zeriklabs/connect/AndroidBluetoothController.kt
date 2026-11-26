package com.zeriklabs.connect

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

class AndroidBluetoothController(
    private val context: Context
) : BluetoothController {

    private val bluetoothManager by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        bluetoothManager?.adapter
    }

    private var currentSocket: BluetoothSocket? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _connectionState = MutableStateFlow(BluetoothConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    override val pairedDevices: StateFlow<List<BluetoothDeviceDomain>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    override val discoveredDevices: StateFlow<List<BluetoothDeviceDomain>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var isReceiverRegistered = false

    // UUID estándar para Bluetooth SPP (Serial Port Profile - ESP32 Classic BT)
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }

                    device?.let {
                        val deviceName = try { it.name } catch (e: SecurityException) { null }
                        val domainDevice = BluetoothDeviceDomain(
                            name = deviceName ?: "Dispositivo Cercano",
                            address = it.address,
                            isBonded = it.bondState == BluetoothDevice.BOND_BONDED
                        )

                        val currentList = _discoveredDevices.value.toMutableList()
                        if (currentList.none { existing -> existing.address == domainDevice.address }) {
                            currentList.add(domainDevice)
                            _discoveredDevices.value = currentList
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun getPairedDevices() {
        val adapter = bluetoothAdapter ?: return
        try {
            val devices = adapter.bondedDevices?.map { device ->
                BluetoothDeviceDomain(
                    name = device.name ?: "Dispositivo Desconocido",
                    address = device.address,
                    isBonded = true
                )
            } ?: emptyList()
            _pairedDevices.value = devices
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    override fun startDiscovery() {
        val adapter = bluetoothAdapter ?: return
        try {
            getPairedDevices()
            _discoveredDevices.value = emptyList()

            if (!isReceiverRegistered) {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_FOUND)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                }
                context.registerReceiver(bluetoothReceiver, filter)
                isReceiverRegistered = true
            }

            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            adapter.startDiscovery()
            _isScanning.value = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    override fun stopDiscovery() {
        val adapter = bluetoothAdapter ?: return
        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            if (isReceiverRegistered) {
                try {
                    context.unregisterReceiver(bluetoothReceiver)
                } catch (ignored: Exception) {}
                isReceiverRegistered = false
            }
            _isScanning.value = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    override fun connect(device: BluetoothDeviceDomain) {
        _connectionState.value = BluetoothConnectionState.CONNECTING
        stopDiscovery()

        scope.launch {
            try {
                val adapter = bluetoothAdapter ?: throw IOException("Bluetooth no disponible")
                val bluetoothDevice: BluetoothDevice = adapter.getRemoteDevice(device.address)

                adapter.cancelDiscovery()

                // Cerrar socket anterior si existía
                currentSocket?.close()

                val socket = bluetoothDevice.createRfcommSocketToServiceRecord(SPP_UUID)
                currentSocket = socket
                socket.connect()

                _connectionState.value = BluetoothConnectionState.CONNECTED
            } catch (e: Exception) {
                e.printStackTrace()
                try {
                    currentSocket?.close()
                } catch (ignored: Exception) {}
                currentSocket = null
                _connectionState.value = BluetoothConnectionState.ERROR
            }
        }
    }

    override fun disconnect() {
        scope.launch {
            try {
                currentSocket?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            currentSocket = null
            _connectionState.value = BluetoothConnectionState.DISCONNECTED
        }
    }

    override fun sendCommand(command: String) {
        if (_connectionState.value != BluetoothConnectionState.CONNECTED) return
        scope.launch {
            try {
                currentSocket?.outputStream?.write(command.toByteArray())
                currentSocket?.outputStream?.flush()
            } catch (e: IOException) {
                e.printStackTrace()
                _connectionState.value = BluetoothConnectionState.ERROR
            }
        }
    }
}
