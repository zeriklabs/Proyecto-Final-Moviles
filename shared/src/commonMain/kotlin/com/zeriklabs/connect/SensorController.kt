package com.zeriklabs.connect

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SensorData(
    val roll: Float = 0f,  // Inclinación lateral en grados (-90 a +90)
    val pitch: Float = 0f  // Inclinación frontal en grados (-90 a +90)
)

interface SensorController {
    val sensorData: StateFlow<SensorData>
    fun startListening()
    fun stopListening()
}

class DummySensorController : SensorController {
    override val sensorData = MutableStateFlow(SensorData())
    override fun startListening() {}
    override fun stopListening() {}
}
