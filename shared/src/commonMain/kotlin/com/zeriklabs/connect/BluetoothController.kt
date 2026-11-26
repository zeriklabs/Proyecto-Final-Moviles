package com.zeriklabs.connect

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class BluetoothDeviceDomain(
    val name: String?,
    val address: String,
    val isBonded: Boolean = false
) {
    val isTargetDevice: Boolean
        get() = name?.contains("Carrito_ESP32", ignoreCase = true) == true
}

enum class BluetoothConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, ERROR
}

interface BluetoothController {
    val connectionState: StateFlow<BluetoothConnectionState>
    val pairedDevices: StateFlow<List<BluetoothDeviceDomain>>
    val discoveredDevices: StateFlow<List<BluetoothDeviceDomain>>
    val isScanning: StateFlow<Boolean>

    fun getPairedDevices()
    fun startDiscovery()
    fun stopDiscovery()
    fun connect(device: BluetoothDeviceDomain)
    fun disconnect()
    fun sendCommand(command: String)
}

class DummyBluetoothController : BluetoothController {
    override val connectionState = MutableStateFlow(BluetoothConnectionState.DISCONNECTED)
    override val pairedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(
        listOf(
            BluetoothDeviceDomain("Carrito_ESP32", "AA:BB:CC:DD:EE:FF", isBonded = true),
            BluetoothDeviceDomain("ESP32_Drone_Module", "11:22:33:44:55:66", isBonded = true)
        )
    )
    override val discoveredDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(
        listOf(
            BluetoothDeviceDomain("Carrito_ESP32_Cercano", "99:88:77:66:55:44", isBonded = false)
        )
    )
    override val isScanning = MutableStateFlow(false)

    override fun getPairedDevices() {}
    override fun startDiscovery() {}
    override fun stopDiscovery() {}
    override fun connect(device: BluetoothDeviceDomain) {}
    override fun disconnect() {}
    override fun sendCommand(command: String) {}
}
