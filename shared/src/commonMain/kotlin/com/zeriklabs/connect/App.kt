package com.zeriklabs.connect

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Composable
@Preview
fun App(
    bluetoothController: BluetoothController = DummyBluetoothController(),
    sensorController: SensorController = DummySensorController()
) {
    MaterialTheme {
        DroneControllerScreen(
            bluetoothController = bluetoothController,
            sensorController = sensorController
        )
    }
}
